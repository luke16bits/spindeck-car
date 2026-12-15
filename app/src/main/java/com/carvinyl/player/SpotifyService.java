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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Spotify Web API integration using OAuth 2.0 + PKCE (no client_secret embedded).
 */
public class SpotifyService {

    private static final String CLIENT_ID = "5bf6747fd8e0449b9d0128c42c2ee2a7";
    public static final String REDIRECT_URI = "spindeck://spotify-auth";
    private static final String AUTH_URL = "https://accounts.spotify.com/authorize";
    private static final String TOKEN_URL = "https://accounts.spotify.com/api/token";
    private static final String API_BASE = "https://api.spotify.com/v1/";
    private static final String SCOPES =
            "user-read-private user-library-read playlist-read-private playlist-read-collaborative " +
            "user-follow-read user-read-playback-state user-modify-playback-state user-read-currently-playing";

    private static final String PREFS = "spindeck_spotify";
    private static final String KEY_ACCESS = "access_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_EXPIRES = "expires_at";
    private static final String KEY_VERIFIER = "pkce_verifier";
    private static final String KEY_STATE = "pkce_state";
    private static final String KEY_NAME = "display_name";
    private static final String KEY_PRODUCT = "product";

    private final SharedPreferences prefs;

    public SpotifyService(Context ctx) {
        this.prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return !prefs.getString(KEY_REFRESH, "").isEmpty() || !prefs.getString(KEY_ACCESS, "").isEmpty();
    }

