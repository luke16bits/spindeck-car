package com.carvinyl.player;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class UpdateChecker {

    public static final String REPO_API = "https://api.github.com/repos/luke16bits/spindeck-car/releases/latest";

    public interface ProgressCallback {
        void onProgress(int pct);
    }

    public static String getAppVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi.versionName != null ? pi.versionName : "1.0.0";
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    public static JSONObject checkLatest(Context ctx) {
        String current = getAppVersion(ctx);
        JSONObject out = new JSONObject();
        try {
            out.put("currentVersion", current);
            HttpURLConnection conn = (HttpURLConnection) new URL(REPO_API).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "SpinDeck-Android/" + current);

            int code = conn.getResponseCode();
            if (code == 404) {
                out.put("ok", false);
                out.put("hasUpdate", false);
                out.put("error", "Sem release pública encontrada no GitHub ainda.");
                return out;
            }
            if (code < 200 || code >= 300) {
                out.put("ok", false);
                out.put("hasUpdate", false);
                out.put("error", "GitHub HTTP " + code);
                return out;
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            JSONObject rel = new JSONObject(sb.toString());
            String tag = rel.optString("tag_name", "").replaceFirst("^[vV]", "").trim();
            String notes = rel.optString("body", "");
            String htmlUrl = rel.optString("html_url", "");

            String apkUrl = "";
            long apkSize = 0L;
            JSONArray assets = rel.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    if (name.endsWith(".apk")) {
                        apkUrl = a.optString("browser_download_url", "");
                        apkSize = a.optLong("size", 0L);
                        break;
                    }
                }
            }

            boolean newer = isNewerVersion(tag, current) && !apkUrl.isEmpty();
            out.put("ok", true);
            out.put("hasUpdate", newer);
            out.put("latestVersion", tag.isEmpty() ? current : tag);
            out.put("notes", notes);
            out.put("downloadUrl", apkUrl);
            out.put("releaseUrl", htmlUrl);
            out.put("sizeBytes", apkSize);
        } catch (Exception e) {
            try {
                out.put("ok", false);
                out.put("hasUpdate", false);
                out.put("error", e.getMessage() != null ? e.getMessage() : "Erro ao verificar atualização");
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public static File downloadApk(Context ctx, String downloadUrl, ProgressCallback cb) throws Exception {
        if (downloadUrl == null || !downloadUrl.startsWith("https://")) {
            throw new IllegalArgumentException("URL de atualização inválida.");
        }
        File dir = new File(ctx.getCacheDir(), "updates");
        if (!dir.exists()) dir.mkdirs();
        File outFile = new File(dir, "SpinDeck-update.apk");

        HttpURLConnection conn = openFollowingRedirects(downloadUrl, 0);
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("Falha no download (HTTP " + code + ")");
        }
        long total = conn.getContentLengthLong();
        long received = 0L;
        int lastPct = -1;

        try (InputStream is = conn.getInputStream(); FileOutputStream fos = new FileOutputStream(outFile)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) {
                fos.write(buf, 0, r);
                received += r;
                if (total > 0 && cb != null) {
                    int pct = (int) Math.min(100, (received * 100L) / total);
                    if (pct != lastPct) {
                        lastPct = pct;
                        cb.onProgress(pct);
                    }
                }
            }
        }
        return outFile;
    }

    private static HttpURLConnection openFollowingRedirects(String urlStr, int depth) throws Exception {
        if (depth > 5) throw new IllegalStateException("Muitos redirecionamentos");
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(25000);
        conn.setRequestProperty("User-Agent", "SpinDeck-Android");
        int code = conn.getResponseCode();
        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
            String loc = conn.getHeaderField("Location");
            conn.disconnect();
            if (loc == null || !loc.startsWith("https://")) {
                throw new SecurityException("Redirecionamento não HTTPS bloqueado");
            }
            return openFollowingRedirects(loc, depth + 1);
        }
        return conn;
    }

    public static boolean launchInstaller(Context ctx, File apkFile) {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.getPackageManager().canRequestPackageInstalls()) {
            Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + ctx.getPackageName()));
            permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(permIntent);
            return false;
        }
        Uri contentUri = ApkFileProvider.uriForFile(ctx, apkFile);
        Intent install = new Intent(Intent.ACTION_VIEW);
        install.setDataAndType(contentUri, "application/vnd.android.package-archive");
        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        ctx.startActivity(install);
        return true;
    }

    static boolean isNewerVersion(String latest, String current) {
        if (latest == null || latest.isEmpty()) return false;
        int[] a = parseSemver(latest);
        int[] b = parseSemver(current);
        for (int i = 0; i < 3; i++) {
            if (a[i] > b[i]) return true;
            if (a[i] < b[i]) return false;
        }
        return false;
    }

    private static int[] parseSemver(String v) {
        int[] out = new int[]{0, 0, 0};
        if (v == null) return out;
        String clean = v.replaceFirst("^[vV]", "").split("-")[0];
        String[] parts = clean.split("\\.");
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            try {
                out[i] = Integer.parseInt(parts[i].replaceAll("\\D+", ""));
            } catch (Exception ignored) {
            }
        }
        return out;
    }
}
