package com.carvinyl.player;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RemoteControlServer {

    public interface Host {
        JSONObject getRemoteStatusSnapshot();
        JSONObject getLocalLibraryJson();
        JSONArray getSavedShelfArray();
        String getLocalCoverDataUrl(String albumId);
        JSONObject querySource(String source, String action, String arg1, String arg2) throws Exception;
        void handleRemoteControl(JSONObject body);
        void playLocalAlbum(String albumId, int trackIndex);
        void playStreamingQueue(String source, JSONArray tracks, int startIndex, String albumTitle);
    }

    private static final String TAG = "SpinDeckRemote";
    public static final int PORT = 9158;

    private final Context context;
    private final Host host;
    private volatile boolean running = false;
    private ServerSocket serverSocket;
    private Thread acceptThread;
    private ExecutorService clientPool;
    private volatile String lastError = "";
    private byte[] cachedHtmlBytes;

    public RemoteControlServer(Context context, Host host) {
        this.context = context.getApplicationContext();
        this.host = host;
    }

    public synchronized boolean start() {
        if (running) return true;
        lastError = "";
        try {
            serverSocket = new ServerSocket(PORT);
            serverSocket.setReuseAddress(true);
            running = true;
            clientPool = Executors.newFixedThreadPool(2);
            acceptThread = new Thread(this::acceptLoop, "SpinDeck-Remote-Accept");
            acceptThread.setDaemon(true);
            acceptThread.start();
            return true;
        } catch (Exception e) {
            lastError = e.getMessage() != null ? e.getMessage() : "Falha ao abrir porta " + PORT;
            Log.w(TAG, "Failed to start remote server", e);
            stop();
            return false;
        }
    }

    public synchronized void stop() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (Exception ignored) {
            }
            serverSocket = null;
        }
        if (clientPool != null) {
            clientPool.shutdownNow();
            clientPool = null;
        }
        acceptThread = null;
    }

    public boolean isRunning() {
        return running;
    }

    public String getLastError() {
        return lastError;
    }

    public static String getLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            if (ifaces == null) return "";
            String fallback = "";
            for (NetworkInterface iface : Collections.list(ifaces)) {
                if (!iface.isUp() || iface.isLoopback()) continue;
                String name = iface.getName() != null ? iface.getName().toLowerCase() : "";
                Enumeration<InetAddress> addrs = iface.getInetAddresses();
                for (InetAddress addr : Collections.list(addrs)) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (ip == null) continue;
                        if (name.contains("wlan") || name.contains("eth") || name.contains("ap")) {
                            return ip;
                        }
                        if (addr.isSiteLocalAddress() && fallback.isEmpty()) {
                            fallback = ip;
                        }
                    }
                }
            }
            return fallback;
        } catch (Exception ignored) {
            return "";
        }
    }

    private void acceptLoop() {
        while (running && serverSocket != null) {
            try {
                Socket client = serverSocket.accept();
                ExecutorService pool = clientPool;
                if (pool != null && !pool.isShutdown()) {
                    pool.execute(() -> handleClient(client));
                } else {
                    client.close();
                }
            } catch (IOException e) {
                if (running) {
                    Log.w(TAG, "Accept error", e);
                }
                break;
            }
        }
    }

    private void handleClient(Socket socket) {
        try (Socket s = socket) {
            s.setSoTimeout(8000);
            InputStream in = new BufferedInputStream(s.getInputStream());
            OutputStream out = s.getOutputStream();

            String requestLine = readLine(in);
            if (requestLine == null || requestLine.isEmpty()) return;
            String[] parts = requestLine.split(" ");
            if (parts.length < 2) return;
            String method = parts[0].trim().toUpperCase();
            String rawTarget = parts[1].trim();

            int contentLength = 0;
            String headerLine;
            while ((headerLine = readLine(in)) != null && !headerLine.isEmpty()) {
                int colon = headerLine.indexOf(':');
                if (colon > 0) {
                    String k = headerLine.substring(0, colon).trim().toLowerCase();
                    String v = headerLine.substring(colon + 1).trim();
                    if ("content-length".equals(k)) {
                        try {
                            contentLength = Math.min(262144, Math.max(0, Integer.parseInt(v)));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }

            String bodyStr = "";
            if (contentLength > 0) {
                byte[] buf = new byte[contentLength];
                int read = 0;
                while (read < contentLength) {
                    int r = in.read(buf, read, contentLength - read);
                    if (r < 0) break;
                    read += r;
                }
                bodyStr = new String(buf, 0, read, StandardCharsets.UTF_8);
            }

            String path = rawTarget;
            Map<String, String> query = new HashMap<>();
            int qIdx = rawTarget.indexOf('?');
            if (qIdx >= 0) {
                path = rawTarget.substring(0, qIdx);
                parseQuery(rawTarget.substring(qIdx + 1), query);
            }

            routeRequest(method, path, query, bodyStr, out);
        } catch (Exception ignored) {
        }
    }

    private void routeRequest(String method, String path, Map<String, String> query, String bodyStr, OutputStream out) throws IOException {
        if ("OPTIONS".equals(method)) {
            sendResponse(out, 204, "text/plain", new byte[0]);
            return;
        }

        if ("GET".equals(method) && ("/".equals(path) || "/index.html".equals(path))) {
            byte[] html = loadRemoteHtml();
            sendResponse(out, 200, "text/html; charset=utf-8", html);
            return;
        }

        if ("GET".equals(method) && "/api/status".equals(path)) {
            JSONObject snap = host.getRemoteStatusSnapshot();
            sendJson(out, 200, snap);
            return;
        }

        if ("GET".equals(method) && "/api/local/albums".equals(path)) {
            JSONObject lib = host.getLocalLibraryJson();
            sendJson(out, 200, lib);
            return;
        }

        if ("GET".equals(method) && "/api/estante".equals(path)) {
            JSONObject res = new JSONObject();
            try {
                JSONObject lib = host.getLocalLibraryJson();
                res.put("local", lib.optJSONArray("albums") != null ? lib.optJSONArray("albums") : new JSONArray());
                res.put("streaming", host.getSavedShelfArray());
            } catch (Exception ignored) {
            }
            sendJson(out, 200, res);
            return;
        }

        if ("GET".equals(method) && "/api/cover".equals(path)) {
            String albumId = qParam(query, "albumId");
            String dataUrl = host.getLocalCoverDataUrl(albumId);
            if (dataUrl != null && dataUrl.startsWith("data:image/")) {
                int comma = dataUrl.indexOf(',');
                if (comma > 0) {
                    String meta = dataUrl.substring(5, comma);
                    String mime = meta.contains(";") ? meta.substring(0, meta.indexOf(';')) : meta;
                    byte[] imgBytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
                    sendResponse(out, 200, mime, imgBytes);
                    return;
                }
            }
            sendResponse(out, 404, "text/plain", "No cover".getBytes(StandardCharsets.UTF_8));
            return;
        }

        if ("GET".equals(method) && ("/api/tidal".equals(path) || "/api/ytm".equals(path) || "/api/spotify".equals(path))) {
            String source = path.substring(5);
            String action = qParam(query, "action");
            String arg1 = qParam(query, "arg1");
            String arg2 = qParam(query, "arg2");
            try {
                JSONObject data = host.querySource(source, action, arg1, arg2);
                JSONObject wrap = new JSONObject();
                wrap.put("ok", true);
                wrap.put("data", data != null ? data : new JSONObject());
                sendJson(out, 200, wrap);
            } catch (Exception e) {
                JSONObject err = new JSONObject();
                try {
                    err.put("ok", false);
                    err.put("error", e.getMessage() != null ? e.getMessage() : "Erro ao consultar " + source);
                } catch (Exception ignored) {
                }
                sendJson(out, 200, err);
            }
            return;
        }

        if ("POST".equals(method) && "/api/control".equals(path)) {
            try {
                JSONObject body = new JSONObject(bodyStr.isEmpty() ? "{}" : bodyStr);
                host.handleRemoteControl(body);
                sendJson(out, 200, new JSONObject().put("ok", true));
            } catch (Exception e) {
                sendJson(out, 400, errorJson(e.getMessage()));
            }
            return;
        }

        if ("POST".equals(method) && "/api/play/local".equals(path)) {
            try {
                JSONObject body = new JSONObject(bodyStr.isEmpty() ? "{}" : bodyStr);
                String albumId = body.optString("albumId", "");
                int idx = body.optInt("trackIndex", 0);
                host.playLocalAlbum(albumId, idx);
                sendJson(out, 200, new JSONObject().put("ok", true));
            } catch (Exception e) {
                sendJson(out, 400, errorJson(e.getMessage()));
            }
            return;
        }

        if ("POST".equals(method) && "/api/play/queue".equals(path)) {
            try {
                JSONObject body = new JSONObject(bodyStr.isEmpty() ? "{}" : bodyStr);
                String source = body.optString("source", "tidal");
                JSONArray tracks = body.optJSONArray("tracks");
                int idx = body.optInt("startIndex", 0);
                String title = body.optString("albumTitle", "");
                if (tracks == null || tracks.length() == 0) {
                    sendJson(out, 400, errorJson("Lista de faixas vazia"));
                    return;
                }
                host.playStreamingQueue(source, tracks, idx, title);
                sendJson(out, 200, new JSONObject().put("ok", true));
            } catch (Exception e) {
                sendJson(out, 400, errorJson(e.getMessage()));
            }
            return;
        }

        sendResponse(out, 404, "text/plain", "Not Found".getBytes(StandardCharsets.UTF_8));
    }

    private byte[] loadRemoteHtml() {
        if (cachedHtmlBytes != null) return cachedHtmlBytes;
        try (InputStream is = context.getAssets().open("web/remote.html");
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            cachedHtmlBytes = bos.toByteArray();
            return cachedHtmlBytes;
        } catch (Exception e) {
            return "<h1>SpinDeck Remote</h1><p>remote.html missing</p>".getBytes(StandardCharsets.UTF_8);
        }
    }

    private static JSONObject errorJson(String msg) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("ok", false);
            obj.put("error", msg != null ? msg : "Erro");
        } catch (Exception ignored) {
        }
        return obj;
    }

    private static void sendJson(OutputStream out, int status, JSONObject obj) throws IOException {
        byte[] data = obj.toString().getBytes(StandardCharsets.UTF_8);
        sendResponse(out, status, "application/json; charset=utf-8", data);
    }

    private static void sendResponse(OutputStream out, int status, String contentType, byte[] body) throws IOException {
        String statusText = status == 200 ? "OK" : (status == 204 ? "No Content" : (status == 400 ? "Bad Request" : "Not Found"));
        String headers = "HTTP/1.1 " + status + " " + statusText + "\r\n"
                + "Content-Type: " + contentType + "\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Access-Control-Allow-Origin: *\r\n"
                + "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n"
                + "Access-Control-Allow-Headers: Content-Type\r\n"
                + "Cache-Control: no-store\r\n"
                + "Connection: close\r\n\r\n";
        out.write(headers.getBytes(StandardCharsets.US_ASCII));
        if (body.length > 0) {
            out.write(body);
        }
        out.flush();
    }

    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') break;
            if (b != '\r') bos.write(b);
        }
        if (b == -1 && bos.size() == 0) return null;
        return bos.toString("UTF-8");
    }

    private static String qParam(Map<String, String> query, String key) {
        String v = query.get(key);
        return v != null ? v : "";
    }

    private static void parseQuery(String qs, Map<String, String> out) {
        if (qs == null || qs.isEmpty()) return;
        for (String pair : qs.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                try {
                    String k = URLDecoder.decode(pair.substring(0, eq), "UTF-8");
                    String v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
                    out.put(k, v);
                } catch (Exception ignored) {
                }
            }
        }
    }
}
