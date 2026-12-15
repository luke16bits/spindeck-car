package com.carvinyl.player;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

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

    public YouTubeMusicService(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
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
        String headerArtist = extractHeaderSubtitle(root);
        String albumTitle = !headerTitle.isEmpty() ? headerTitle : (fallbackTitle != null ? fallbackTitle : "YouTube Music");
        JSONArray tracks = extractTracksFromBrowse(root, albumTitle);
        for (int i = 0; i < tracks.length(); i++) {
            JSONObject t = tracks.optJSONObject(i);
            if (t == null) continue;
            if (t.optString("coverUrl").isEmpty() && !headerArt.isEmpty()) t.put("coverUrl", headerArt);
            if (t.optString("artist").isEmpty() && !headerArtist.isEmpty()) t.put("artist", headerArtist);
            if (t.optString("album").isEmpty()) t.put("album", albumTitle);
        }
        JSONObject out = new JSONObject();
        out.put("items", tracks);
        out.put("title", albumTitle);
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

        String best140 = null;
        String best139 = null;
        String bestOpus = null;
        String fallbackAudio = null;
        for (int i = 0; i < af.length(); i++) {
            JSONObject fmt = af.optJSONObject(i);
            if (fmt == null) continue;
            String mime = fmt.optString("mimeType", "");
            String url = fmt.optString("url", "");
            if (!mime.startsWith("audio/") || url.isEmpty()) continue;
            int itag = fmt.optInt("itag", 0);
            if (itag == 140) best140 = url;
            else if (itag == 139) best139 = url;
            else if (itag == 251 || mime.contains("opus")) bestOpus = url;
            if (fallbackAudio == null) fallbackAudio = url;
        }
        if (best140 != null) return best140;
        if (bestOpus != null) return bestOpus;
        if (best139 != null) return best139;
        if (fallbackAudio != null) return fallbackAudio;
        throw new Exception("YT Music: URL de áudio não encontrada");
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
                track.put("artist", artist.isEmpty() ? "YouTube Music" : artist);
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

    private static String extractHeaderSubtitle(JSONObject root) {
        List<JSONObject> headers = new ArrayList<>();
        collectByKey(root, "musicResponsiveHeaderRenderer", headers);
        collectByKey(root, "musicDetailHeaderRenderer", headers);
        for (JSONObject h : headers) {
            String t = extractRunsText(h.optJSONObject("subtitle"));
            if (!t.isEmpty()) return t;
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
