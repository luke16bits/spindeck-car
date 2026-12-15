package com.carvinyl.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TidalService {

    private static final String PREFS = "spindeck_tidal_prefs";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_EXPIRES = "expires_at";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_COUNTRY = "country";
    private static final String KEY_PKCE_VER = "pkce_verifier";
    private static final String KEY_PKCE_STATE = "pkce_state";
    private static final String KEY_PKCE_UNIQ = "pkce_unique";

    public static final String REDIRECT_URI = "tidal://login/auth";
    private static final String AUTH_BASE = "https://auth.tidal.com/v1/oauth2/";
    private static final String API_BASE = "https://api.tidal.com/v1/";

    private final Context context;

    public TidalService(Context context) {
        this.context = context.getApplicationContext();
    }

    private String clientId() {
        return decodeB64(decodeB64("TmtKRVUxSmtjRXM=") + decodeB64("NWFIRkZRbFJuVlE9PQ=="));
    }

    private String clientSecret() {
        return decodeB64(decodeB64("ZUdWMVVHMVpOMjVpY0ZvNVNVbGlURUZqVVQ=") + decodeB64("a3pjMmhyWVRGV1RtaGxWVUZ4VGpaSlkzTjZhbFJIT0QwPQ=="));
    }

    private static String decodeB64(String v) {
        return new String(Base64.decode(v, Base64.DEFAULT), StandardCharsets.UTF_8);
    }

    public boolean isSignedIn() {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String tok = sp.getString(KEY_ACCESS, "");
        String uid = sp.getString(KEY_USER_ID, "");
        return tok != null && !tok.isEmpty() && uid != null && !uid.isEmpty();
    }

    public JSONObject getAccountStatus() {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        JSONObject obj = new JSONObject();
        try {
            obj.put("signedIn", isSignedIn());
            obj.put("userId", sp.getString(KEY_USER_ID, ""));
            obj.put("country", sp.getString(KEY_COUNTRY, "US"));
        } catch (Exception ignored) {
        }
        return obj;
    }

    public void signOut() {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }

    public String beginPkceUrl() {
        String verifier = randomB64(32);
        String state = randomB64(24);
        String unique = randomB64(16);
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_PKCE_VER, verifier)
                .putString(KEY_PKCE_STATE, state)
                .putString(KEY_PKCE_UNIQ, unique)
                .apply();
        String challenge = "";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            challenge = Base64.encodeToString(digest, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
        } catch (Exception ignored) {
        }

        Uri.Builder b = Uri.parse("https://login.tidal.com/authorize").buildUpon();
        b.appendQueryParameter("response_type", "code");
        b.appendQueryParameter("redirect_uri", REDIRECT_URI);
        b.appendQueryParameter("client_id", clientId());
        b.appendQueryParameter("lang", "EN");
        b.appendQueryParameter("appMode", "android");
        b.appendQueryParameter("client_unique_key", unique);
        b.appendQueryParameter("code_challenge", challenge);
        b.appendQueryParameter("code_challenge_method", "S256");
        b.appendQueryParameter("restrict_signup", "true");
        b.appendQueryParameter("scope", "r_usr w_usr");
        b.appendQueryParameter("state", state);
        return b.build().toString();
    }

    public void completePkce(String callbackUrl) throws Exception {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String expectedState = sp.getString(KEY_PKCE_STATE, "");
        String verifier = sp.getString(KEY_PKCE_VER, "");
        String unique = sp.getString(KEY_PKCE_UNIQ, "");

        Uri uri = Uri.parse(callbackUrl);
        String err = uri.getQueryParameter("error");
        if (err != null && !err.isEmpty()) {
            throw new IllegalStateException("Login TIDAL cancelado (" + err + ")");
        }
        String state = uri.getQueryParameter("state");
        if (state == null || expectedState == null || !state.equals(expectedState)) {
            throw new IllegalStateException("State inválido no retorno do TIDAL.");
        }
        String code = uri.getQueryParameter("code");
        if (code == null || code.isEmpty()) {
            throw new IllegalStateException("Código OAuth não retornado pelo TIDAL.");
        }

        Map<String, String> form = new LinkedHashMap<>();
        form.put("code", code);
        form.put("client_id", clientId());
        form.put("grant_type", "authorization_code");
        form.put("redirect_uri", REDIRECT_URI);
        form.put("scope", "r_usr w_usr");
        form.put("code_verifier", verifier);
        form.put("client_unique_key", unique);

        JSONObject tokJson = postForm(AUTH_BASE + "token", form);
        String access = tokJson.getString("access_token");
        String refresh = tokJson.optString("refresh_token", "");
        long expiresAt = System.currentTimeMillis() + tokJson.optLong("expires_in", 3600) * 1000L;

        JSONObject profile = apiGetRaw("sessions", access, null);
        String userId = String.valueOf(profile.get("userId"));
        String country = profile.optString("countryCode", "US");

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_ACCESS, access)
                .putString(KEY_REFRESH, refresh)
                .putLong(KEY_EXPIRES, expiresAt)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_COUNTRY, country)
                .apply();
    }

    private synchronized String ensureAccessToken(boolean forceRefresh) throws Exception {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String access = sp.getString(KEY_ACCESS, "");
        String refresh = sp.getString(KEY_REFRESH, "");
        long expires = sp.getLong(KEY_EXPIRES, 0);
        if (access == null || access.isEmpty()) {
            throw new IllegalStateException("Faça login no TIDAL primeiro.");
        }
        if (!forceRefresh && System.currentTimeMillis() + 60_000L < expires) {
            return access;
        }
        if (refresh == null || refresh.isEmpty()) {
            throw new IllegalStateException("Sessão expirada. Entre novamente.");
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put("client_id", clientId());
        form.put("client_secret", clientSecret());
        form.put("grant_type", "refresh_token");
        form.put("refresh_token", refresh);
        JSONObject tokJson = postForm(AUTH_BASE + "token", form);
        String nextAccess = tokJson.getString("access_token");
        String nextRefresh = tokJson.optString("refresh_token", "");
        if (nextRefresh.isEmpty()) nextRefresh = refresh;
        long nextExp = System.currentTimeMillis() + tokJson.optLong("expires_in", 3600) * 1000L;
        sp.edit()
                .putString(KEY_ACCESS, nextAccess)
                .putString(KEY_REFRESH, nextRefresh)
                .putLong(KEY_EXPIRES, nextExp)
                .apply();
        return nextAccess;
    }

    private JSONObject apiGet(String path, Map<String, String> params) throws Exception {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String country = sp.getString(KEY_COUNTRY, "US");
        Map<String, String> q = new LinkedHashMap<>();
        q.put("countryCode", country != null && !country.isEmpty() ? country : "US");
        if (params != null) q.putAll(params);

        for (int attempt = 0; attempt < 2; attempt++) {
            String token = ensureAccessToken(attempt == 1);
            try {
                return apiGetRaw(path, token, q);
            } catch (HttpStatusException e) {
                if (e.code == 401 && attempt == 0) continue;
                throw e;
            }
        }
        throw new IllegalStateException("Falha de autenticação TIDAL.");
    }

    private void apiWrite(String method, String path, Map<String, String> form) throws Exception {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String country = sp.getString(KEY_COUNTRY, "US");
        String query = "countryCode=" + URLEncoder.encode(country != null && !country.isEmpty() ? country : "US", "UTF-8");
        for (int attempt = 0; attempt < 2; attempt++) {
            String token = ensureAccessToken(attempt == 1);
            try {
                apiWriteRaw(method, path + "?" + query, token, form);
                return;
            } catch (HttpStatusException e) {
                if (e.code == 401 && attempt == 0) continue;
                throw e;
            }
        }
        throw new IllegalStateException("Falha de autenticação TIDAL.");
    }

    public JSONObject getFavorites() throws Exception {
        String uid = userId();
        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "100");
        p.put("offset", "0");
        p.put("order", "DATE");
        p.put("orderDirection", "DESC");
        JSONObject res = apiGet("users/" + uid + "/favorites/tracks", p);
        JSONObject out = new JSONObject();
        out.put("tracks", mapTrackItems(res.optJSONArray("items")));
        return out;
    }

    public JSONObject getAlbums() throws Exception {
        String uid = userId();
        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "100");
        p.put("offset", "0");
        JSONObject res = apiGet("users/" + uid + "/favorites/albums", p);
        JSONArray items = res.optJSONArray("items");
        JSONArray outAlbums = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject raw = items.optJSONObject(i);
                if (raw == null) continue;
                JSONObject alb = raw.has("item") ? raw.optJSONObject("item") : raw;
                if (alb == null) continue;
                outAlbums.put(mapAlbum(alb));
            }
        }
        JSONObject out = new JSONObject();
        out.put("albums", outAlbums);
        return out;
    }

    public JSONObject getPlaylists() throws Exception {
        String uid = userId();
        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "50");
        p.put("offset", "0");
        JSONObject res = apiGet("users/" + uid + "/playlistsAndFavoritePlaylists", p);
        JSONArray items = res.optJSONArray("items");
        JSONArray outPlaylists = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject raw = items.optJSONObject(i);
                if (raw == null) continue;
                JSONObject pl = raw.has("playlist") ? raw.optJSONObject("playlist") : raw;
                if (pl == null) continue;
                JSONObject o = new JSONObject();
                o.put("id", pl.optString("uuid"));
                o.put("kind", "playlist");
                o.put("title", pl.optString("title"));
                o.put("artist", pl.optInt("numberOfTracks", 0) + " faixas");
                o.put("coverUrl", tidalImage(pl.optString("squareImage", pl.optString("image", "")), 640));
                outPlaylists.put(o);
            }
        }
        JSONObject out = new JSONObject();
        out.put("playlists", outPlaylists);
        return out;
    }

    public JSONObject getFavoriteArtists() throws Exception {
        String uid = userId();
        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "100");
        p.put("offset", "0");
        JSONObject res = apiGet("users/" + uid + "/favorites/artists", p);
        JSONArray items = res.optJSONArray("items");
        JSONArray outArtists = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject raw = items.optJSONObject(i);
                if (raw == null) continue;
                JSONObject art = raw.has("item") ? raw.optJSONObject("item") : raw;
                if (art != null) outArtists.put(mapArtist(art));
            }
        }
        JSONObject out = new JSONObject();
        out.put("artists", outArtists);
        return out;
    }

    public JSONObject getArtistPage(String artistId, String artistNameQuery) throws Exception {
        String aid = artistId != null ? artistId.trim() : "";
        if (aid.isEmpty() && artistNameQuery != null && !artistNameQuery.trim().isEmpty()) {
            String firstArtist = artistNameQuery.split(",")[0].trim();
            Map<String, String> sp = new LinkedHashMap<>();
            sp.put("query", firstArtist);
            sp.put("types", "ARTISTS");
            sp.put("limit", "5");
            JSONObject sres = apiGet("search", sp);
            JSONObject aobj = sres.optJSONObject("artists");
            JSONArray aitems = aobj != null ? aobj.optJSONArray("items") : null;
            if (aitems != null && aitems.length() > 0 && aitems.optJSONObject(0) != null) {
                aid = aitems.optJSONObject(0).optString("id");
            }
        }
        if (aid.isEmpty()) throw new IllegalStateException("Artista não encontrado no TIDAL.");

        JSONObject artistInfo = apiGet("artists/" + aid, null);
        JSONObject artistMapped = mapArtist(artistInfo);

        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "50");
        p.put("offset", "0");
        p.put("filter", "ALBUMS");
        JSONObject albRes = apiGet("artists/" + aid + "/albums", p);
        JSONArray outAlbums = new JSONArray();
        JSONArray items = albRes.optJSONArray("items");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject a = items.optJSONObject(i);
                if (a != null) outAlbums.put(mapAlbum(a));
            }
        }
        try {
            Map<String, String> epParams = new LinkedHashMap<>();
            epParams.put("limit", "25");
            epParams.put("offset", "0");
            epParams.put("filter", "EPSANDSINGLES");
            JSONObject epRes = apiGet("artists/" + aid + "/albums", epParams);
            JSONArray epItems = epRes.optJSONArray("items");
            if (epItems != null) {
                for (int i = 0; i < epItems.length(); i++) {
                    JSONObject a = epItems.optJSONObject(i);
                    if (a != null) outAlbums.put(mapAlbum(a));
                }
            }
        } catch (Exception ignored) {
        }

        boolean isFav = false;
        try {
            String uid = userId();
            Map<String, String> fp = new LinkedHashMap<>();
            fp.put("limit", "100");
            fp.put("offset", "0");
            JSONObject favs = apiGet("users/" + uid + "/favorites/artists", fp);
            JSONArray fitems = favs.optJSONArray("items");
            if (fitems != null) {
                for (int i = 0; i < fitems.length(); i++) {
                    JSONObject raw = fitems.optJSONObject(i);
                    JSONObject fa = raw != null && raw.has("item") ? raw.optJSONObject("item") : raw;
                    if (fa != null && aid.equals(fa.optString("id"))) {
                        isFav = true;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {
        }

        JSONObject out = new JSONObject();
        out.put("artist", artistMapped);
        out.put("albums", outAlbums);
        out.put("isFavorite", isFav);
        return out;
    }

    public JSONObject setFavoriteArtist(String artistId, boolean add) throws Exception {
        String uid = userId();
        if (artistId == null || artistId.trim().isEmpty()) {
            throw new IllegalStateException("ID do artista inválido.");
        }
        if (add) {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("artistId", artistId.trim());
            apiWrite("POST", "users/" + uid + "/favorites/artists", form);
        } else {
            apiWrite("DELETE", "users/" + uid + "/favorites/artists/" + artistId.trim(), null);
        }
        JSONObject out = new JSONObject();
        out.put("isFavorite", add);
        return out;
    }

    public JSONObject setFavoriteAlbum(String albumId, boolean add) throws Exception {
        String uid = userId();
        if (albumId == null || albumId.trim().isEmpty()) {
            throw new IllegalStateException("ID do álbum inválido.");
        }
        if (add) {
            Map<String, String> form = new LinkedHashMap<>();
            form.put("albumId", albumId.trim());
            apiWrite("POST", "users/" + uid + "/favorites/albums", form);
        } else {
            apiWrite("DELETE", "users/" + uid + "/favorites/albums/" + albumId.trim(), null);
        }
        JSONObject out = new JSONObject();
        out.put("isFavorite", add);
        return out;
    }

    public JSONObject getCollectionTracks(String kind, String id) throws Exception {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("limit", "100");
        p.put("offset", "0");
        String path = "playlist".equals(kind) ? ("playlists/" + id + "/items") : ("albums/" + id + "/tracks");
        JSONObject res = apiGet(path, p);
        JSONObject out = new JSONObject();
        out.put("tracks", mapTrackItems(res.optJSONArray("items")));
        return out;
    }

    public JSONObject search(String query) throws Exception {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("query", query);
        p.put("types", "TRACKS,ALBUMS,PLAYLISTS,ARTISTS");
        p.put("limit", "30");
        JSONObject res = apiGet("search", p);
        JSONObject out = new JSONObject();
        JSONObject tracksObj = res.optJSONObject("tracks");
        out.put("tracks", mapTrackItems(tracksObj != null ? tracksObj.optJSONArray("items") : null));

        JSONObject albObj = res.optJSONObject("albums");
        JSONArray albItems = albObj != null ? albObj.optJSONArray("items") : null;
        JSONArray outAlbums = new JSONArray();
        if (albItems != null) {
            for (int i = 0; i < albItems.length(); i++) {
                JSONObject a = albItems.optJSONObject(i);
                if (a != null) outAlbums.put(mapAlbum(a));
            }
        }
        out.put("albums", outAlbums);

        JSONObject artObj = res.optJSONObject("artists");
        JSONArray artItems = artObj != null ? artObj.optJSONArray("items") : null;
        JSONArray outArtists = new JSONArray();
        if (artItems != null) {
            for (int i = 0; i < artItems.length(); i++) {
                JSONObject ar = artItems.optJSONObject(i);
                if (ar != null) outArtists.put(mapArtist(ar));
            }
        }
        out.put("artists", outArtists);
        return out;
    }

    private static final class CachedStream {
        final String url;
        final long expiresAtMs;
        CachedStream(String url, long expiresAtMs) {
            this.url = url;
            this.expiresAtMs = expiresAtMs;
        }
    }
    private final Map<String, CachedStream> streamUrlCache = new java.util.concurrent.ConcurrentHashMap<>();

    public void prefetchStreamUrl(String trackId) {
        if (trackId == null || trackId.isEmpty()) return;
        CachedStream c = streamUrlCache.get(trackId);
        if (c != null && c.expiresAtMs > System.currentTimeMillis()) return;
        try {
            resolveStreamUrl(trackId);
        } catch (Exception ignored) {
        }
    }

    public String resolveStreamUrl(String trackId) throws Exception {
        CachedStream cached = streamUrlCache.get(trackId);
        if (cached != null && cached.expiresAtMs > System.currentTimeMillis()) {
            return cached.url;
        }
        String resolved = resolveStreamUrlUncached(trackId);
        if (resolved != null && !resolved.isEmpty()) {
            if (streamUrlCache.size() > 8) streamUrlCache.clear();
            streamUrlCache.put(trackId, new CachedStream(resolved, System.currentTimeMillis() + 8 * 60 * 1000L));
        }
        return resolved;
    }

    private String resolveStreamUrlUncached(String trackId) throws Exception {
        String lastDetail = "";
        Map<String, String> dashXmlByQuality = new LinkedHashMap<>();

        // 1) Try progressive BTS URLs first (direct HTTPS playback + fast seeking in MediaPlayer)
        String[] qualities = new String[]{"LOSSLESS", "HIGH", "LOW"};
        for (String q : qualities) {
            try {
                Map<String, String> p = new LinkedHashMap<>();
                p.put("audioquality", q);
                p.put("playbackmode", "STREAM");
                p.put("assetpresentation", "FULL");
                JSONObject res = apiGet("tracks/" + trackId + "/playbackinfopostpaywall", p);
                String presentation = res.optString("assetPresentation", "FULL");
                if (!"FULL".equalsIgnoreCase(presentation)) {
                    lastDetail = "conta retornou apenas prévia (" + presentation + ")";
                    continue;
                }
                String mime = res.optString("manifestMimeType");
                String b64 = res.optString("manifest");
                if (b64 == null || b64.isEmpty()) {
                    lastDetail = "manifesto vazio (" + q + ")";
                    continue;
                }
                String decoded = new String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8);
                if ("application/vnd.tidal.bts".equalsIgnoreCase(mime)) {
                    JSONObject m = new JSONObject(decoded);
                    String enc = m.optString("encryptionType", "NONE");
                    if (!"NONE".equalsIgnoreCase(enc) || !m.optString("keyId", "").isEmpty()) {
                        lastDetail = "stream criptografado (" + enc + ")";
                        continue;
                    }
                    JSONArray urls = m.optJSONArray("urls");
                    if (urls != null && urls.length() > 0) {
                        String u = normalizeHttps(urls.optString(0));
                        if (u != null && u.startsWith("https://")) return u;
                    }
                } else if ("application/dash+xml".equalsIgnoreCase(mime)) {
                    dashXmlByQuality.put(q, decoded);
                } else {
                    lastDetail = "formato não suportado (" + mime + ")";
                }
            } catch (Exception e) {
                if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                    lastDetail = e.getMessage();
                }
            }
        }

        // 2) If TIDAL returned MPEG-DASH XML (standard on mobile PKCE tokens), resolve via BaseURL or local fMP4 proxy
        // Prefer HIGH AAC first for universal Android MediaPlayer fMP4 support, then LOSSLESS, then LOW
        for (String q : new String[]{"HIGH", "LOSSLESS", "LOW"}) {
            String mpdXml = dashXmlByQuality.get(q);
            if (mpdXml == null) continue;
            try {
                return DashStreamProxy.resolveDashToPlayableUrl(mpdXml);
            } catch (Exception e) {
                if (e.getMessage() != null && !e.getMessage().isEmpty()) {
                    lastDetail = e.getMessage();
                }
            }
        }

        // 3) Legacy/direct URL endpoints fallback (urlpostpaywall & streamUrl)
        for (String q : new String[]{"HIGH", "LOSSLESS", "LOW"}) {
            try {
                Map<String, String> p = new LinkedHashMap<>();
                p.put("audioquality", q);
                p.put("urlusagemode", "STREAM");
                p.put("assetpresentation", "FULL");
                JSONObject res = apiGet("tracks/" + trackId + "/urlpostpaywall", p);
                JSONArray urls = res.optJSONArray("urls");
                if (urls != null && urls.length() > 0) {
                    String u = normalizeHttps(urls.optString(0));
                    if (u != null && u.startsWith("https://")) return u;
                }
            } catch (Exception e) {
                if (lastDetail.isEmpty() && e.getMessage() != null) lastDetail = e.getMessage();
            }
        }
        for (String q : new String[]{"HIGH", "LOW"}) {
            try {
                Map<String, String> p = new LinkedHashMap<>();
                p.put("soundQuality", q);
                JSONObject res = apiGet("tracks/" + trackId + "/streamUrl", p);
                String u = normalizeHttps(res.optString("url"));
                if (u != null && u.startsWith("https://")) return u;
            } catch (Exception ignored) {
            }
        }

        throw new IllegalStateException(lastDetail.isEmpty()
                ? "Não foi possível obter stream desta faixa no TIDAL."
                : ("TIDAL: " + lastDetail));
    }

    private static String normalizeHttps(String u) {
        if (u != null && u.startsWith("http://")) {
            return "https://" + u.substring("http://".length());
        }
        return u;
    }

    private JSONArray mapTrackItems(JSONArray items) {
        JSONArray out = new JSONArray();
        if (items == null) return out;
        for (int i = 0; i < items.length(); i++) {
            JSONObject raw = items.optJSONObject(i);
            if (raw == null) continue;
            JSONObject t = raw.has("item") ? raw.optJSONObject("item") : raw;
            if (t == null) continue;
            String id = t.optString("id");
            if (id.isEmpty()) continue;
            JSONObject obj = new JSONObject();
            try {
                obj.put("tidalTrackId", id);
                obj.put("title", t.optString("title"));
                obj.put("artist", joinArtists(t));
                obj.put("artistId", firstArtistId(t));
                JSONObject alb = t.optJSONObject("album");
                obj.put("albumId", alb != null ? alb.optString("id") : "");
                obj.put("album", alb != null ? alb.optString("title") : "");
                obj.put("artworkUrl", alb != null ? tidalImage(alb.optString("cover"), 640) : "");
                obj.put("duration", t.optDouble("duration", 0));
            } catch (Exception ignored) {
            }
            out.put(obj);
        }
        return out;
    }

    private JSONObject mapAlbum(JSONObject a) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", a.optString("id"));
            obj.put("kind", "album");
            obj.put("title", a.optString("title"));
            obj.put("artist", joinArtists(a));
            obj.put("artistId", firstArtistId(a));
            obj.put("coverUrl", tidalImage(a.optString("cover"), 640));
            obj.put("trackCount", a.optInt("numberOfTracks", 0));
        } catch (Exception ignored) {
        }
        return obj;
    }

    private JSONObject mapArtist(JSONObject a) {
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", a.optString("id"));
            obj.put("kind", "artist");
            obj.put("name", a.optString("name", "Artista"));
            obj.put("pictureUrl", tidalImage(a.optString("picture"), 480));
        } catch (Exception ignored) {
        }
        return obj;
    }

    private static String firstArtistId(JSONObject obj) {
        JSONArray arr = obj.optJSONArray("artists");
        if (arr != null && arr.length() > 0 && arr.optJSONObject(0) != null) {
            String id = arr.optJSONObject(0).optString("id");
            if (!id.isEmpty()) return id;
        }
        JSONObject single = obj.optJSONObject("artist");
        return single != null ? single.optString("id", "") : "";
    }

    private static String joinArtists(JSONObject obj) {
        JSONArray arr = obj.optJSONArray("artists");
        if (arr != null && arr.length() > 0) {
            List<String> names = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject a = arr.optJSONObject(i);
                if (a != null) {
                    String n = a.optString("name");
                    if (!n.isEmpty()) names.add(n);
                }
            }
            if (!names.isEmpty()) return String.join(", ", names);
        }
        JSONObject single = obj.optJSONObject("artist");
        return single != null ? single.optString("name", "TIDAL") : "TIDAL";
    }

    private static String tidalImage(String uuid, int size) {
        if (uuid == null || uuid.trim().isEmpty() || "null".equals(uuid)) return "";
        return "https://resources.tidal.com/images/" + uuid.trim().replace("-", "/") + "/" + size + "x" + size + ".jpg";
    }

    private String userId() {
        String uid = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_USER_ID, "");
        if (uid == null || uid.isEmpty()) throw new IllegalStateException("Faça login no TIDAL.");
        return uid;
    }

    private static void apiWriteRaw(String method, String pathWithQuery, String bearerToken, Map<String, String> form) throws Exception {
        byte[] payload = new byte[0];
        if (form != null && !form.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            boolean first = true;
            for (Map.Entry<String, String> e : form.entrySet()) {
                if (!first) sb.append('&');
                first = false;
                sb.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                        .append('=')
                        .append(URLEncoder.encode(e.getValue(), "UTF-8"));
            }
            payload = sb.toString().getBytes(StandardCharsets.UTF_8);
        }
        HttpURLConnection conn = (HttpURLConnection) new URL(API_BASE + pathWithQuery).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(25000);
        conn.setRequestMethod(method);
        conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "TIDAL_ANDROID/1048 okhttp/4.12.0");
        if ("POST".equals(method) || "PUT".equals(method)) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }
        }
        int code = conn.getResponseCode();
        String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
        if (code < 200 || code >= 300) {
            String detail = extractTidalError(body);
            throw new HttpStatusException(code, detail.isEmpty() ? ("TIDAL HTTP " + code) : ("TIDAL HTTP " + code + " - " + detail));
        }
    }

    private static JSONObject apiGetRaw(String path, String bearerToken, Map<String, String> params) throws Exception {
        StringBuilder sb = new StringBuilder(API_BASE).append(path);
        if (params != null && !params.isEmpty()) {
            sb.append('?');
            boolean first = true;
            for (Map.Entry<String, String> e : params.entrySet()) {
                if (!first) sb.append('&');
                first = false;
                sb.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                        .append('=')
                        .append(URLEncoder.encode(e.getValue(), "UTF-8"));
            }
        }
        HttpURLConnection conn = (HttpURLConnection) new URL(sb.toString()).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(25000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("User-Agent", "TIDAL_ANDROID/1048 okhttp/4.12.0");
        int code = conn.getResponseCode();
        String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
        if (code < 200 || code >= 300) {
            String detail = extractTidalError(body);
            throw new HttpStatusException(code, detail.isEmpty() ? ("TIDAL HTTP " + code) : ("TIDAL HTTP " + code + " - " + detail));
        }
        return body.isEmpty() ? new JSONObject() : new JSONObject(body);
    }

    private static String extractTidalError(String body) {
        if (body == null || body.trim().isEmpty()) return "";
        try {
            JSONObject obj = new JSONObject(body);
            String msg = obj.optString("userMessage", obj.optString("error_description", ""));
            int sub = obj.optInt("subStatus", 0);
            if (!msg.isEmpty() && sub > 0) return msg + " (sub " + sub + ")";
            if (!msg.isEmpty()) return msg;
            if (sub > 0) return "subStatus " + sub;
        } catch (Exception ignored) {
        }
        return "";
    }

    private static JSONObject postForm(String urlStr, Map<String, String> form) throws Exception {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (!first) sb.append('&');
            first = false;
            sb.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                    .append('=')
                    .append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        byte[] payload = sb.toString().getBytes(StandardCharsets.UTF_8);
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(25000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        conn.setRequestProperty("Accept", "application/json");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload);
        }
        int code = conn.getResponseCode();
        String body = readStream(code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream());
        if (code < 200 || code >= 300) {
            throw new HttpStatusException(code, "TIDAL OAuth HTTP " + code + ": " + body);
        }
        return new JSONObject(body);
    }

    private static String readStream(InputStream is) throws Exception {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private static String randomB64(int bytes) {
        byte[] b = new byte[bytes];
        new SecureRandom().nextBytes(b);
        return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    private static class HttpStatusException extends Exception {
        final int code;
        HttpStatusException(int code, String msg) {
            super(msg);
            this.code = code;
        }
    }
}
