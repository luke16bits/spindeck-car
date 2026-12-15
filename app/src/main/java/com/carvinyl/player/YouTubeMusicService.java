package com.carvinyl.player;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * YouTube Music integration via InnerTube (WEB_REMIX for catalog/library, IOS for direct audio streams).
 * Supports both guest/public catalog mode (no login required) and optional Google cookie login for personal library.
 */
public class YouTubeMusicService {

    public static final String IOS_USER_AGENT =
            "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)";
    private static final String WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36";

    private static final String PREFS = "spindeck_ytm";
    private static final String KEY_ENABLED = "ytm_enabled";
    private static final String KEY_COOKIES = "ytm_cookies";

    private final SharedPreferences prefs;
    private final File cacheDir;

    public interface StreamCallback {
        void onResult(String url, String userAgent);
    }

    public interface WebViewStreamResolver {
        void resolve(String videoId, StreamCallback cb);
    }

    private static volatile WebViewStreamResolver webViewResolver;

    public static void setWebViewStreamResolver(WebViewStreamResolver resolver) {
        webViewResolver = resolver;
    }

    private static final int PROXY_CHUNK_BYTES = 512 * 1024;
    private static ServerSocket proxyServer;
    private static int proxyPort = 0;
    private static final ExecutorService proxyPool = Executors.newCachedThreadPool();
    private static final Map<String, StreamEntry> streamCache = new ConcurrentHashMap<>();

    private static class StreamEntry {
        volatile File file;
        volatile long contentLength;
        final String mimeType;
        volatile long downloadedBytes = 0;
        volatile boolean done = false;
        volatile boolean failed = false;
        StreamEntry(File file, long contentLength, String mimeType) {
            this.file = file;
            this.contentLength = contentLength;
            this.mimeType = mimeType;
        }
    }

    public YouTubeMusicService(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.cacheDir = ctx.getCacheDir();
    }

    public boolean isEnabled() {
        return prefs.getBoolean(KEY_ENABLED, false) || hasAccountCookies();
    }

    public boolean hasAccountCookies() {
        String c = prefs.getString(KEY_COOKIES, "");
        return c != null && !extractSapisid(c).isEmpty();
    }

    public void setEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    public void saveCookies(String cookies) {
        if (cookies == null) cookies = "";
        prefs.edit()
                .putString(KEY_COOKIES, cookies)
                .putBoolean(KEY_ENABLED, true)
                .apply();
    }

    public void signOut() {
        prefs.edit()
                .remove(KEY_COOKIES)
                .putBoolean(KEY_ENABLED, false)
                .apply();
    }

    public JSONObject getAccountStatus() {
        JSONObject obj = new JSONObject();
        try {
            boolean signed = hasAccountCookies();
            boolean active = isEnabled();
            obj.put("active", active);
            obj.put("signedIn", signed);
            obj.put("mode", signed ? "account" : (active ? "guest" : "off"));
        } catch (Exception ignored) {
        }
        return obj;
    }

    public JSONObject getFavorites() throws Exception {
        if (hasAccountCookies()) {
            JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_liked_videos"));
            JSONArray tracks = extractTracksFromBrowse(root, "Músicas Curtidas");
            return new JSONObject().put("items", tracks);
        }
        return getChartTracks();
    }

    public JSONObject getAlbums() throws Exception {
        if (hasAccountCookies()) {
            JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_liked_albums"));
            JSONArray items = extractGridItems(root, "album");
            return new JSONObject().put("items", items);
        }
        return getExploreAlbums();
    }

    public JSONObject getPlaylists() throws Exception {
        if (hasAccountCookies()) {
            JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_liked_playlists"));
            JSONArray items = extractGridItems(root, "playlist");
            return new JSONObject().put("items", items);
        }
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_charts"));
        JSONArray items = extractShelfCards(root, "playlist");
        return new JSONObject().put("items", items);
    }

    public JSONObject getFavoriteArtists() throws Exception {
        if (hasAccountCookies()) {
            JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_library_corpus_track_artists"));
            JSONArray items = extractGridItems(root, "artist");
            if (items.length() == 0) items = extractArtistListItems(root);
            return new JSONObject().put("items", items);
        }
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_charts"));
        JSONArray items = extractArtistListItems(root);
        return new JSONObject().put("items", items);
    }

    public JSONObject getChartTracks() throws Exception {
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_charts"));
        JSONArray tracks = extractTracksFromBrowse(root, "Em Alta YT Music");
        return new JSONObject().put("items", tracks);
    }

    public JSONObject getExploreAlbums() throws Exception {
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", "FEmusic_new_releases_albums"));
        JSONArray items = extractGridItems(root, "album");
        if (items.length() == 0) items = extractShelfCards(root, "album");
        return new JSONObject().put("items", items);
    }