    public JSONObject getAccountStatus() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("signedIn", isSignedIn());
            obj.put("displayName", prefs.getString(KEY_NAME, ""));
            obj.put("product", prefs.getString(KEY_PRODUCT, "free"));
        } catch (Exception ignored) {
        }
        return obj;
    }

    public String beginPkceUrl() {
        byte[] raw = new byte[48];
        new SecureRandom().nextBytes(raw);
        String verifier = Base64.encodeToString(raw, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        String state = String.valueOf(Math.abs(new SecureRandom().nextLong()));
        String challenge = verifier;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(verifier.getBytes(StandardCharsets.US_ASCII));
            challenge = Base64.encodeToString(dig, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (Exception ignored) {
        }
        prefs.edit().putString(KEY_VERIFIER, verifier).putString(KEY_STATE, state).apply();

        return Uri.parse(AUTH_URL).buildUpon()
                .appendQueryParameter("client_id", CLIENT_ID)
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("redirect_uri", REDIRECT_URI)
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("code_challenge", challenge)
                .appendQueryParameter("state", state)
                .appendQueryParameter("scope", SCOPES)
                .build().toString();
    }

    public void completePkce(String callbackUrl) throws Exception {
        Uri uri = Uri.parse(callbackUrl);
        String err = uri.getQueryParameter("error");
        if (err != null && !err.isEmpty()) {
            throw new Exception("Spotify: " + err);
        }
        String code = uri.getQueryParameter("code");
        if (code == null || code.isEmpty()) {
            throw new Exception("Código de autorização do Spotify ausente.");
        }
        String verifier = prefs.getString(KEY_VERIFIER, "");
        Map<String, String> form = new LinkedHashMap<>();
        form.put("client_id", CLIENT_ID);
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("redirect_uri", REDIRECT_URI);
        form.put("code_verifier", verifier);

        JSONObject tok = postForm(TOKEN_URL, form);
        String access = tok.getString("access_token");
        String refresh = tok.optString("refresh_token", "");
        long exp = System.currentTimeMillis() + tok.optLong("expires_in", 3600) * 1000L;
        prefs.edit()
                .putString(KEY_ACCESS, access)
                .putString(KEY_REFRESH, refresh)
                .putLong(KEY_EXPIRES, exp)
                .apply();
        try {
            JSONObject me = apiGet("me", null);
            prefs.edit()
                    .putString(KEY_NAME, me.optString("display_name", me.optString("id", "Spotify")))
                    .putString(KEY_PRODUCT, me.optString("product", "free"))
                    .apply();
        } catch (Exception ignored) {
        }
    }

    public void signOut() {
        prefs.edit().clear().apply();
    }

    private synchronized String ensureAccessToken(boolean forceRefresh) throws Exception {
        String access = prefs.getString(KEY_ACCESS, "");
        long exp = prefs.getLong(KEY_EXPIRES, 0L);
        if (!forceRefresh && !access.isEmpty() && System.currentTimeMillis() < exp - 60_000L) {
            return access;
        }
        String refresh = prefs.getString(KEY_REFRESH, "");
        if (refresh.isEmpty()) {
            if (!access.isEmpty() && !forceRefresh) return access;
            throw new Exception("Spotify desconectado. Faça login novamente.");
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put("client_id", CLIENT_ID);
        form.put("grant_type", "refresh_token");
        form.put("refresh_token", refresh);
        JSONObject tok = postForm(TOKEN_URL, form);
        String nextAccess = tok.getString("access_token");
        String nextRefresh = tok.optString("refresh_token", refresh);
        long nextExp = System.currentTimeMillis() + tok.optLong("expires_in", 3600) * 1000L;
        prefs.edit()
                .putString(KEY_ACCESS, nextAccess)
                .putString(KEY_REFRESH, nextRefresh)
                .putLong(KEY_EXPIRES, nextExp)
                .apply();
        return nextAccess;
    }

    public JSONObject getFavorites() throws Exception {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("limit", "40");
        JSONObject res = apiGet("me/tracks", q);
        JSONArray items = res.optJSONArray("items");
        JSONArray tracks = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject w = items.optJSONObject(i);
                JSONObject tr = w != null ? w.optJSONObject("track") : null;
                if (tr != null) tracks.put(mapTrack(tr, null, null));
            }
        }
        return new JSONObject().put("items", tracks);
    }

    public JSONObject getAlbums() throws Exception {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("limit", "40");
        JSONObject res = apiGet("me/albums", q);
        JSONArray items = res.optJSONArray("items");
        JSONArray out = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject w = items.optJSONObject(i);
                JSONObject alb = w != null ? w.optJSONObject("album") : null;
                if (alb != null) out.put(mapAlbum(alb));
            }
        }
        return new JSONObject().put("items", out);
    }

    public JSONObject getPlaylists() throws Exception {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("limit", "40");
        JSONObject res = apiGet("me/playlists", q);
        JSONArray items = res.optJSONArray("items");
        JSONArray out = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject pl = items.optJSONObject(i);
                if (pl == null) continue;
                JSONObject o = new JSONObject();
                o.put("id", pl.optString("id"));
                o.put("title", pl.optString("name", "Playlist"));
                JSONObject owner = pl.optJSONObject("owner");
                o.put("artist", owner != null ? owner.optString("display_name", "Spotify") : "Spotify");
                o.put("coverUrl", bestImage(pl.optJSONArray("images")));
                out.put(o);
            }
        }
        return new JSONObject().put("items", out);
    }

    public JSONObject getFavoriteArtists() throws Exception {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("type", "artist");
        q.put("limit", "40");
        JSONObject res = apiGet("me/following", q);
        JSONObject artObj = res.optJSONObject("artists");
        JSONArray items = artObj != null ? artObj.optJSONArray("items") : null;
        JSONArray out = new JSONArray();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject ar = items.optJSONObject(i);
                if (ar != null) out.put(mapArtist(ar));
            }
        }
        return new JSONObject().put("items", out);
    }

    public JSONObject getArtistPage(String artistId, String fallbackName) throws Exception {
        if ((artistId == null || artistId.isEmpty()) && fallbackName != null && !fallbackName.isEmpty()) {
            JSONObject sr = search(fallbackName);
            JSONArray ars = sr.optJSONArray("artists");
            if (ars != null && ars.length() > 0) artistId = ars.optJSONObject(0).optString("id");
        }
        if (artistId == null || artistId.isEmpty()) {
            throw new Exception("Artista não encontrado no Spotify.");
        }
        JSONObject ar = apiGet("artists/" + artistId, null);
        Map<String, String> q = new LinkedHashMap<>();
        q.put("include_groups", "album,single");
        q.put("limit", "40");
        JSONObject albRes = apiGet("artists/" + artistId + "/albums", q);
        JSONArray albItems = albRes.optJSONArray("items");
        JSONArray albums = new JSONArray();
        if (albItems != null) {
            for (int i = 0; i < albItems.length(); i++) {
                JSONObject a = albItems.optJSONObject(i);
                if (a != null) albums.put(mapAlbum(a));
            }
        }
        JSONObject out = new JSONObject();
        out.put("id", artistId);
        out.put("name", ar.optString("name", fallbackName));
        out.put("picture", bestImage(ar.optJSONArray("images")));
        out.put("albums", albums);
        return out;
    }

    public JSONObject getCollectionTracks(String kind, String id, String fallbackTitle) throws Exception {
        JSONArray out = new JSONArray();
        String title = fallbackTitle != null ? fallbackTitle : "Spotify";
        String cover = "";
        String artist = "";
        if ("album".equals(kind)) {
            JSONObject alb = apiGet("albums/" + id, null);
            title = alb.optString("name", title);
            cover = bestImage(alb.optJSONArray("images"));
            JSONArray ars = alb.optJSONArray("artists");
            if (ars != null && ars.length() > 0) artist = ars.optJSONObject(0).optString("name", "");
            JSONObject trObj = alb.optJSONObject("tracks");
            JSONArray items = trObj != null ? trObj.optJSONArray("items") : null;
            if (items != null) {
                for (int i = 0; i < items.length(); i++) {
                    JSONObject tr = items.optJSONObject(i);
                    if (tr != null) out.put(mapTrack(tr, title, cover));
                }
            }
        } else {
            Map<String, String> q = new LinkedHashMap<>();
            q.put("limit", "50");
            JSONObject pl = apiGet("playlists/" + id, null);
            title = pl.optString("name", title);
            cover = bestImage(pl.optJSONArray("images"));
            JSONObject trObj = pl.optJSONObject("tracks");
            JSONArray items = trObj != null ? trObj.optJSONArray("items") : null;
            if (items != null) {
                for (int i = 0; i < items.length(); i++) {
                    JSONObject w = items.optJSONObject(i);
                    JSONObject tr = w != null ? w.optJSONObject("track") : null;
                    if (tr != null) out.put(mapTrack(tr, null, cover));
                }
            }
        }
        return new JSONObject()
                .put("items", out)
                .put("title", title)
                .put("artist", artist)
                .put("coverUrl", cover);
    }

    public JSONObject search(String query) throws Exception {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("q", query);
        q.put("type", "track,album,artist");
        q.put("limit", "20");
        JSONObject res = apiGet("search", q);

        JSONArray tracks = new JSONArray();
        JSONObject trObj = res.optJSONObject("tracks");
        JSONArray trItems = trObj != null ? trObj.optJSONArray("items") : null;
        if (trItems != null) {
            for (int i = 0; i < trItems.length(); i++) {
                JSONObject tr = trItems.optJSONObject(i);
                if (tr != null) tracks.put(mapTrack(tr, null, null));
            }
        }

        JSONArray albums = new JSONArray();
        JSONObject alObj = res.optJSONObject("albums");
        JSONArray alItems = alObj != null ? alObj.optJSONArray("items") : null;
        if (alItems != null) {
            for (int i = 0; i < alItems.length(); i++) {
                JSONObject al = alItems.optJSONObject(i);
                if (al != null) albums.put(mapAlbum(al));
            }
        }

        JSONArray artists = new JSONArray();
        JSONObject arObj = res.optJSONObject("artists");
        JSONArray arItems = arObj != null ? arObj.optJSONArray("items") : null;
        if (arItems != null) {
            for (int i = 0; i < arItems.length(); i++) {
                JSONObject ar = arItems.optJSONObject(i);
                if (ar != null) artists.put(mapArtist(ar));
            }
        }

        return new JSONObject()
                .put("tracks", tracks)
                .put("albums", albums)
                .put("artists", artists)
                .put("playlists", new JSONArray());
    }

    /**
     * Resolves a Spotify track to a playable YT Music videoId when Spotify Connect/Premium is unavailable.
     */
    public String resolveFallbackYtmVideoId(YouTubeMusicService ytm, String title, String artist) throws Exception {
        String q = ((artist != null ? artist : "") + " " + (title != null ? title : "")).trim();
        JSONObject res = ytm.search(q);
        JSONArray tracks = res.optJSONArray("tracks");
        if (tracks != null && tracks.length() > 0 && tracks.optJSONObject(0) != null) {
            return tracks.optJSONObject(0).optString("ytmVideoId", "");
        }
        throw new Exception("Spotify: faixa indisponível para reprodução direta.");
    }

    private JSONObject mapTrack(JSONObject tr, String fallbackAlbum, String fallbackCover) {
        JSONObject o = new JSONObject();
        try {
            o.put("spotifyTrackId", tr.optString("id"));
            o.put("spotifyUri", tr.optString("uri"));
            o.put("title", tr.optString("name", "Faixa"));
            JSONArray ars = tr.optJSONArray("artists");
            String artist = "";
            String artistId = "";
            if (ars != null && ars.length() > 0 && ars.optJSONObject(0) != null) {
                artist = ars.optJSONObject(0).optString("name", "");
                artistId = ars.optJSONObject(0).optString("id", "");
            }
            JSONObject alb = tr.optJSONObject("album");
            String albumName = alb != null ? alb.optString("name", "") : "";
            if (albumName.isEmpty() && fallbackAlbum != null) albumName = fallbackAlbum;
            String cover = alb != null ? bestImage(alb.optJSONArray("images")) : "";
            if (cover.isEmpty() && fallbackCover != null) cover = fallbackCover;

            o.put("artist", artist.isEmpty() ? "Spotify" : artist);
            o.put("artistId", artistId);
            o.put("album", albumName.isEmpty() ? "Spotify" : albumName);
            o.put("albumId", alb != null ? alb.optString("id", "") : "");
            o.put("coverUrl", cover);
            o.put("durationSec", tr.optLong("duration_ms", 0L) / 1000.0);
        } catch (Exception ignored) {
        }
        return o;
    }

    private JSONObject mapAlbum(JSONObject al) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", al.optString("id"));
            o.put("title", al.optString("name", "Álbum"));
            JSONArray ars = al.optJSONArray("artists");
            String artist = (ars != null && ars.length() > 0 && ars.optJSONObject(0) != null)
                    ? ars.optJSONObject(0).optString("name", "Spotify") : "Spotify";
            o.put("artist", artist);
            o.put("coverUrl", bestImage(al.optJSONArray("images")));
        } catch (Exception ignored) {
        }
        return o;
    }

    private JSONObject mapArtist(JSONObject ar) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", ar.optString("id"));
            o.put("name", ar.optString("name", "Artista"));
            o.put("picture", bestImage(ar.optJSONArray("images")));
        } catch (Exception ignored) {
        }
        return o;
    }

    private static String bestImage(JSONArray imgs) {
        if (imgs == null || imgs.length() == 0) return "";
        JSONObject first = imgs.optJSONObject(0);
        return first != null ? first.optString("url", "") : "";
    }

    private JSONObject apiGet(String path, Map<String, String> query) throws Exception {
        for (int attempt = 0; attempt < 2; attempt++) {
            String token = ensureAccessToken(attempt == 1);
            StringBuilder urlSb = new StringBuilder(API_BASE).append(path);
            if (query != null && !query.isEmpty()) {
                urlSb.append("?");
                boolean first = true;
                for (Map.Entry<String, String> e : query.entrySet()) {
                    if (!first) urlSb.append("&");
                    first = false;
                    urlSb.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                            .append("=")
                            .append(URLEncoder.encode(e.getValue(), "UTF-8"));
                }
            }
            HttpURLConnection conn = (HttpURLConnection) new URL(urlSb.toString()).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            int code = conn.getResponseCode();
            if (code == 401 && attempt == 0) {
                conn.disconnect();
                continue;
            }
            InputStream is = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
            String raw = readAll(is);
            conn.disconnect();
            if (code < 200 || code >= 300) {
                throw new Exception("Spotify HTTP " + code);
            }
            return new JSONObject(raw);
        }
        throw new Exception("Spotify auth falhou.");
    }

    private static JSONObject postForm(String urlStr, Map<String, String> form) throws Exception {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : form.entrySet()) {
            if (!first) sb.append("&");
            first = false;
            sb.append(URLEncoder.encode(e.getKey(), "UTF-8"))
                    .append("=")
                    .append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(12000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream os = conn.getOutputStream()) {
            os.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 400 ? conn.getInputStream() : conn.getErrorStream();
        String raw = readAll(is);
        conn.disconnect();
        if (code < 200 || code >= 300) {
            throw new Exception("Spotify OAuth HTTP " + code);
        }
        return new JSONObject(raw);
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
}
