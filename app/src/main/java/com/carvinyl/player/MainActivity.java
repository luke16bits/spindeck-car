package com.carvinyl.player;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int REQ_TREE = 1001;
    private static final int REQ_STORAGE = 1002;

    private WebView webView;
    private LocalLibraryManager libraryManager;
    private TidalService tidalService;
    private AudioManager audioManager;
    private final ExecutorService bgExecutor = Executors.newCachedThreadPool();
    private String sourceMode = "auto";
    private boolean pageLoaded = false;
    private boolean pendingPickTree = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUi();

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        libraryManager = new LocalLibraryManager(this);
        tidalService = new TidalService(this);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF0B0A09);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                pushCombinedState();
                pushLibraryState(libraryManager.getStatus());
                pushTidalStatus();
            }
        });

        webView.addJavascriptInterface(new Bridge(), "SpinDeckNative");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/web/index.html");
        handleIncomingOAuthIntent(getIntent());

        MediaBridgeService.setUiListener(ext -> runOnUiThread(this::pushCombinedState));
        LocalPlaybackService.setUiListener(loc -> runOnUiThread(this::pushCombinedState));
        libraryManager.setScanListener(status -> runOnUiThread(() -> pushLibraryState(status)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        MediaBridgeService.triggerRefresh();
        pushCombinedState();
    }

    @Override
    protected void onDestroy() {
        MediaBridgeService.setUiListener(null);
        LocalPlaybackService.setUiListener(null);
        libraryManager.setScanListener(null);
        bgExecutor.shutdownNow();
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }

    private void pushCombinedState() {
        if (!pageLoaded || webView == null) return;
        JSONObject payload = buildCombinedState();
        String js = "window.__onSpinDeckState && window.__onSpinDeckState(" + payload.toString() + ");";
        webView.evaluateJavascript(js, null);
    }

    private void pushLibraryState(JSONObject status) {
        if (!pageLoaded || webView == null) return;
        String js = "window.__onSpinDeckLibrary && window.__onSpinDeckLibrary(" + status.toString() + ");";
        webView.evaluateJavascript(js, null);
    }

    private void pushTidalStatus() {
        if (!pageLoaded || webView == null) return;
        JSONObject status = tidalService.getAccountStatus();
        String js = "window.__onSpinDeckTidalStatus && window.__onSpinDeckTidalStatus(" + status.toString() + ");";
        webView.evaluateJavascript(js, null);
    }

    private JSONObject buildCombinedState() {
        JSONObject ext = MediaBridgeService.getSnapshot(this);
        JSONObject loc = LocalPlaybackService.getSnapshot();

        boolean extActive = ext.optBoolean("active", false);
        boolean locActive = loc.optBoolean("active", false);
        boolean extPlaying = ext.optBoolean("isPlaying", false);
        boolean locPlaying = loc.optBoolean("isPlaying", false);

        String activeKind = "none";
        JSONObject activeData = null;

        if ("local".equals(sourceMode)) {
            if (locActive) {
                activeKind = "local";
                activeData = loc;
            }
        } else if ("external".equals(sourceMode)) {
            if (extActive) {
                activeKind = "external";
                activeData = ext;
            }
        } else {
            if (locPlaying) {
                activeKind = "local";
                activeData = loc;
            } else if (extPlaying) {
                activeKind = "external";
                activeData = ext;
            } else if (locActive) {
                activeKind = "local";
                activeData = loc;
            } else if (extActive) {
                activeKind = "external";
                activeData = ext;
            }
        }

        JSONObject root = new JSONObject();
        try {
            root.put("mode", sourceMode);
            root.put("hasNotificationPermission", ext.optBoolean("hasPermission", false));
            root.put("activeKind", activeKind);
            root.put("track", activeData != null ? activeData : JSONObject.NULL);
            root.put("volume", readVolumePct());
            root.put("pitch", LocalPlaybackService.getPitchFactor());
            root.put("externalAvailable", extActive);
            root.put("externalName", ext.optString("sourceName", ""));
        } catch (Exception ignored) {
        }
        return root;
    }

    private int readVolumePct() {
        if (audioManager == null) return 80;
        int cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (max <= 0) return 80;
        return Math.round((cur * 100.0f) / max);
    }

    private void writeVolumePct(int pct) {
        if (audioManager == null) return;
        int clamped = Math.max(0, Math.min(100, pct));
        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int target = Math.round((clamped / 100.0f) * max);
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0);
        pushCombinedState();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingOAuthIntent(intent);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY || code == KeyEvent.KEYCODE_MEDIA_PAUSE) {
                new Bridge().playPause();
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_NEXT) {
                new Bridge().next();
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                new Bridge().prev();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (pageLoaded && webView != null) {
            webView.evaluateJavascript("window.__onSpinDeckBack && window.__onSpinDeckBack();", null);
            return;
        }
        super.onBackPressed();
    }

    private void handleIncomingOAuthIntent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        String url = intent.getData().toString();
        if (url.startsWith(TidalService.REDIRECT_URI)) {
            handleTidalCallback(url);
        }
    }

    private void showTidalLoginBrowser() {
        String authUrl = tidalService.beginPkceUrl();
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(authUrl));
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(browserIntent);
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (pageLoaded && webView != null) {
                    webView.evaluateJavascript("window.__onSpinDeckTidalAuth && window.__onSpinDeckTidalAuth({ok:false,error:'Nenhum navegador encontrado para abrir o login.'});", null);
                }
            });
        }
    }

    private void handleTidalCallback(String url) {
        bgExecutor.execute(() -> {
            JSONObject res = new JSONObject();
            try {
                tidalService.completePkce(url);
                res.put("ok", true);
            } catch (Exception e) {
                try {
                    res.put("ok", false);
                    res.put("error", e.getMessage() != null ? e.getMessage() : "Erro no login TIDAL");
                } catch (Exception ignored) {
                }
            }
            runOnUiThread(() -> {
                pushTidalStatus();
                if (pageLoaded && webView != null) {
                    webView.evaluateJavascript("window.__onSpinDeckTidalAuth && window.__onSpinDeckTidalAuth(" + res.toString() + ");", null);
                }
            });
        });
    }

    private void launchFolderPicker() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            pendingPickTree = true;
            requestPermissions(new String[]{perm}, REQ_STORAGE);
            return;
        }
        openSafTreePicker();
    }

    private void openSafTreePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_TREE);
        } catch (ActivityNotFoundException e) {
            requestStorageAndScanDefault();
        }
    }

    private void requestStorageAndScanDefault() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED) {
            libraryManager.scanDefaultSdMusicAsync();
        } else {
            pendingPickTree = false;
            requestPermissions(new String[]{perm}, REQ_STORAGE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_TREE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {
            }
            String label = extractTreeLabel(uri);
            libraryManager.setMasterTreeUri(uri, label);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE) {
            if (pendingPickTree) {
                pendingPickTree = false;
                openSafTreePicker();
            } else if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                libraryManager.scanDefaultSdMusicAsync();
            }
        }
    }

    private String extractTreeLabel(Uri treeUri) {
        try {
            Uri docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri));
            try (Cursor c = getContentResolver().query(docUri, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    String name = c.getString(0);
                    if (name != null && !name.isEmpty()) return name;
                }
            }
        } catch (Exception ignored) {
        }
        String last = treeUri.getLastPathSegment();
        return last != null ? last : "SD Music";
    }

    private class Bridge {
        @JavascriptInterface
        public String getState() {
            return buildCombinedState().toString();
        }

        @JavascriptInterface
        public String getLibrary() {
            return libraryManager.getStatus().toString();
        }

        @JavascriptInterface
        public String getTidalStatus() {
            return tidalService.getAccountStatus().toString();
        }

        @JavascriptInterface
        public void loginTidal() {
            runOnUiThread(() -> showTidalLoginBrowser());
        }

        @JavascriptInterface
        public void logoutTidal() {
            tidalService.signOut();
            runOnUiThread(() -> pushTidalStatus());
        }

        @JavascriptInterface
        public void fetchTidal(String reqId, String action, String arg1, String arg2) {
            bgExecutor.execute(() -> {
                JSONObject out = new JSONObject();
                try {
                    JSONObject data;
                    if ("favorites".equals(action)) data = tidalService.getFavorites();
                    else if ("albums".equals(action)) data = tidalService.getAlbums();
                    else if ("playlists".equals(action)) data = tidalService.getPlaylists();
                    else if ("collection".equals(action)) data = tidalService.getCollectionTracks(arg1, arg2);
                    else if ("search".equals(action)) data = tidalService.search(arg1);
                    else data = new JSONObject();
                    out.put("ok", true);
                    out.put("data", data);
                } catch (Exception e) {
                    try {
                        out.put("ok", false);
                        out.put("error", e.getMessage() != null ? e.getMessage() : "Erro ao consultar TIDAL");
                    } catch (Exception ignored) {
                    }
                }
                runOnUiThread(() -> {
                    if (pageLoaded && webView != null) {
                        webView.evaluateJavascript(
                                "window.__onSpinDeckTidalData && window.__onSpinDeckTidalData(" +
                                        JSONObject.quote(reqId) + "," + out.toString() + ");",
                                null
                        );
                    }
                });
            });
        }

        @JavascriptInterface
        public void playTidalQueue(String tracksJson, int startIndex, String albumTitle) {
            playTidalQueueAt(tracksJson, startIndex, 0.0, albumTitle);
        }

        @JavascriptInterface
        public void playTidalQueueAt(String tracksJson, int startIndex, double seekSeconds, String albumTitle) {
            try {
                JSONArray tracks = new JSONArray(tracksJson);
                JSONObject album = new JSONObject();
                album.put("id", "tidal-queue");
                album.put("title", albumTitle != null && !albumTitle.isEmpty() ? albumTitle : "TIDAL");
                album.put("artist", "TIDAL");
                album.put("tracks", tracks);
                sourceMode = "auto";
                long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
                runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, startIndex, seekMs, "", "TIDAL"));
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public String getAlbumCover(String albumId) {
            return libraryManager.getCoverDataUrl(albumId);
        }

        @JavascriptInterface
        public void playPause() {
            JSONObject st = buildCombinedState();
            String kind = st.optString("activeKind");
            if ("local".equals(kind)) {
                LocalPlaybackService.control("playPause", 0);
            } else if ("external".equals(kind)) {
                MediaBridgeService.sendCommand("playPause", 0);
            }
        }

        @JavascriptInterface
        public void next() {
            JSONObject st = buildCombinedState();
            String kind = st.optString("activeKind");
            if ("local".equals(kind)) {
                LocalPlaybackService.control("next", 0);
            } else if ("external".equals(kind)) {
                MediaBridgeService.sendCommand("next", 0);
            }
        }

        @JavascriptInterface
        public void prev() {
            JSONObject st = buildCombinedState();
            String kind = st.optString("activeKind");
            if ("local".equals(kind)) {
                LocalPlaybackService.control("prev", 0);
            } else if ("external".equals(kind)) {
                MediaBridgeService.sendCommand("prev", 0);
            }
        }

        @JavascriptInterface
        public void seek(double seconds) {
            JSONObject st = buildCombinedState();
            String kind = st.optString("activeKind");
            if ("local".equals(kind)) {
                LocalPlaybackService.control("seek", seconds);
            } else if ("external".equals(kind)) {
                MediaBridgeService.sendCommand("seek", seconds);
            }
        }

        @JavascriptInterface
        public void setPitch(double speed) {
            LocalPlaybackService.setPitch((float) speed);
        }

        @JavascriptInterface
        public void setVolume(int pct) {
            runOnUiThread(() -> writeVolumePct(pct));
        }

        @JavascriptInterface
        public void openNotificationSettings() {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void pickMasterFolder() {
            runOnUiThread(() -> launchFolderPicker());
        }

        @JavascriptInterface
        public void scanDefaultMusic() {
            runOnUiThread(() -> requestStorageAndScanDefault());
        }

        @JavascriptInterface
        public void rescanLibrary() {
            libraryManager.scanAsync();
        }

        @JavascriptInterface
        public void playLocalAlbum(String albumId, int trackIndex) {
            playLocalAlbumAt(albumId, trackIndex, 0.0);
        }

        @JavascriptInterface
        public void playLocalAlbumAt(String albumId, int trackIndex, double seekSeconds) {
            JSONObject album = libraryManager.findAlbum(albumId);
            if (album == null) return;
            sourceMode = "auto";
            String cover = libraryManager.getCoverDataUrl(albumId);
            long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
            runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, trackIndex, seekMs, cover, "Local SD"));
        }

        @JavascriptInterface
        public void playNextAlbum(String currentAlbumId) {
            JSONObject nextAlb = libraryManager.findNextAlbum(currentAlbumId);
            if (nextAlb == null) return;
            sourceMode = "auto";
            String nextId = nextAlb.optString("id");
            String cover = libraryManager.getCoverDataUrl(nextId);
            runOnUiThread(() -> LocalPlaybackService.playAlbum(MainActivity.this, nextAlb, 0, cover, "Local SD"));
        }

        @JavascriptInterface
        public void setAutoAdvanceAlbum(boolean enabled) {
            LocalPlaybackService.setAutoAdvanceAlbum(enabled);
        }

        @JavascriptInterface
        public String getAppVersion() {
            return UpdateChecker.getAppVersion(MainActivity.this);
        }

        @JavascriptInterface
        public void checkForUpdates() {
            bgExecutor.execute(() -> {
                JSONObject res = UpdateChecker.checkLatest(MainActivity.this);
                runOnUiThread(() -> {
                    if (pageLoaded && webView != null) {
                        webView.evaluateJavascript(
                                "window.__onSpinDeckUpdateStatus && window.__onSpinDeckUpdateStatus(" + res.toString() + ");",
                                null
                        );
                    }
                });
            });
        }

        @JavascriptInterface
        public void downloadAndInstallUpdate(String downloadUrl) {
            bgExecutor.execute(() -> {
                JSONObject out = new JSONObject();
                try {
                    java.io.File apk = UpdateChecker.downloadApk(MainActivity.this, downloadUrl, pct -> runOnUiThread(() -> {
                        if (pageLoaded && webView != null) {
                            webView.evaluateJavascript("window.__onSpinDeckUpdateProgress && window.__onSpinDeckUpdateProgress(" + pct + ");", null);
                        }
                    }));
                    boolean launched = UpdateChecker.launchInstaller(MainActivity.this, apk);
                    out.put("ok", true);
                    out.put("needsPermission", !launched);
                } catch (Exception e) {
                    try {
                        out.put("ok", false);
                        out.put("error", e.getMessage() != null ? e.getMessage() : "Falha ao baixar APK");
                    } catch (Exception ignored) {
                    }
                }
                runOnUiThread(() -> {
                    if (pageLoaded && webView != null) {
                        webView.evaluateJavascript("window.__onSpinDeckUpdateInstall && window.__onSpinDeckUpdateInstall(" + out.toString() + ");", null);
                    }
                });
            });
        }

        @JavascriptInterface
        public void switchToExternal() {
            sourceMode = "external";
            LocalPlaybackService.control("stop", 0);
            runOnUiThread(() -> pushCombinedState());
        }

        @JavascriptInterface
        public void setSourceMode(String mode) {
            if ("auto".equals(mode) || "external".equals(mode) || "local".equals(mode)) {
                sourceMode = mode;
                runOnUiThread(() -> pushCombinedState());
            }
        }

        @JavascriptInterface
        public boolean launchPlayerApp(String which) {
            String[] candidates;
            if ("opentune".equals(which)) {
                candidates = new String[]{"io.github.yyan115.opentune", "io.github.yyan115.opentune.debug"};
            } else if ("spotify".equals(which)) {
                candidates = new String[]{"com.spotify.music"};
            } else {
                candidates = new String[]{"com.aspiro.tidal", "io.github.yyan115.opentune", "io.github.yyan115.opentune.debug"};
            }
            PackageManager pm = getPackageManager();
            for (String pkg : candidates) {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                    return true;
                }
            }
            return false;
        }
    }
}