    public JSONObject getCollectionTracks(String browseId, String fallbackTitle) throws Exception {
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", browseId));
        String headerTitle = extractHeaderTitle(root);
        String headerArt = extractHeaderArt(root);
        String headerArtist = extractHeaderArtist(root);
        String headerArtistId = extractHeaderArtistId(root);
        String albumTitle = !headerTitle.isEmpty() ? headerTitle : (fallbackTitle != null ? fallbackTitle : "YouTube Music");
        JSONArray tracks = extractTracksFromBrowse(root, albumTitle);
        for (int i = 0; i < tracks.length(); i++) {
            JSONObject t = tracks.optJSONObject(i);
            if (t == null) continue;
            if (t.optString("coverUrl").isEmpty() && !headerArt.isEmpty()) t.put("coverUrl", headerArt);
            if (t.optString("artist").isEmpty()) t.put("artist", !headerArtist.isEmpty() ? headerArtist : "YouTube Music");
            if (t.optString("artistId").isEmpty() && !headerArtistId.isEmpty()) t.put("artistId", headerArtistId);
            if (t.optString("album").isEmpty()) t.put("album", albumTitle);
        }
        JSONObject out = new JSONObject();
        out.put("items", tracks);
        out.put("title", albumTitle);
        out.put("artist", headerArtist);
        out.put("artistId", headerArtistId);
        out.put("coverUrl", headerArt);
        return out;
    }

    public JSONObject getArtistPage(String browseId, String fallbackName) throws Exception {
        JSONObject root = ytmPost("browse", new JSONObject().put("browseId", browseId));
        String name = extractHeaderTitle(root);
        if (name.isEmpty()) name = fallbackName != null ? fallbackName : "Artista";
        String pic = extractHeaderArt(root);
        JSONArray albums = extractShelfCards(root, "album");
        if (albums.length() == 0) albums = extractGridItems(root, "album");
        JSONArray tracks = extractTracksFromBrowse(root, name);
        JSONObject out = new JSONObject();
        out.put("id", browseId);
        out.put("name", name);
        out.put("picture", pic);
        out.put("albums", albums);
        out.put("tracks", tracks);
        return out;
    }

    public JSONObject search(String query) throws Exception {
        JSONObject songsRoot = ytmPost("search", new JSONObject()
                .put("query", query)
                .put("params", "EgWKAQIIAWoMEAMQBBAJEAoQBRAV"));
        JSONObject albumsRoot = ytmPost("search", new JSONObject()
                .put("query", query)
                .put("params", "EgWKAQIYAWoMEAMQBBAJEAoQBRAV"));
        JSONObject artistsRoot = ytmPost("search", new JSONObject()
                .put("query", query)
                .put("params", "EgWKAQIgAWoMEAMQBBAJEAoQBRAV"));

        JSONObject out = new JSONObject();
        out.put("tracks", extractTracksFromSearch(songsRoot));
        out.put("albums", extractAlbumsFromSearch(albumsRoot));
        out.put("artists", extractArtistsFromSearch(artistsRoot));
        out.put("playlists", new JSONArray());
        return out;
    }

