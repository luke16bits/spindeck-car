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
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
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
    private WebView ytmWebPlayer;
    private volatile int activeYtmGen = 0;
    private volatile String activeYtmVideoId = "";
    private volatile long pendingYtmSeekMs = 0L;
    private volatile float pendingYtmPitch = 1.0f;
    private volatile boolean ytmPageReady = false;
    private LocalLibraryManager libraryManager;
    private TidalService tidalService;
    private YouTubeMusicService ytmService;
    private SpotifyService spotifyService;
    private AudioManager audioManager;
    private final ExecutorService bgExecutor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable dpadLongPressRunnable = null;
    private boolean dpadLongPressFired = false;
    private boolean pageLoaded = false;
    private boolean pendingPickTree = false;
    private RemoteControlServer remoteServer;
    private volatile JSONArray remoteShelfCache = new JSONArray();
    private volatile int remoteDimmerPct = 10;
    private volatile String remoteViewMode = "studio";
    private volatile String remoteActiveSide = "A";
    private volatile boolean remoteFocusMode = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUi();

        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        AmbientAudioEngine.initFromPrefs(this);
        libraryManager = new LocalLibraryManager(this);
        tidalService = new TidalService(this);
        ytmService = new YouTubeMusicService(this);
        spotifyService = new SpotifyService(this);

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
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                pushCombinedState();
                pushTidalStatus();
                pushYtmStatus();
                pushSpotifyStatus();
            }
        });

        webView.addJavascriptInterface(new Bridge(), "SpinDeckNative");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/web/index.html");
        handleIncomingOAuthIntent(getIntent());
        remoteServer = new RemoteControlServer(this, createRemoteHost());
        if (getSharedPreferences("spindeck_remote", MODE_PRIVATE).getBoolean("enabled", false)) {
            remoteServer.start();
        }

        LocalPlaybackService.setUiListener(loc -> runOnUiThread(this::pushCombinedState));
        libraryManager.setScanListener(status -> runOnUiThread(() -> pushLibraryState(status)));
        LocalPlaybackService.setYtmWebBridge(new LocalPlaybackService.YtmWebBridge() {
            @Override
            public void load(int gen, String videoId, long seekMs, float pitch) {
                mainHandler.post(() -> loadYtmInWebPlayer(gen, videoId, seekMs, pitch));
            }
            @Override
            public void play() {
                mainHandler.post(() -> evalYtmJs("window.__sdPaused=false;var v=document.querySelector('video');if(v){v.muted=false;v.play().catch(function(){});}"));
            }
            @Override
            public void pause() {
                mainHandler.post(() -> evalYtmJs("window.__sdPaused=true;var v=document.querySelector('video');if(v){v.muted=true;v.pause();}"));
            }
            @Override
            public void seekTo(long ms) {
                mainHandler.post(() -> evalYtmJs("var v=document.querySelector('video');if(v&&isFinite(v.duration))v.currentTime=" + (ms / 1000.0) + ";"));
            }
            @Override
            public void setPitch(float pitch) {
                pendingYtmPitch = pitch;
                mainHandler.post(() -> evalYtmJs("var v=document.querySelector('video');if(v){v.preservesPitch=false;v.playbackRate=" + pitch + ";}"));
            }
            @Override
            public void stop() {
                activeYtmGen = 0;
                ytmPageReady = false;
                mainHandler.post(() -> {
                    if (ytmWebPlayer != null) {
                        ytmWebPlayer.evaluateJavascript("if(window.__sdTimer){clearInterval(window.__sdTimer);window.__sdTimer=null;}", null);
                        ytmWebPlayer.stopLoading();
                        ytmWebPlayer.loadUrl("about:blank");
                    }
                });
            }
        });
    }

    private void evalYtmJs(String js) {
        if (ytmWebPlayer != null) ytmWebPlayer.evaluateJavascript("(function(){" + js + "})();", null);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void loadYtmInWebPlayer(int gen, String videoId, long seekMs, float pitch) {
        activeYtmGen = gen;
        activeYtmVideoId = videoId;
        pendingYtmSeekMs = seekMs;
        pendingYtmPitch = pitch;
        if (ytmWebPlayer == null) {
            ytmWebPlayer = new WebView(this);
            WebSettings ws = ytmWebPlayer.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setMediaPlaybackRequiresUserGesture(false);
            ytmWebPlayer.setAlpha(0.01f);
            ytmWebPlayer.setFocusable(false);
            ytmWebPlayer.setClickable(false);
            ytmWebPlayer.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onTick(int tGen, long posMs, long durMs, boolean playing, boolean ended) {
                    LocalPlaybackService.reportYtmWebTick(tGen, posMs, durMs, playing, ended);
                }
            }, "SpinDeckYtmTick");
            if (getWindow().getDecorView() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) getWindow().getDecorView()).addView(
                        ytmWebPlayer, 0, new android.view.ViewGroup.LayoutParams(320, 180));
            }
            ytmWebPlayer.setWebViewClient(new WebViewClient() {
                @Override
                public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                    String u = request.getUrl().toString();
                    String low = u.toLowerCase(java.util.Locale.US);
                    if (low.contains("doubleclick.net") || low.contains("googleadservices.com") || low.contains("/pagead/")
                            || low.contains("ytimg.com/") || low.contains("ggpht.com/") || low.contains("googleusercontent.com/")
                            || low.endsWith(".woff2") || low.endsWith(".woff") || low.endsWith(".ttf")
                            || low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg")
                            || low.endsWith(".webp") || low.endsWith(".gif") || low.endsWith(".svg") || low.endsWith(".ico")) {
                        return new WebResourceResponse("text/plain", "utf-8", new java.io.ByteArrayInputStream(new byte[0]));
                    }
                    return super.shouldInterceptRequest(view, request);
                }

                @Override
                public void onPageFinished(WebView view, String url) {
                    if (activeYtmGen == 0 || url == null || !url.contains("youtube.com/watch")) return;
                    ytmPageReady = true;
                    attachYtmControllerJs(view, activeYtmGen, activeYtmVideoId, pendingYtmSeekMs, pendingYtmPitch, false);
                }
            });
        }
        if (ytmPageReady) {
            attachYtmControllerJs(ytmWebPlayer, gen, videoId, seekMs, pitch, true);
        } else {
            ytmWebPlayer.stopLoading();
            ytmWebPlayer.loadUrl("https://music.youtube.com/watch?v=" + android.net.Uri.encode(videoId));
        }
    }

    private void attachYtmControllerJs(WebView view, int curGen, String videoId, long seekMs, float curPitch, boolean useLoadVideoById) {
        String expectedVid = videoId.replace("'", "");
        double seekSec = seekMs / 1000.0;
        String switchCode = useLoadVideoById
                ? "var mp0=document.querySelector('#movie_player');" +
                  "if(mp0&&typeof mp0.loadVideoById==='function'){mp0.loadVideoById({videoId:'" + expectedVid + "',startSeconds:" + seekSec + "});}else{window.location.href='https://music.youtube.com/watch?v=" + expectedVid + "';return;}"
                : "";
        String script =
                "(function(){" +
                "if(window.__sdTimer)clearInterval(window.__sdTimer);" +
                "window.__sdPaused=false;" +
                switchCode +
                "var seekDone=" + (useLoadVideoById ? "true" : "false") + ",lastEnded=false,adWasShowing=false,sawExpected=false,expId='" + expectedVid + "';" +
                "window.__sdTimer=setInterval(function(){" +
                "var v=document.querySelector('video');" +
                "var mp=document.querySelector('#movie_player,.html5-video-player');" +
                "var isAd=!!(mp&&(mp.classList.contains('ad-showing')||mp.classList.contains('ad-interrupting')));" +
                "var skip=document.querySelector('.ytp-ad-skip-button,.ytp-skip-ad-button,.ytp-ad-skip-button-modern');if(skip)skip.click();" +
                "if(!v)return;" +
                "var vd=(mp&&typeof mp.getVideoData==='function')?mp.getVideoData():null;" +
                "var curVid=(vd&&vd.video_id)?vd.video_id:'';" +
                "if(curVid===expId)sawExpected=true;" +
                "if(!isAd&&sawExpected&&curVid&&curVid!==expId){v.muted=true;v.pause();if(!lastEnded){lastEnded=true;SpinDeckYtmTick.onTick(" + curGen + ",0,0,false,true);}return;}" +
                "if(window.__sdPaused){v.muted=true;if(!v.paused)v.pause();SpinDeckYtmTick.onTick(" + curGen + ",Math.round((v.currentTime||0)*1000),isFinite(v.duration)?Math.round(v.duration*1000):0,false,false);return;}" +
                "if(isAd){adWasShowing=true;v.muted=true;try{v.playbackRate=16.0;}catch(e){}if(isFinite(v.duration)&&v.duration>0.2){try{if(v.currentTime<v.duration-0.15)v.currentTime=v.duration-0.05;if(v.paused)v.play().catch(function(){});}catch(e){}}return;}" +
                "if(adWasShowing){adWasShowing=false;v.muted=false;if(v.paused)v.play().catch(function(){});return;}" +
                "v.muted=false;v.preservesPitch=false;if(Math.abs(v.playbackRate-" + curPitch + ")>0.005)v.playbackRate=" + curPitch + ";" +
                "if(!seekDone && " + seekSec + ">1 && v.readyState>=1 && isFinite(v.duration)){v.currentTime=" + seekSec + ";seekDone=true;}" +
                "var dur=isFinite(v.duration)?Math.round(v.duration*1000):0;" +
                "var pos=isFinite(v.currentTime)?Math.round(v.currentTime*1000):0;" +
                "if(!lastEnded && (v.ended || (dur>5000 && pos>=dur-450))){v.muted=true;v.pause();lastEnded=true;SpinDeckYtmTick.onTick(" + curGen + ",dur,dur,false,true);return;}" +
                "if(v.paused && !v.ended && !lastEnded){v.play().catch(function(){});}" +
                "if(!lastEnded)SpinDeckYtmTick.onTick(" + curGen + ",pos,dur,!v.paused,false);" +
                "},200);})();";
        view.evaluateJavascript(script, null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        pushCombinedState();
    }

    @Override
    protected void onPause() {
        LocalPlaybackService.flushResumeState();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        LocalPlaybackService.setUiListener(null);
        libraryManager.setScanListener(null);
        LocalPlaybackService.setYtmWebBridge(null);
        if (remoteServer != null) {
            remoteServer.stop();
        }
        if (ytmWebPlayer != null) {
            ytmWebPlayer.destroy();
            ytmWebPlayer = null;
        }
        bgExecutor.shutdownNow();
        if (webView != null) {
            webView.destroy();
        }
        if (isFinishing() && !LocalPlaybackService.isServicePlaying()) {
            AmbientAudioEngine.releaseAll();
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

    private void pushYtmStatus() {
        if (!pageLoaded || webView == null) return;
        JSONObject status = ytmService.getAccountStatus();
        String js = "window.__onSpinDeckYtmStatus && window.__onSpinDeckYtmStatus(" + status.toString() + ");";
        webView.evaluateJavascript(js, null);
    }

    private void pushSpotifyStatus() {
        if (!pageLoaded || webView == null) return;
        JSONObject status = spotifyService.getAccountStatus();
        String js = "window.__onSpinDeckSpotifyStatus && window.__onSpinDeckSpotifyStatus(" + status.toString() + ");";
        webView.evaluateJavascript(js, null);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void showYtmLoginDialog() {
        final android.app.AlertDialog[] dialogRef = new android.app.AlertDialog[1];
        WebView authWeb = new WebView(this);
        WebSettings ws = authWeb.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(authWeb, true);
        authWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null && url.startsWith("https://music.youtube.com")) {
                    String cookies = CookieManager.getInstance().getCookie("https://music.youtube.com");
                    if (cookies != null && (cookies.contains("SAPISID=") || cookies.contains("__Secure-3PAPISID="))) {
                        ytmService.saveCookies(cookies);
                        pushYtmStatus();
                        if (webView != null) {
                            webView.evaluateJavascript("window.__onSpinDeckYtmAuth && window.__onSpinDeckYtmAuth({ok:true});", null);
                        }
                        if (dialogRef[0] != null) dialogRef[0].dismiss();
                    }
                }
            }
        });
        authWeb.loadUrl("https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com/");
        dialogRef[0] = new android.app.AlertDialog.Builder(this)
                .setTitle("Conectar YouTube Music")
                .setView(authWeb)
                .setNegativeButton("Cancelar", (d, w) -> d.dismiss())
                .create();
        dialogRef[0].show();
        if (dialogRef[0].getWindow() != null) {
            dialogRef[0].getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialogRef[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private JSONObject buildCombinedState() {
        JSONObject loc = LocalPlaybackService.getSnapshot(this);
        boolean locActive = loc.optBoolean("active", false);

        JSONObject root = new JSONObject();
        try {
            root.put("mode", "local");
            root.put("activeKind", locActive ? "local" : "none");
            root.put("track", locActive ? loc : JSONObject.NULL);
            root.put("volume", readVolumePct());
            root.put("pitch", LocalPlaybackService.getPitchFactor());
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
        int code = event.getKeyCode();
        int action = event.getAction();
        if (action == KeyEvent.ACTION_DOWN) {
            if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY || code == KeyEvent.KEYCODE_MEDIA_PAUSE) {
                new Bridge().playPause();
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_NEXT) {
                new Bridge().next();
                return true;
            } else if (code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                new Bridge().prev();
                return true;
            } else if (code == KeyEvent.KEYCODE_MENU) {
                if (event.getRepeatCount() == 0 && pageLoaded && webView != null) {
                    webView.evaluateJavascript("window.__onSpinDeckMenuKey && window.__onSpinDeckMenuKey();", null);
                }
                return true;
            } else if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
                if (event.getRepeatCount() == 0) {
                    dpadLongPressFired = false;
                    if (dpadLongPressRunnable != null) mainHandler.removeCallbacks(dpadLongPressRunnable);
                    dpadLongPressRunnable = () -> {
                        dpadLongPressFired = true;
                        if (pageLoaded && webView != null) {
                            webView.evaluateJavascript("window.__onSpinDeckMenuKey && window.__onSpinDeckMenuKey();", val -> {
                                if (val == null || !val.contains("opened")) {
                                    dpadLongPressFired = false;
                                }
                            });
                        }
                    };
                    mainHandler.postDelayed(dpadLongPressRunnable, 480L);
                }
                if (dpadLongPressFired) return true;
            }
        } else if (action == KeyEvent.ACTION_UP) {
            if (code == KeyEvent.KEYCODE_MENU) return true;
            if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER) {
                if (dpadLongPressRunnable != null) {
                    mainHandler.removeCallbacks(dpadLongPressRunnable);
                    dpadLongPressRunnable = null;
                }
                if (dpadLongPressFired) {
                    dpadLongPressFired = false;
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (pageLoaded && webView != null) {
            webView.evaluateJavascript("window.__onSpinDeckBack ? window.__onSpinDeckBack() : 'exit';", value -> {
                if (value == null || !value.contains("handled")) {
                    exitAppFromBack();
                }
            });
            return;
        }
        exitAppFromBack();
    }

    private void exitAppFromBack() {
        LocalPlaybackService.flushResumeState();
        finish();
    }

    private void handleIncomingOAuthIntent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        String url = intent.getData().toString();
        if (url.startsWith(TidalService.REDIRECT_URI)) {
            handleTidalCallback(url);
        } else if (url.startsWith(SpotifyService.REDIRECT_URI)) {
            handleSpotifyCallback(url);
        }
    }

    private RemoteControlServer.Host createRemoteHost() {
        return new RemoteControlServer.Host() {
            @Override
            public JSONObject getRemoteStatusSnapshot() {
                JSONObject snap = LocalPlaybackService.getSnapshot(MainActivity.this);
                try {
                    snap.put("volume", readVolumePct());
                    snap.put("dimmerPct", remoteDimmerPct);
                    snap.put("viewMode", remoteViewMode);
                    snap.put("activeSide", remoteActiveSide);
                    snap.put("focusMode", remoteFocusMode);
                    snap.put("tidalConnected", tidalService.getAccountStatus().optBoolean("signedIn", false));
                    JSONObject ytmSt = ytmService.getAccountStatus();
                    snap.put("ytmConnected", ytmSt.optBoolean("enabled", false) || ytmSt.optBoolean("signedIn", false));
                    snap.put("spotifyConnected", spotifyService.getAccountStatus().optBoolean("signedIn", false));
                } catch (Exception ignored) {
                }
                return snap;
            }

            @Override
            public JSONObject getLocalLibraryJson() {
                return libraryManager.getStatus();
            }

            @Override
            public JSONArray getSavedShelfArray() {
                return remoteShelfCache != null ? remoteShelfCache : new JSONArray();
            }

            @Override
            public String getLocalCoverDataUrl(String albumId) {
                return libraryManager.getCoverDataUrl(albumId);
            }

            @Override
            public JSONObject querySource(String source, String action, String arg1, String arg2) throws Exception {
                if ("tidal".equals(source)) {
                    if ("favorites".equals(action)) return tidalService.getFavorites();
                    if ("albums".equals(action)) return tidalService.getAlbums();
                    if ("playlists".equals(action)) return tidalService.getPlaylists();
                    if ("artists".equals(action)) return tidalService.getFavoriteArtists();
                    if ("artist_albums".equals(action)) return tidalService.getArtistPage(arg1, arg2);
                    if ("collection".equals(action)) return tidalService.getCollectionTracks(arg1, arg2);
                    if ("search".equals(action)) return tidalService.search(arg1);
                } else if ("ytm".equals(source)) {
                    if ("favorites".equals(action)) return ytmService.getFavorites();
                    if ("albums".equals(action)) return ytmService.getAlbums();
                    if ("playlists".equals(action)) return ytmService.getPlaylists();
                    if ("artists".equals(action)) return ytmService.getFavoriteArtists();
                    if ("artist_albums".equals(action)) return ytmService.getArtistPage(arg1, arg2);
                    if ("collection".equals(action)) return ytmService.getCollectionTracks(arg1, arg2);
                    if ("search".equals(action)) return ytmService.search(arg1);
                } else if ("spotify".equals(source)) {
                    if ("favorites".equals(action)) return spotifyService.getFavorites();
                    if ("albums".equals(action)) return spotifyService.getAlbums();
                    if ("playlists".equals(action)) return spotifyService.getPlaylists();
                    if ("artists".equals(action)) return spotifyService.getFavoriteArtists();
                    if ("artist_albums".equals(action)) return spotifyService.getArtistPage(arg1, arg2);
                    if ("collection".equals(action)) return spotifyService.getCollectionTracks(arg1, arg2, "");
                    if ("search".equals(action)) return spotifyService.search(arg1);
                }
                return new JSONObject();
            }

            @Override
            public void handleRemoteControl(JSONObject body) {
                String action = body.optString("action", "");
                switch (action) {
                    case "playPause":
                    case "next":
                    case "prev":
                        LocalPlaybackService.control(MainActivity.this, action, 0);
                        break;
                    case "seek":
                    case "playIndex":
                        LocalPlaybackService.control(MainActivity.this, action, body.optDouble("value", 0));
                        break;
                    case "setPitch":
                        LocalPlaybackService.setPitch((float) body.optDouble("value", 1.0));
                        break;
                    case "setVolume":
                        runOnUiThread(() -> writeVolumePct(body.optInt("value", 80)));
                        break;
                    case "setDimmer": {
                        int d = Math.max(0, Math.min(75, body.optInt("value", 10)));
                        remoteDimmerPct = d;
                        runOnUiThread(() -> {
                            if (pageLoaded && webView != null) {
                                webView.evaluateJavascript("window.__remoteSetDimmer && window.__remoteSetDimmer(" + d + ");", null);
                            }
                        });
                        break;
                    }
                    case "toggleSide":
                        runOnUiThread(() -> {
                            if (pageLoaded && webView != null) {
                                webView.evaluateJavascript("window.__remoteToggleSide && window.__remoteToggleSide();", null);
                            }
                        });
                        break;
                    case "setViewMode": {
                        String m = body.optString("value", "studio");
                        runOnUiThread(() -> {
                            if (pageLoaded && webView != null) {
                                webView.evaluateJavascript("window.__remoteSetViewMode && window.__remoteSetViewMode(" + JSONObject.quote(m) + ");", null);
                            }
                        });
                        break;
                    }
                    case "toggleFocus":
                        runOnUiThread(() -> {
                            if (pageLoaded && webView != null) {
                                webView.evaluateJavascript("window.__remoteToggleFocus && window.__remoteToggleFocus();", null);
                            }
                        });
                        break;
                }
            }

            @Override
            public void playLocalAlbum(String albumId, int trackIndex) {
                JSONObject album = libraryManager.findAlbum(albumId);
                if (album == null) return;
                String cover = libraryManager.getCoverDataUrl(albumId);
                runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, trackIndex, 0L, cover, "Local SD"));
            }

            @Override
            public void playStreamingQueue(String source, JSONArray tracks, int startIndex, String albumTitle) {
                String label = "spotify".equals(source) ? "Spotify" : ("ytm".equals(source) ? "YT Music" : "TIDAL");
                String id = "spotify".equals(source) ? "spotify-queue" : ("ytm".equals(source) ? "ytm-queue" : "tidal-queue");
                String firstArtist = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("artist", label)
                        : label;
                String firstArt = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("coverUrl", tracks.optJSONObject(0).optString("artworkUrl", ""))
                        : "";
                try {
                    JSONObject album = new JSONObject();
                    album.put("id", id);
                    album.put("title", albumTitle != null && !albumTitle.isEmpty() ? albumTitle : label);
                    album.put("artist", firstArtist);
                    album.put("tracks", tracks);
                    runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, startIndex, 0L, firstArt, label));
                } catch (Exception ignored) {
                }
            }
        };
    }

    private JSONObject getRemoteStatusJson() {
        JSONObject obj = new JSONObject();
        try {
            boolean enabled = getSharedPreferences("spindeck_remote", MODE_PRIVATE).getBoolean("enabled", false);
            boolean running = remoteServer != null && remoteServer.isRunning();
            String ip = RemoteControlServer.getLocalIpAddress();
            obj.put("enabled", enabled);
            obj.put("running", running);
            obj.put("port", RemoteControlServer.PORT);
            obj.put("ip", ip);
            obj.put("url", !ip.isEmpty() ? ("http://" + ip + ":" + RemoteControlServer.PORT) : "");
            obj.put("error", remoteServer != null ? remoteServer.getLastError() : "");
        } catch (Exception ignored) {
        }
        return obj;
    }

    private void showSpotifyLoginBrowser() {
        String authUrl = spotifyService.beginPkceUrl();
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(authUrl));
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(browserIntent);
        } catch (Exception e) {
            runOnUiThread(() -> {
                if (pageLoaded && webView != null) {
                    webView.evaluateJavascript("window.__onSpinDeckSpotifyAuth && window.__onSpinDeckSpotifyAuth({ok:false,error:'Nenhum navegador encontrado para abrir o login.'});", null);
                }
            });
        }
    }

    private void handleSpotifyCallback(String url) {
        bgExecutor.execute(() -> {
            JSONObject res = new JSONObject();
            try {
                spotifyService.completePkce(url);
                res.put("ok", true);
            } catch (Exception e) {
                try {
                    res.put("ok", false);
                    res.put("error", e.getMessage() != null ? e.getMessage() : "Erro no login Spotify");
                } catch (Exception ignored) {
                }
            }
            runOnUiThread(() -> {
                pushSpotifyStatus();
                if (pageLoaded && webView != null) {
                    webView.evaluateJavascript("window.__onSpinDeckSpotifyAuth && window.__onSpinDeckSpotifyAuth(" + res.toString() + ");", null);
                }
            });
        });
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
                pushYtmStatus();
                pushSpotifyStatus();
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
                    else if ("artists".equals(action)) data = tidalService.getFavoriteArtists();
                    else if ("artist_albums".equals(action)) data = tidalService.getArtistPage(arg1, arg2);
                    else if ("toggle_fav_artist".equals(action)) data = tidalService.setFavoriteArtist(arg1, "1".equals(arg2));
                    else if ("toggle_fav_album".equals(action)) data = tidalService.setFavoriteAlbum(arg1, "1".equals(arg2));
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
                long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
                runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, startIndex, seekMs, "", "TIDAL"));
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public String getYtmStatus() {
            return ytmService.getAccountStatus().toString();
        }

        @JavascriptInterface
        public void setYtmGuest(boolean enabled) {
            ytmService.setEnabled(enabled);
            runOnUiThread(() -> pushYtmStatus());
        }

        @JavascriptInterface
        public void loginYtm() {
            runOnUiThread(() -> showYtmLoginDialog());
        }

        @JavascriptInterface
        public void logoutYtm() {
            CookieManager.getInstance().removeAllCookies(null);
            ytmService.signOut();
            runOnUiThread(() -> pushYtmStatus());
        }

        @JavascriptInterface
        public void fetchYtm(String reqId, String action, String arg1, String arg2) {
            bgExecutor.execute(() -> {
                JSONObject data = null;
                String err = null;
                try {
                    if ("favorites".equals(action)) data = ytmService.getFavorites();
                    else if ("albums".equals(action)) data = ytmService.getAlbums();
                    else if ("playlists".equals(action)) data = ytmService.getPlaylists();
                    else if ("artists".equals(action)) data = ytmService.getFavoriteArtists();
                    else if ("artist_albums".equals(action)) data = ytmService.getArtistPage(arg1, arg2);
                    else if ("collection".equals(action)) data = ytmService.getCollectionTracks(arg1, arg2);
                    else if ("search".equals(action)) data = ytmService.search(arg1);
                } catch (Exception e) {
                    err = e.getMessage() != null ? e.getMessage() : "Erro no YouTube Music";
                }
                final String payload = data != null ? data.toString() : "null";
                final String finalErr = err;
                runOnUiThread(() -> {
                    if (webView != null) {
                        String arg = finalErr == null ? payload : JSONObject.quote(finalErr);
                        webView.evaluateJavascript(
                                "window.__onSpinDeckYtmData && window.__onSpinDeckYtmData(" +
                                        JSONObject.quote(reqId) + "," + (finalErr == null) + "," + arg + ");",
                                null
                        );
                    }
                });
            });
        }

        @JavascriptInterface
        public void playYtmQueue(String tracksJson, int startIndex, String albumTitle) {
            playYtmQueueAt(tracksJson, startIndex, 0.0, albumTitle);
        }

        @JavascriptInterface
        public void playYtmQueueAt(String tracksJson, int startIndex, double seekSeconds, String albumTitle) {
            try {
                JSONArray tracks = new JSONArray(tracksJson);
                String firstArtist = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("artist", "YouTube Music")
                        : "YouTube Music";
                JSONObject album = new JSONObject();
                album.put("id", "ytm-queue");
                album.put("title", albumTitle != null && !albumTitle.isEmpty() ? albumTitle : "YT Music");
                album.put("artist", firstArtist);
                album.put("tracks", tracks);
                String firstArt = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("coverUrl", tracks.optJSONObject(0).optString("artworkUrl", ""))
                        : "";
                long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
                runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, startIndex, seekMs, firstArt, "YT Music"));
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public String getSpotifyStatus() {
            return spotifyService.getAccountStatus().toString();
        }

        @JavascriptInterface
        public void loginSpotify() {
            runOnUiThread(() -> showSpotifyLoginBrowser());
        }

        @JavascriptInterface
        public void logoutSpotify() {
            spotifyService.signOut();
            runOnUiThread(() -> pushSpotifyStatus());
        }

        @JavascriptInterface
        public void fetchSpotify(String reqId, String action, String arg1, String arg2) {
            bgExecutor.execute(() -> {
                JSONObject data = null;
                String err = null;
                try {
                    if ("favorites".equals(action)) data = spotifyService.getFavorites();
                    else if ("albums".equals(action)) data = spotifyService.getAlbums();
                    else if ("playlists".equals(action)) data = spotifyService.getPlaylists();
                    else if ("artists".equals(action)) data = spotifyService.getFavoriteArtists();
                    else if ("artist_albums".equals(action)) data = spotifyService.getArtistPage(arg1, arg2);
                    else if ("collection".equals(action)) data = spotifyService.getCollectionTracks(arg1, arg2, "");
                    else if ("search".equals(action)) data = spotifyService.search(arg1);
                } catch (Exception e) {
                    err = e.getMessage() != null ? e.getMessage() : "Erro no Spotify";
                }
                final String payload = data != null ? data.toString() : "null";
                final String finalErr = err;
                runOnUiThread(() -> {
                    if (webView != null) {
                        String arg = finalErr == null ? payload : JSONObject.quote(finalErr);
                        webView.evaluateJavascript(
                                "window.__onSpinDeckSpotifyData && window.__onSpinDeckSpotifyData(" +
                                        JSONObject.quote(reqId) + "," + (finalErr == null) + "," + arg + ");",
                                null
                        );
                    }
                });
            });
        }

        @JavascriptInterface
        public void playSpotifyQueue(String tracksJson, int startIndex, String albumTitle) {
            playSpotifyQueueAt(tracksJson, startIndex, 0.0, albumTitle);
        }

        @JavascriptInterface
        public void playSpotifyQueueAt(String tracksJson, int startIndex, double seekSeconds, String albumTitle) {
            try {
                JSONArray tracks = new JSONArray(tracksJson);
                String firstArtist = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("artist", "Spotify")
                        : "Spotify";
                String firstArt = tracks.length() > 0 && tracks.optJSONObject(0) != null
                        ? tracks.optJSONObject(0).optString("coverUrl", "")
                        : "";
                JSONObject album = new JSONObject();
                album.put("id", "spotify-queue");
                album.put("title", albumTitle != null && !albumTitle.isEmpty() ? albumTitle : "Spotify");
                album.put("artist", firstArtist);
                album.put("tracks", tracks);
                long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
                runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, startIndex, seekMs, firstArt, "Spotify"));
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public String getAlbumCover(String albumId) {
            return libraryManager.getCoverDataUrl(albumId);
        }

        @JavascriptInterface
        public void playPause() {
            LocalPlaybackService.control(MainActivity.this, "playPause", 0);
        }

        @JavascriptInterface
        public void next() {
            LocalPlaybackService.control(MainActivity.this, "next", 0);
        }

        @JavascriptInterface
        public void prev() {
            LocalPlaybackService.control(MainActivity.this, "prev", 0);
        }

        @JavascriptInterface
        public void seek(double seconds) {
            LocalPlaybackService.control(MainActivity.this, "seek", seconds);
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
            String cover = libraryManager.getCoverDataUrl(albumId);
            long seekMs = Math.max(0L, Math.round(seekSeconds * 1000.0));
            runOnUiThread(() -> LocalPlaybackService.playAlbumAtMs(MainActivity.this, album, trackIndex, seekMs, cover, "Local SD"));
        }

        @JavascriptInterface
        public void playNextAlbum(String currentAlbumId) {
            JSONObject nextAlb = libraryManager.findNextAlbum(currentAlbumId);
            if (nextAlb == null) return;
            String nextId = nextAlb.optString("id");
            String cover = libraryManager.getCoverDataUrl(nextId);
            runOnUiThread(() -> LocalPlaybackService.playAlbum(MainActivity.this, nextAlb, 0, cover, "Local SD"));
        }

        @JavascriptInterface
        public void setAutoAdvanceAlbum(boolean enabled) {
            LocalPlaybackService.setAutoAdvanceAlbum(enabled);
        }

        @JavascriptInterface
        public void setAmbientMix(int cracklePct, int rainPct, int firePct, boolean previewCrackle, boolean keepExternal) {
            AmbientAudioEngine.setMixer(MainActivity.this, cracklePct, rainPct, firePct, previewCrackle, keepExternal);
        }

        @JavascriptInterface
        public void moveToBackground() {
            runOnUiThread(() -> {
                LocalPlaybackService.flushResumeState();
                moveTaskToBack(true);
            });
        }

        @JavascriptInterface
        public void closeApp() {
            runOnUiThread(() -> {
                LocalPlaybackService.flushResumeState();
                stopService(new Intent(MainActivity.this, LocalPlaybackService.class));
                AmbientAudioEngine.releaseAll();
                finishAndRemoveTask();
            });
        }

        @JavascriptInterface
        public String getRemoteStatus() {
            return getRemoteStatusJson().toString();
        }

        @JavascriptInterface
        public String setRemoteEnabled(boolean enabled) {
            getSharedPreferences("spindeck_remote", MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply();
            if (remoteServer != null) {
                if (enabled) remoteServer.start();
                else remoteServer.stop();
            }
            return getRemoteStatusJson().toString();
        }

        @JavascriptInterface
        public void syncRemoteShelf(String json) {
            try {
                remoteShelfCache = new JSONArray(json != null && !json.isEmpty() ? json : "[]");
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public void syncRemoteUi(int dimmerPct, String viewMode, String activeSide, boolean focusMode) {
            remoteDimmerPct = dimmerPct;
            remoteViewMode = viewMode != null ? viewMode : "studio";
            remoteActiveSide = activeSide != null ? activeSide : "A";
            remoteFocusMode = focusMode;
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
    }
}
