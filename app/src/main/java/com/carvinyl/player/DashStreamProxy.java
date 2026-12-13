package com.carvinyl.player;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Parses TIDAL MPEG-DASH MPD manifests and serves segmented clear fMP4 streams
 * over a local loopback HTTP proxy so Android's MediaPlayer can play DASH tracks
 * without heavy external player dependencies.
 */
public final class DashStreamProxy {

    private static final String USER_AGENT = "TIDAL_ANDROID/1048 okhttp/4.12.0";
    private static final Pattern NUMBER_FMT = Pattern.compile("\\$Number(?:%0(\\d+)d)?\\$");

    private static ServerSocket serverSocket;
    private static int serverPort = -1;
    private static final ExecutorService SERVER_POOL = Executors.newCachedThreadPool();
    private static final Map<String, DashSession> SESSIONS = Collections.synchronizedMap(
            new LinkedHashMap<String, DashSession>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, DashSession> eldest) {
                    return size() > 6;
                }
            });

    private DashStreamProxy() {}

    public static String resolveDashToPlayableUrl(String mpdXml) throws Exception {
        if (mpdXml == null || mpdXml.trim().isEmpty()) {
            throw new IllegalStateException("Manifesto DASH vazio.");
        }
        String upper = mpdXml.toUpperCase();
        if (upper.contains("<!DOCTYPE") || upper.contains("<!ENTITY")) {
            throw new IllegalStateException("Manifesto DASH contém declarações XML inválidas.");
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        trySetFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
        trySetFeature(factory, "http://xml.org/sax/features/external-general-entities", false);
        trySetFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false);

        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> {
            throw new SAXException("External XML entities are not supported.");
        });

        Document doc = builder.parse(new InputSource(new StringReader(mpdXml)));
        if (doc.getElementsByTagNameNS("*", "ContentProtection").getLength() > 0) {
            throw new IllegalStateException("Faixa protegida por DRM no TIDAL.");
        }

        Element mpdEl = doc.getDocumentElement();
        Element adaptation = findAudioAdaptationSet(doc);
        Element representation = findFirstChildElement(adaptation, "Representation");

        String baseUrl = firstNonEmptyText(representation, "BaseURL");
        if (baseUrl.isEmpty()) baseUrl = firstNonEmptyText(adaptation, "BaseURL");
        if (baseUrl.isEmpty()) baseUrl = firstTagText(doc, "BaseURL");
        if (baseUrl.startsWith("http://")) {
            baseUrl = "https://" + baseUrl.substring("http://".length());
        }
        if (baseUrl.startsWith("https://")) {
            return baseUrl;
        }

        Element segTemplate = findFirstChildElement(representation, "SegmentTemplate");
        if (segTemplate == null) segTemplate = findFirstChildElement(adaptation, "SegmentTemplate");
        if (segTemplate == null) {
            throw new IllegalStateException("Manifesto DASH sem BaseURL ou SegmentTemplate.");
        }

        String repId = representation != null ? representation.getAttribute("id") : "";
        String bandwidth = representation != null ? representation.getAttribute("bandwidth") : "";
        String mime = adaptation != null && !adaptation.getAttribute("mimeType").isEmpty()
                ? adaptation.getAttribute("mimeType")
                : "audio/mp4";

        String initTpl = applyStaticVars(segTemplate.getAttribute("initialization"), repId, bandwidth);
        String mediaTpl = applyStaticVars(segTemplate.getAttribute("media"), repId, bandwidth);
        long startNumber = parseLongOrDefault(segTemplate.getAttribute("startNumber"), 1L);
        long timescale = Math.max(1L, parseLongOrDefault(segTemplate.getAttribute("timescale"), 1L));
        long fixedDuration = parseLongOrDefault(segTemplate.getAttribute("duration"), 0L);

        List<String> segments = new ArrayList<>();
        if (!initTpl.isEmpty()) {
            segments.add(normalizeHttps(initTpl));
        }

        Element timeline = findFirstChildElement(segTemplate, "SegmentTimeline");
        if (timeline != null && !mediaTpl.isEmpty()) {
            NodeList children = timeline.getChildNodes();
            long currentTime = 0L;
            long segIndex = startNumber;
            for (int i = 0; i < children.getLength(); i++) {
                Node n = children.item(i);
                if (n.getNodeType() != Node.ELEMENT_NODE) continue;
                Element s = (Element) n;
                if (!"S".equals(localName(s))) continue;

                String tAttr = s.getAttribute("t");
                if (!tAttr.isEmpty()) {
                    currentTime = parseLongOrDefault(tAttr, currentTime);
                }
                long d = parseLongOrDefault(s.getAttribute("d"), 0L);
                if (d <= 0L) continue;
                long r = parseLongOrDefault(s.getAttribute("r"), 0L);
                if (r < 0L) r = 0L;
                if (r > 4000L) r = 4000L;

                for (long k = 0; k <= r; k++) {
                    String segUrl = expandSegmentVars(mediaTpl, segIndex, currentTime);
                    segments.add(normalizeHttps(segUrl));
                    segIndex++;
                    currentTime += d;
                }
            }
        } else if (fixedDuration > 0L && !mediaTpl.isEmpty()) {
            double totalSec = parseIsoDurationSec(mpdEl != null ? mpdEl.getAttribute("mediaPresentationDuration") : "");
            int count = totalSec > 0
                    ? Math.max(1, Math.min(2000, (int) Math.ceil((totalSec * timescale) / fixedDuration)))
                    : 1;
            long time = 0L;
            for (int i = 0; i < count; i++) {
                segments.add(normalizeHttps(expandSegmentVars(mediaTpl, startNumber + i, time)));
                time += fixedDuration;
            }
        }

        if (segments.isEmpty()) {
            throw new IllegalStateException("Nenhum segmento encontrado no manifesto DASH.");
        }

        int port = ensureServerStarted();
        String token = UUID.randomUUID().toString().replace("-", "");
        SESSIONS.put(token, new DashSession(mime, segments));
        return "http://127.0.0.1:" + port + "/dash/" + token + ".mp4";
    }

    private static synchronized int ensureServerStarted() throws Exception {
        if (serverSocket != null && !serverSocket.isClosed() && serverPort > 0) {
            return serverPort;
        }
        serverSocket = new ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"));
        serverPort = serverSocket.getLocalPort();
        final ServerSocket ss = serverSocket;
        Thread acceptThread = new Thread(() -> {
            while (!ss.isClosed()) {
                try {
                    final Socket client = ss.accept();
                    SERVER_POOL.execute(() -> handleClient(client));
                } catch (Exception e) {
                    if (ss.isClosed()) break;
                }
            }
        }, "DashProxyAccept");
        acceptThread.setDaemon(true);
        acceptThread.start();
        return serverPort;
    }

    private static void handleClient(Socket client) {
        try (Socket sock = client) {
            sock.setSoTimeout(30000);
            BufferedReader reader = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.US_ASCII));
            String reqLine = reader.readLine();
            if (reqLine == null || reqLine.isEmpty()) return;
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {
                // consume request headers
            }

            String[] parts = reqLine.split(" ");
            String method = parts.length > 0 ? parts[0] : "GET";
            String path = parts.length > 1 ? parts[1] : "";

            String token = "";
            int idx = path.indexOf("/dash/");
            if (idx >= 0) {
                token = path.substring(idx + 6);
                int dot = token.indexOf('.');
                if (dot >= 0) token = token.substring(0, dot);
            }

            DashSession session = SESSIONS.get(token);
            OutputStream out = sock.getOutputStream();
            if (session == null) {
                out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
                out.flush();
                return;
            }

            String hdr = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + session.mimeType + "\r\n"
                    + "Accept-Ranges: none\r\n"
                    + "Cache-Control: no-store\r\n"
                    + "Connection: close\r\n\r\n";
            out.write(hdr.getBytes(StandardCharsets.US_ASCII));
            out.flush();

            if ("HEAD".equalsIgnoreCase(method)) {
                return;
            }

            byte[] buf = new byte[16384];
            for (String segUrl : session.segments) {
                HttpURLConnection conn = null;
                try {
                    conn = (HttpURLConnection) new URL(segUrl).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", USER_AGENT);
                    int code = conn.getResponseCode();
                    if (code < 200 || code >= 300) {
                        break;
                    }
                    try (InputStream in = conn.getInputStream()) {
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            out.write(buf, 0, n);
                        }
                    }
                    out.flush();
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        } catch (Exception ignored) {
            // Normal when MediaPlayer disconnects on track switch or stop
        }
    }

    private static Element findAudioAdaptationSet(Document doc) {
        NodeList list = doc.getElementsByTagNameNS("*", "AdaptationSet");
        Element first = null;
        for (int i = 0; i < list.getLength(); i++) {
            Element el = (Element) list.item(i);
            if (first == null) first = el;
            String mime = el.getAttribute("mimeType");
            String contentType = el.getAttribute("contentType");
            if (mime.startsWith("audio") || "audio".equalsIgnoreCase(contentType)) {
                return el;
            }
        }
        return first;
    }

    private static Element findFirstChildElement(Element parent, String targetLocalName) {
        if (parent == null) return null;
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && targetLocalName.equals(localName((Element) n))) {
                return (Element) n;
            }
        }
        return null;
    }

    private static String firstNonEmptyText(Element parent, String childName) {
        Element child = findFirstChildElement(parent, childName);
        if (child == null) return "";
        String txt = child.getTextContent();
        return txt != null ? txt.trim() : "";
    }

    private static String firstTagText(Document doc, String tagName) {
        NodeList nl = doc.getElementsByTagNameNS("*", tagName);
        if (nl.getLength() == 0) return "";
        String txt = nl.item(0).getTextContent();
        return txt != null ? txt.trim() : "";
    }

    private static String localName(Element el) {
        String ln = el.getLocalName();
        return ln != null ? ln : el.getTagName();
    }

    private static String applyStaticVars(String tpl, String repId, String bandwidth) {
        if (tpl == null) return "";
        return tpl.replace("$RepresentationID$", repId != null ? repId : "")
                .replace("$Bandwidth$", bandwidth != null ? bandwidth : "");
    }

    private static String expandSegmentVars(String tpl, long number, long time) {
        String out = tpl.replace("$Time$", String.valueOf(time));
        Matcher m = NUMBER_FMT.matcher(out);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String widthStr = m.group(1);
            String replacement;
            if (widthStr != null && !widthStr.isEmpty()) {
                int w = Math.min(12, Math.max(1, Integer.parseInt(widthStr)));
                replacement = String.format(java.util.Locale.US, "%0" + w + "d", number);
            } else {
                replacement = String.valueOf(number);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String normalizeHttps(String url) {
        if (url != null && url.startsWith("http://")) {
            return "https://" + url.substring("http://".length());
        }
        return url;
    }

    private static long parseLongOrDefault(String s, long def) {
        if (s == null || s.trim().isEmpty()) return def;
        try {
            return Long.parseLong(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    private static double parseIsoDurationSec(String iso) {
        if (iso == null || !iso.startsWith("PT")) return 0;
        double sec = 0;
        Matcher m = Pattern.compile("(\\d+(?:\\.\\d+)?)([HMS])").matcher(iso);
        while (m.find()) {
            double val = Double.parseDouble(m.group(1));
            switch (m.group(2)) {
                case "H": sec += val * 3600.0; break;
                case "M": sec += val * 60.0; break;
                case "S": sec += val; break;
            }
        }
        return sec;
    }

    private static void trySetFeature(DocumentBuilderFactory factory, String feature, boolean value) {
        try {
            factory.setFeature(feature, value);
        } catch (Exception ignored) {
        }
    }

    private static final class DashSession {
        final String mimeType;
        final List<String> segments;

        DashSession(String mimeType, List<String> segments) {
            this.mimeType = mimeType;
            this.segments = segments;
        }
    }
}