    public String resolveStreamUrl(String videoId) throws Exception {
        ensureProxyStarted();
        String safeId = videoId.replaceAll("[^a-zA-Z0-9_-]", "");
        File finalFile = new File(cacheDir, "ytm2_" + safeId + ".m4a");
        File partFile = new File(cacheDir, "ytm2_" + safeId + ".part");
        if (finalFile.exists() && finalFile.length() > 131072) {
            StreamEntry cached = new StreamEntry(finalFile, finalFile.length(), "audio/mp4");
            cached.downloadedBytes = finalFile.length();
            cached.done = true;
            streamCache.put(videoId, cached);
            return "http://127.0.0.1:" + proxyPort + "/ytm?v=" + videoId;
        }
        if (partFile.exists()) partFile.delete();

        String resolvedUrl = null;
        String resolvedUa = IOS_USER_AGENT;
        long clen = 0L;
        String mime = "audio/mp4";

        // 1) Prefer real Chromium WebView interception (carries valid BotGuard poToken + n-sig, no 1MB cutoff)
        WebViewStreamResolver resolver = webViewResolver;
        if (resolver != null) {
            final String[] resHolder = new String[2];
            final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
            resolver.resolve(videoId, (u, ua) -> {
                resHolder[0] = u;
                resHolder[1] = ua;
                latch.countDown();
            });
            try {
                latch.await(11, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
            if (resHolder[0] != null && !resHolder[0].isEmpty()) {
                resolvedUrl = resHolder[0].replaceAll("([?&])(range|ump|srfvp|rn|rbuf)=[^&]*", "$1")
                        .replace("?&", "?").replaceAll("&{2,}", "&");
                if (resolvedUrl.endsWith("&") || resolvedUrl.endsWith("?")) {
                    resolvedUrl = resolvedUrl.substring(0, resolvedUrl.length() - 1);
                }
                if (resHolder[1] != null && !resHolder[1].isEmpty()) resolvedUa = resHolder[1];
                clen = extractClenFromUrl(resolvedUrl);
                if (resolvedUrl.contains("mime=audio%2Fwebm") || resolvedUrl.contains("mime=audio/webm")) {
                    mime = "audio/webm";
                }
                android.util.Log.i("YouTubeMusicService", "Resolved via WebView for " + videoId + " clen=" + clen);
            }
        }

        // 2) Fallback to IOS InnerTube client if WebView resolver unavailable
        if (resolvedUrl == null) {
            JSONObject client = new JSONObject();
            client.put("clientName", "IOS");
            client.put("clientVersion", "20.10.4");
            client.put("deviceMake", "Apple");
            client.put("deviceModel", "iPhone16,2");
            client.put("osName", "iPhone");
            client.put("osVersion", "18.3.2.22D82");
            client.put("hl", "pt");
            client.put("gl", "BR");

            JSONObject context = new JSONObject().put("client", client);
            JSONObject body = new JSONObject();
            body.put("context", context);
            body.put("videoId", videoId);
            body.put("contentCheckOk", true);
            body.put("racyCheckOk", true);

            JSONObject resp = postJson("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", body, IOS_USER_AGENT, false);
            JSONObject ps = resp.optJSONObject("playabilityStatus");
            String status = ps != null ? ps.optString("status", "") : "";
            if (!"OK".equalsIgnoreCase(status)) {
                String reason = ps != null ? ps.optString("reason", "Indisponível no YouTube Music") : "Erro ao reproduzir";
                throw new Exception("YT Music: " + reason);
            }
            JSONObject sd = resp.optJSONObject("streamingData");
            JSONArray af = sd != null ? sd.optJSONArray("adaptiveFormats") : null;
            if (af == null || af.length() == 0) {
                throw new Exception("YT Music: nenhum formato de áudio disponível");
            }

            JSONObject bestFmt = null;
            int bestScore = -1;
            for (int i = 0; i < af.length(); i++) {
                JSONObject fmt = af.optJSONObject(i);
                if (fmt == null) continue;
                String m = fmt.optString("mimeType", "");
                String url = fmt.optString("url", "");
                if (!m.startsWith("audio/") || url.isEmpty()) continue;
                int itag = fmt.optInt("itag", 0);
                int score = (itag == 140) ? 100 : (itag == 251 || m.contains("opus") ? 70 : (itag == 139 ? 50 : 20));
                if (score > bestScore) {
                    bestScore = score;
                    bestFmt = fmt;
                }
            }
            if (bestFmt == null) {
                throw new Exception("YT Music: URL de áudio não encontrada");
            }
            resolvedUrl = bestFmt.getString("url");
            try {
                clen = Long.parseLong(bestFmt.optString("contentLength", "0"));
            } catch (Exception ignored) {
            }
            mime = bestFmt.optString("mimeType", "audio/mp4").split(";")[0].trim();
        }

        if (clen <= 0) clen = probeContentLength(resolvedUrl, resolvedUa);

        pruneOldYtmCache(finalFile.getName());
        StreamEntry entry = new StreamEntry(partFile, clen, mime);
        streamCache.put(videoId, entry);
        final String dlUrl = resolvedUrl;
        final String dlUa = resolvedUa;
        final File targetFinal = finalFile;
        proxyPool.execute(() -> downloadChunkedToFile(dlUrl, dlUa, entry, targetFinal));
        long waitEnd = System.currentTimeMillis() + 3000;
        while (entry.downloadedBytes < 32768 && !entry.done && !entry.failed && System.currentTimeMillis() < waitEnd) {
            try { Thread.sleep(30); } catch (InterruptedException ignored) {}
        }
        if (entry.failed && entry.downloadedBytes == 0) {
            throw new Exception("YT Music: falha ao baixar áudio");
        }
        return "http://127.0.0.1:" + proxyPort + "/ytm?v=" + videoId;
    }

    private static long extractClenFromUrl(String url) {
        try {
            int idx = url.indexOf("clen=");
            if (idx >= 0) {
                String sub = url.substring(idx + 5).split("&")[0];
                return Long.parseLong(sub);
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    private void pruneOldYtmCache(String keepName) {
        try {
            File[] files = cacheDir.listFiles((dir, name) -> name.startsWith("ytm_") && name.endsWith(".m4a") && !name.equals(keepName));
            if (files != null && files.length > 3) {
                Arrays.sort(files, Comparator.comparingLong(File::lastModified));
                for (int i = 0; i < files.length - 3; i++) files[i].delete();
            }
        } catch (Exception ignored) {
        }
    }

    private static void downloadChunkedToFile(String urlStr, String ua, StreamEntry entry, File finalFile) {
        long total = entry.contentLength;
        try (RandomAccessFile raf = new RandomAccessFile(entry.file, "rw")) {
            raf.setLength(0);
            long pos = 0;
            byte[] buf = new byte[16384];
            while (total <= 0 || pos < total) {
                long chunkEnd = pos + PROXY_CHUNK_BYTES - 1;
                if (total > 0 && chunkEnd >= total) chunkEnd = total - 1;
                boolean chunkOk = false;
                int lastCode = 0;
                for (int attempt = 0; attempt < 3 && !chunkOk; attempt++) {
                    HttpURLConnection up = null;
                    try {
                        String reqUrl = urlStr;
                        boolean isWebUrl = urlStr.contains("c=WEB");
                        if (isWebUrl) {
                            long reqEnd = total > 0 ? (total - 1) : 10485759L;
                            reqUrl = urlStr + (urlStr.contains("?") ? "&" : "?") + "range=" + pos + "-" + reqEnd;
                        }
                        up = (HttpURLConnection) new URL(reqUrl).openConnection();
                        up.setConnectTimeout(8000);
                        up.setReadTimeout(20000);
                        up.setRequestProperty("User-Agent", ua);
                        if (isWebUrl) {
                            up.setRequestProperty("Origin", "https://music.youtube.com");
                            up.setRequestProperty("Referer", "https://music.youtube.com/");
                        } else {
                            up.setRequestProperty("Range", "bytes=" + pos + "-" + chunkEnd);
                        }
                        lastCode = up.getResponseCode();
                        if (lastCode >= 200 && lastCode < 300) {
                            long chunkWritten = 0;
                            raf.seek(pos);
                            try (InputStream is = up.getInputStream()) {
                                int n;
                                while ((n = is.read(buf)) != -1) {
                                    raf.write(buf, 0, n);
                                    chunkWritten += n;
                                    entry.downloadedBytes = Math.max(entry.downloadedBytes, pos + chunkWritten);
                                }
                            }
                            android.util.Log.i("YouTubeMusicService", "Chunk pos=" + pos + " code=" + lastCode + " bytes=" + chunkWritten);
                            if (chunkWritten > 0) {
                                pos += chunkWritten;
                                chunkOk = true;
                                if (total <= 0 && !isWebUrl && chunkWritten < PROXY_CHUNK_BYTES) {
                                    total = pos;
                                    entry.contentLength = total;
                                } else if (isWebUrl && (total <= 0 || pos >= total)) {
                                    total = pos;
                                    entry.contentLength = total;
                                }
                            }
                        } else {
                            android.util.Log.w("YouTubeMusicService", "Chunk HTTP " + lastCode + " at pos=" + pos);
                        }
                    } catch (Exception e) {
                        android.util.Log.w("YouTubeMusicService", "Chunk err at pos=" + pos + ": " + e);
                    } finally {
                        if (up != null) up.disconnect();
                    }
                    if (!chunkOk) {
                        try { Thread.sleep(250); } catch (InterruptedException ignored) {}
                    }
                }
                if (!chunkOk) {
                    android.util.Log.e("YouTubeMusicService", "Chunk failed at pos=" + pos + " http=" + lastCode);
                    entry.failed = true;
                    return;
                }
            }
            entry.done = true;
            android.util.Log.i("YouTubeMusicService", "Download complete bytes=" + pos);
            try {
                if (finalFile != null && entry.file.exists() && !entry.file.equals(finalFile)) {
                    if (entry.file.renameTo(finalFile)) {
                        entry.file = finalFile;
                    }
                }
            } catch (Exception ignored) {
            }
        } catch (Exception e) {
            entry.failed = true;
        }
    }

    private static synchronized void ensureProxyStarted() throws Exception {
        if (proxyServer != null && !proxyServer.isClosed()) return;
        proxyServer = new ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"));
        proxyPort = proxyServer.getLocalPort();
        Thread acceptThread = new Thread(() -> {
            while (proxyServer != null && !proxyServer.isClosed()) {
                try {
                    Socket client = proxyServer.accept();
                    proxyPool.execute(() -> handleProxyClient(client));
                } catch (Exception ignored) {
                }
            }
        }, "YtmProxyAccept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    private static void handleProxyClient(Socket sock) {
        try (Socket s = sock) {
            s.setSoTimeout(30000);
            BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.US_ASCII));
            String reqLine = br.readLine();
            if (reqLine == null || reqLine.isEmpty()) return;
            String[] parts = reqLine.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "/";
            String rangeHdr = null;
            String line;
            while ((line = br.readLine()) != null && !line.isEmpty()) {
                int colon = line.indexOf(':');
                if (colon > 0 && "range".equalsIgnoreCase(line.substring(0, colon).trim())) {
                    rangeHdr = line.substring(colon + 1).trim();
                }
            }

            String vid = "";
            int qIdx = path.indexOf("v=");
            if (qIdx >= 0) vid = path.substring(qIdx + 2).split("&")[0];
            StreamEntry entry = streamCache.get(vid);
            OutputStream out = s.getOutputStream();
            if (entry == null) {
                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                return;
            }

            long total = entry.contentLength;
            long start = 0;
            long end = total > 0 ? total - 1 : -1;
            boolean partial = false;
            if (rangeHdr != null && rangeHdr.startsWith("bytes=")) {
                partial = true;
                String spec = rangeHdr.substring(6).split(",")[0].trim();
                String[] rp = spec.split("-", -1);
                if (!rp[0].isEmpty()) start = Long.parseLong(rp[0]);
                if (rp.length > 1 && !rp[1].isEmpty()) end = Long.parseLong(rp[1]);
                if (total > 0 && (end < 0 || end >= total)) end = total - 1;
            }

            long respLen = (total > 0 && end >= start) ? (end - start + 1) : -1;
            StringBuilder hdr = new StringBuilder();
            hdr.append(partial ? "HTTP/1.1 206 Partial Content\r\n" : "HTTP/1.1 200 OK\r\n");
            hdr.append("Content-Type: ").append(entry.mimeType).append("\r\n");
            hdr.append("Accept-Ranges: bytes\r\n");
            if (respLen >= 0) hdr.append("Content-Length: ").append(respLen).append("\r\n");
            if (partial && total > 0 && end >= start) {
                hdr.append("Content-Range: bytes ").append(start).append("-").append(end).append("/").append(total).append("\r\n");
            }
            hdr.append("Connection: close\r\n\r\n");
            out.write(hdr.toString().getBytes(StandardCharsets.US_ASCII));
            out.flush();

            if ("HEAD".equalsIgnoreCase(method)) return;

            try (RandomAccessFile raf = new RandomAccessFile(entry.file, "r")) {
                long pos = start;
                byte[] buf = new byte[16384];
                while (end < 0 || pos <= end) {
                    long avail = entry.downloadedBytes;
                    if (pos >= avail) {
                        if (entry.done || entry.failed) break;
                        Thread.sleep(30);
                        continue;
                    }
                    int toRead = (int) Math.min(buf.length, avail - pos);
                    if (end >= 0) toRead = (int) Math.min(toRead, end - pos + 1);
                    raf.seek(pos);
                    int n = raf.read(buf, 0, toRead);
                    if (n <= 0) {
                        if (entry.done || entry.failed) break;
                        Thread.sleep(30);
                        continue;
                    }
                    out.write(buf, 0, n);
                    pos += n;
                }
            }
            out.flush();
        } catch (Exception ignored) {
        }
    }

    private static long probeContentLength(String urlStr, String ua) {
        try {
            HttpURLConnection up = (HttpURLConnection) new URL(urlStr).openConnection();
            up.setConnectTimeout(8000);
            up.setReadTimeout(8000);
            up.setRequestProperty("User-Agent", ua);
            up.setRequestProperty("Range", "bytes=0-1");
            int code = up.getResponseCode();
            String cr = up.getHeaderField("Content-Range");
            up.disconnect();
            if (code == 206 && cr != null && cr.contains("/")) {
                return Long.parseLong(cr.substring(cr.lastIndexOf('/') + 1).trim());
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    private JSONObject ytmPost(String endpoint, JSONObject extra) throws Exception {
        JSONObject client = new JSONObject();
        client.put("clientName", "WEB_REMIX");
        client.put("clientVersion", "1.20250310.01.00");
        client.put("hl", "pt");
        client.put("gl", "BR");
        JSONObject body = new JSONObject(extra.toString());
        body.put("context", new JSONObject().put("client", client));
        return postJson("https://music.youtube.com/youtubei/v1/" + endpoint + "?prettyPrint=false", body, WEB_USER_AGENT, true);
    }

    private JSONObject postJson(String urlStr, JSONObject body, String ua, boolean attachYtmAuth) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("User-Agent", ua);
        if (attachYtmAuth) {
            conn.setRequestProperty("Origin", "https://music.youtube.com");
            conn.setRequestProperty("Referer", "https://music.youtube.com/");
            String cookies = prefs.getString(KEY_COOKIES, "");
            if (cookies != null && !cookies.isEmpty()) {
                String sapisid = extractSapisid(cookies);
                if (!sapisid.isEmpty()) {
                    conn.setRequestProperty("Cookie", cookies);
                    conn.setRequestProperty("Authorization", buildSapisidHash(sapisid));
                    conn.setRequestProperty("X-Origin", "https://music.youtube.com");
                }
            }
        }
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
        String raw = readAll(is);
        if (code < 200 || code >= 300) {
            throw new Exception("YT Music HTTP " + code);
        }
        return new JSONObject(raw);
    }

    private static String extractSapisid(String cookies) {
        if (cookies == null || cookies.isEmpty()) return "";
        for (String part : cookies.split(";")) {
            String p = part.trim();
            if (p.startsWith("SAPISID=")) return p.substring("SAPISID=".length());
            if (p.startsWith("__Secure-3PAPISID=")) return p.substring("__Secure-3PAPISID=".length());
        }
        return "";
    }

    private static String buildSapisidHash(String sapisid) {
        try {
            long ts = System.currentTimeMillis() / 1000L;
            String input = ts + " " + sapisid + " https://music.youtube.com";
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return "SAPISIDHASH " + ts + "_" + hex;
        } catch (Exception e) {
            return "";
        }
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) return "{}";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    // --- Recursive JSON helpers for InnerTube WEB_REMIX ---

    private JSONArray extractTracksFromSearch(JSONObject root) {
        return extractTracksFromBrowse(root, "");
    }

    private JSONArray extractTracksFromBrowse(JSONObject root, String defaultAlbum) {
        JSONArray out = new JSONArray();
        List<JSONObject> renderers = new ArrayList<>();
        collectByKey(root, "musicResponsiveListItemRenderer", renderers);
        for (JSONObject mrl : renderers) {
            String videoId = optPathString(mrl, "playlistItemData", "videoId");
            if (videoId.isEmpty()) {
                videoId = optPathString(mrl, "overlay", "musicItemThumbnailOverlayRenderer",
                        "content", "musicPlayButtonRenderer", "playNavigationEndpoint", "watchEndpoint", "videoId");
            }
            if (videoId.isEmpty()) continue;

            JSONArray flex = mrl.optJSONArray("flexColumns");
            String title = extractColText(flex, 0);
            if (title.isEmpty()) continue;

            String artist = "";
            String artistId = "";
            String album = defaultAlbum;
            String albumId = "";
            double durationSec = 0;

            if (flex != null && flex.length() > 1) {
                JSONArray runs = optColRuns(flex, 1);
                if (runs != null) {
                    List<String> parts = new ArrayList<>();
                    for (int i = 0; i < runs.length(); i++) {
                        JSONObject r = runs.optJSONObject(i);
                        if (r == null) continue;
                        String t = r.optString("text", "").trim();
                        if (t.isEmpty() || "•".equals(t) || "·".equals(t)) continue;
                        String bId = optPathString(r, "navigationEndpoint", "browseEndpoint", "browseId");
                        if (bId.startsWith("UC") && artist.isEmpty()) {
                            artist = t;
                            artistId = bId;
                        } else if (bId.startsWith("MPRE") && album.isEmpty()) {
                            album = t;
                            albumId = bId;
                        } else if (t.matches("\\d{1,2}:\\d{2}")) {
                            durationSec = parseDurationSec(t);
                        } else {
                            parts.add(t);
                        }
                    }
                    if (artist.isEmpty() && !parts.isEmpty()) artist = parts.get(0);
                    if (album.isEmpty() && parts.size() > 1 && !"Música".equalsIgnoreCase(parts.get(0))) {
                        album = parts.get(1);
                    }
                }
            }
            if (durationSec <= 0) {
                JSONArray fixed = mrl.optJSONArray("fixedColumns");
                String durTxt = extractFixedColText(fixed, 0);
                durationSec = parseDurationSec(durTxt);
            }

            String coverUrl = extractThumb(mrl.optJSONObject("thumbnail"));
            JSONObject track = new JSONObject();
            try {
                track.put("ytmVideoId", videoId);
                track.put("title", title);
                track.put("artist", artist);
                track.put("artistId", artistId);
                track.put("album", album.isEmpty() ? "YouTube Music" : album);
                track.put("albumId", albumId);
                track.put("coverUrl", coverUrl);
                track.put("durationSec", durationSec);
                out.put(track);
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private JSONArray extractAlbumsFromSearch(JSONObject root) {
        JSONArray out = new JSONArray();
        List<JSONObject> renderers = new ArrayList<>();
        collectByKey(root, "musicResponsiveListItemRenderer", renderers);
        for (JSONObject mrl : renderers) {
            String browseId = optPathString(mrl, "navigationEndpoint", "browseEndpoint", "browseId");
            if (browseId.isEmpty()) continue;
            JSONArray flex = mrl.optJSONArray("flexColumns");
            String title = extractColText(flex, 0);
            if (title.isEmpty()) continue;
            String artist = "";
            JSONArray runs = optColRuns(flex, 1);
            if (runs != null) {
                for (int i = 0; i < runs.length(); i++) {
                    String t = runs.optJSONObject(i).optString("text", "").trim();
                    if (t.isEmpty() || "•".equals(t) || "Álbum".equalsIgnoreCase(t) || "Single".equalsIgnoreCase(t) || "EP".equalsIgnoreCase(t) || t.matches("\\d{4}")) continue;
                    artist = t;
                    break;
                }
            }
            String cover = extractThumb(mrl.optJSONObject("thumbnail"));
            try {
                out.put(new JSONObject()
                        .put("id", browseId)
                        .put("title", title)
                        .put("artist", artist)
                        .put("coverUrl", cover));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private JSONArray extractArtistsFromSearch(JSONObject root) {
        JSONArray out = new JSONArray();
        List<JSONObject> renderers = new ArrayList<>();
        collectByKey(root, "musicResponsiveListItemRenderer", renderers);
        for (JSONObject mrl : renderers) {
            String browseId = optPathString(mrl, "navigationEndpoint", "browseEndpoint", "browseId");
            if (!browseId.startsWith("UC")) continue;
            JSONArray flex = mrl.optJSONArray("flexColumns");
            String name = extractColText(flex, 0);
            if (name.isEmpty()) continue;
            String pic = extractThumb(mrl.optJSONObject("thumbnail"));
            try {
                out.put(new JSONObject()
                        .put("id", browseId)
                        .put("name", name)
                        .put("picture", pic));
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private JSONArray extractArtistListItems(JSONObject root) {
        return extractArtistsFromSearch(root);
    }

    private JSONArray extractGridItems(JSONObject root, String kind) {
        return extractTwoRowItems(root, kind);
    }

    private JSONArray extractShelfCards(JSONObject root, String kind) {
        return extractTwoRowItems(root, kind);
    }

    private JSONArray extractTwoRowItems(JSONObject root, String kind) {
        JSONArray out = new JSONArray();
        List<JSONObject> cards = new ArrayList<>();
        collectByKey(root, "musicTwoRowItemRenderer", cards);
        for (JSONObject card : cards) {
            String browseId = optPathString(card, "navigationEndpoint", "browseEndpoint", "browseId");
            if (browseId.isEmpty()) continue;
            if ("artist".equals(kind) && !browseId.startsWith("UC")) continue;
            if ("album".equals(kind) && !browseId.startsWith("MPRE")) continue;
            if ("playlist".equals(kind) && !(browseId.startsWith("VL") || browseId.startsWith("PL") || browseId.startsWith("RD"))) continue;

            String title = extractRunsText(optPathObj(card, "title"));
            String sub = extractRunsText(optPathObj(card, "subtitle"));
            String cover = extractThumb(card.optJSONObject("thumbnailRenderer"));
            try {
                if ("artist".equals(kind)) {
                    out.put(new JSONObject().put("id", browseId).put("name", title).put("picture", cover));
                } else {
                    out.put(new JSONObject().put("id", browseId).put("title", title).put("artist", sub).put("coverUrl", cover));
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    private static void collectByKey(Object node, String targetKey, List<JSONObject> out) {
        if (node instanceof JSONObject) {
            JSONObject obj = (JSONObject) node;
            if (obj.has(targetKey)) {
                JSONObject child = obj.optJSONObject(targetKey);
                if (child != null) out.add(child);
            }
            JSONArray names = obj.names();
            if (names != null) {
                for (int i = 0; i < names.length(); i++) {
                    String k = names.optString(i);
                    collectByKey(obj.opt(k), targetKey, out);
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) {
                collectByKey(arr.opt(i), targetKey, out);
            }
        }
    }

    private static String extractHeaderTitle(JSONObject root) {
        List<JSONObject> headers = new ArrayList<>();
        collectByKey(root, "musicResponsiveHeaderRenderer", headers);
        collectByKey(root, "musicDetailHeaderRenderer", headers);
        collectByKey(root, "musicImmersiveHeaderRenderer", headers);
        for (JSONObject h : headers) {
            String t = extractRunsText(h.optJSONObject("title"));
            if (!t.isEmpty()) return t;
        }
        return "";
    }

    private static String extractHeaderArtist(JSONObject root) {
        List<JSONObject> headers = new ArrayList<>();
        collectByKey(root, "musicResponsiveHeaderRenderer", headers);
        collectByKey(root, "musicDetailHeaderRenderer", headers);
        for (JSONObject h : headers) {
            String strap = extractRunsText(h.optJSONObject("straplineTextOne"));
            if (!strap.isEmpty()) return strap;
            JSONObject sub = h.optJSONObject("subtitle");
            if (sub != null && sub.optJSONArray("runs") != null) {
                JSONArray runs = sub.optJSONArray("runs");
                for (int i = 0; i < runs.length(); i++) {
                    JSONObject r = runs.optJSONObject(i);
                    if (r == null) continue;
                    String txt = r.optString("text", "").trim();
                    if (txt.isEmpty() || "•".equals(txt) || "·".equals(txt) || "Álbum".equalsIgnoreCase(txt)
                            || "Single".equalsIgnoreCase(txt) || "EP".equalsIgnoreCase(txt) || txt.matches("\\d{4}")) continue;
                    return txt;
                }
            }
        }
        return "";
    }

    private static String extractHeaderArtistId(JSONObject root) {
        List<JSONObject> headers = new ArrayList<>();
        collectByKey(root, "musicResponsiveHeaderRenderer", headers);
        collectByKey(root, "musicDetailHeaderRenderer", headers);
        for (JSONObject h : headers) {
            JSONObject strap = h.optJSONObject("straplineTextOne");
            if (strap != null && strap.optJSONArray("runs") != null && strap.optJSONArray("runs").length() > 0) {
                String bId = optPathString(strap.optJSONArray("runs").optJSONObject(0), "navigationEndpoint", "browseEndpoint", "browseId");
                if (bId.startsWith("UC")) return bId;
            }
        }
        return "";
    }

    private static String extractHeaderArt(JSONObject root) {
        List<JSONObject> headers = new ArrayList<>();
        collectByKey(root, "musicResponsiveHeaderRenderer", headers);
        collectByKey(root, "musicDetailHeaderRenderer", headers);
        collectByKey(root, "musicImmersiveHeaderRenderer", headers);
        for (JSONObject h : headers) {
            String u = extractThumb(h.optJSONObject("thumbnail"));
            if (!u.isEmpty()) return u;
        }
        return "";
    }

    private static String extractThumb(JSONObject thumbParent) {
        if (thumbParent == null) return "";
        List<JSONObject> thumbs = new ArrayList<>();
        collectByKey(thumbParent, "thumbnails", thumbs);
        // Handle direct thumbnails array inside musicThumbnailRenderer
        JSONArray arr = optPathArr(thumbParent, "musicThumbnailRenderer", "thumbnail", "thumbnails");
        if (arr == null) arr = optPathArr(thumbParent, "croppedSquareThumbnailRenderer", "thumbnail", "thumbnails");
        if (arr == null) arr = optPathArr(thumbParent, "thumbnail", "thumbnails");
        if (arr == null) arr = thumbParent.optJSONArray("thumbnails");
        if (arr != null && arr.length() > 0) {
            JSONObject last = arr.optJSONObject(arr.length() - 1);
            if (last != null) {
                String u = last.optString("url", "");
                if (u.contains("=w") && u.contains("-h")) {
                    return u.replaceAll("=w\\d+-h\\d+[^\"&]*", "=w544-h544-l90-rj");
                }
                return u;
            }
        }
        return "";
    }

    private static String extractColText(JSONArray flex, int idx) {
        return extractRunsText(optColRunsObj(flex, idx));
    }

    private static JSONArray optColRuns(JSONArray flex, int idx) {
        JSONObject obj = optColRunsObj(flex, idx);
        return obj != null ? obj.optJSONArray("runs") : null;
    }

    private static JSONObject optColRunsObj(JSONArray flex, int idx) {
        if (flex == null || idx >= flex.length()) return null;
        return optPathObj(flex.optJSONObject(idx), "musicResponsiveListItemFlexColumnRenderer", "text");
    }

    private static String extractFixedColText(JSONArray fixed, int idx) {
        if (fixed == null || idx >= fixed.length()) return "";
        return extractRunsText(optPathObj(fixed.optJSONObject(idx), "musicResponsiveListItemFixedColumnRenderer", "text"));
    }

    private static String extractRunsText(JSONObject textObj) {
        if (textObj == null) return "";
        JSONArray runs = textObj.optJSONArray("runs");
        if (runs == null) return textObj.optString("simpleText", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < runs.length(); i++) {
            JSONObject r = runs.optJSONObject(i);
            if (r != null) sb.append(r.optString("text", ""));
        }
        return sb.toString().trim();
    }

    private static double parseDurationSec(String text) {
        if (text == null || !text.contains(":")) return 0;
        try {
            String[] parts = text.trim().split(":");
            if (parts.length == 2) return Integer.parseInt(parts[0]) * 60.0 + Integer.parseInt(parts[1]);
            if (parts.length == 3) return Integer.parseInt(parts[0]) * 3600.0 + Integer.parseInt(parts[1]) * 60.0 + Integer.parseInt(parts[2]);
        } catch (Exception ignored) {
        }
        return 0;
    }

    private static JSONObject optPathObj(JSONObject root, String... keys) {
        JSONObject cur = root;
        for (String k : keys) {
            if (cur == null) return null;
            cur = cur.optJSONObject(k);
        }
        return cur;
    }

    private static JSONArray optPathArr(JSONObject root, String... keys) {
        if (root == null || keys.length == 0) return null;
        JSONObject cur = root;
        for (int i = 0; i < keys.length - 1; i++) {
            if (cur == null) return null;
            cur = cur.optJSONObject(keys[i]);
        }
        return cur != null ? cur.optJSONArray(keys[keys.length - 1]) : null;
    }

    private static String optPathString(JSONObject root, String... keys) {
        if (root == null || keys.length == 0) return "";
        JSONObject cur = root;
        for (int i = 0; i < keys.length - 1; i++) {
            if (cur == null) return "";
            cur = cur.optJSONObject(keys[i]);
        }
        return cur != null ? cur.optString(keys[keys.length - 1], "") : "";
    }
}
