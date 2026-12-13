package com.carvinyl.player;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalLibraryManager {

    public interface ScanListener {
        void onLibraryUpdated(JSONObject status);
    }

    private static final String PREFS = "spindeck_prefs";
    private static final String KEY_TREE_URI = "master_tree_uri";
    private static final String KEY_TREE_NAME = "master_tree_name";
    private static final int MAX_DEPTH = 6;
    private static final Set<String> AUDIO_EXTS = new HashSet<>(Arrays.asList(
            ".mp3", ".flac", ".m4a", ".ogg", ".opus", ".wav", ".aac"
    ));
    private static final List<String> COVER_NAMES = Arrays.asList(
            "cover.jpg", "cover.jpeg", "cover.png",
            "folder.jpg", "folder.jpeg", "folder.png",
            "front.jpg", "front.jpeg", "front.png",
            "album.jpg", "album.jpeg", "album.png"
    );
    private static final Pattern TRACK_PREFIX_RE = Pattern.compile("^\\s*\\d{1,3}(?:[\\s._-]+|\\s*-\\s*)");

    private final Context context;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile ScanListener listener;
    private volatile boolean scanning = false;
    private volatile int scannedFolders = 0;
    private JSONArray albums = new JSONArray();
    private String masterLabel = "";

    public LocalLibraryManager(Context context) {
        this.context = context.getApplicationContext();
        loadCachedLibrary();
    }

    public void setScanListener(ScanListener listener) {
        this.listener = listener;
    }

    public synchronized JSONObject getStatus() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("masterName", masterLabel);
            obj.put("hasMasterFolder", hasMasterFolder());
            obj.put("scanning", scanning);
            obj.put("scannedFolders", scannedFolders);
            obj.put("albums", albums);
        } catch (Exception ignored) {
        }
        return obj;
    }

    public boolean hasMasterFolder() {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String tree = sp.getString(KEY_TREE_URI, "");
        return tree != null && !tree.isEmpty();
    }

    public void setMasterTreeUri(Uri treeUri, String label) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
                .putString(KEY_TREE_URI, treeUri.toString())
                .putString(KEY_TREE_NAME, label != null ? label : "Music")
                .apply();
        masterLabel = label != null ? label : "Music";
        scanAsync();
    }

    public void scanAsync() {
        if (scanning) return;
        executor.execute(this::runScan);
    }

    public void scanDefaultSdMusicAsync() {
        if (scanning) return;
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_TREE_URI).putString(KEY_TREE_NAME, "/sdcard/Music").apply();
        masterLabel = "/sdcard/Music";
        executor.execute(this::runDirectMusicScan);
    }

    public synchronized JSONObject findAlbum(String albumId) {
        for (int i = 0; i < albums.length(); i++) {
            JSONObject a = albums.optJSONObject(i);
            if (a != null && albumId.equals(a.optString("id"))) {
                return a;
            }
        }
        return null;
    }

    public synchronized JSONObject findNextAlbum(String currentAlbumId) {
        if (albums.length() < 2) return null;
        for (int i = 0; i < albums.length(); i++) {
            JSONObject a = albums.optJSONObject(i);
            if (a != null && currentAlbumId != null && currentAlbumId.equals(a.optString("id"))) {
                return albums.optJSONObject((i + 1) % albums.length());
            }
        }
        return albums.optJSONObject(0);
    }

    public String getCoverDataUrl(String albumId) {
        File f = new File(getCoverDir(), albumId + ".jpg");
        if (!f.exists()) return "";
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int read = 0;
            while (read < buf.length) {
                int r = fis.read(buf, read, buf.length - read);
                if (r < 0) break;
                read += r;
            }
            return "data:image/jpeg;base64," + android.util.Base64.encodeToString(buf, 0, read, android.util.Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    private File getCacheFile() {
        return new File(context.getFilesDir(), "library_cache.json");
    }

    private File getCoverDir() {
        File dir = new File(context.getCacheDir(), "album_covers");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private void loadCachedLibrary() {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        masterLabel = sp.getString(KEY_TREE_NAME, "");
        File f = getCacheFile();
        if (!f.exists()) return;
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] bytes = new byte[(int) f.length()];
            int read = fis.read(bytes);
            if (read > 0) {
                JSONObject obj = new JSONObject(new String(bytes, 0, read, StandardCharsets.UTF_8));
                JSONArray arr = obj.optJSONArray("albums");
                if (arr != null) {
                    albums = arr;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void saveCachedLibrary() {
        try {
            JSONObject obj = new JSONObject();
            obj.put("version", 1);
            obj.put("albums", albums);
            try (FileOutputStream fos = new FileOutputStream(getCacheFile())) {
                fos.write(obj.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
    }

    private void runScan() {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String treeStr = sp.getString(KEY_TREE_URI, "");
        if (treeStr == null || treeStr.isEmpty()) {
            runDirectMusicScan();
            return;
        }
        scanning = true;
        scannedFolders = 0;
        JSONArray nextAlbums = new JSONArray();
        notifyListener();
        try {
            Uri treeUri = Uri.parse(treeStr);
            String rootDocId = DocumentsContract.getTreeDocumentId(treeUri);
            String rootName = masterLabel.isEmpty() ? "Music" : masterLabel;
            walkSafTree(treeUri, rootDocId, rootName, 0, nextAlbums);
            synchronized (this) {
                albums = nextAlbums;
            }
            saveCachedLibrary();
        } catch (Exception ignored) {
        } finally {
            scanning = false;
            notifyListener();
        }
    }

    private static File resolveSafDocFile(String docId) {
        if (docId == null) return null;
        int colon = docId.indexOf(':');
        if (colon < 0) return null;
        String vol = docId.substring(0, colon);
        String rel = docId.substring(colon + 1);
        File base = "primary".equalsIgnoreCase(vol)
                ? Environment.getExternalStorageDirectory()
                : new File("/storage/" + vol);
        File target = rel.isEmpty() ? base : new File(base, rel);
        return target.exists() && target.canRead() ? target : null;
    }

    private void runDirectMusicScan() {
        scanning = true;
        scannedFolders = 0;
        JSONArray nextAlbums = new JSONArray();
        notifyListener();
        try {
            File musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC);
            if (musicDir != null && musicDir.exists() && musicDir.isDirectory()) {
                walkFileTree(musicDir, 0, nextAlbums);
            }
            File dlMusic = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Musicas");
            if (dlMusic.exists() && dlMusic.isDirectory()) {
                walkFileTree(dlMusic, 0, nextAlbums);
            }
            synchronized (this) {
                albums = nextAlbums;
            }
            saveCachedLibrary();
        } catch (Exception ignored) {
        } finally {
            scanning = false;
            notifyListener();
        }
    }

    private static class DocEntry {
        final String docId;
        final String name;
        final boolean isDir;

        DocEntry(String docId, String name, boolean isDir) {
            this.docId = docId;
            this.name = name;
            this.isDir = isDir;
        }
    }

    private void walkSafTree(Uri treeUri, String docId, String folderName, int depth, JSONArray outAlbums) {
        if (depth > MAX_DEPTH) return;
        ContentResolver cr = context.getContentResolver();
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId);
        List<DocEntry> subDirs = new ArrayList<>();
        List<DocEntry> audioFiles = new ArrayList<>();
        DocEntry folderCoverEntry = null;

        String[] projection = new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
        };

        try (Cursor c = cr.query(childrenUri, projection, null, null, null)) {
            if (c != null) {
                while (c.moveToNext()) {
                    String childId = c.getString(0);
                    String name = c.getString(1);
                    String mime = c.getString(2);
                    if (name == null || name.startsWith(".")) continue;
                    if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                        subDirs.add(new DocEntry(childId, name, true));
                    } else if (isAudioFile(name)) {
                        audioFiles.add(new DocEntry(childId, name, false));
                    } else if (folderCoverEntry == null && COVER_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
                        folderCoverEntry = new DocEntry(childId, name, false);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (!audioFiles.isEmpty()) {
            scannedFolders++;
            JSONObject albumObj = buildSafAlbum(treeUri, docId, folderName, audioFiles, folderCoverEntry);
            if (albumObj != null) {
                outAlbums.put(albumObj);
                synchronized (this) {
                    albums = cloneArray(outAlbums);
                }
                if (scannedFolders % 3 == 0) notifyListener();
            }
        }

        subDirs.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        for (DocEntry sub : subDirs) {
            walkSafTree(treeUri, sub.docId, sub.name, depth + 1, outAlbums);
        }
    }

    private void walkFileTree(File dir, int depth, JSONArray outAlbums) {
        if (depth > MAX_DEPTH) return;
        File[] children = dir.listFiles();
        if (children == null) return;

        List<File> subDirs = new ArrayList<>();
        List<File> audioFiles = new ArrayList<>();
        File coverFile = null;

        for (File f : children) {
            String name = f.getName();
            if (name.startsWith(".")) continue;
            if (f.isDirectory()) {
                subDirs.add(f);
            } else if (isAudioFile(name)) {
                audioFiles.add(f);
            } else if (coverFile == null && COVER_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
                coverFile = f;
            }
        }

        if (!audioFiles.isEmpty()) {
            scannedFolders++;
            JSONObject albumObj = buildFileAlbum(dir, audioFiles, coverFile);
            if (albumObj != null) {
                outAlbums.put(albumObj);
                synchronized (this) {
                    albums = cloneArray(outAlbums);
                }
                if (scannedFolders % 3 == 0) notifyListener();
            }
        }

        subDirs.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (File sub : subDirs) {
            walkFileTree(sub, depth + 1, outAlbums);
        }
    }

    private JSONObject buildSafAlbum(Uri treeUri, String folderDocId, String folderName, List<DocEntry> audioFiles, DocEntry coverEntry) {
        String id = sha1Hex(folderDocId);
        List<JSONObject> trackList = new ArrayList<>();
        List<String> albumTitles = new ArrayList<>();
        List<String> artists = new ArrayList<>();
        double totalSec = 0;
        byte[] embeddedCover = null;

        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        for (DocEntry entry : audioFiles) {
            File directFile = resolveSafDocFile(entry.docId);
            Uri fileUri = directFile != null
                    ? Uri.fromFile(directFile)
                    : DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.docId);
            JSONObject track = readTrackMetadata(
                    mmr,
                    entry.name,
                    fileUri.toString(),
                    directFile != null ? null : fileUri,
                    directFile != null ? directFile.getAbsolutePath() : null
            );
            trackList.add(track);
            String alb = track.optString("album");
            if (!alb.isEmpty()) albumTitles.add(alb);
            String art = track.optString("albumArtist");
            if (art.isEmpty()) art = track.optString("artist");
            if (!art.isEmpty()) artists.add(art);
            totalSec += track.optDouble("duration", 0);

            if (coverEntry == null && embeddedCover == null) {
                try {
                    embeddedCover = mmr.getEmbeddedPicture();
                } catch (Exception ignored) {
                }
            }
        }
        try {
            mmr.release();
        } catch (Exception ignored) {
        }

        boolean hasCover = false;
        if (coverEntry != null) {
            File directCov = resolveSafDocFile(coverEntry.docId);
            if (directCov != null) {
                try (FileInputStream fis = new FileInputStream(directCov)) {
                    Bitmap bmp = BitmapFactory.decodeStream(fis);
                    if (bmp != null) {
                        hasCover = saveScaledBitmap(id, bmp);
                        bmp.recycle();
                    }
                } catch (Exception ignored) {
                }
            } else {
                Uri covUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, coverEntry.docId);
                hasCover = saveCoverFromUri(id, covUri);
            }
        } else if (embeddedCover != null) {
            hasCover = saveCoverBytes(id, embeddedCover);
        }

        return finalizeAlbumJson(id, folderName, trackList, albumTitles, artists, totalSec, hasCover);
    }

    private JSONObject buildFileAlbum(File dir, List<File> audioFiles, File coverFile) {
        String id = sha1Hex(dir.getAbsolutePath());
        List<JSONObject> trackList = new ArrayList<>();
        List<String> albumTitles = new ArrayList<>();
        List<String> artists = new ArrayList<>();
        double totalSec = 0;
        byte[] embeddedCover = null;

        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        for (File f : audioFiles) {
            Uri fileUri = Uri.fromFile(f);
            JSONObject track = readTrackMetadata(mmr, f.getName(), fileUri.toString(), null, f.getAbsolutePath());
            trackList.add(track);
            String alb = track.optString("album");
            if (!alb.isEmpty()) albumTitles.add(alb);
            String art = track.optString("albumArtist");
            if (art.isEmpty()) art = track.optString("artist");
            if (!art.isEmpty()) artists.add(art);
            totalSec += track.optDouble("duration", 0);

            if (coverFile == null && embeddedCover == null) {
                try {
                    embeddedCover = mmr.getEmbeddedPicture();
                } catch (Exception ignored) {
                }
            }
        }
        try {
            mmr.release();
        } catch (Exception ignored) {
        }

        boolean hasCover = false;
        if (coverFile != null) {
            try (FileInputStream fis = new FileInputStream(coverFile)) {
                Bitmap bmp = BitmapFactory.decodeStream(fis);
                if (bmp != null) {
                    hasCover = saveScaledBitmap(id, bmp);
                    bmp.recycle();
                }
            } catch (Exception ignored) {
            }
        } else if (embeddedCover != null) {
            hasCover = saveCoverBytes(id, embeddedCover);
        }

        return finalizeAlbumJson(id, dir.getName(), trackList, albumTitles, artists, totalSec, hasCover);
    }

    private JSONObject readTrackMetadata(MediaMetadataRetriever mmr, String fileName, String uriStr, Uri contentUri, String filePath) {
        String title = "";
        String artist = "";
        String albumArtist = "";
        String album = "";
        int trackNum = 0;
        int discNum = 1;
        double durationSec = 0;

        try {
            if (contentUri != null) {
                mmr.setDataSource(context, contentUri);
            } else if (filePath != null) {
                mmr.setDataSource(filePath);
            }
            title = safe(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE));
            artist = safe(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST));
            albumArtist = safe(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST));
            album = safe(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM));
            trackNum = parseLeadingInt(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER));
            int d = parseLeadingInt(mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER));
            if (d > 0) discNum = d;
            String durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (durMs != null) {
                durationSec = Math.max(0, Long.parseLong(durMs) / 1000.0);
            }
        } catch (Exception ignored) {
        }

        if (title.isEmpty()) {
            title = cleanFilenameTitle(fileName);
        }

        JSONObject obj = new JSONObject();
        try {
            obj.put("uri", uriStr);
            obj.put("fileName", fileName);
            obj.put("title", title);
            obj.put("artist", artist);
            obj.put("albumArtist", albumArtist);
            obj.put("album", album);
            obj.put("track", trackNum);
            obj.put("disc", discNum);
            obj.put("duration", durationSec);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private JSONObject finalizeAlbumJson(String id, String folderName, List<JSONObject> trackList,
                                         List<String> albumTitles, List<String> artists,
                                         double totalSec, boolean hasCover) {
        trackList.sort((a, b) -> {
            int da = a.optInt("disc", 1);
            int db = b.optInt("disc", 1);
            if (da != db) return Integer.compare(da, db);
            int ta = a.optInt("track", 0);
            int tb = b.optInt("track", 0);
            if (ta > 0 && tb > 0 && ta != tb) return Integer.compare(ta, tb);
            return a.optString("fileName").compareToIgnoreCase(b.optString("fileName"));
        });

        String albumTitle = mostCommon(albumTitles);
        if (albumTitle.isEmpty()) albumTitle = folderName;
        String albumArtist = mostCommon(artists);
        if (albumArtist.isEmpty()) albumArtist = "Local Folder";

        JSONArray tracksArr = new JSONArray();
        for (JSONObject t : trackList) {
            if (t.optString("artist").isEmpty()) {
                try {
                    t.put("artist", albumArtist);
                } catch (Exception ignored) {
                }
            }
            tracksArr.put(t);
        }

        JSONObject obj = new JSONObject();
        try {
            obj.put("id", id);
            obj.put("title", albumTitle);
            obj.put("folderName", folderName);
            obj.put("artist", albumArtist);
            obj.put("trackCount", tracksArr.length());
            obj.put("duration", Math.round(totalSec));
            obj.put("hasCover", hasCover);
            obj.put("tracks", tracksArr);
        } catch (Exception ignored) {
        }
        return obj;
    }

    private boolean saveCoverFromUri(String albumId, Uri covUri) {
        try (InputStream is = context.getContentResolver().openInputStream(covUri)) {
            if (is == null) return false;
            Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp == null) return false;
            boolean ok = saveScaledBitmap(albumId, bmp);
            bmp.recycle();
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean saveCoverBytes(String albumId, byte[] raw) {
        try {
            Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            if (bmp == null) return false;
            boolean ok = saveScaledBitmap(albumId, bmp);
            bmp.recycle();
            return ok;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean saveScaledBitmap(String albumId, Bitmap bmp) {
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            int maxDim = 480;
            Bitmap scaled = bmp;
            if (w > maxDim || h > maxDim) {
                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                scaled = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
            }
            File out = new File(getCoverDir(), albumId + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(out)) {
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            }
            if (scaled != bmp) scaled.recycle();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void notifyListener() {
        ScanListener l = listener;
        if (l != null) {
            l.onLibraryUpdated(getStatus());
        }
    }

    private static boolean isAudioFile(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0) return false;
        return AUDIO_EXTS.contains(name.substring(dot).toLowerCase(Locale.ROOT));
    }

    private static String cleanFilenameTitle(String name) {
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        Matcher m = TRACK_PREFIX_RE.matcher(base);
        String stripped = m.replaceFirst("").trim();
        return stripped.isEmpty() ? base : stripped;
    }

    private static int parseLeadingInt(String s) {
        if (s == null) return 0;
        String digits = s.trim().split("/")[0].replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String mostCommon(List<String> items) {
        if (items.isEmpty()) return "";
        Map<String, Integer> counts = new HashMap<>();
        String best = "";
        int bestCount = 0;
        for (String item : items) {
            if (item == null || item.isEmpty()) continue;
            int c = counts.getOrDefault(item, 0) + 1;
            counts.put(item, c);
            if (c > bestCount) {
                bestCount = c;
                best = item;
            }
        }
        return best;
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private static String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] d = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                sb.append(String.format("%02x", d[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }

    private static JSONArray cloneArray(JSONArray src) {
        try {
            return new JSONArray(src.toString());
        } catch (Exception e) {
            return new JSONArray();
        }
    }
}
