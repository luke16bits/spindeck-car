(function () {
  "use strict";

  const bridge = window.SpinDeckNative || null;

  const els = {
    sourceBadge: document.getElementById("sourceBadge"),
    eqDots: document.getElementById("eqDots"),
    albumCountInline: document.getElementById("albumCountInline"),
    coverBlurBg: document.getElementById("coverBlurBg"),
    roomPhotoBg: document.getElementById("roomPhotoBg"),
    dimmerOverlay: document.getElementById("dimmerOverlay"),
    dimmerBar: document.getElementById("dimmerBar"),
    ambientCanvas: document.getElementById("ambientCanvas"),
    colorSampler: document.getElementById("colorSampler"),
    vinylCanvas: document.getElementById("vinylCanvas"),
    lyricsVinylCanvas: document.getElementById("lyricsVinylCanvas"),
    vinylDisc: document.getElementById("vinylDisc"),
    platterWell: document.querySelector(".platter-well"),
    platterFlipWrap: document.getElementById("platterFlipWrap"),
    slipmatLayer: document.getElementById("slipmatLayer"),
    slipmatCurveSvg: document.getElementById("slipmatCurveSvg"),
    slipmatCurveText: document.getElementById("slipmatCurveText"),
    slipmatTextView: document.getElementById("slipmatTextView"),
    slipmatTextInput: document.getElementById("slipmatTextInput"),
    btnSlipmatCurve: document.getElementById("btnSlipmatCurve"),
    btnSlipmatSpin: document.getElementById("btnSlipmatSpin"),
    btnPureLyrics: document.getElementById("btnPureLyrics"),
    btnPureToStudio: document.getElementById("btnPureToStudio"),
    pureLyricsPanel: document.getElementById("pureLyricsPanel"),
    pureLyricsBody: document.getElementById("pureLyricsBody"),
    turntableStage: document.querySelector(".turntable-stage"),
    lyricsFloatingDisc: document.getElementById("lyricsFloatingDisc"),
    lyricsRpmText: document.getElementById("lyricsRpmText"),
    lyricsAlbumSub: document.getElementById("lyricsAlbumSub"),
    tonearm: document.getElementById("tonearm"),
    tonearmGrab: document.getElementById("tonearmGrab"),
    needleHud: document.getElementById("needleHud"),
    motorPulleyHead: document.getElementById("motorPulleyHead"),
    deckToast: document.getElementById("deckToast"),
    strobeDot: document.getElementById("strobeDot"),
    powerLed: document.getElementById("powerLed"),
    chassisLabel: document.getElementById("chassisLabel"),
    labelArt: document.getElementById("labelArt"),
    labelFallback: document.getElementById("labelFallback"),
    labelRpmText: document.getElementById("labelRpmText"),
    labelSideBadge: document.getElementById("labelSideBadge"),
    sleeveTopBlock: document.getElementById("sleeveTopBlock"),
    sleeveArt: document.getElementById("sleeveArt"),
    sleevePlaceholder: document.getElementById("sleevePlaceholder"),
    deckLyricsPanel: document.getElementById("deckLyricsPanel"),
    deckLyricsTitle: document.getElementById("deckLyricsTitle"),
    deckLyricsBody: document.getElementById("deckLyricsBody"),
    lyricsArt: document.getElementById("lyricsArt"),
    lyricsTrackTitle: document.getElementById("lyricsTrackTitle"),
    lyricsTrackArtist: document.getElementById("lyricsTrackArtist"),
    trackTitle: document.getElementById("trackTitle"),
    trackArtist: document.getElementById("trackArtist"),
    trackAlbum: document.getElementById("trackAlbum"),
    trackCounterRow: document.getElementById("trackCounterRow"),
    trackCounterText: document.getElementById("trackCounterText"),
    trackSidePill: document.getElementById("trackSidePill"),
    btnSleeveFlip: document.getElementById("btnSleeveFlip"),
    btnDeckSaveShelf: document.getElementById("btnDeckSaveShelf"),
    btnDeckArtist: document.getElementById("btnDeckArtist"),
    btnFlipSide: document.getElementById("btnFlipSide"),
    btnNextAlbumShelf: document.getElementById("btnNextAlbumShelf"),
    viewportMeta: document.getElementById("viewportMeta"),
    counterFill: document.getElementById("counterFill"),
    errorBanner: document.getElementById("errorBanner"),
    lyricsBody: document.getElementById("lyricsBody"),
    btnLyricsSyncMinus: document.getElementById("btnLyricsSyncMinus"),
    btnLyricsSyncPlus: document.getElementById("btnLyricsSyncPlus"),
    lyricsSyncVal: document.getElementById("lyricsSyncVal"),
    lyricsSyncSlider: document.getElementById("lyricsSyncSlider"),
    lyricsSyncSettingVal: document.getElementById("lyricsSyncSettingVal"),
    timeElapsed: document.getElementById("timeElapsed"),
    timeTotal: document.getElementById("timeTotal"),
    seekBar: document.getElementById("seekBar"),
    volumeBar: document.getElementById("volumeBar"),
    iconPlay: document.getElementById("iconPlay"),
    iconPause: document.getElementById("iconPause"),
    localQueueBar: document.getElementById("localQueueBar"),
    librarySearch: document.getElementById("librarySearch"),
    libraryStatus: document.getElementById("libraryStatus"),
    albumGrid: document.getElementById("albumGrid"),
    btnSpeed33: document.getElementById("btnSpeed33"),
    btnSpeed45: document.getElementById("btnSpeed45"),
    btnDockLayout: document.getElementById("btnDockLayout"),
    btnDockLyrics: document.getElementById("btnDockLyrics"),
    pitchTrack: document.getElementById("pitchTrack"),
    pitchThumb: document.getElementById("pitchThumb"),
    pitchLed: document.getElementById("pitchLed"),
    pitchValueLabel: document.getElementById("pitchValueLabel"),
    mixCrackle: document.getElementById("mixCrackle"),
    mixRain: document.getElementById("mixRain"),
    mixFire: document.getElementById("mixFire"),
    valCrackle: document.getElementById("valCrackle"),
    valRain: document.getElementById("valRain"),
    valFire: document.getElementById("valFire"),
    chkAutoHide: document.getElementById("chkAutoHide"),
    chkAutoNextAlbum: document.getElementById("chkAutoNextAlbum"),
    chkRandomVinylOnDisc: document.getElementById("chkRandomVinylOnDisc"),
    chkAmbientExternal: document.getElementById("chkAmbientExternal"),
    tidalLoginBox: document.getElementById("tidalLoginBox"),
    tidalBrowseBox: document.getElementById("tidalBrowseBox"),
    tidalAuthMsg: document.getElementById("tidalAuthMsg"),
    tidalStatus: document.getElementById("tidalStatus"),
    tidalArtistHeader: document.getElementById("tidalArtistHeader"),
    btnTidalArtistBack: document.getElementById("btnTidalArtistBack"),
    tidalArtistPic: document.getElementById("tidalArtistPic"),
    tidalArtistName: document.getElementById("tidalArtistName"),
    tidalArtistSub: document.getElementById("tidalArtistSub"),
    btnTidalFavArtist: document.getElementById("btnTidalFavArtist"),
    tidalContentGrid: document.getElementById("tidalContentGrid"),
    cardActionSheet: document.getElementById("cardActionSheet"),
    actionSheetTitle: document.getElementById("actionSheetTitle"),
    actionSheetSub: document.getElementById("actionSheetSub"),
    actionSheetButtons: document.getElementById("actionSheetButtons"),
    tidalSearchInput: document.getElementById("tidalSearchInput"),
    btnTidalSearchClear: document.getElementById("btnTidalSearchClear"),
    btnQuickTidal: document.getElementById("btnQuickTidal"),
    btnQuickYtm: document.getElementById("btnQuickYtm"),
    btnQuickSpotify: document.getElementById("btnQuickSpotify"),
    railTidalBtn: document.getElementById("railTidalBtn"),
    railYtmBtn: document.getElementById("railYtmBtn"),
    railSpotifyBtn: document.getElementById("railSpotifyBtn"),
    btnSettingsTidal: document.getElementById("btnSettingsTidal"),
    btnSettingsTidalSignOut: document.getElementById("btnSettingsTidalSignOut"),
    btnSettingsYtmGuest: document.getElementById("btnSettingsYtmGuest"),
    btnSettingsYtmLogin: document.getElementById("btnSettingsYtmLogin"),
    btnSettingsYtmSignOut: document.getElementById("btnSettingsYtmSignOut"),
    ytmSettingsStatus: document.getElementById("ytmSettingsStatus"),
    btnSettingsSpotify: document.getElementById("btnSettingsSpotify"),
    btnSettingsSpotifySignOut: document.getElementById("btnSettingsSpotifySignOut"),
    spotifySettingsStatus: document.getElementById("spotifySettingsStatus"),
    btnSettingsRemote: document.getElementById("btnSettingsRemote"),
    remoteSettingsStatus: document.getElementById("remoteSettingsStatus"),
    spotifyBrowseBox: document.getElementById("spotifyBrowseBox"),
    spotifyArtistHeader: document.getElementById("spotifyArtistHeader"),
    spotifyArtistPic: document.getElementById("spotifyArtistPic"),
    spotifyArtistName: document.getElementById("spotifyArtistName"),
    spotifyArtistSub: document.getElementById("spotifyArtistSub"),
    spotifyStatus: document.getElementById("spotifyStatus"),
    spotifyContentGrid: document.getElementById("spotifyContentGrid"),
    spotifySearchInput: document.getElementById("spotifySearchInput"),
    btnSpotifySearchClear: document.getElementById("btnSpotifySearchClear"),
    ytmBrowseBox: document.getElementById("ytmBrowseBox"),
    ytmArtistHeader: document.getElementById("ytmArtistHeader"),
    ytmArtistPic: document.getElementById("ytmArtistPic"),
    ytmArtistName: document.getElementById("ytmArtistName"),
    ytmArtistSub: document.getElementById("ytmArtistSub"),
    ytmStatus: document.getElementById("ytmStatus"),
    ytmContentGrid: document.getElementById("ytmContentGrid"),
    ytmSearchInput: document.getElementById("ytmSearchInput"),
    btnYtmSearchClear: document.getElementById("btnYtmSearchClear"),
    appVersionLabel: document.getElementById("appVersionLabel"),
    perfStatusText: document.getElementById("perfStatusText"),
    btnCheckUpdate: document.getElementById("btnCheckUpdate"),
    btnInstallUpdate: document.getElementById("btnInstallUpdate"),
    updateStatusText: document.getElementById("updateStatusText"),
    updateToastBanner: document.getElementById("updateToastBanner"),
    updateToastText: document.getElementById("updateToastText"),
    btnBannerInstallUpdate: document.getElementById("btnBannerInstallUpdate"),
    btnDismissUpdate: document.getElementById("btnDismissUpdate")
  };

  let currentState = null;
  let currentLibrary = { albums: [], scanning: false, masterName: "", hasMasterFolder: false };
  let tidalAccount = { signedIn: false };
  let tidalTab = "favorites";
  let tidalCallbacks = new Map();
  let tidalReqSeq = 0;

  let ytmAccount = { active: false, signedIn: false, mode: "off" };
  let ytmTab = "favorites";
  let ytmCallbacks = new Map();
  let ytmReqSeq = 0;
  let lastYtmNonArtistState = null;

  let spotifyAccount = { signedIn: false, displayName: "", product: "free" };
  let spotifyTab = "favorites";
  let spotifyCallbacks = new Map();
  let spotifyReqSeq = 0;
  let lastSpotifyNonArtistState = null;

  let isSeeking = false;
  let deckLyricsOpen = false;
  let pureLyricsOpen = false;
  let lyricsSyncOffset = Number(localStorage.getItem("spindeck_lyrics_offset") ?? 0);
  if (!Number.isFinite(lyricsSyncOffset) || lyricsSyncOffset < -2.0 || lyricsSyncOffset > 2.0) lyricsSyncOffset = 0;
  let lastLyricsKey = "";
  let parsedLrc = [];
  let plainLyrics = "";
  let lastSampledArt = "";
  let webArtCache = new Map();
  let webArtPending = new Set();

  let rpm45 = localStorage.getItem("spindeck_rpm") === "45";
  let pitchSpeed = Number(localStorage.getItem("spindeck_pitch") ?? 1.0);
  if (!Number.isFinite(pitchSpeed) || pitchSpeed < 0.9 || pitchSpeed > 1.1) pitchSpeed = 1.0;

  let autoHide = localStorage.getItem("spindeck_autohide") !== "0";
  let autoNextAlbum = localStorage.getItem("spindeck_autonext") !== "0";
  let randomVinylOnDisc = localStorage.getItem("spindeck_random_vinyl") === "1";
  let ambientOnExternal = localStorage.getItem("spindeck_amb_ext") === "1";
  let librarySort = localStorage.getItem("spindeck_shelf_sort") || "az";
  let slipmatCurved = localStorage.getItem("spindeck_slipmat_curve") !== "flat";
  let slipmatSpin = localStorage.getItem("spindeck_slipmat_spin") !== "static";
  let perfMode = localStorage.getItem("spindeck_perf_mode") || "auto";
  if (perfMode !== "auto" && perfMode !== "60" && perfMode !== "30") perfMode = "auto";
  let uiScale = localStorage.getItem("spindeck_ui_scale") || "car";
  if (["compact", "normal", "car", "xl", "tv"].indexOf(uiScale) < 0) uiScale = "car";
  let shelfFilter = localStorage.getItem("spindeck_shelf_filter") || "all";
  if (["all", "local", "tidal", "artists"].indexOf(shelfFilter) < 0) shelfFilter = "all";
  let shelfSelectedArtist = "";
  let tidalShelfAlbums = [];
  try {
    tidalShelfAlbums = JSON.parse(localStorage.getItem("spindeck_tidal_shelf") || "[]");
    if (!Array.isArray(tidalShelfAlbums)) tidalShelfAlbums = [];
  } catch (e) {
    tidalShelfAlbums = [];
  }
  let currentArtistPage = null;
  let lastTidalNonArtistState = null;
  const vinylTexCache = new Map();
  const spinAnims = { disc: null, slipmat: null, lyrics: null, pulley: null };
  let lyricsCanvasDirty = true;
  let libraryDirty = true;
  let lastTrackSig = "";
  let lastAppliedArtUrl = undefined;
  let lastVolumeShown = -1;
  let lastQueueSig = "";
  let cracklePreviewUntil = 0;
  let cracklePreviewTimer = null;
  let dimTimer = null;
  let toastTimer = null;
  let rainDrops = [];
  let canvasRaf = null;
  let adaptivePalette = ["#2b8058", "#0b2e1e", "#e5a352"];
  let currentVinylInch = 12;
  function getArmAngles() {
    if (currentVinylInch === 7) return { min: 33.5, max: 46.5 };
    if (currentVinylInch === 10) return { min: 19.5, max: 40.0 };
    return { min: 12.0, max: 37.0 };
  }
  let currentSideBounds = [0, 1];
  let lastBoundSig = "0,1";
  let lastPlayedMeta = { albumId: "", discNumber: 1, side: "A" };
  let isFlippingNow = false;
  let needleDragging = false;
  let pendingNeedleTarget = null;

  let mix = {
    crackle: Number(localStorage.getItem("spindeck_mix_crackle") ?? 20),
    rain: Number(localStorage.getItem("spindeck_mix_rain") ?? 0),
    fire: Number(localStorage.getItem("spindeck_mix_fire") ?? 0)
  };

  // Tabs (left rail)
  function openTab(tabName) {
    document.querySelectorAll(".rail-btn[data-tab]").forEach((b) => {
      b.classList.toggle("active", b.dataset.tab === tabName);
    });
    document.querySelectorAll(".tab-view").forEach((v) => {
      v.classList.toggle("active", v.id === "tab-" + tabName);
    });
    if (tabName === "tidal" && tidalAccount.signedIn && els.tidalContentGrid.children.length === 0) {
      loadTidalTab(tidalTab);
    } else if (tabName === "ytm" && ytmAccount.active && els.ytmContentGrid && els.ytmContentGrid.children.length === 0) {
      loadYtmTab(ytmTab);
    } else if (tabName === "spotify" && spotifyAccount.signedIn && els.spotifyContentGrid && els.spotifyContentGrid.children.length === 0) {
      loadSpotifyTab(spotifyTab);
    } else if (tabName === "library") {
      if (libraryDirty) renderLibrary();
    } else if (tabName === "lyrics") {
      if (lyricsCanvasDirty) {
        drawVinylToCanvas(els.lyricsVinylCanvas, document.body.getAttribute("data-vinyl") || "emerald", currentSideBounds);
        lyricsCanvasDirty = false;
      }
    } else if (tabName === "player") {
      requestAnimationFrame(fitStageLayout);
    }
    syncSpinPlayback();
  }
  document.querySelectorAll(".rail-btn[data-tab]").forEach((btn) => {
    btn.addEventListener("click", () => openTab(btn.dataset.tab));
  });
  const btnQuickLibrary = document.getElementById("btnQuickLibrary");
  if (btnQuickLibrary) btnQuickLibrary.addEventListener("click", () => openTab("library"));
  if (els.btnQuickTidal) els.btnQuickTidal.addEventListener("click", () => openTab("tidal"));
  if (els.btnQuickYtm) els.btnQuickYtm.addEventListener("click", () => openTab("ytm"));
  if (els.btnQuickSpotify) els.btnQuickSpotify.addEventListener("click", () => openTab("spotify"));
  if (els.btnSettingsTidal) {
    els.btnSettingsTidal.addEventListener("click", () => {
      if (tidalAccount.signedIn) openTab("tidal");
      else if (bridge) {
        openTab("tidal");
        bridge.loginTidal();
      }
    });
  }

  // Toggle inline lyrics right beside the spinning vinyl!
  function setDeckLyrics(open) {
    deckLyricsOpen = open;
    els.deckLyricsPanel.classList.toggle("hidden", !open);
    els.sleeveTopBlock.classList.toggle("hidden", open);
    els.btnDockLyrics.classList.toggle("active", open);
  }
  els.btnDockLyrics.addEventListener("click", () => {
    openTab("player");
    setDeckLyrics(!deckLyricsOpen);
  });
  document.getElementById("btnCloseDeckLyrics").addEventListener("click", () => setDeckLyrics(false));

  function setPureLyrics(open) {
    pureLyricsOpen = Boolean(open);
    document.body.classList.toggle("pure-lyrics", pureLyricsOpen);
    if (els.pureLyricsPanel) els.pureLyricsPanel.classList.toggle("hidden", !pureLyricsOpen);
    if (els.btnPureLyrics) els.btnPureLyrics.classList.toggle("active", pureLyricsOpen);
    if (pureLyricsOpen) {
      bumpDimTimer();
      if (currentState) updateActiveLyricLine(Number(currentState.positionSec || 0));
    }
    requestAnimationFrame(fitStageLayout);
    pushRemoteUiSync();
  }
  if (els.btnPureLyrics) {
    els.btnPureLyrics.addEventListener("click", () => {
      setPureLyrics(!pureLyricsOpen);
    });
  }

  function setLyricsSyncOffset(val) {
    const clamped = Math.max(-2.0, Math.min(2.0, Math.round(Number(val) * 10) / 10));
    lyricsSyncOffset = Number.isFinite(clamped) ? clamped : 0;
    localStorage.setItem("spindeck_lyrics_offset", String(lyricsSyncOffset));
    const txt = (lyricsSyncOffset > 0 ? "+" : "") + lyricsSyncOffset.toFixed(1) + "s";
    if (els.lyricsSyncVal) els.lyricsSyncVal.textContent = txt;
    if (els.lyricsSyncSettingVal) els.lyricsSyncSettingVal.textContent = txt;
    if (els.lyricsSyncSlider) els.lyricsSyncSlider.value = String(lyricsSyncOffset);
    if (currentState) updateActiveLyricLine(Number(currentState.positionSec || 0));
  }
  setLyricsSyncOffset(lyricsSyncOffset);
  if (els.btnLyricsSyncMinus) {
    els.btnLyricsSyncMinus.addEventListener("click", () => setLyricsSyncOffset(lyricsSyncOffset - 0.5));
  }
  if (els.btnLyricsSyncPlus) {
    els.btnLyricsSyncPlus.addEventListener("click", () => setLyricsSyncOffset(lyricsSyncOffset + 0.5));
  }
  if (els.lyricsSyncSlider) {
    els.lyricsSyncSlider.addEventListener("input", () => setLyricsSyncOffset(els.lyricsSyncSlider.value));
  }

  // Focus / Screensaver Mode
  function pushRemoteUiSync() {
    if (!bridge || !bridge.syncRemoteUi) return;
    let side = "A";
    const tr = currentState && currentState.track ? currentState.track : null;
    if (tr && Array.isArray(tr.tracks) && tr.tracks.length > 0 && typeof getSideMeta === "function") {
      side = getSideMeta(tr.tracks, tr.trackIndex || 0).side || "A";
    }
    bridge.syncRemoteUi(
      Number(els.dimmerBar ? els.dimmerBar.value : 10),
      document.body.getAttribute("data-layout") || "studio",
      side,
      document.body.classList.contains("focus-mode")
    );
  }

  function setFocusMode(on) {
    document.body.classList.toggle("focus-mode", on);
    pushRemoteUiSync();
    if (on) {
      openTab("player");
      bumpDimTimer();
    } else {
      document.body.classList.remove("controls-dimmed");
      clearTimeout(dimTimer);
    }
    requestAnimationFrame(fitStageLayout);
    pushRemoteUiSync();
  }
  function bumpDimTimer() {
    document.body.classList.remove("controls-dimmed");
    clearTimeout(dimTimer);
    const inSaver = document.body.classList.contains("focus-mode") || document.body.getAttribute("data-layout") === "pure";
    if (autoHide && inSaver) {
      dimTimer = setTimeout(() => {
        document.body.classList.add("controls-dimmed");
      }, 10000);
    }
  }
  document.getElementById("btnToggleFocus").addEventListener("click", () => setFocusMode(true));
  document.getElementById("btnExitFocus").addEventListener("click", () => setFocusMode(false));
  document.getElementById("plinth").addEventListener("dblclick", () => {
    if (document.body.getAttribute("data-layout") === "pure") {
      setLayout("studio");
    } else {
      setFocusMode(!document.body.classList.contains("focus-mode"));
    }
  });
  ["pointerdown", "touchstart", "click", "keydown", "mousemove"].forEach((ev) => {
    document.addEventListener(ev, bumpDimTimer, { passive: true });
  });

  els.chkAutoHide.checked = autoHide;
  els.chkAutoHide.addEventListener("change", () => {
    autoHide = els.chkAutoHide.checked;
    localStorage.setItem("spindeck_autohide", autoHide ? "1" : "0");
    bumpDimTimer();
  });

  if (els.chkAutoNextAlbum) {
    els.chkAutoNextAlbum.checked = autoNextAlbum;
    if (bridge && bridge.setAutoAdvanceAlbum) bridge.setAutoAdvanceAlbum(autoNextAlbum);
    els.chkAutoNextAlbum.addEventListener("change", () => {
      autoNextAlbum = els.chkAutoNextAlbum.checked;
      localStorage.setItem("spindeck_autonext", autoNextAlbum ? "1" : "0");
      if (bridge && bridge.setAutoAdvanceAlbum) bridge.setAutoAdvanceAlbum(autoNextAlbum);
    });
  }

  if (els.chkRandomVinylOnDisc) {
    els.chkRandomVinylOnDisc.checked = randomVinylOnDisc;
    els.chkRandomVinylOnDisc.addEventListener("change", () => {
      randomVinylOnDisc = els.chkRandomVinylOnDisc.checked;
      localStorage.setItem("spindeck_random_vinyl", randomVinylOnDisc ? "1" : "0");
    });
  }

  // Dimmer
  const savedDim = Number(localStorage.getItem("spindeck_dimmer") ?? 10);
  els.dimmerBar.value = savedDim;
  els.dimmerOverlay.style.opacity = String(savedDim / 100);
  els.dimmerBar.addEventListener("input", () => {
    const v = Number(els.dimmerBar.value);
    els.dimmerOverlay.style.opacity = String(v / 100);
    localStorage.setItem("spindeck_dimmer", String(v));
    pushRemoteUiSync();
  });

  // Room, Chassis, Layout
  const ROOM_PHOTOS = {
    "warm-studio": "rooms/warm-studio.webp",
    "jazz-bar": "rooms/jazz-bar.webp",
    "midnight": "rooms/midnight.webp",
    "rainy": "rooms/rainy.webp",
    "fireplace": "rooms/fireplace.webp",
    "rooftop": "rooms/rooftop.webp"
  };

  function setRoom(room) {
    document.body.setAttribute("data-room", room);
    localStorage.setItem("spindeck_room", room);
    document.querySelectorAll("[data-set-room]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setRoom === room);
    });
    if (els.roomPhotoBg) {
      const photo = ROOM_PHOTOS[room];
      if (photo) {
        els.roomPhotoBg.style.backgroundImage = `url("${photo}")`;
        els.roomPhotoBg.classList.add("has-photo");
      } else {
        els.roomPhotoBg.classList.remove("has-photo");
      }
    }
    updateAmbientCanvasState();
  }
  const CHASSIS_LABELS = {
    graphite: "GRAPHITE",
    silver: "STUDIO SILVER",
    walnut: "WALNUT",
    crowley: "CROWLEY",
    timber: "TORA NATURAL",
    belt: "MOTOR BELT",
    nakay: "NAKAY AP-307",
    prism: "PRISMÁTICA",
    smoked: "SMOKED"
  };

  function setChassis(chassis) {
    if (chassis === "oxblood" || chassis === "porcelain") chassis = "graphite";
    document.body.setAttribute("data-chassis", chassis);
    localStorage.setItem("spindeck_chassis", chassis);
    els.chassisLabel.textContent = CHASSIS_LABELS[chassis] || chassis.toUpperCase();
    document.querySelectorAll("[data-set-chassis]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setChassis === chassis);
    });
    syncSpinPlayback();
  }

  const prismRainbowHit = document.getElementById("prismRainbowHit");
  const plinthEl = document.getElementById("plinth");
  let prismLedOn = localStorage.getItem("spindeck_prism_led") !== "0";
  if (plinthEl) plinthEl.classList.toggle("rainbow-lit", prismLedOn);
  if (prismRainbowHit && plinthEl) {
    const togglePrismLed = (e) => {
      if (e) e.stopPropagation();
      prismLedOn = !prismLedOn;
      localStorage.setItem("spindeck_prism_led", prismLedOn ? "1" : "0");
      plinthEl.classList.toggle("rainbow-lit", prismLedOn);
      showDeckToast(prismLedOn ? "LED Arco-íris ligado" : "LED Arco-íris desligado");
    };
    prismRainbowHit.addEventListener("click", togglePrismLed);
    prismRainbowHit.addEventListener("keydown", (e) => {
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        togglePrismLed(e);
      }
    });
  }
  let lastPlinthScale = -1;
  let lastCoreScale = -1;
  function fitStageLayout() {
    const layout = document.body.getAttribute("data-layout") || "studio";
    const vw = document.documentElement.clientWidth || window.innerWidth || 1280;
    const vh = document.documentElement.clientHeight || window.innerHeight || 720;

    if (layout === "pure") {
      const availW = pureLyricsOpen ? vw * 0.62 : vw - 56;
      const maxCap = pureLyricsOpen ? 1.38 : 1.85;
      const coreScale = Math.max(0.50, Math.min(maxCap, availW / 640, (vh - 48) / 484));
      if (lastPlinthScale !== 1) {
        lastPlinthScale = 1;
        document.documentElement.style.setProperty("--plinth-scale", "1");
      }
      if (Math.abs(coreScale - lastCoreScale) > 0.004) {
        lastCoreScale = coreScale;
        document.documentElement.style.setProperty("--core-scale", coreScale.toFixed(3));
      }
      return;
    }

    let scale = 1.0;
    if (els.turntableStage && els.turntableStage.clientWidth > 100 && els.turntableStage.clientHeight > 100) {
      const maxCap = layout === "center" ? 1.10 : 0.94;
      scale = Math.min(maxCap, (els.turntableStage.clientWidth - 10) / 640, (els.turntableStage.clientHeight - 10) / 484);
    } else {
      scale = Math.min(0.94, (vw - 320) / 640, (vh - 116) / 484);
    }
    scale = Math.max(0.40, scale);
    if (Math.abs(scale - lastPlinthScale) > 0.004) {
      lastPlinthScale = scale;
      document.documentElement.style.setProperty("--plinth-scale", scale.toFixed(3));
    }
    if (lastCoreScale !== 1) {
      lastCoreScale = 1;
      document.documentElement.style.setProperty("--core-scale", "1");
    }
  }
  window.addEventListener("resize", fitStageLayout);

  function setLayout(layout) {
    document.body.setAttribute("data-layout", layout);
    localStorage.setItem("spindeck_layout", layout);
    document.querySelectorAll("[data-set-layout]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setLayout === layout);
    });
    if (layout === "studio") {
      els.btnDockLayout.classList.remove("active");
      els.btnDockLayout.textContent = "Centro HD";
    } else if (layout === "center") {
      els.btnDockLayout.classList.add("active");
      els.btnDockLayout.textContent = "Vitrola Pura";
      setDeckLyrics(false);
    } else {
      els.btnDockLayout.classList.add("active");
      els.btnDockLayout.textContent = "Estúdio";
      setDeckLyrics(false);
    }
    if (layout === "pure") {
      openTab("player");
      bumpDimTimer();
      requestAnimationFrame(() => {
        fitStageLayout();
        if (!focusEl(els.btnPureToStudio)) focusEl(els.btnPureLyrics);
      });
    } else {
      if (pureLyricsOpen) setPureLyrics(false);
      if (!document.body.classList.contains("focus-mode")) {
        document.body.classList.remove("controls-dimmed");
        clearTimeout(dimTimer);
      }
    }
    requestAnimationFrame(fitStageLayout);
    pushRemoteUiSync();
  }

  els.btnDockLayout.addEventListener("click", () => {
    const cur = document.body.getAttribute("data-layout");
    const next = cur === "studio" ? "center" : (cur === "center" ? "pure" : "studio");
    setLayout(next);
    openTab("player");
  });
  if (els.btnPureToStudio) {
    els.btnPureToStudio.addEventListener("click", () => setLayout("studio"));
  }

  // Procedural Vinyl Texture Renderer
  function mulberry32(seed) {
    let a = seed >>> 0;
    return function () {
      a |= 0;
      a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function drawMarbleSwirls(ctx, cx, cy, R, rand, colors, count) {
    ctx.save();
    if ("filter" in ctx) ctx.filter = "blur(8px)";
    for (let i = 0; i < count; i++) {
      const col = colors[i % colors.length];
      const a0 = rand() * Math.PI * 2;
      const a1 = a0 + (rand() - 0.5) * 1.8;
      const a2 = a1 + (rand() - 0.5) * 1.6;
      const r0 = R * (0.14 + rand() * 0.28);
      const r1 = R * (0.42 + rand() * 0.36);
      const r2 = R * (0.68 + rand() * 0.32);

      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a0) * r0, cy + Math.sin(a0) * r0);
      ctx.quadraticCurveTo(cx + Math.cos(a1) * r1, cy + Math.sin(a1) * r1, cx + Math.cos(a2) * r2, cy + Math.sin(a2) * r2);
      ctx.strokeStyle = col;
      ctx.lineWidth = 14 + rand() * 34;
      ctx.lineCap = "round";
      ctx.globalAlpha = 0.12 + rand() * 0.2;
      ctx.stroke();
    }
    if ("filter" in ctx) ctx.filter = "blur(2px)";
    for (let i = 0; i < Math.round(count * 0.45); i++) {
      const col = colors[(i + 1) % colors.length];
      const a0 = rand() * Math.PI * 2;
      const a1 = a0 + (rand() - 0.5) * 1.4;
      const r0 = R * (0.2 + rand() * 0.35);
      const r1 = R * (0.55 + rand() * 0.4);
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a0) * r0, cy + Math.sin(a0) * r0);
      ctx.quadraticCurveTo(
        cx + Math.cos((a0 + a1) * 0.5 + 0.25) * ((r0 + r1) * 0.52),
        cy + Math.sin((a0 + a1) * 0.5 + 0.25) * ((r0 + r1) * 0.52),
        cx + Math.cos(a1) * r1,
        cy + Math.sin(a1) * r1
      );
      ctx.strokeStyle = col;
      ctx.lineWidth = 2 + rand() * 6;
      ctx.lineCap = "round";
      ctx.globalAlpha = 0.14 + rand() * 0.2;
      ctx.stroke();
    }
    ctx.restore();
  }

  function drawSplatterStreaks(ctx, cx, cy, R, rand, colors, count) {
    ctx.save();
    if ("filter" in ctx) ctx.filter = "blur(3.5px)";
    for (let i = 0; i < Math.round(count * 0.55); i++) {
      const col = colors[Math.floor(rand() * colors.length)];
      const angle = rand() * Math.PI * 2;
      const curve = (rand() - 0.5) * 0.75;
      const r0 = R * (0.18 + rand() * 0.3);
      const r1 = R * (0.48 + rand() * 0.45);
      const rm = (r0 + r1) * 0.52;
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(angle) * r0, cy + Math.sin(angle) * r0);
      ctx.quadraticCurveTo(
        cx + Math.cos(angle + curve * 0.45) * rm,
        cy + Math.sin(angle + curve * 0.45) * rm,
        cx + Math.cos(angle + curve) * r1,
        cy + Math.sin(angle + curve) * r1
      );
      ctx.strokeStyle = col;
      ctx.lineWidth = 6 + rand() * 16;
      ctx.lineCap = "round";
      ctx.globalAlpha = 0.22 + rand() * 0.28;
      ctx.stroke();
    }

    if ("filter" in ctx) ctx.filter = "blur(0.7px)";
    for (let i = 0; i < count; i++) {
      const col = colors[Math.floor(rand() * colors.length)];
      const angle = rand() * Math.PI * 2;
      const curve = (rand() - 0.5) * 0.9;
      const r0 = R * (0.17 + rand() * 0.32);
      const r1 = R * (0.42 + rand() * 0.52);
      const rm = (r0 + r1) * 0.5;
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(angle) * r0, cy + Math.sin(angle) * r0);
      ctx.quadraticCurveTo(
        cx + Math.cos(angle + curve * 0.55) * rm,
        cy + Math.sin(angle + curve * 0.55) * rm,
        cx + Math.cos(angle + curve) * r1,
        cy + Math.sin(angle + curve) * r1
      );
      ctx.strokeStyle = col;
      ctx.lineWidth = 1.2 + rand() * 6;
      ctx.lineCap = "round";
      ctx.globalAlpha = 0.36 + rand() * 0.42;
      ctx.stroke();

      if (rand() > 0.45) {
        const dr = r1 + (rand() - 0.35) * (R * 0.15);
        if (dr < R * 0.95) {
          const da = angle + curve + (rand() - 0.5) * 0.14;
          ctx.beginPath();
          ctx.ellipse(cx + Math.cos(da) * dr, cy + Math.sin(da) * dr, 1.5 + rand() * 4.5, 1 + rand() * 2.5, da + rand(), 0, Math.PI * 2);
          ctx.fillStyle = col;
          ctx.globalAlpha = 0.35 + rand() * 0.42;
          ctx.fill();
        }
      }
    }
    ctx.restore();
    if (vinylTexCache.size >= 6) {
      const oldest = vinylTexCache.keys().next().value;
      vinylTexCache.delete(oldest);
    }
    vinylTexCache.set(cacheKey, off);
    targetCtx.clearRect(0, 0, size, size);
    targetCtx.drawImage(off, 0, 0);
  }

  function drawVinylToCanvas(canvas, vinyl, sideBounds) {
    if (!canvas) return;
    const size = canvas.width;
    const targetCtx = canvas.getContext("2d");
    const boundsKey = Array.isArray(sideBounds) ? sideBounds.map((x) => x.toFixed(2)).join(",") : "0,1";
    const adaptKey = vinyl.indexOf("adaptive") >= 0 ? "|" + adaptivePalette.join(",") : "";
    const cacheKey = size + "|" + vinyl + "|" + boundsKey + adaptKey;

    if (vinylTexCache.has(cacheKey)) {
      targetCtx.clearRect(0, 0, size, size);
      targetCtx.drawImage(vinylTexCache.get(cacheKey), 0, 0);
      return;
    }

    const off = document.createElement("canvas");
    off.width = size;
    off.height = size;
    const ctx = off.getContext("2d");
    const cx = size / 2;
    const cy = size / 2;
    const R = size / 2;
    const rand = mulberry32(42071 + vinyl.split("").reduce((s, c) => s + c.charCodeAt(0) * 31, 0));

    ctx.clearRect(0, 0, size, size);
    ctx.save();
    ctx.beginPath();
    ctx.arc(cx, cy, R, 0, Math.PI * 2);
    ctx.clip();

    const fillBase = (inner, outer) => {
      const g = ctx.createRadialGradient(cx, cy, R * 0.14, cx, cy, R);
      g.addColorStop(0, inner);
      g.addColorStop(1, outer);
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, size, size);
    };

    if (vinyl === "black") {
      fillBase("#18181b", "#09090b");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.06)", "rgba(0,0,0,0.5)"], 18);
    } else if (vinyl === "oxblood") {
      fillBase("#66131f", "#27040a");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#9e2030", "#190205", "#c8464c", "#420911"], 52);
    } else if (vinyl === "midnight") {
      fillBase("#183766", "#071124");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#2b5da3", "#050b18", "#659be0", "#102447"], 52);
    } else if (vinyl === "emerald") {
      fillBase("#194b35", "#092117");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#246b4b", "#06140e", "#4b9671", "#0f3323"], 48);
    } else if (vinyl === "amber") {
      fillBase("#b86614", "#4b2204");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#e39332", "#2e1202", "#f4c469", "#783a08"], 54);
    } else if (vinyl === "cream") {
      fillBase("#e6dac5", "#bfb097");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#f5ecdc", "#9c8b70", "#d4c3a7"], 44);
    } else if (vinyl === "splatter") {
      fillBase("#ebe2d2", "#cfc3ae");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.35)", "rgba(170,155,135,0.22)"], 26);
      drawSplatterStreaks(ctx, cx, cy, R, rand, ["#d64531", "#238a7e", "#df9a26", "#2c4268", "#1d1a19"], 85);
    } else if (vinyl === "nebula") {
      fillBase("#15131c", "#08070c");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#2a1b3d", "#0c1f33", "#1d1024"], 36);
      drawSplatterStreaks(ctx, cx, cy, R, rand, ["#ff4d6d", "#00bbf9", "#fee440", "#9b5de5", "#00f5d4"], 92);
    } else if (vinyl === "split") {
      ctx.fillStyle = "#d46628";
      ctx.fillRect(0, 0, cx, size);
      ctx.fillStyle = "#e6dac6";
      ctx.fillRect(cx, 0, cx, size);
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.16)", "rgba(40,18,8,0.14)"], 30);
      drawSplatterStreaks(ctx, cx, cy, R, rand, ["rgba(212,102,40,0.45)", "rgba(230,218,198,0.45)"], 24);
    } else if (vinyl === "tricolor") {
      const sectorColors = ["#c8522d", "#e0a947", "#1c2738"];
      for (let s = 0; s < 3; s++) {
        ctx.beginPath();
        ctx.moveTo(cx, cy);
        const aStart = (s * Math.PI * 2) / 3 - Math.PI / 2;
        const aEnd = ((s + 1) * Math.PI * 2) / 3 - Math.PI / 2;
        ctx.arc(cx, cy, R, aStart, aEnd);
        ctx.closePath();
        ctx.fillStyle = sectorColors[s];
        ctx.fill();
      }
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.12)", "rgba(0,0,0,0.22)"], 36);
    } else if (vinyl === "cornetto") {
      fillBase("#561520", "#22050a");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#7a1e2e", "#160206"], 32);
      drawSplatterStreaks(ctx, cx, cy, R * 0.85, rand, ["#f2b138", "#e87a24", "#f9d678"], 65);
    } else if (vinyl === "adaptive") {
      const [c1, c2, c3] = adaptivePalette;
      fillBase(c1, c2);
      drawMarbleSwirls(ctx, cx, cy, R, rand, [c1, c2, c3, "rgba(255,255,255,0.22)"], 48);
      drawSplatterStreaks(ctx, cx, cy, R, rand, [c3, c1, "rgba(255,255,255,0.45)", c2], 64);
    } else if (vinyl === "clear") {
      fillBase("rgba(235, 244, 250, 0.24)", "rgba(195, 212, 224, 0.16)");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.22)", "rgba(180,210,230,0.12)"], 24);
      ctx.beginPath();
      ctx.arc(cx, cy, R - 2.5, 0, Math.PI * 2);
      ctx.strokeStyle = "rgba(255, 255, 255, 0.42)";
      ctx.lineWidth = 4;
      ctx.stroke();
    } else if (vinyl === "clear-splatter") {
      fillBase("rgba(232, 240, 246, 0.24)", "rgba(190, 205, 218, 0.17)");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,255,255,0.18)", "rgba(210,225,240,0.1)"], 20);
      drawSplatterStreaks(ctx, cx, cy, R, rand, ["rgba(255,82,119,0.78)", "rgba(38,214,195,0.78)", "rgba(250,198,35,0.78)", "rgba(162,89,255,0.78)"], 82);
      ctx.beginPath();
      ctx.arc(cx, cy, R - 2.5, 0, Math.PI * 2);
      ctx.strokeStyle = "rgba(255, 255, 255, 0.36)";
      ctx.lineWidth = 3.5;
      ctx.stroke();
    } else if (vinyl === "clear-purple") {
      fillBase("rgba(154, 64, 228, 0.42)", "rgba(74, 18, 128, 0.36)");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(216,138,255,0.32)", "rgba(76,12,130,0.28)", "rgba(255,115,215,0.24)"], 38);
      drawSplatterStreaks(ctx, cx, cy, R, rand, ["rgba(238,175,255,0.68)", "rgba(255,95,185,0.55)", "rgba(115,215,255,0.48)"], 56);
      ctx.beginPath();
      ctx.arc(cx, cy, R - 2.5, 0, Math.PI * 2);
      ctx.strokeStyle = "rgba(235, 195, 255, 0.44)";
      ctx.lineWidth = 3.5;
      ctx.stroke();
    } else if (vinyl === "coke-clear") {
      fillBase("rgba(128, 218, 188, 0.38)", "rgba(38, 112, 92, 0.32)");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(185,248,225,0.28)", "rgba(25,95,78,0.24)"], 34);
      ctx.beginPath();
      ctx.arc(cx, cy, R - 2.5, 0, Math.PI * 2);
      ctx.strokeStyle = "rgba(205, 255, 238, 0.42)";
      ctx.lineWidth = 3.5;
      ctx.stroke();
    } else if (vinyl === "clear-amber") {
      fillBase("rgba(235, 152, 42, 0.38)", "rgba(130, 62, 6, 0.32)");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["rgba(255,212,118,0.3)", "rgba(110,45,4,0.25)"], 32);
      ctx.beginPath();
      ctx.arc(cx, cy, R - 2.5, 0, Math.PI * 2);
      ctx.strokeStyle = "rgba(255, 224, 155, 0.42)";
      ctx.lineWidth = 3.5;
      ctx.stroke();
    } else if (vinyl === "marble-emerald") {
      fillBase("#13422f", "#061b12");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#3ea374", "#04120c", "#6cd49e", "#1d6b4a", "#0d3323"], 74);
    } else if (vinyl === "marble-oxblood") {
      fillBase("#5c101b", "#1f0307");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#c93b4d", "#140204", "#eb7a84", "#7a1624"], 74);
    } else if (vinyl === "marble-midnight") {
      fillBase("#143366", "#050d1e");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#4f8de3", "#040914", "#8cc2ff", "#1e4b8f"], 74);
    } else if (vinyl === "marble-smoke") {
      fillBase("#2e3138", "#111216");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#8f96a3", "#090a0c", "#c6ccd6", "#4b505c"], 76);
    } else if (vinyl === "marble-amber") {
      fillBase("#9c4f0e", "#361602");
      drawMarbleSwirls(ctx, cx, cy, R, rand, ["#f5b642", "#210b01", "#ffe08a", "#c46b18"], 74);
    } else if (vinyl === "marble-adaptive") {
      const [c1, c2, c3] = adaptivePalette;
      fillBase(c1, c2);
      drawMarbleSwirls(ctx, cx, cy, R, rand, [c3, c1, c2, "rgba(255,255,255,0.34)", "rgba(0,0,0,0.42)"], 78);
    }

    // Fine concentric microgrooves baked once into canvas (leaving clean dead-wax near center label)
    const isClearPressing = vinyl === "clear" || vinyl === "clear-splatter" || vinyl === "clear-purple" || vinyl === "coke-clear" || vinyl === "clear-amber";
    const grooveCount = 96;
    for (let g = 0; g < grooveCount; g++) {
      const gr = R * (0.46 + (g / grooveCount) * 0.485);
      ctx.beginPath();
      ctx.arc(cx, cy, gr, 0, Math.PI * 2);
      ctx.strokeStyle = g % 2 === 0
        ? (isClearPressing ? "rgba(255, 255, 255, 0.065)" : "rgba(255, 255, 255, 0.028)")
        : (isClearPressing ? "rgba(15, 20, 26, 0.09)" : "rgba(0, 0, 0, 0.14)");
      ctx.lineWidth = Math.max(0.8, size * 0.0016);
      ctx.stroke();
    }

    // Physical track lead-out bands matching exact song durations & needle positions (0.93R -> 0.49R)
    const bounds = Array.isArray(sideBounds) && sideBounds.length >= 2 ? sideBounds : [0, 1];
    for (let k = 1; k < bounds.length - 1; k++) {
      const ringR = R * (0.93 - bounds[k] * 0.44);
      ctx.beginPath();
      ctx.arc(cx, cy, ringR, 0, Math.PI * 2);
      ctx.strokeStyle = isClearPressing ? "rgba(0, 0, 0, 0.24)" : "rgba(0, 0, 0, 0.48)";
      ctx.lineWidth = Math.max(2, size * 0.0052);
      ctx.stroke();

      ctx.beginPath();
      ctx.arc(cx, cy, ringR - size * 0.003, 0, Math.PI * 2);
      ctx.strokeStyle = isClearPressing ? "rgba(255, 255, 255, 0.2)" : "rgba(255, 255, 255, 0.09)";
      ctx.lineWidth = 1;
      ctx.stroke();
    }

    ctx.restore();
    if (vinylTexCache.size >= 6) {
      const oldest = vinylTexCache.keys().next().value;
      vinylTexCache.delete(oldest);
    }
    vinylTexCache.set(cacheKey, off);
    targetCtx.clearRect(0, 0, size, size);
    targetCtx.drawImage(off, 0, 0);
  }

  function renderVinylTexture(vinyl) {
    drawVinylToCanvas(els.vinylCanvas, vinyl, currentSideBounds);
    const lyricsTab = document.getElementById("tab-lyrics");
    if (lyricsTab && lyricsTab.classList.contains("active")) {
      drawVinylToCanvas(els.lyricsVinylCanvas, vinyl, currentSideBounds);
      lyricsCanvasDirty = false;
    } else {
      lyricsCanvasDirty = true;
    }
  }

  function setVinylCategory(cat) {
    document.querySelectorAll("[data-vinyl-cat]").forEach((b) => {
      b.classList.toggle("active", b.dataset.vinylCat === cat);
    });
    document.querySelectorAll("#vinylSwatchGrid .swatch-btn").forEach((b) => {
      b.classList.toggle("hidden-cat", b.dataset.cat !== cat);
    });
  }

  function setVinyl(vinyl) {
    document.body.setAttribute("data-vinyl", vinyl);
    localStorage.setItem("spindeck_vinyl", vinyl);
    let activeCat = "classics";
    document.querySelectorAll("[data-set-vinyl]").forEach((b) => {
      const match = b.dataset.setVinyl === vinyl;
      b.classList.toggle("active", match);
      if (match && b.dataset.cat) activeCat = b.dataset.cat;
    });
    setVinylCategory(activeCat);
    renderVinylTexture(vinyl);
    syncSpinPlayback();
  }

  function pickRandomVinylColor() {
    const all = Array.from(document.querySelectorAll("[data-set-vinyl]")).map((b) => b.dataset.setVinyl).filter(Boolean);
    if (all.length < 2) return;
    const cur = document.body.getAttribute("data-vinyl") || "";
    const pool = all.filter((v) => v !== cur);
    const next = pool[Math.floor(Math.random() * pool.length)];
    if (next) setVinyl(next);
  }

  function setSlipmat(mat) {
    localStorage.setItem("spindeck_slipmat", mat);
    if (els.slipmatLayer) els.slipmatLayer.setAttribute("data-slipmat", mat);
    document.querySelectorAll("[data-set-slipmat]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setSlipmat === mat);
    });
  }

  function setSlipmatText(txt) {
    const clean = (txt || "").slice(0, 32);
    const display = clean || "SPINDECK HI-FI";
    localStorage.setItem("spindeck_slipmat_text", clean);
    if (els.slipmatTextView) els.slipmatTextView.textContent = display;
    if (els.slipmatCurveText) els.slipmatCurveText.textContent = display;
  }

  function applySlipmatStyle() {
    localStorage.setItem("spindeck_slipmat_curve", slipmatCurved ? "curved" : "flat");
    localStorage.setItem("spindeck_slipmat_spin", slipmatSpin ? "spin" : "static");
    if (els.slipmatCurveSvg) els.slipmatCurveSvg.classList.toggle("hidden", !slipmatCurved);
    if (els.slipmatTextView) els.slipmatTextView.classList.toggle("hidden", slipmatCurved);
    if (els.btnSlipmatCurve) {
      els.btnSlipmatCurve.textContent = slipmatCurved ? "Curvado" : "Reto";
      els.btnSlipmatCurve.classList.toggle("active", slipmatCurved);
    }
    if (els.btnSlipmatSpin) {
      els.btnSlipmatSpin.textContent = slipmatSpin ? "Girando" : "Parado";
      els.btnSlipmatSpin.classList.toggle("active", slipmatSpin);
    }
    if (!slipmatSpin && els.slipmatLayer) {
      els.slipmatLayer.style.transform = "";
    }
    syncSpinPlayback();
  }

  setRoom(localStorage.getItem("spindeck_room") || "warm-studio");
  setChassis(localStorage.getItem("spindeck_chassis") || "graphite");
  setLayout(localStorage.getItem("spindeck_layout") || "studio");
  setVinyl(localStorage.getItem("spindeck_vinyl") || "emerald");
  setSlipmat(localStorage.getItem("spindeck_slipmat") || "charcoal");
  const savedSlipText = localStorage.getItem("spindeck_slipmat_text") || "SPINDECK HI-FI";
  if (els.slipmatTextInput) {
    els.slipmatTextInput.value = savedSlipText;
    els.slipmatTextInput.addEventListener("input", () => setSlipmatText(els.slipmatTextInput.value));
  }
  setSlipmatText(savedSlipText);
  applySlipmatStyle();

  if (els.btnSlipmatCurve) {
    els.btnSlipmatCurve.addEventListener("click", () => {
      slipmatCurved = !slipmatCurved;
      applySlipmatStyle();
    });
  }
  if (els.btnSlipmatSpin) {
    els.btnSlipmatSpin.addEventListener("click", () => {
      slipmatSpin = !slipmatSpin;
      applySlipmatStyle();
    });
  }

  document.querySelectorAll("[data-vinyl-cat]").forEach((b) => b.addEventListener("click", () => setVinylCategory(b.dataset.vinylCat)));
  document.querySelectorAll("[data-set-room]").forEach((b) => b.addEventListener("click", () => setRoom(b.dataset.setRoom)));
  document.querySelectorAll("[data-set-chassis]").forEach((b) => b.addEventListener("click", () => setChassis(b.dataset.setChassis)));
  document.querySelectorAll("[data-set-layout]").forEach((b) => b.addEventListener("click", () => setLayout(b.dataset.setLayout)));
  document.querySelectorAll("[data-set-vinyl]").forEach((b) => b.addEventListener("click", () => setVinyl(b.dataset.setVinyl)));
  document.querySelectorAll("[data-set-slipmat]").forEach((b) => b.addEventListener("click", () => setSlipmat(b.dataset.setSlipmat)));

  function setUiScale(scale) {
    if (["compact", "normal", "car", "xl", "tv"].indexOf(scale) < 0) scale = "car";
    uiScale = scale;
    localStorage.setItem("spindeck_ui_scale", uiScale);
    document.body.setAttribute("data-ui-scale", uiScale);
    if (els.viewportMeta) {
      if (uiScale === "tv") {
        els.viewportMeta.setAttribute("content", "width=1280, user-scalable=no");
      } else {
        els.viewportMeta.setAttribute("content", "width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no");
      }
    }
    document.querySelectorAll("[data-set-ui-scale]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setUiScale === uiScale);
    });
    setTimeout(() => {
      fitStageLayout();
      applyPerfMode();
    }, 60);
  }
  document.querySelectorAll("[data-set-ui-scale]").forEach((b) => b.addEventListener("click", () => setUiScale(b.dataset.setUiScale)));
  setUiScale(uiScale);

  function isTransparentVinyl() {
    const v = document.body.getAttribute("data-vinyl") || "";
    return v === "coke-clear" || v.indexOf("clear") === 0;
  }

  function isLowEndDevice() {
    if (typeof navigator === "undefined") return false;
    const dm = Number(navigator.deviceMemory);
    const hc = Number(navigator.hardwareConcurrency);
    return (dm > 0 && dm <= 2) || (hc > 0 && hc <= 4);
  }

  function isEcoEnabled() {
    if (perfMode === "30") return true;
    if (perfMode === "60") return false;
    return isLowEndDevice();
  }

  function applyPerfMode() {
    const eco = isEcoEnabled();
    document.body.classList.toggle("perf-eco", eco);
    document.querySelectorAll("[data-set-perf]").forEach((b) => {
      b.classList.toggle("active", b.dataset.setPerf === perfMode);
    });
    if (els.perfStatusText) {
      const vw = window.innerWidth || 0;
      const vh = window.innerHeight || 0;
      const dpr = Number(window.devicePixelRatio || 1).toFixed(2).replace(/\.00$/, "");
      const engine = eco ? "GPU Eco (Sem Blur)" : "GPU + Liquid Glass";
      els.perfStatusText.textContent = `Tela ${vw}×${vh} (${dpr}x) · Motor: Compositor ${engine}`;
    }
  }

  function setPerfMode(mode) {
    perfMode = mode === "60" || mode === "30" ? mode : "auto";
    localStorage.setItem("spindeck_perf_mode", perfMode);
    applyPerfMode();
  }
  document.querySelectorAll("[data-set-perf]").forEach((b) => b.addEventListener("click", () => setPerfMode(b.dataset.setPerf)));
  window.addEventListener("resize", applyPerfMode);
  applyPerfMode();

  function ensureSpinAnim(key, el) {
    if (!el || typeof el.animate !== "function") return null;
    if (!spinAnims[key]) {
      spinAnims[key] = el.animate(
        [
          { transform: "translate3d(0,0,0) rotate(0deg)" },
          { transform: "translate3d(0,0,0) rotate(360deg)" }
        ],
        { duration: 1800, iterations: Infinity, easing: "linear" }
      );
      spinAnims[key].pause();
    }
    return spinAnims[key];
  }

  function setAnimState(key, el, active, rate) {
    const anim = ensureSpinAnim(key, el);
    if (!anim) return;
    if (active && rate > 0.05) {
      if (Math.abs(anim.playbackRate - rate) > 0.01) anim.playbackRate = rate;
      if (anim.playState !== "running") anim.play();
    } else if (anim.playState === "running") {
      anim.pause();
    }
  }

  function syncSpinPlayback() {
    const trk = currentState && currentState.track;
    const playing = !!(trk && (trk.isPlaying || trk.loading));
    const shouldSpin = playing && !isFlippingNow;
    const baseRate = (rpm45 ? 1.35 : 1.0) * pitchSpeed;
    const lyricsTab = document.getElementById("tab-lyrics");
    const lyricsVisible = !!(lyricsTab && lyricsTab.classList.contains("active"));
    const playerTab = document.getElementById("tab-player");
    const playerVisible = !playerTab || playerTab.classList.contains("active");

    const slipmatVisible = isTransparentVinyl() || currentVinylInch < 12;
    setAnimState("disc", els.vinylDisc, shouldSpin && playerVisible, baseRate);
    setAnimState("slipmat", els.slipmatLayer, shouldSpin && playerVisible && slipmatSpin && slipmatVisible, baseRate);
    setAnimState("pulley", els.motorPulleyHead, shouldSpin && playerVisible && document.body.getAttribute("data-chassis") === "belt", baseRate * 3.8);
    setAnimState("lyrics", els.lyricsFloatingDisc, shouldSpin && lyricsVisible, baseRate);
  }

  function syncDiscSpeed() {
    syncSpinPlayback();
  }

  function applyRpm() {
    els.btnSpeed33.classList.toggle("active", !rpm45);
    els.btnSpeed45.classList.toggle("active", rpm45);
    const rpmTxt = rpm45 ? "45" : "33⅓";
    els.labelRpmText.textContent = rpmTxt;
    if (els.lyricsRpmText) els.lyricsRpmText.textContent = rpmTxt;
    localStorage.setItem("spindeck_rpm", rpm45 ? "45" : "33");
    syncDiscSpeed();
  }
  applyRpm();
  els.btnSpeed33.addEventListener("click", () => { rpm45 = false; applyRpm(); });
  els.btnSpeed45.addEventListener("click", () => { rpm45 = true; applyRpm(); });

  function updatePitchUi(speed, pushToNative) {
    pitchSpeed = Math.max(0.9, Math.min(1.1, Math.round(speed * 200) / 200));
    if (Math.abs(pitchSpeed - 1.0) < 0.008) pitchSpeed = 1.0;
    const pct = (pitchSpeed - 1.0) * 100;
    // Map 1.10 -> top (4px), 1.00 -> center (52px), 0.90 -> bottom (100px)
    const norm = (1.1 - pitchSpeed) / 0.2;
    const topPx = 4 + norm * 96;
    els.pitchThumb.style.top = topPx.toFixed(1) + "px";
    els.pitchLed.classList.toggle("quartz", pitchSpeed === 1.0);
    els.pitchValueLabel.textContent = pitchSpeed === 1.0 ? "PITCH 0%" : `PITCH ${pct > 0 ? "+" : ""}${pct.toFixed(1)}%`;
    localStorage.setItem("spindeck_pitch", String(pitchSpeed));
    syncDiscSpeed();
    if (pushToNative && bridge) bridge.setPitch(pitchSpeed);
  }
  updatePitchUi(pitchSpeed, false);

  let pitchDragging = false;
  function handlePitchPointer(clientY) {
    const rect = els.pitchTrack.getBoundingClientRect();
    const rel = Math.max(0, Math.min(1, (clientY - rect.top - 8) / Math.max(1, rect.height - 16)));
    const nextSpeed = 1.1 - rel * 0.2;
    updatePitchUi(nextSpeed, true);
  }
  els.pitchTrack.addEventListener("pointerdown", (e) => {
    pitchDragging = true;
    els.pitchTrack.setPointerCapture(e.pointerId);
    handlePitchPointer(e.clientY);
  });
  els.pitchTrack.addEventListener("pointermove", (e) => {
    if (pitchDragging) handlePitchPointer(e.clientY);
  });
  els.pitchTrack.addEventListener("pointerup", () => { pitchDragging = false; });
  els.pitchTrack.addEventListener("dblclick", (e) => {
    e.stopPropagation();
    updatePitchUi(1.0, true);
  });

  // Web Audio Ambient Mixer
  let audioCtx = null;
  let crackleGain = null;
  let rainGain = null;
  let fireGain = null;

  function ensureAmbientAudio() {
    if (audioCtx) return;
    const AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return;
    audioCtx = new AC();
    const sr = audioCtx.sampleRate;

    const crackleBuf = audioCtx.createBuffer(1, sr * 4, sr);
    const cd = crackleBuf.getChannelData(0);
    let pink0 = 0, pink1 = 0, pink2 = 0;
    let popEnv = 0;
    let popSign = 1;
    for (let i = 0; i < cd.length; i++) {
      const w = Math.random() * 2 - 1;
      pink0 = 0.996 * pink0 + w * 0.032;
      pink1 = 0.98 * pink1 + w * 0.04;
      pink2 = 0.9 * pink2 + w * 0.06;
      if (Math.random() < 0.00055) {
        popEnv = 0.42 + Math.random() * 0.58;
        popSign = Math.random() < 0.5 ? 1 : -1;
      } else if (Math.random() < 0.0022 && popEnv < 0.08) {
        popEnv = 0.14 + Math.random() * 0.22;
        popSign = Math.random() < 0.5 ? 1 : -1;
      }
      popEnv *= 0.968;
      const surface = (pink0 + pink1 + pink2) * 0.14;
      cd[i] = Math.max(-1, Math.min(1, surface + popSign * popEnv * (0.45 + Math.random() * 0.55)));
    }
    const cSrc = audioCtx.createBufferSource();
    cSrc.buffer = crackleBuf;
    cSrc.loop = true;
    const cHp = audioCtx.createBiquadFilter();
    cHp.type = "highpass";
    cHp.frequency.value = 150;
    const cLp = audioCtx.createBiquadFilter();
    cLp.type = "lowpass";
    cLp.frequency.value = 6800;
    crackleGain = audioCtx.createGain();
    crackleGain.gain.value = 0;
    cSrc.connect(cHp);
    cHp.connect(cLp);
    cLp.connect(crackleGain);
    crackleGain.connect(audioCtx.destination);
    cSrc.start();

    const rainBuf = audioCtx.createBuffer(1, sr * 3, sr);
    const rd = rainBuf.getChannelData(0);
    let b0 = 0, b1 = 0, b2 = 0;
    for (let i = 0; i < rd.length; i++) {
      const w = Math.random() * 2 - 1;
      b0 = 0.997 * b0 + w * 0.029;
      b1 = 0.985 * b1 + w * 0.032;
      b2 = 0.950 * b2 + w * 0.048;
      rd[i] = (b0 + b1 + b2 + w * 0.08) * 0.35;
    }
    const rSrc = audioCtx.createBufferSource();
    rSrc.buffer = rainBuf;
    rSrc.loop = true;
    const rFilter = audioCtx.createBiquadFilter();
    rFilter.type = "lowpass";
    rFilter.frequency.value = 2200;
    rainGain = audioCtx.createGain();
    rainGain.gain.value = 0;
    rSrc.connect(rFilter);
    rFilter.connect(rainGain);
    rainGain.connect(audioCtx.destination);
    rSrc.start();

    const fireBuf = audioCtx.createBuffer(1, sr * 3, sr);
    const fd = fireBuf.getChannelData(0);
    let last = 0;
    for (let i = 0; i < fd.length; i++) {
      const w = Math.random() * 2 - 1;
      last = (last + 0.03 * w) / 1.03;
      const snap = Math.random() < 0.0007 ? (Math.random() * 2 - 1) * 0.65 : 0;
      fd[i] = last * 1.4 + snap;
    }
    const fSrc = audioCtx.createBufferSource();
    fSrc.buffer = fireBuf;
    fSrc.loop = true;
    const fFilter = audioCtx.createBiquadFilter();
    fFilter.type = "lowpass";
    fFilter.frequency.value = 750;
    fireGain = audioCtx.createGain();
    fireGain.gain.value = 0;
    fSrc.connect(fFilter);
    fFilter.connect(fireGain);
    fireGain.connect(audioCtx.destination);
    fSrc.start();
  }

  let lastAmbientSyncSig = "";
  function updateAmbientAudio() {
    const previewingCrackle = Date.now() < cracklePreviewUntil;
    if (bridge && bridge.setAmbientMix) {
      const sig = `${mix.crackle}|${mix.rain}|${mix.fire}|${previewingCrackle ? 1 : 0}|${ambientOnExternal ? 1 : 0}`;
      if (sig === lastAmbientSyncSig) return;
      lastAmbientSyncSig = sig;
      try {
        bridge.setAmbientMix(mix.crackle, mix.rain, mix.fire, previewingCrackle, ambientOnExternal);
      } catch (e) {
      }
      return;
    }

    const anyOn = mix.crackle > 0 || mix.rain > 0 || mix.fire > 0;
    const trackPlaying = !!(currentState && currentState.track && currentState.track.isPlaying);
    const allowCrackle = mix.crackle > 0 && (trackPlaying || previewingCrackle);
    const allowRoom = mix.rain > 0 || mix.fire > 0;

    if (!anyOn || (!allowCrackle && !allowRoom)) {
      if (audioCtx && crackleGain && rainGain && fireGain) {
        const t = audioCtx.currentTime;
        crackleGain.gain.setTargetAtTime(0, t, 0.15);
        rainGain.gain.setTargetAtTime(0, t, 0.15);
        fireGain.gain.setTargetAtTime(0, t, 0.15);
      }
      return;
    }

    try {
      ensureAmbientAudio();
      if (!audioCtx) return;
      if (audioCtx.state === "suspended") audioCtx.resume();
      const t = audioCtx.currentTime;
      crackleGain.gain.setTargetAtTime(allowCrackle ? (mix.crackle / 100) * 0.58 : 0, t, 0.14);
      rainGain.gain.setTargetAtTime((mix.rain / 100) * 0.35, t, 0.2);
      fireGain.gain.setTargetAtTime((mix.fire / 100) * 0.42, t, 0.2);
    } catch (e) {
    }
  }

  function bindMixerSlider(el, valEl, key, storageKey) {
    el.value = mix[key];
    valEl.textContent = mix[key] + "%";
    el.addEventListener("input", () => {
      mix[key] = Number(el.value);
      valEl.textContent = mix[key] + "%";
      localStorage.setItem(storageKey, String(mix[key]));
      if (key === "crackle") {
        cracklePreviewUntil = Date.now() + 3500;
        clearTimeout(cracklePreviewTimer);
        cracklePreviewTimer = setTimeout(updateAmbientAudio, 3600);
      }
      updateAmbientAudio();
    });
  }
  bindMixerSlider(els.mixCrackle, els.valCrackle, "crackle", "spindeck_mix_crackle");
  bindMixerSlider(els.mixRain, els.valRain, "rain", "spindeck_mix_rain");
  bindMixerSlider(els.mixFire, els.valFire, "fire", "spindeck_mix_fire");
  updateAmbientAudio();

  els.chkAmbientExternal.checked = ambientOnExternal;
  els.chkAmbientExternal.addEventListener("change", () => {
    ambientOnExternal = els.chkAmbientExternal.checked;
    localStorage.setItem("spindeck_amb_ext", ambientOnExternal ? "1" : "0");
    updateAmbientAudio();
  });

  // Rain / Bokeh Canvas
  function updateAmbientCanvasState() {
    const room = document.body.getAttribute("data-room");
    const needAnim = room === "rainy" || room === "midnight";
    if (!needAnim) {
      if (canvasRaf) cancelAnimationFrame(canvasRaf);
      canvasRaf = null;
      const ctx = els.ambientCanvas.getContext("2d");
      if (ctx) ctx.clearRect(0, 0, els.ambientCanvas.width, els.ambientCanvas.height);
      return;
    }
    if (canvasRaf) return;
    const canvas = els.ambientCanvas;
    const ctx = canvas.getContext("2d");
    rainDrops = Array.from({ length: 42 }, () => ({
      x: Math.random() * 1280,
      y: Math.random() * 720,
      len: 10 + Math.random() * 18,
      spd: 2.2 + Math.random() * 2.8,
      r: 2 + Math.random() * 4,
      alpha: 0.08 + Math.random() * 0.16
    }));
    let lastAmbientTick = 0;
    const frame = (now) => {
      const r = document.body.getAttribute("data-room");
      if (r !== "rainy" && r !== "midnight") {
        canvasRaf = null;
        return;
      }
      const eco = document.body.classList.contains("perf-eco");
      if (eco && now - lastAmbientTick < 44) {
        canvasRaf = requestAnimationFrame(frame);
        return;
      }
      lastAmbientTick = now;
      const limit = eco ? 20 : rainDrops.length;
      if (canvas.width !== window.innerWidth || canvas.height !== window.innerHeight) {
        canvas.width = window.innerWidth;
        canvas.height = window.innerHeight;
      }
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      if (r === "rainy") {
        ctx.strokeStyle = "rgba(180, 215, 240, 0.18)";
        ctx.lineWidth = 1.2;
        for (let i = 0; i < limit; i++) {
          const d = rainDrops[i];
          ctx.beginPath();
          ctx.moveTo(d.x, d.y);
          ctx.lineTo(d.x - 2, d.y + d.len);
          ctx.stroke();
          d.y += d.spd * (eco ? 3.2 : 2.2);
          d.x -= 0.4;
          if (d.y > canvas.height) {
            d.y = -20;
            d.x = Math.random() * canvas.width;
          }
        }
      } else if (r === "midnight") {
        for (let i = 0; i < limit; i++) {
          const d = rainDrops[i];
          ctx.fillStyle = "rgba(135, 185, 255, " + (d.alpha * 0.5) + ")";
          ctx.beginPath();
          ctx.arc(d.x, d.y, d.r * 3, 0, Math.PI * 2);
          ctx.fill();
          d.y -= d.spd * (eco ? 0.28 : 0.18);
          if (d.y < -30) {
            d.y = canvas.height + 30;
            d.x = Math.random() * canvas.width;
          }
        }
      }
      canvasRaf = requestAnimationFrame(frame);
    };
    canvasRaf = requestAnimationFrame(frame);
  }
  updateAmbientCanvasState();

  function sampleCoverColor(src) {
    if (!src || src === lastSampledArt) return;
    lastSampledArt = src;
    const img = new Image();
    img.crossOrigin = "anonymous";
    img.onload = () => {
      try {
        const c = els.colorSampler.getContext("2d");
        c.drawImage(img, 0, 0, 16, 16);
        const data = c.getImageData(0, 0, 16, 16).data;
        let r = 0, g = 0, b = 0, n = 0;
        for (let i = 0; i < data.length; i += 4) {
          const lum = data[i] * 0.3 + data[i + 1] * 0.59 + data[i + 2] * 0.11;
          if (lum > 22 && lum < 235) {
            r += data[i];
            g += data[i + 1];
            b += data[i + 2];
            n++;
          }
        }
        if (n > 0) {
          r = Math.round(r / n);
          g = Math.round(g / n);
          b = Math.round(b / n);
          const c1 = `rgb(${r},${g},${b})`;
          const c2 = `rgb(${Math.round(r * 0.34)},${Math.round(g * 0.34)},${Math.round(b * 0.34)})`;
          const c3 = `rgb(${Math.min(255, Math.round(r * 1.35 + 30))},${Math.min(255, Math.round(g * 1.35 + 30))},${Math.min(255, Math.round(b * 1.35 + 30))})`;
          adaptivePalette = [c1, c2, c3];
          document.documentElement.style.setProperty("--adaptive-1", c1);
          document.documentElement.style.setProperty("--adaptive-2", c2);
          if (document.body.getAttribute("data-vinyl") === "adaptive") {
            renderVinylTexture("adaptive");
          }
        }
      } catch (e) {
      }
    };
    img.src = src;
  }

  function cleanMeta(str) {
    return (str || "")
      .replace(/\(feat\.[^)]*\)/gi, "")
      .replace(/\[[^\]]*\]/g, "")
      .replace(/\(remaster[^)]*\)/gi, "")
      .trim();
  }

  function fetchWebCover(title, artist, album) {
    const qTitle = cleanMeta(title);
    const qArtist = cleanMeta(artist);
    if (!qTitle || qTitle.toLowerCase() === "file") return;
    const key = (qTitle + "|" + qArtist + "|" + (album || "")).toLowerCase();
    if (webArtCache.has(key) || webArtPending.has(key)) return;
    webArtPending.add(key);

    const term = [qArtist !== "Local Folder" && qArtist !== "Unknown Artist" ? qArtist : "", album || qTitle]
      .filter(Boolean)
      .join(" ");
    const url = "https://itunes.apple.com/search?term=" + encodeURIComponent(term) + "&media=music&limit=5";
    fetch(url)
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        webArtPending.delete(key);
        const hit = data && Array.isArray(data.results) ? data.results.find((x) => x.artworkUrl100) : null;
        if (hit && hit.artworkUrl100) {
          const hiRes = hit.artworkUrl100.replace("100x100bb", "600x600bb");
          webArtCache.set(key, hiRes);
          if (currentState) applyState(currentState);
        } else {
          webArtCache.set(key, "");
        }
      })
      .catch(() => {
        webArtPending.delete(key);
      });
  }

  // Built-in TIDAL Client UI
  function callTidal(action, arg1, arg2) {
    return new Promise((resolve) => {
      if (!bridge) return resolve({ ok: false, error: "Bridge indisponível" });
      const id = "t_" + (++tidalReqSeq);
      tidalCallbacks.set(id, resolve);
      bridge.fetchTidal(id, action, arg1 || "", arg2 || "");
    });
  }

  window.__onSpinDeckTidalData = function (reqId, res) {
    const fn = tidalCallbacks.get(reqId);
    if (fn) {
      tidalCallbacks.delete(reqId);
      fn(res || { ok: false });
    }
  };

  window.__onSpinDeckTidalStatus = function (status) {
    tidalAccount = status || { signedIn: false };
    const signed = !!tidalAccount.signedIn;
    els.tidalLoginBox.classList.toggle("hidden", signed);
    els.tidalBrowseBox.classList.toggle("hidden", !signed);
    if (els.railTidalBtn) els.railTidalBtn.classList.toggle("hidden", !signed);
    if (els.btnQuickTidal) els.btnQuickTidal.classList.toggle("hidden", !signed);
    if (els.btnSettingsTidal) {
      els.btnSettingsTidal.textContent = signed ? "Abrir TIDAL" : "Conectar TIDAL";
    }
    if (els.btnSettingsTidalSignOut) {
      els.btnSettingsTidalSignOut.classList.toggle("hidden", !signed);
    }
    if (signed && document.getElementById("tab-tidal").classList.contains("active")) {
      loadTidalTab(tidalTab);
    }
  };

  window.__onSpinDeckTidalAuth = function (res) {
    if (res && res.ok) {
      els.tidalAuthMsg.textContent = "Conectado com sucesso!";
      loadTidalTab("favorites");
    } else {
      els.tidalAuthMsg.textContent = (res && res.error) || "Falha ao conectar TIDAL.";
    }
  };

  document.getElementById("btnTidalSignIn").addEventListener("click", () => {
    els.tidalAuthMsg.textContent = "Abrindo login oficial do TIDAL...";
    if (bridge) bridge.loginTidal();
  });
  if (els.btnSettingsTidalSignOut) {
    els.btnSettingsTidalSignOut.addEventListener("click", () => {
      if (bridge) bridge.logoutTidal();
      els.tidalContentGrid.innerHTML = "";
      if (document.getElementById("tab-tidal").classList.contains("active")) openTab("settings");
    });
  }

  // --- Built-in YouTube Music (InnerTube) ---
  function fetchYtm(action, arg1, arg2) {
    return new Promise((resolve) => {
      if (!bridge || !bridge.fetchYtm) return resolve({ ok: false, error: "Bridge indisponível" });
      const id = "y_" + (++ytmReqSeq);
      ytmCallbacks.set(id, resolve);
      bridge.fetchYtm(id, action, arg1 || "", arg2 || "");
    });
  }

  window.__onSpinDeckYtmData = function (reqId, ok, dataOrErr) {
    const fn = ytmCallbacks.get(reqId);
    if (fn) {
      ytmCallbacks.delete(reqId);
      if (ok) fn({ ok: true, data: dataOrErr || {} });
      else fn({ ok: false, error: dataOrErr || "Erro no YouTube Music" });
    }
  };

  window.__onSpinDeckYtmStatus = function (status) {
    ytmAccount = status || { active: false, signedIn: false, mode: "off" };
    const active = !!ytmAccount.active;
    const signed = !!ytmAccount.signedIn;
    if (els.railYtmBtn) els.railYtmBtn.classList.toggle("hidden", !active);
    if (els.btnQuickYtm) els.btnQuickYtm.classList.toggle("hidden", !active);
    if (els.btnSettingsYtmGuest) els.btnSettingsYtmGuest.classList.toggle("hidden", active);
    if (els.btnSettingsYtmSignOut) els.btnSettingsYtmSignOut.classList.toggle("hidden", !active);
    if (els.btnSettingsYtmLogin) els.btnSettingsYtmLogin.textContent = signed ? "Reconectar Google" : "Conectar Conta Google";
    if (els.ytmSettingsStatus) {
      els.ytmSettingsStatus.textContent = signed
        ? "Conectado à Conta Google (visível no menu)"
        : (active ? "Catálogo Público ativo (visível no menu)" : "Desativado (oculto do menu)");
    }
    if (active && document.getElementById("tab-ytm") && document.getElementById("tab-ytm").classList.contains("active")) {
      loadYtmTab(ytmTab);
    }
  };

  window.__onSpinDeckYtmAuth = function (res) {
    if (res && res.ok) {
      showDeckToast("YouTube Music conectado!");
      if (els.ytmContentGrid) els.ytmContentGrid.innerHTML = "";
    }
  };

  if (els.btnSettingsYtmGuest) {
    els.btnSettingsYtmGuest.addEventListener("click", () => {
      if (bridge && bridge.setYtmGuest) bridge.setYtmGuest(true);
      showDeckToast("YouTube Music adicionado ao menu");
    });
  }
  if (els.btnSettingsYtmLogin) {
    els.btnSettingsYtmLogin.addEventListener("click", () => {
      if (bridge && bridge.loginYtm) bridge.loginYtm();
    });
  }
  if (els.btnSettingsYtmSignOut) {
    els.btnSettingsYtmSignOut.addEventListener("click", () => {
      if (bridge && bridge.logoutYtm) bridge.logoutYtm();
      if (els.ytmContentGrid) els.ytmContentGrid.innerHTML = "";
      if (document.getElementById("tab-ytm").classList.contains("active")) openTab("settings");
    });
  }

  function updateYtmSearchClearBtn() {
    if (!els.btnYtmSearchClear || !els.ytmSearchInput) return;
    els.btnYtmSearchClear.classList.toggle("hidden", els.ytmSearchInput.value.trim().length === 0);
  }

  function clearYtmSearchToAlbums() {
    if (els.ytmSearchInput) els.ytmSearchInput.value = "";
    updateYtmSearchClearBtn();
    ytmTab = "albums";
    document.querySelectorAll(".subtab-btn[data-ytm-tab]").forEach((b) => {
      b.classList.toggle("active", b.dataset.ytmTab === "albums");
    });
    loadYtmTab("albums");
  }

  document.querySelectorAll(".subtab-btn[data-ytm-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      ytmTab = btn.dataset.ytmTab;
      if (els.ytmSearchInput) els.ytmSearchInput.value = "";
      updateYtmSearchClearBtn();
      document.querySelectorAll(".subtab-btn[data-ytm-tab]").forEach((b) => b.classList.toggle("active", b === btn));
      loadYtmTab(ytmTab);
    });
  });

  const btnYtmSearch = document.getElementById("btnYtmSearch");
  if (btnYtmSearch) {
    btnYtmSearch.addEventListener("click", () => {
      const q = els.ytmSearchInput.value.trim();
      if (q) runYtmSearch(q);
      else clearYtmSearchToAlbums();
    });
  }
  if (els.ytmSearchInput) {
    els.ytmSearchInput.addEventListener("input", updateYtmSearchClearBtn);
    els.ytmSearchInput.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        const q = els.ytmSearchInput.value.trim();
        if (q) runYtmSearch(q);
        else clearYtmSearchToAlbums();
      }
    });
  }
  if (els.btnYtmSearchClear) els.btnYtmSearchClear.addEventListener("click", clearYtmSearchToAlbums);

  const btnYtmArtistBack = document.getElementById("btnYtmArtistBack");
  if (btnYtmArtistBack) {
    btnYtmArtistBack.addEventListener("click", () => {
      if (els.ytmArtistHeader) els.ytmArtistHeader.classList.add("hidden");
      if (lastYtmNonArtistState && lastYtmNonArtistState.query) runYtmSearch(lastYtmNonArtistState.query);
      else loadYtmTab(ytmTab);
    });
  }

  function renderYtmTracks(tracks, label) {
    els.ytmContentGrid.className = "tidal-content grid";
    els.ytmContentGrid.innerHTML = "";
    tracks.forEach((tr, idx) => {
      const card = document.createElement("div");
      card.className = "album-card media-card";
      card.tabIndex = 0;
      const img = document.createElement("img");
      img.className = "album-cover";
      img.src = tr.coverUrl || "";
      img.alt = tr.title || "";
      const info = document.createElement("div");
      info.className = "album-info";
      const tEl = document.createElement("div");
      tEl.className = "album-title";
      tEl.textContent = tr.title || "Faixa";
      const sEl = document.createElement("div");
      sEl.className = "album-sub";
      sEl.textContent = tr.artist || "";
      info.appendChild(tEl);
      info.appendChild(sEl);
      card.appendChild(img);
      card.appendChild(info);
      const playIt = () => {
        if (bridge && bridge.playYtmQueue) {
          bridge.playYtmQueue(JSON.stringify(tracks), idx, label || tr.album || "YouTube Music");
          openTab("player");
        }
      };
      card.addEventListener("click", playIt);
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " " || e.keyCode === 23) {
          e.preventDefault();
          playIt();
        }
      });
      els.ytmContentGrid.appendChild(card);
    });
  }

  function renderYtmCollections(items, kind) {
    els.ytmContentGrid.className = "tidal-content grid";
    els.ytmContentGrid.innerHTML = "";
    items.forEach((item) => {
      const card = document.createElement("div");
      card.className = "album-card media-card";
      card.tabIndex = 0;
      const img = document.createElement("img");
      img.className = "album-cover" + (kind === "artist" ? " round-art" : "");
      img.src = item.coverUrl || item.picture || "";
      img.alt = item.title || item.name || "";
      const info = document.createElement("div");
      info.className = "album-info";
      const tEl = document.createElement("div");
      tEl.className = "album-title";
      tEl.textContent = item.title || item.name || "Sem título";
      const sEl = document.createElement("div");
      sEl.className = "album-sub";
      sEl.textContent = kind === "artist" ? "Artista · YT Music" : (item.artist || "YouTube Music");
      info.appendChild(tEl);
      info.appendChild(sEl);
      card.appendChild(img);
      card.appendChild(info);
      const openIt = () => {
        if (kind === "artist") openYtmArtist(item.id, item.name);
        else openYtmCollection(item);
      };
      card.addEventListener("click", openIt);
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " " || e.keyCode === 23) {
          e.preventDefault();
          openIt();
        }
      });
      els.ytmContentGrid.appendChild(card);
    });
  }

  async function openYtmCollection(item) {
    if (!item || !item.id) return;
    els.ytmStatus.textContent = "Abrindo " + (item.title || "álbum") + "...";
    const res = await fetchYtm("collection", item.id, item.title || "");
    if (!res.ok || !res.data || !Array.isArray(res.data.items) || res.data.items.length === 0) {
      els.ytmStatus.textContent = res.error || "Nenhuma faixa encontrada.";
      return;
    }
      const resData = res.data;
      const tracks = resData.items.map((t) => ({
        ...t,
        coverUrl: t.coverUrl || resData.coverUrl || item.coverUrl || "",
        artist: (t.artist && t.artist !== "YouTube Music") ? t.artist : (resData.artist || item.artist || "YouTube Music"),
        artistId: t.artistId || resData.artistId || ""
      }));
    if (bridge && bridge.playYtmQueue) {
      bridge.playYtmQueue(JSON.stringify(tracks), 0, item.title || res.data.title || "YouTube Music");
      openTab("player");
    }
  }

  async function openYtmArtist(browseId, name) {
    if (!browseId) return;
    els.ytmStatus.textContent = "Carregando " + (name || "artista") + "...";
    const res = await fetchYtm("artist_albums", browseId, name || "");
    if (!res.ok || !res.data) {
      els.ytmStatus.textContent = res.error || "Erro ao carregar artista.";
      return;
    }
    const d = res.data;
    if (els.ytmArtistHeader) {
      els.ytmArtistHeader.classList.remove("hidden");
      if (els.ytmArtistPic) els.ytmArtistPic.src = d.picture || "";
      if (els.ytmArtistName) els.ytmArtistName.textContent = d.name || name || "Artista";
      if (els.ytmArtistSub) els.ytmArtistSub.textContent = "YouTube Music";
    }
    if (Array.isArray(d.albums) && d.albums.length > 0) {
      els.ytmStatus.textContent = d.albums.length + " álbuns encontrados";
      renderYtmCollections(d.albums, "album");
    } else if (Array.isArray(d.tracks) && d.tracks.length > 0) {
      els.ytmStatus.textContent = d.tracks.length + " faixas encontradas";
      renderYtmTracks(d.tracks, d.name || "YouTube Music");
    } else {
      els.ytmStatus.textContent = "Nenhum lançamento encontrado.";
      els.ytmContentGrid.innerHTML = "";
    }
  }

  async function loadYtmTab(tab) {
    if (!ytmAccount.active) return;
    if (els.ytmArtistHeader) els.ytmArtistHeader.classList.add("hidden");
    lastYtmNonArtistState = { tab };
    els.ytmStatus.textContent = "Carregando YouTube Music...";
    els.ytmContentGrid.innerHTML = "";
    const res = await fetchYtm(tab);
    if (!res.ok || !res.data) {
      els.ytmStatus.textContent = res.error || "Erro ao carregar YouTube Music.";
      return;
    }
    const items = Array.isArray(res.data.items) ? res.data.items : [];
    if (items.length === 0) {
      els.ytmStatus.textContent = ytmAccount.signedIn ? "Nada encontrado na sua conta." : "Use a busca acima para encontrar qualquer música ou álbum.";
      return;
    }
    if (tab === "favorites") {
      els.ytmStatus.textContent = items.length + " músicas";
      renderYtmTracks(items, ytmAccount.signedIn ? "Curtidas YT Music" : "Em Alta YT Music");
    } else if (tab === "artists") {
      els.ytmStatus.textContent = items.length + " artistas";
      renderYtmCollections(items, "artist");
    } else {
      els.ytmStatus.textContent = items.length + (tab === "playlists" ? " playlists" : " álbuns");
      renderYtmCollections(items, tab === "playlists" ? "playlist" : "album");
    }
  }

  async function runYtmSearch(query) {
    if (els.ytmArtistHeader) els.ytmArtistHeader.classList.add("hidden");
    lastYtmNonArtistState = { query };
    els.ytmStatus.textContent = 'Buscando "' + query + '" no YouTube Music...';
    els.ytmContentGrid.innerHTML = "";
    const res = await fetchYtm("search", query);
    if (!res.ok || !res.data) {
      els.ytmStatus.textContent = res.error || "Erro na busca.";
      return;
    }
    const albums = Array.isArray(res.data.albums) ? res.data.albums : [];
    const tracks = Array.isArray(res.data.tracks) ? res.data.tracks : [];
    const artists = Array.isArray(res.data.artists) ? res.data.artists : [];
    const total = albums.length + tracks.length + artists.length;
    els.ytmStatus.textContent = total + ' resultados para "' + query + '"';
    if (albums.length > 0) renderYtmCollections(albums, "album");
    else if (tracks.length > 0) renderYtmTracks(tracks, "Busca: " + query);
    else if (artists.length > 0) renderYtmCollections(artists, "artist");
  }

  // --- Built-in Spotify (OAuth PKCE + Catalog/Estante) ---
  function fetchSpotify(action, arg1, arg2) {
    return new Promise((resolve) => {
      if (!bridge || !bridge.fetchSpotify) return resolve({ ok: false, error: "Bridge indisponível" });
      const id = "s_" + (++spotifyReqSeq);
      spotifyCallbacks.set(id, resolve);
      bridge.fetchSpotify(id, action, arg1 || "", arg2 || "");
    });
  }

  window.__onSpinDeckSpotifyData = function (reqId, ok, dataOrErr) {
    const fn = spotifyCallbacks.get(reqId);
    if (fn) {
      spotifyCallbacks.delete(reqId);
      if (ok) fn({ ok: true, data: dataOrErr || {} });
      else fn({ ok: false, error: dataOrErr || "Erro no Spotify" });
    }
  };

  window.__onSpinDeckSpotifyStatus = function (status) {
    spotifyAccount = status || { signedIn: false, displayName: "", product: "free" };
    const signed = !!spotifyAccount.signedIn;
    if (els.railSpotifyBtn) els.railSpotifyBtn.classList.toggle("hidden", !signed);
    if (els.btnQuickSpotify) els.btnQuickSpotify.classList.toggle("hidden", !signed);
    if (els.btnSettingsSpotifySignOut) els.btnSettingsSpotifySignOut.classList.toggle("hidden", !signed);
    if (els.btnSettingsSpotify) els.btnSettingsSpotify.textContent = signed ? "Abrir Spotify" : "Conectar Spotify";
    if (els.spotifySettingsStatus) {
      els.spotifySettingsStatus.textContent = signed
        ? "Conectado" + (spotifyAccount.displayName ? " como " + spotifyAccount.displayName : "") + " (visível no menu)"
        : "Desconectado (oculto do menu)";
    }
    if (signed && document.getElementById("tab-spotify") && document.getElementById("tab-spotify").classList.contains("active")) {
      loadSpotifyTab(spotifyTab);
    }
  };

  window.__onSpinDeckSpotifyAuth = function (res) {
    if (res && res.ok) {
      showDeckToast("Spotify conectado!");
      if (els.spotifyContentGrid) els.spotifyContentGrid.innerHTML = "";
      openTab("spotify");
    } else {
      showDeckToast((res && res.error) || "Falha ao conectar Spotify.");
    }
  };

  if (els.btnSettingsSpotify) {
    els.btnSettingsSpotify.addEventListener("click", () => {
      if (spotifyAccount.signedIn) openTab("spotify");
      else if (bridge && bridge.loginSpotify) bridge.loginSpotify();
    });
  }
  if (els.btnSettingsSpotifySignOut) {
    els.btnSettingsSpotifySignOut.addEventListener("click", () => {
      if (bridge && bridge.logoutSpotify) bridge.logoutSpotify();
      if (els.spotifyContentGrid) els.spotifyContentGrid.innerHTML = "";
      if (document.getElementById("tab-spotify").classList.contains("active")) openTab("settings");
    });
  }

  let remoteEnabledState = false;
  function refreshRemoteSettings() {
    if (!bridge || !bridge.getRemoteStatus) return;
    try {
      const st = JSON.parse(bridge.getRemoteStatus() || "{}");
      remoteEnabledState = !!st.enabled;
      if (els.btnSettingsRemote) {
        els.btnSettingsRemote.textContent = remoteEnabledState ? "Desativar Controle Remoto" : "Ativar Controle Remoto";
        els.btnSettingsRemote.classList.toggle("primary", !remoteEnabledState);
      }
      if (els.remoteSettingsStatus) {
        if (st.running && st.url) {
          els.remoteSettingsStatus.textContent = `Ativo em ${st.url}`;
        } else if (st.running) {
          els.remoteSettingsStatus.textContent = `Ativo na porta ${st.port || 9158} (verifique o IP Wi-Fi)`;
        } else if (st.error) {
          els.remoteSettingsStatus.textContent = `Erro: ${st.error}`;
        } else {
          els.remoteSettingsStatus.textContent = "Desativado (porta 9158)";
        }
      }
    } catch (_) {}
  }
  if (els.btnSettingsRemote) {
    els.btnSettingsRemote.addEventListener("click", () => {
      if (!bridge || !bridge.setRemoteEnabled) return;
      bridge.setRemoteEnabled(!remoteEnabledState);
      refreshRemoteSettings();
    });
  }
  refreshRemoteSettings();
  if (bridge && bridge.syncRemoteShelf) {
    bridge.syncRemoteShelf(JSON.stringify(tidalShelfAlbums));
  }
  pushRemoteUiSync();
  window.__remoteSetDimmer = (pct) => {
    const v = Math.max(0, Math.min(75, Number(pct) || 0));
    if (els.dimmerBar) els.dimmerBar.value = v;
    if (els.dimmerOverlay) els.dimmerOverlay.style.opacity = String(v / 100);
    localStorage.setItem("spindeck_dimmer", String(v));
    pushRemoteUiSync();
  };
  window.__remoteToggleSide = () => {
    if (typeof flipVinylSide === "function") {
      flipVinylSide();
      setTimeout(pushRemoteUiSync, 450);
    }
  };
  window.__remoteSetViewMode = (mode) => {
    if (mode === "studio" || mode === "center" || mode === "pure") {
      setLayout(mode);
      openTab("player");
    }
  };
  window.__remoteToggleFocus = () => {
    setFocusMode(!document.body.classList.contains("focus-mode"));
  };

  function updateSpotifySearchClearBtn() {
    if (!els.btnSpotifySearchClear || !els.spotifySearchInput) return;
    els.btnSpotifySearchClear.classList.toggle("hidden", els.spotifySearchInput.value.trim().length === 0);
  }
  function clearSpotifySearchToAlbums() {
    if (els.spotifySearchInput) els.spotifySearchInput.value = "";
    updateSpotifySearchClearBtn();
    spotifyTab = "albums";
    document.querySelectorAll(".subtab-btn[data-spotify-tab]").forEach((b) => {
      b.classList.toggle("active", b.dataset.spotifyTab === "albums");
    });
    loadSpotifyTab("albums");
  }
  document.querySelectorAll(".subtab-btn[data-spotify-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      spotifyTab = btn.dataset.spotifyTab;
      if (els.spotifySearchInput) els.spotifySearchInput.value = "";
      updateSpotifySearchClearBtn();
      document.querySelectorAll(".subtab-btn[data-spotify-tab]").forEach((b) => b.classList.toggle("active", b === btn));
      loadSpotifyTab(spotifyTab);
    });
  });
  const btnSpotifySearch = document.getElementById("btnSpotifySearch");
  if (btnSpotifySearch) {
    btnSpotifySearch.addEventListener("click", () => {
      const q = els.spotifySearchInput.value.trim();
      if (q) runSpotifySearch(q);
      else clearSpotifySearchToAlbums();
    });
  }
  if (els.spotifySearchInput) {
    els.spotifySearchInput.addEventListener("input", updateSpotifySearchClearBtn);
    els.spotifySearchInput.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        const q = els.spotifySearchInput.value.trim();
        if (q) runSpotifySearch(q);
        else clearSpotifySearchToAlbums();
      }
    });
  }
  if (els.btnSpotifySearchClear) els.btnSpotifySearchClear.addEventListener("click", clearSpotifySearchToAlbums);
  const btnSpotifyArtistBack = document.getElementById("btnSpotifyArtistBack");
  if (btnSpotifyArtistBack) {
    btnSpotifyArtistBack.addEventListener("click", () => {
      if (els.spotifyArtistHeader) els.spotifyArtistHeader.classList.add("hidden");
      if (lastSpotifyNonArtistState && lastSpotifyNonArtistState.query) runSpotifySearch(lastSpotifyNonArtistState.query);
      else loadSpotifyTab(spotifyTab);
    });
  }

  function renderSpotifyTracks(tracks, label) {
    els.spotifyContentGrid.className = "tidal-content grid";
    els.spotifyContentGrid.innerHTML = "";
    tracks.forEach((tr, idx) => {
      const card = document.createElement("div");
      card.className = "album-card media-card";
      card.tabIndex = 0;
      const img = document.createElement("img");
      img.className = "album-cover";
      img.src = tr.coverUrl || "";
      img.alt = tr.title || "";
      const info = document.createElement("div");
      info.className = "album-info";
      const tEl = document.createElement("div");
      tEl.className = "album-title";
      tEl.textContent = tr.title || "Faixa";
      const sEl = document.createElement("div");
      sEl.className = "album-sub";
      sEl.textContent = tr.artist || "";
      info.appendChild(tEl);
      info.appendChild(sEl);
      card.appendChild(img);
      card.appendChild(info);
      const playIt = () => {
        if (bridge && bridge.playSpotifyQueue) {
          bridge.playSpotifyQueue(JSON.stringify(tracks), idx, label || tr.album || "Spotify");
          openTab("player");
        }
      };
      card.addEventListener("click", playIt);
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " " || e.keyCode === 23) { e.preventDefault(); playIt(); }
      });
      els.spotifyContentGrid.appendChild(card);
    });
  }

  function renderSpotifyCollections(items, kind) {
    els.spotifyContentGrid.className = "tidal-content grid";
    els.spotifyContentGrid.innerHTML = "";
    items.forEach((item) => {
      const card = document.createElement("div");
      card.className = "album-card media-card";
      card.tabIndex = 0;
      const img = document.createElement("img");
      img.className = "album-cover" + (kind === "artist" ? " round-art" : "");
      img.src = item.coverUrl || item.picture || "";
      img.alt = item.title || item.name || "";
      const info = document.createElement("div");
      info.className = "album-info";
      const tEl = document.createElement("div");
      tEl.className = "album-title";
      tEl.textContent = item.title || item.name || "Sem título";
      const sEl = document.createElement("div");
      sEl.className = "album-sub";
      sEl.textContent = kind === "artist" ? "Artista · Spotify" : (item.artist || "Spotify");
      info.appendChild(tEl);
      info.appendChild(sEl);
      card.appendChild(img);
      card.appendChild(info);
      const openIt = () => {
        if (kind === "artist") openSpotifyArtist(item.id, item.name);
        else openSpotifyCollection(kind, item);
      };
      card.addEventListener("click", openIt);
      card.addEventListener("keydown", (e) => {
        if (e.key === "Enter" || e.key === " " || e.keyCode === 23) { e.preventDefault(); openIt(); }
      });
      els.spotifyContentGrid.appendChild(card);
    });
  }

  async function openSpotifyCollection(kind, item) {
    if (!item || !item.id) return;
    els.spotifyStatus.textContent = "Abrindo " + (item.title || "coleção") + "...";
    const res = await fetchSpotify("collection", kind === "playlist" ? "playlist" : "album", item.id);
    if (!res.ok || !res.data || !Array.isArray(res.data.items) || res.data.items.length === 0) {
      els.spotifyStatus.textContent = res.error || "Nenhuma faixa encontrada.";
      return;
    }
    const resData = res.data;
    const tracks = resData.items.map((t) => ({
      ...t,
      coverUrl: t.coverUrl || resData.coverUrl || item.coverUrl || "",
      artist: t.artist || resData.artist || item.artist || "Spotify"
    }));
    if (bridge && bridge.playSpotifyQueue) {
      bridge.playSpotifyQueue(JSON.stringify(tracks), 0, item.title || resData.title || "Spotify");
      openTab("player");
    }
  }

  async function openSpotifyArtist(artistId, name) {
    els.spotifyStatus.textContent = "Carregando " + (name || "artista") + "...";
    const res = await fetchSpotify("artist_albums", artistId || "", name || "");
    if (!res.ok || !res.data) {
      els.spotifyStatus.textContent = res.error || "Erro ao carregar artista.";
      return;
    }
    const d = res.data;
    if (els.spotifyArtistHeader) {
      els.spotifyArtistHeader.classList.remove("hidden");
      if (els.spotifyArtistPic) els.spotifyArtistPic.src = d.picture || "";
      if (els.spotifyArtistName) els.spotifyArtistName.textContent = d.name || name || "Artista";
      if (els.spotifyArtistSub) els.spotifyArtistSub.textContent = "Spotify";
    }
    const albums = Array.isArray(d.albums) ? d.albums : [];
    els.spotifyStatus.textContent = albums.length + " lançamentos encontrados";
    renderSpotifyCollections(albums, "album");
  }

  async function loadSpotifyTab(tab) {
    if (!spotifyAccount.signedIn) return;
    if (els.spotifyArtistHeader) els.spotifyArtistHeader.classList.add("hidden");
    lastSpotifyNonArtistState = { tab };
    els.spotifyStatus.textContent = "Carregando Spotify...";
    els.spotifyContentGrid.innerHTML = "";
    const res = await fetchSpotify(tab);
    if (!res.ok || !res.data) {
      els.spotifyStatus.textContent = res.error || "Erro ao carregar Spotify.";
      return;
    }
    const items = Array.isArray(res.data.items) ? res.data.items : [];
    if (items.length === 0) {
      els.spotifyStatus.textContent = "Nenhum item encontrado nesta seção.";
      return;
    }
    if (tab === "favorites") {
      els.spotifyStatus.textContent = items.length + " músicas curtidas";
      renderSpotifyTracks(items, "Curtidas Spotify");
    } else if (tab === "artists") {
      els.spotifyStatus.textContent = items.length + " artistas";
      renderSpotifyCollections(items, "artist");
    } else {
      els.spotifyStatus.textContent = items.length + (tab === "playlists" ? " playlists" : " álbuns");
      renderSpotifyCollections(items, tab === "playlists" ? "playlist" : "album");
    }
  }

  async function runSpotifySearch(query) {
    if (els.spotifyArtistHeader) els.spotifyArtistHeader.classList.add("hidden");
    lastSpotifyNonArtistState = { query };
    els.spotifyStatus.textContent = 'Buscando "' + query + '" no Spotify...';
    els.spotifyContentGrid.innerHTML = "";
    const res = await fetchSpotify("search", query);
    if (!res.ok || !res.data) {
      els.spotifyStatus.textContent = res.error || "Erro na busca.";
      return;
    }
    const albums = Array.isArray(res.data.albums) ? res.data.albums : [];
    const tracks = Array.isArray(res.data.tracks) ? res.data.tracks : [];
    const artists = Array.isArray(res.data.artists) ? res.data.artists : [];
    els.spotifyStatus.textContent = (albums.length + tracks.length + artists.length) + ' resultados para "' + query + '"';
    if (albums.length > 0) renderSpotifyCollections(albums, "album");
    else if (tracks.length > 0) renderSpotifyTracks(tracks, "Busca: " + query);
    else if (artists.length > 0) renderSpotifyCollections(artists, "artist");
  }

  function updateTidalSearchClearBtn() {
    if (!els.btnTidalSearchClear) return;
    const hasVal = els.tidalSearchInput.value.trim().length > 0;
    els.btnTidalSearchClear.classList.toggle("hidden", !hasVal);
  }

  function clearSearchToAlbums() {
    els.tidalSearchInput.value = "";
    updateTidalSearchClearBtn();
    tidalTab = "albums";
    document.querySelectorAll(".subtab-btn[data-tidal-tab]").forEach((b) => {
      b.classList.toggle("active", b.dataset.tidalTab === "albums");
    });
    loadTidalTab("albums");
  }

  document.querySelectorAll(".subtab-btn[data-tidal-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      tidalTab = btn.dataset.tidalTab;
      els.tidalSearchInput.value = "";
      updateTidalSearchClearBtn();
      document.querySelectorAll(".subtab-btn[data-tidal-tab]").forEach((b) => b.classList.toggle("active", b === btn));
      loadTidalTab(tidalTab);
    });
  });

  document.getElementById("btnTidalSearch").addEventListener("click", () => {
    const q = els.tidalSearchInput.value.trim();
    if (q) runTidalSearch(q);
    else clearSearchToAlbums();
  });
  els.tidalSearchInput.addEventListener("input", updateTidalSearchClearBtn);
  els.tidalSearchInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") {
      const q = els.tidalSearchInput.value.trim();
      if (q) runTidalSearch(q);
      else clearSearchToAlbums();
    }
  });
  if (els.btnTidalSearchClear) {
    els.btnTidalSearchClear.addEventListener("click", clearSearchToAlbums);
  }

  // --- Saved TIDAL Shelf & Quick Action Sheet ---
  function saveTidalShelf() {
    localStorage.setItem("spindeck_tidal_shelf", JSON.stringify(tidalShelfAlbums));
    if (bridge && bridge.syncRemoteShelf) {
      bridge.syncRemoteShelf(JSON.stringify(tidalShelfAlbums));
    }
    updateLibrarySummary();
    libraryDirty = true;
    const libTab = document.getElementById("tab-library");
    if (libTab && libTab.classList.contains("active")) renderLibrary();
    syncDeckActionButtons();
  }

  function isInTidalShelf(id) {
    return !!id && tidalShelfAlbums.some((a) => String(a.id) === String(id));
  }

  function buildTrackTidalAlbumObj(track) {
    if (!track) return null;
    const hasTidal = !!(track.tidalAlbumId || track.tidalTrackId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].tidalTrackId));
    const hasSpotify = !!(track.sourceName === "Spotify" || track.spotifyTrackId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].spotifyTrackId));
    const hasYtm = !!(track.sourceName === "YT Music" || track.ytmVideoId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].ytmVideoId));
    if (!hasTidal && !hasYtm && !hasSpotify) return null;
    const prefix = hasSpotify ? "spotify-" : (hasYtm && !hasTidal ? "ytm-" : "tidal-");
    const albId = track.tidalAlbumId || (track.tracks && track.tracks[0] && track.tracks[0].albumId) || (prefix + (track.album || track.title || "col").toLowerCase().replace(/[^a-z0-9]+/g, "-"));
    return {
      id: String(albId),
      isTidal: hasTidal,
      isSpotify: hasSpotify && !hasTidal,
      isYtm: hasYtm && !hasTidal && !hasSpotify,
      hasAlbumId: !!(track.tidalAlbumId || (track.tracks && track.tracks[0] && track.tracks[0].albumId)),
      title: track.album || track.title || (hasSpotify ? "Spotify" : (hasYtm ? "YouTube Music" : "Álbum TIDAL")),
      artist: track.artist || (hasSpotify ? "Spotify" : (hasYtm ? "YouTube Music" : "TIDAL")),
      artistId: track.artistId || (track.tracks && track.tracks[0] && track.tracks[0].artistId) || "",
      coverUrl: track.artworkUrl || (track.tracks && track.tracks[0] && track.tracks[0].coverUrl) || "",
      trackCount: Array.isArray(track.tracks) ? track.tracks.length : 1,
      tracks: Array.isArray(track.tracks) ? track.tracks : []
    };
  }

  function toggleTidalShelfAlbum(albObj) {
    if (!albObj || !albObj.id) return false;
    const idx = tidalShelfAlbums.findIndex((a) => String(a.id) === String(albObj.id));
    if (idx >= 0) {
      tidalShelfAlbums.splice(idx, 1);
      saveTidalShelf();
      showDeckToast("Removido da Estante: " + (albObj.title || ""));
      return false;
    } else {
      tidalShelfAlbums.unshift({
        id: String(albObj.id),
        isTidal: !albObj.isYtm && !albObj.isSpotify,
        isSpotify: !!albObj.isSpotify,
        isYtm: !!albObj.isYtm,
        hasAlbumId: albObj.hasAlbumId !== false,
        title: albObj.title || "Álbum",
        artist: albObj.artist || "",
        artistId: albObj.artistId || "",
        coverUrl: albObj.coverUrl || "",
        trackCount: albObj.trackCount || (Array.isArray(albObj.tracks) ? albObj.tracks.length : 0),
        tracks: Array.isArray(albObj.tracks) ? albObj.tracks.slice(0, 60) : []
      });
      saveTidalShelf();
      showDeckToast("Salvo na Estante: " + (albObj.title || ""));
      return true;
    }
  }

  let menuGuardUntil = 0;
  function isMenuGuarded() {
    return Date.now() < menuGuardUntil || (els.cardActionSheet && !els.cardActionSheet.classList.contains("hidden"));
  }

  function closeActionSheet() {
    if (!els.cardActionSheet) return;
    menuGuardUntil = Date.now() + 350;
    els.cardActionSheet.classList.add("hidden");
    els.actionSheetButtons.innerHTML = "";
  }

  function openActionSheet(title, subtitle, actions, hideDefaultClose) {
    if (!els.cardActionSheet) return;
    menuGuardUntil = Date.now() + 750;
    els.actionSheetTitle.textContent = title || "Opções";
    els.actionSheetSub.textContent = subtitle || "";
    els.actionSheetButtons.innerHTML = "";
    actions.forEach((act) => {
      const btn = document.createElement("button");
      btn.className = "action-btn" + (act.primary ? " primary" : "");
      btn.textContent = act.label;
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        closeActionSheet();
        if (act.onClick) act.onClick();
      });
      els.actionSheetButtons.appendChild(btn);
    });
    if (!hideDefaultClose) {
      const cancelBtn = document.createElement("button");
      cancelBtn.className = "action-btn";
      cancelBtn.textContent = "Fechar";
      cancelBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        closeActionSheet();
      });
      els.actionSheetButtons.appendChild(cancelBtn);
    }
    els.cardActionSheet.classList.remove("hidden");
    const first = els.actionSheetButtons.querySelector("button");
    if (first) first.focus();
  }
  if (els.cardActionSheet) {
    els.cardActionSheet.addEventListener("click", (e) => {
      if (e.target === els.cardActionSheet) closeActionSheet();
    });
  }

  function attachCardMenuBehavior(card, openMenuFn) {
    card._openCardMenu = openMenuFn;
    let lpTimer = null;
    let firedLong = false;
    card.addEventListener("pointerdown", (e) => {
      if (e.target && e.target.closest && e.target.closest(".card-menu-btn")) return;
      firedLong = false;
      clearTimeout(lpTimer);
      lpTimer = setTimeout(() => {
        firedLong = true;
        openMenuFn();
      }, 520);
    });
    ["pointerup", "pointercancel", "pointermove"].forEach((ev) => {
      card.addEventListener(ev, () => clearTimeout(lpTimer));
    });
    card.addEventListener("contextmenu", (e) => {
      e.preventDefault();
      e.stopPropagation();
      openMenuFn();
    });
    card.addEventListener("keydown", (e) => {
      if (e.key === "ContextMenu" || e.key === "m" || e.key === "M" || (e.repeat && (e.key === "Enter" || e.key === " "))) {
        e.preventDefault();
        e.stopPropagation();
        openMenuFn();
      }
    });
    return () => {
      if (firedLong) {
        firedLong = false;
        return true;
      }
      return false;
    };
  }

  function hideArtistHeader() {
    currentArtistPage = null;
    if (els.tidalArtistHeader) els.tidalArtistHeader.classList.add("hidden");
  }

  function renderArtistHeaderFavBtn() {
    if (!els.btnTidalFavArtist || !currentArtistPage) return;
    els.btnTidalFavArtist.textContent = currentArtistPage.isFavorite ? "★ Artista Favorito" : "☆ Favoritar Artista";
    els.btnTidalFavArtist.classList.toggle("primary", !currentArtistPage.isFavorite);
  }

  function openTidalArtistPage(artistId, artistName) {
    openTab("tidal");
    if (!tidalAccount.signedIn) {
      els.tidalAuthMsg.textContent = "Entre no TIDAL para abrir álbuns do artista.";
      return;
    }
    if (!currentArtistPage) {
      lastTidalNonArtistState = tidalTab;
    }
    if (els.tidalArtistHeader) {
      els.tidalArtistHeader.classList.remove("hidden");
      els.tidalArtistName.textContent = artistName || "Artista";
      els.tidalArtistSub.textContent = "Carregando discografia no TIDAL...";
      els.tidalArtistPic.src = "";
    }
    els.tidalStatus.textContent = `Carregando álbuns de ${artistName || "artista"}...`;
    els.tidalContentGrid.innerHTML = "";

    callTidal("artist_albums", artistId || "", artistName || "").then((res) => {
      if (!res.ok) {
        els.tidalStatus.textContent = res.error || "Não foi possível carregar o artista.";
        return;
      }
      const d = res.data || {};
      const art = d.artist || {};
      const albums = d.albums || [];
      currentArtistPage = {
        id: art.id || artistId || "",
        name: art.name || artistName || "Artista",
        pictureUrl: art.pictureUrl || "",
        isFavorite: !!d.isFavorite,
        albums
      };
      if (els.tidalArtistHeader) {
        els.tidalArtistHeader.classList.remove("hidden");
        els.tidalArtistName.textContent = currentArtistPage.name;
        els.tidalArtistSub.textContent = `${albums.length} lançamentos no TIDAL`;
        els.tidalArtistPic.src = currentArtistPage.pictureUrl || "";
        renderArtistHeaderFavBtn();
      }
      renderTidalCollections(albums, `${currentArtistPage.name} · Álbuns`, true);
    });
  }

  if (els.btnTidalArtistBack) {
    els.btnTidalArtistBack.addEventListener("click", () => {
      hideArtistHeader();
      loadTidalTab(lastTidalNonArtistState || tidalTab || "albums");
    });
  }
  if (els.btnTidalFavArtist) {
    els.btnTidalFavArtist.addEventListener("click", () => {
      if (!currentArtistPage || !currentArtistPage.id) return;
      const nextFav = !currentArtistPage.isFavorite;
      els.btnTidalFavArtist.disabled = true;
      callTidal("toggle_fav_artist", currentArtistPage.id, nextFav ? "1" : "0").then((res) => {
        els.btnTidalFavArtist.disabled = false;
        if (!res.ok) {
          els.tidalStatus.textContent = res.error || "Não foi possível atualizar favorito.";
          return;
        }
        currentArtistPage.isFavorite = nextFav;
        renderArtistHeaderFavBtn();
        els.tidalStatus.textContent = nextFav
          ? `${currentArtistPage.name} adicionado aos Artistas Favoritos!`
          : `${currentArtistPage.name} removido dos Artistas Favoritos.`;
      });
    });
  }

  function loadTidalTab(kind) {
    hideArtistHeader();
    els.tidalStatus.textContent = "Carregando do TIDAL...";
    els.tidalContentGrid.classList.add("grid");
    els.tidalContentGrid.innerHTML = "";
    callTidal(kind).then((res) => {
      if (!res.ok) {
        els.tidalStatus.textContent = res.error || "Erro ao carregar TIDAL.";
        return;
      }
      const d = res.data || {};
      if (kind === "favorites") {
        renderTidalTracks(d.tracks || [], "TIDAL Favoritas");
      } else if (kind === "albums") {
        renderTidalCollections(d.albums || [], "Álbuns salvos no TIDAL");
      } else if (kind === "playlists") {
        renderTidalCollections(d.playlists || [], "Suas Playlists no TIDAL");
      } else if (kind === "artists") {
        renderTidalArtists(d.artists || [], "Artistas Favoritos no TIDAL");
      }
    });
  }

  function runTidalSearch(q) {
    hideArtistHeader();
    els.tidalStatus.textContent = `Buscando "${q}" no TIDAL...`;
    els.tidalContentGrid.classList.add("grid");
    els.tidalContentGrid.innerHTML = "";
    if (els.btnTidalSearchClear) els.btnTidalSearchClear.classList.remove("hidden");
    callTidal("search", q).then((res) => {
      if (!res.ok) {
        els.tidalStatus.textContent = res.error || "Erro na busca TIDAL.";
        return;
      }
      const d = res.data || {};
      renderTidalTracks(d.tracks || [], `Busca: ${q}`, d.albums || [], d.artists || []);
    });
  }

  function renderTidalArtists(artists, label) {
    els.tidalContentGrid.classList.add("grid");
    els.tidalContentGrid.innerHTML = "";
    els.tidalStatus.textContent = `${label} · ${artists.length} artistas`;
    artists.forEach((art) => {
      const card = document.createElement("div");
      card.className = "album-card";
      card.tabIndex = 0;
      card.innerHTML = `<div class="album-cover">${art.pictureUrl ? `<img src="${art.pictureUrl}" />` : "ARTISTA"}<span class="tidal-kind-badge artist">ARTISTA</span></div><div class="album-name">${escapeHtml(art.name)}</div><div class="album-sub">Ver álbuns no TIDAL</div>`;
      const go = () => openTidalArtistPage(art.id, art.name);
      card.addEventListener("click", go);
      card.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") go(); });
      els.tidalContentGrid.appendChild(card);
    });
  }

  function createAlbumCardActions(item) {
    const isAlbum = (item.kind || "album") === "album";
    const inShelf = isAlbum && isInTidalShelf(item.id);
    const actions = [
      {
        label: isAlbum ? "▶ Tocar álbum na vitrola" : "▶ Tocar playlist na vitrola",
        primary: true,
        onClick: () => openTidalCollection(item.kind || "album", item.id, item.title)
      }
    ];
    if (isAlbum && (item.artistId || item.artist)) {
      actions.push({
        label: `👤 Ver álbuns de ${item.artist || "artista"}`,
        onClick: () => openTidalArtistPage(item.artistId || "", item.artist || "")
      });
    }
    if (isAlbum) {
      actions.push({
        label: inShelf ? "★ Remover da Estante" : "+ Salvar álbum na Estante",
        onClick: () => toggleTidalShelfAlbum({ ...item, isTidal: true, hasAlbumId: true })
      });
      actions.push({
        label: "☆ Favoritar álbum no TIDAL",
        onClick: () => {
          callTidal("toggle_fav_album", item.id, "1").then((r) => {
            showDeckToast(r.ok ? "Álbum favoritado no TIDAL!" : (r.error || "Erro ao favoritar"));
          });
        }
      });
    }
    return actions;
  }

  function renderTidalTracks(tracks, label, extraAlbums, extraArtists) {
    els.tidalContentGrid.classList.add("grid");
    els.tidalContentGrid.innerHTML = "";
    const albumCount = Array.isArray(extraAlbums) ? extraAlbums.length : 0;
    const artistCount = Array.isArray(extraArtists) ? extraArtists.length : 0;
    els.tidalStatus.textContent = `${label} · ${tracks.length} faixas`
      + (albumCount > 0 ? ` · ${albumCount} álbuns` : "")
      + (artistCount > 0 ? ` · ${artistCount} artistas` : "")
      + " · Segure OK ou aperte ☰ para opções";

    if (Array.isArray(extraArtists) && extraArtists.length > 0) {
      extraArtists.slice(0, 4).forEach((art) => {
        const card = document.createElement("div");
        card.className = "album-card";
        card.tabIndex = 0;
        card.innerHTML = `<div class="album-cover">${art.pictureUrl ? `<img src="${art.pictureUrl}" />` : "ARTISTA"}<span class="tidal-kind-badge artist">ARTISTA</span></div><div class="album-name">${escapeHtml(art.name)}</div><div class="album-sub">Ver álbuns no TIDAL</div>`;
        const go = () => openTidalArtistPage(art.id, art.name);
        card.addEventListener("click", go);
        card.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") go(); });
        els.tidalContentGrid.appendChild(card);
      });
    }

    if (Array.isArray(extraAlbums) && extraAlbums.length > 0) {
      extraAlbums.slice(0, 8).forEach((alb) => {
        const card = document.createElement("div");
        card.className = "album-card";
        card.tabIndex = 0;
        card.innerHTML = `<div class="album-cover">${alb.coverUrl ? `<img src="${alb.coverUrl}" />` : "TIDAL"}<span class="tidal-kind-badge">ÁLBUM</span><button class="card-menu-btn" title="Opções" tabindex="-1">⋮</button></div><div class="album-name">${escapeHtml(alb.title)}</div><div class="album-sub">${escapeHtml(alb.artist)}${alb.trackCount ? " · " + alb.trackCount + " fx" : ""}</div>`;
        const openMenu = () => openActionSheet(alb.title, alb.artist, createAlbumCardActions(alb));
        const wasLong = attachCardMenuBehavior(card, openMenu);
        card.querySelector(".card-menu-btn").addEventListener("click", (e) => { e.stopPropagation(); openMenu(); });
        card.addEventListener("click", () => { if (!wasLong() && !isMenuGuarded()) openTidalCollection("album", alb.id, alb.title); });
        card.addEventListener("keydown", (e) => { if (!e.repeat && !isMenuGuarded() && (e.key === "Enter" || e.key === " ")) openTidalCollection("album", alb.id, alb.title); });
        els.tidalContentGrid.appendChild(card);
      });
    }

    tracks.forEach((t, idx) => {
      const card = document.createElement("div");
      card.className = "album-card";
      card.tabIndex = 0;
      card.innerHTML = `<div class="album-cover">${t.artworkUrl ? `<img src="${t.artworkUrl}" />` : "TIDAL"}<button class="card-menu-btn" title="Opções" tabindex="-1">⋮</button></div><div class="album-name">${escapeHtml(t.title)}</div><div class="album-sub">${escapeHtml(t.artist)}${t.album ? " · " + escapeHtml(t.album) : ""}</div>`;
      const playIt = () => {
        if (bridge) bridge.playTidalQueue(JSON.stringify(tracks), idx, label);
        openTab("player");
      };
      const openMenu = () => {
        const acts = [{ label: "▶ Tocar faixa", primary: true, onClick: playIt }];
        if (t.albumId) {
          acts.push({ label: `💿 Abrir álbum "${t.album || "Álbum"}"`, onClick: () => openTidalCollection("album", t.albumId, t.album || t.title) });
          acts.push({
            label: isInTidalShelf(t.albumId) ? "★ Remover álbum da Estante" : "+ Salvar álbum na Estante",
            onClick: () => toggleTidalShelfAlbum({ id: t.albumId, isTidal: true, hasAlbumId: true, title: t.album || t.title, artist: t.artist, artistId: t.artistId || "", coverUrl: t.artworkUrl || "", trackCount: 0 })
          });
        }
        if (t.artistId || t.artist) {
          acts.push({ label: `👤 Álbuns de ${t.artist || "artista"}`, onClick: () => openTidalArtistPage(t.artistId || "", t.artist || "") });
        }
        openActionSheet(t.title, t.artist, acts);
      };
      const wasLong = attachCardMenuBehavior(card, openMenu);
      card.querySelector(".card-menu-btn").addEventListener("click", (e) => { e.stopPropagation(); openMenu(); });
      card.addEventListener("click", () => { if (!wasLong() && !isMenuGuarded()) playIt(); });
      card.addEventListener("keydown", (e) => { if (!e.repeat && !isMenuGuarded() && (e.key === "Enter" || e.key === " ")) playIt(); });
      els.tidalContentGrid.appendChild(card);
    });
  }

  function renderTidalCollections(items, label, keepArtistHeader) {
    if (!keepArtistHeader) hideArtistHeader();
    els.tidalContentGrid.classList.add("grid");
    els.tidalContentGrid.innerHTML = "";
    els.tidalStatus.textContent = `${label} · ${items.length} itens · Segure OK ou aperte ☰ para opções`;
    items.forEach((item) => {
      const card = document.createElement("div");
      card.className = "album-card";
      card.tabIndex = 0;
      const badge = (item.kind || "album") === "album" && isInTidalShelf(item.id)
        ? `<span class="tidal-kind-badge">★ ESTANTE</span>`
        : "";
      card.innerHTML = `<div class="album-cover">${item.coverUrl ? `<img src="${item.coverUrl}" />` : "TIDAL"}${badge}<button class="card-menu-btn" title="Opções" tabindex="-1">⋮</button></div><div class="album-name">${escapeHtml(item.title)}</div><div class="album-sub">${escapeHtml(item.artist || "")}</div>`;
      const openMenu = () => openActionSheet(item.title, item.artist, createAlbumCardActions(item));
      const wasLong = attachCardMenuBehavior(card, openMenu);
      card.querySelector(".card-menu-btn").addEventListener("click", (e) => { e.stopPropagation(); openMenu(); });
      card.addEventListener("click", () => { if (!wasLong() && !isMenuGuarded()) openTidalCollection(item.kind || "album", item.id, item.title); });
      card.addEventListener("keydown", (e) => { if (!e.repeat && !isMenuGuarded() && (e.key === "Enter" || e.key === " ")) openTidalCollection(item.kind || "album", item.id, item.title); });
      els.tidalContentGrid.appendChild(card);
    });
  }

  function openTidalCollection(kind, id, title) {
    els.tidalStatus.textContent = `Abrindo ${title}...`;
    callTidal("collection", kind, id).then((res) => {
      if (!res.ok) {
        els.tidalStatus.textContent = res.error || "Erro ao abrir coleção.";
        return;
      }
      const tracks = (res.data && res.data.tracks) || [];
      if (tracks.length > 0 && bridge) {
        bridge.playTidalQueue(JSON.stringify(tracks), 0, title);
        openTab("player");
      } else {
        els.tidalStatus.textContent = "Nenhuma faixa encontrada nesta coleção.";
      }
    });
  }

  function escapeHtml(s) {
    return String(s || "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[c]));
  }

  // Transport & Actions
  document.getElementById("btnPlayPause").addEventListener("click", () => bridge && bridge.playPause());
  document.getElementById("btnPlinthPower").addEventListener("click", () => bridge && bridge.playPause());
  document.getElementById("btnNext").addEventListener("click", () => bridge && bridge.next());
  document.getElementById("btnPrev").addEventListener("click", () => bridge && bridge.prev());
  document.getElementById("btnPickMaster").addEventListener("click", () => bridge && bridge.pickMasterFolder());
  document.getElementById("btnSettingsPickFolder").addEventListener("click", () => bridge && bridge.pickMasterFolder());
  document.getElementById("btnRescan").addEventListener("click", () => bridge && bridge.rescanLibrary());
  document.getElementById("btnScanDefault").addEventListener("click", () => bridge && bridge.scanDefaultMusic());

  els.seekBar.addEventListener("input", () => {
    isSeeking = true;
    els.timeElapsed.textContent = formatTime(Number(els.seekBar.value));
  });
  els.seekBar.addEventListener("change", () => {
    isSeeking = false;
    if (bridge) bridge.seek(Number(els.seekBar.value));
  });
  els.volumeBar.addEventListener("input", () => {
    if (bridge) bridge.setVolume(Number(els.volumeBar.value));
  });
  els.librarySearch.addEventListener("input", renderLibrary);

  function formatTime(sec) {
    if (!Number.isFinite(sec) || sec < 0) return "0:00";
    const s = Math.floor(sec);
    const m = Math.floor(s / 60);
    const r = s % 60;
    return m + ":" + (r < 10 ? "0" : "") + r;
  }

  function showDeckToast(msg) {
    if (!els.deckToast || !msg) return;
    els.deckToast.textContent = msg;
    els.deckToast.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      els.deckToast.classList.add("hidden");
    }, 2600);
  }

  const MAX_TRACKS_PER_SIDE = 10;
  const MAX_TRACKS_PER_DISC = MAX_TRACKS_PER_SIDE * 2;

  function getSideMeta(tracks, trackIndex) {
    const total = Array.isArray(tracks) ? tracks.length : 0;
    if (total <= 1) {
      return {
        side: "A", sideStart: 0, sideCount: total, sideIndex: 0,
        split: total, discStart: 0, discCount: total, discNumber: 1, totalDiscs: 1,
        targetFlipIndex: 0, canFlip: false
      };
    }
    const idx = Math.max(0, Math.min(total - 1, trackIndex || 0));
    const totalDiscs = Math.max(1, Math.ceil(total / MAX_TRACKS_PER_DISC));
    const discIndex = Math.floor(idx / MAX_TRACKS_PER_DISC);
    const discStart = discIndex * MAX_TRACKS_PER_DISC;
    const discCount = Math.min(MAX_TRACKS_PER_DISC, total - discStart);
    const localIdx = idx - discStart;
    const split = discCount <= 1 ? discCount : Math.ceil(discCount / 2);
    const isB = discCount >= 2 && localIdx >= split;
    return {
      side: isB ? "B" : "A",
      sideStart: isB ? (discStart + split) : discStart,
      sideCount: isB ? (discCount - split) : split,
      sideIndex: isB ? (localIdx - split) : localIdx,
      split,
      discStart,
      discCount,
      discNumber: discIndex + 1,
      totalDiscs,
      targetFlipIndex: isB ? discStart : (discStart + split),
      canFlip: discCount >= 2
    };
  }

  function getSideBounds(tracks, meta) {
    if (!meta || meta.sideCount <= 0 || !Array.isArray(tracks)) return [0, 1];
    const weights = [];
    let totalW = 0;
    for (let i = 0; i < meta.sideCount; i++) {
      const t = tracks[meta.sideStart + i];
      const w = t && Number(t.duration) > 10 ? Number(t.duration) : 180;
      weights.push(w);
      totalW += w;
    }
    const bounds = [0];
    let acc = 0;
    for (let i = 0; i < weights.length; i++) {
      acc += weights[i] / totalW;
      bounds.push(Math.min(1, acc));
    }
    bounds[bounds.length - 1] = 1;
    return bounds;
  }

  function animateFlipVisual(nextSideLabel, nextBounds) {
    if (!els.platterFlipWrap || isFlippingNow) return;
    isFlippingNow = true;
    syncSpinPlayback();
    els.tonearm.style.transform = "";
    els.tonearm.classList.remove("engaged");
    els.tonearm.classList.add("resting");
    els.platterFlipWrap.classList.remove("flipping");
    void els.platterFlipWrap.offsetWidth;
    els.platterFlipWrap.classList.add("flipping");
    showDeckToast("Virando vinil · Lado " + nextSideLabel);
    setTimeout(() => {
      if (Array.isArray(nextBounds) && nextBounds.length >= 2) {
        currentSideBounds = nextBounds;
        lastBoundSig = nextBounds.map((x) => x.toFixed(3)).join(",");
        renderVinylTexture(document.body.getAttribute("data-vinyl") || "emerald");
      }
      if (els.labelSideBadge) els.labelSideBadge.textContent = "SIDE " + nextSideLabel;
    }, 350);
    setTimeout(() => {
      els.platterFlipWrap.classList.remove("flipping");
      isFlippingNow = false;
      if (currentState) applyState(currentState);
    }, 740);
  }

  function flipVinylSide() {
    const track = currentState && currentState.track ? currentState.track : null;
    if (!track || !Array.isArray(track.tracks) || track.tracks.length < 2) return;
    const meta = getSideMeta(track.tracks, track.trackIndex || 0);
    if (!meta.canFlip) return;
    const targetSide = meta.side === "A" ? "B" : "A";
    const targetIdx = meta.targetFlipIndex;
    const nextMeta = getSideMeta(track.tracks, targetIdx);
    const nextBounds = getSideBounds(track.tracks, nextMeta);
    lastPlayedMeta = { albumId: track.albumId || track.album || "", discNumber: nextMeta.discNumber, side: targetSide };
    animateFlipVisual(targetSide, nextBounds);
    setTimeout(() => {
      if (!bridge) return;
      const targetTrack = track.tracks[targetIdx];
      if (targetTrack && targetTrack.tidalTrackId) {
        bridge.playTidalQueueAt(JSON.stringify(track.tracks), targetIdx, 0, track.album || "TIDAL");
      } else if (targetTrack && targetTrack.spotifyTrackId && bridge.playSpotifyQueueAt) {
        bridge.playSpotifyQueueAt(JSON.stringify(track.tracks), targetIdx, 0, track.album || "Spotify");
      } else if (targetTrack && targetTrack.ytmVideoId) {
        bridge.playYtmQueueAt(JSON.stringify(track.tracks), targetIdx, 0, track.album || "YT Music");
      } else if (track.albumId) {
        bridge.playLocalAlbumAt(track.albumId, targetIdx, 0);
      }
    }, 360);
  }

  // Interactive Tonearm Dragging (drag needle across grooves, or drag back to pivot to cancel!)
  function initTonearmDrag() {
    const grab = els.tonearmGrab;
    const plinth = document.getElementById("plinthCore") || document.getElementById("plinth");
    if (!grab || !plinth) return;

    let dragStartX = 0;
    let dragStartY = 0;
    let dragMoved = false;

    const handleTonearmMove = (clientX, clientY) => {
      const rect = plinth.getBoundingClientRect();
      const scaleX = rect.width / 640;
      const scaleY = rect.height / 484;
      const lx = (clientX - rect.left) / Math.max(0.2, scaleX);
      const ly = (clientY - rect.top) / Math.max(0.2, scaleY);
      const vx = lx - 540;
      const vy = ly - 76;
      const distToPivot = Math.hypot(vx, vy);

      // Dragging up/right toward the tonearm gimbal pivot cleanly CANCELS the action
      if (distToPivot < 122 || ly < 148 || lx > 578) {
        pendingNeedleTarget = { cancel: true };
        els.tonearm.style.transform = "rotate(-10deg)";
        if (els.needleHud) {
          els.needleHud.textContent = "Cancelar (solte para manter faixa atual)";
          els.needleHud.classList.add("cancel");
          els.needleHud.classList.remove("hidden");
        }
        return;
      }

      if (els.needleHud) els.needleHud.classList.remove("cancel");

      const { min: armMin, max: armMax } = getArmAngles();
      const ptrAngle = Math.atan2(vy, vx) * (180 / Math.PI);
      const rotDeg = Math.max(-10, Math.min(armMax + 1, ptrAngle - 99.83));
      els.tonearm.style.transform = "rotate(" + rotDeg.toFixed(2) + "deg)";

      const track = currentState && currentState.track ? currentState.track : null;
      const tracks = track && Array.isArray(track.tracks) ? track.tracks : [];
      if (rotDeg < 5) {
        pendingNeedleTarget = { pause: true };
        if (els.needleHud) {
          els.needleHud.textContent = "Agulha levantada · solte para pausar";
          els.needleHud.classList.remove("hidden");
        }
        return;
      }

      const scrubFrac = Math.max(0, Math.min(0.996, (rotDeg - armMin) / (armMax - armMin)));
      if (tracks.length > 0 && currentState && currentState.activeKind === "local") {
        const meta = getSideMeta(tracks, track.trackIndex || 0);
        const bounds = getSideBounds(tracks, meta);
        let inSide = meta.sideCount - 1;
        for (let k = 0; k < bounds.length - 1; k++) {
          if (scrubFrac >= bounds[k] && scrubFrac < bounds[k + 1]) {
            inSide = k;
            break;
          }
        }
        const span = Math.max(0.001, bounds[inSide + 1] - bounds[inSide]);
        const trackFrac = Math.max(0, Math.min(0.995, (scrubFrac - bounds[inSide]) / span));
        const absIdx = meta.sideStart + inSide;
        const target = tracks[absIdx] || track;
        const dur = Number(target.duration) || (absIdx === track.trackIndex ? Number(track.duration) : 0) || 0;
        const seekSec = dur > 0 ? trackFrac * dur : 0;
        pendingNeedleTarget = { pause: false, trackIndex: absIdx, seekSec, tracks, track };
        if (els.needleHud) {
          const titleTxt = (target.title || target.fileName || "Faixa").slice(0, 26);
          els.needleHud.textContent = `Side ${meta.side} · ${inSide + 1}/${meta.sideCount}: ${titleTxt}${dur > 0 ? " · " + formatTime(seekSec) : ""}`;
          els.needleHud.classList.remove("hidden");
        }
      } else if (track) {
        const dur = Number(track.duration) || 0;
        const seekSec = dur * scrubFrac;
        pendingNeedleTarget = { pause: false, singleTrack: true, seekSec };
        if (els.needleHud) {
          els.needleHud.textContent = dur > 0 ? `${formatTime(seekSec)} / ${formatTime(dur)}` : "Posicionar agulha";
          els.needleHud.classList.remove("hidden");
        }
      }
    };

    grab.addEventListener("pointerdown", (e) => {
      e.stopPropagation();
      e.preventDefault();
      needleDragging = true;
      dragMoved = false;
      dragStartX = e.clientX;
      dragStartY = e.clientY;
      pendingNeedleTarget = { cancel: true };
      els.tonearm.classList.add("dragging");
      els.tonearm.classList.remove("resting", "engaged");
      grab.setPointerCapture(e.pointerId);
    });

    grab.addEventListener("pointermove", (e) => {
      if (!needleDragging) return;
      e.stopPropagation();
      if (!dragMoved) {
        if (Math.hypot(e.clientX - dragStartX, e.clientY - dragStartY) < 12) return;
        dragMoved = true;
      }
      handleTonearmMove(e.clientX, e.clientY);
    });

    const finishDrag = () => {
      if (!needleDragging) return;
      needleDragging = false;
      els.tonearm.classList.remove("dragging");
      if (els.needleHud) {
        els.needleHud.classList.add("hidden");
        els.needleHud.classList.remove("cancel");
      }
      const tgt = pendingNeedleTarget;
      pendingNeedleTarget = null;
      if (!dragMoved || !tgt || tgt.cancel || !bridge) {
        if (currentState) applyState(currentState);
        return;
      }
      const isPlayingNow = !!(currentState && currentState.track && currentState.track.isPlaying);
      if (tgt.pause) {
        if (isPlayingNow) bridge.playPause();
        else if (currentState) applyState(currentState);
        return;
      }
      if (tgt.singleTrack) {
        bridge.seek(tgt.seekSec);
        if (!isPlayingNow) bridge.playPause();
        return;
      }
      const curIdx = tgt.track && typeof tgt.track.trackIndex === "number" ? tgt.track.trackIndex : 0;
      if (tgt.trackIndex === curIdx) {
        bridge.seek(tgt.seekSec);
        if (!isPlayingNow) bridge.playPause();
      } else {
        const nextItem = tgt.tracks[tgt.trackIndex];
        if (nextItem && nextItem.tidalTrackId) {
          bridge.playTidalQueueAt(JSON.stringify(tgt.tracks), tgt.trackIndex, tgt.seekSec, tgt.track.album || "TIDAL");
        } else if (nextItem && nextItem.spotifyTrackId && bridge.playSpotifyQueueAt) {
          bridge.playSpotifyQueueAt(JSON.stringify(tgt.tracks), tgt.trackIndex, tgt.seekSec, tgt.track.album || "Spotify");
        } else if (nextItem && nextItem.ytmVideoId) {
          bridge.playYtmQueueAt(JSON.stringify(tgt.tracks), tgt.trackIndex, tgt.seekSec, tgt.track.album || "YT Music");
        } else if (tgt.track && tgt.track.albumId) {
          bridge.playLocalAlbumAt(tgt.track.albumId, tgt.trackIndex, tgt.seekSec);
        }
      }
    };

    grab.addEventListener("pointerup", finishDrag);
    grab.addEventListener("pointercancel", finishDrag);
  }
  initTonearmDrag();

  // Vinyl double-tap flips Side A / Side B (preventing plinth focus-toggle)
  els.vinylDisc.addEventListener("dblclick", (e) => {
    const track = currentState && currentState.track ? currentState.track : null;
    if (track && Array.isArray(track.tracks) && track.tracks.length >= 2) {
      e.stopPropagation();
      flipVinylSide();
    }
  });
  if (els.btnFlipSide) els.btnFlipSide.addEventListener("click", flipVinylSide);
  if (els.btnSleeveFlip) els.btnSleeveFlip.addEventListener("click", flipVinylSide);
  if (els.lyricsFloatingDisc) {
    els.lyricsFloatingDisc.addEventListener("click", () => bridge && bridge.playPause());
    els.lyricsFloatingDisc.addEventListener("dblclick", flipVinylSide);
  }
  if (els.btnNextAlbumShelf) {
    els.btnNextAlbumShelf.addEventListener("click", () => {
      const albId = currentState && currentState.track ? (currentState.track.albumId || "") : "";
      if (bridge && bridge.playNextAlbum) {
        bridge.playNextAlbum(albId);
        openTab("player");
      }
    });
  }
  function syncDeckActionButtons() {
    const track = currentState && currentState.track && currentState.activeKind !== "none" ? currentState.track : null;
    const albObj = buildTrackTidalAlbumObj(track);
    if (els.btnDeckSaveShelf) {
      els.btnDeckSaveShelf.classList.toggle("hidden", !albObj);
      if (albObj) {
        const saved = isInTidalShelf(albObj.id);
        els.btnDeckSaveShelf.textContent = saved ? "★ Na Estante" : "+ Estante";
        els.btnDeckSaveShelf.classList.toggle("active", saved);
      }
    }
    const isYtmTrack = !!(track && (track.sourceName === "YT Music" || track.ytmVideoId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].ytmVideoId)));
    const isSpotifyTrack = !!(track && (track.sourceName === "Spotify" || track.spotifyTrackId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].spotifyTrackId)));
    const canArtist = !!(track && (track.artist || track.artistId) && ((isSpotifyTrack && spotifyAccount.signedIn) || (isYtmTrack && ytmAccount.active) || (!isYtmTrack && !isSpotifyTrack && tidalAccount && tidalAccount.signedIn)));
    if (els.btnDeckArtist) {
      els.btnDeckArtist.classList.toggle("hidden", !canArtist);
    }
    if (els.trackArtist) {
      els.trackArtist.classList.toggle("clickable", canArtist);
    }
  }
  if (els.btnDeckSaveShelf) {
    els.btnDeckSaveShelf.addEventListener("click", () => {
      const track = currentState && currentState.track ? currentState.track : null;
      const albObj = buildTrackTidalAlbumObj(track);
      if (albObj) toggleTidalShelfAlbum(albObj);
    });
  }
  function triggerCurrentArtistView() {
    const track = currentState && currentState.track ? currentState.track : null;
    if (!track || (!track.artist && !track.artistId)) return;
    const isSpotifyTrack = !!(track.sourceName === "Spotify" || track.spotifyTrackId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].spotifyTrackId));
    if (isSpotifyTrack && spotifyAccount.signedIn) {
      openTab("spotify");
      if (track.artistId || track.artist) openSpotifyArtist(track.artistId || "", track.artist || "");
      return;
    }
    const isYtmTrack = !!(track.sourceName === "YT Music" || track.ytmVideoId || (Array.isArray(track.tracks) && track.tracks[0] && track.tracks[0].ytmVideoId));
    if (isYtmTrack && ytmAccount.active) {
      openTab("ytm");
      if (track.artistId) openYtmArtist(track.artistId, track.artist || "");
      else if (track.artist) runYtmSearch(track.artist);
      return;
    }
    openTidalArtistPage(track.artistId || "", track.artist || "");
  }
  if (els.btnDeckArtist) els.btnDeckArtist.addEventListener("click", triggerCurrentArtistView);
  if (els.trackArtist) {
    els.trackArtist.addEventListener("click", () => {
      if (els.trackArtist.classList.contains("clickable")) triggerCurrentArtistView();
    });
    els.trackArtist.addEventListener("keydown", (e) => {
      if ((e.key === "Enter" || e.key === " ") && els.trackArtist.classList.contains("clickable")) {
        e.preventDefault();
        triggerCurrentArtistView();
      }
    });
  }

  document.querySelectorAll(".shelf-sort-pills [data-shelf-filter]").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.shelfFilter === shelfFilter);
    btn.addEventListener("click", () => {
      shelfFilter = btn.dataset.shelfFilter;
      shelfSelectedArtist = "";
      localStorage.setItem("spindeck_shelf_filter", shelfFilter);
      document.querySelectorAll(".shelf-sort-pills [data-shelf-filter]").forEach((b) => {
        b.classList.toggle("active", b === btn);
      });
      renderLibrary();
    });
  });

  document.querySelectorAll(".shelf-sort-pills [data-sort]").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.sort === librarySort);
    btn.addEventListener("click", () => {
      librarySort = btn.dataset.sort;
      localStorage.setItem("spindeck_shelf_sort", librarySort);
      document.querySelectorAll(".shelf-sort-pills [data-sort]").forEach((b) => {
        b.classList.toggle("active", b === btn);
      });
      renderLibrary();
    });
  });

  function applyArt(artUrl) {
    if (artUrl === lastAppliedArtUrl) return;
    lastAppliedArtUrl = artUrl;
    if (artUrl) {
      els.labelArt.src = artUrl;
      els.labelArt.classList.add("visible");
      els.labelFallback.classList.add("hidden");
      els.sleeveArt.src = artUrl;
      els.sleeveArt.classList.add("visible");
      els.sleevePlaceholder.classList.add("hidden");
      els.lyricsArt.src = artUrl;
      els.lyricsArt.classList.add("visible");
      els.coverBlurBg.style.backgroundImage = `url("${artUrl}")`;
      els.coverBlurBg.classList.add("has-art");
      sampleCoverColor(artUrl);
    } else {
      els.labelArt.classList.remove("visible");
      els.labelFallback.classList.remove("hidden");
      els.sleeveArt.classList.remove("visible");
      els.sleevePlaceholder.classList.remove("hidden");
      els.lyricsArt.removeAttribute("src");
      els.lyricsArt.classList.remove("visible");
      els.coverBlurBg.classList.remove("has-art");
    }
  }

  function applyState(state) {
    currentState = state;
    const track = state && state.track ? state.track : null;
    const isPlaying = !!(track && track.isPlaying);
    const isLoading = !!(track && track.loading);
    const armActive = (isPlaying || isLoading) && !isFlippingNow;

    if (typeof state.volume === "number" && state.volume !== lastVolumeShown) {
      lastVolumeShown = state.volume;
      els.volumeBar.value = state.volume;
    }

    if (track && track.error) {
      els.errorBanner.textContent = track.error;
      els.errorBanner.classList.remove("hidden");
    } else {
      els.errorBanner.classList.add("hidden");
    }

    let sideFracForArm = 0;
    let activeMeta = null;

    if (track && state.activeKind !== "none") {
      const trackSig = `${state.activeKind}|${track.albumId || ""}|${track.trackIndex ?? 0}|${track.title || ""}|${track.artist || ""}|${track.sourceName || ""}|${(isPlaying || isLoading) ? 1 : 0}`;
      const trackChanged = trackSig !== lastTrackSig;
      if (trackChanged) {
        lastTrackSig = trackSig;
        els.sourceBadge.textContent = ((isPlaying || isLoading) ? "Playing in " : "Paused in ") + (track.sourceName || "Player");
        els.eqDots.classList.toggle("playing", isPlaying || isLoading);
        els.trackTitle.textContent = track.title || "Sem título";
        els.trackArtist.textContent = track.artist || "Artista desconhecido";
        els.trackAlbum.textContent = track.album || "";
        els.lyricsTrackTitle.textContent = track.title || "Letras";
        els.lyricsTrackArtist.textContent = track.artist || "";
        els.deckLyricsTitle.textContent = (track.title || "Letras") + " — " + (track.artist || "");
      }

      let art = track.artworkUrl || "";
      if (!art) {
        const key = (cleanMeta(track.title) + "|" + cleanMeta(track.artist) + "|" + (track.album || "")).toLowerCase();
        if (webArtCache.has(key)) {
          art = webArtCache.get(key) || "";
        } else {
          fetchWebCover(track.title, track.artist, track.album);
        }
      }
      applyArt(art);

      const dur = Number(track.duration) || 0;
      const pos = Math.min(dur || 99999, Number(track.position) || 0);
      els.seekBar.max = dur > 0 ? Math.floor(dur) : 100;
      if (!isSeeking) {
        els.seekBar.value = dur > 0 ? Math.floor(pos) : 0;
        els.timeElapsed.textContent = formatTime(pos);
      }
      els.timeTotal.textContent = formatTime(dur);

      const hasMulti = state.activeKind === "local" && Array.isArray(track.tracks) && track.tracks.length > 0;
      if (hasMulti) {
        const meta = getSideMeta(track.tracks, track.trackIndex || 0);
        activeMeta = meta;
        const bounds = getSideBounds(track.tracks, meta);
        const bSig = bounds.map((x) => x.toFixed(3)).join(",");
        const albId = track.albumId || track.album || "";

        if (lastPlayedMeta.albumId && lastPlayedMeta.albumId === albId && lastPlayedMeta.discNumber === meta.discNumber && lastPlayedMeta.side !== meta.side && !isFlippingNow) {
          lastPlayedMeta = { albumId: albId, discNumber: meta.discNumber, side: meta.side };
          animateFlipVisual(meta.side, bounds);
        } else {
          const changedAlbum = !!(lastPlayedMeta.albumId && lastPlayedMeta.albumId !== albId);
          const changedDisc = !!(lastPlayedMeta.albumId === albId && lastPlayedMeta.discNumber && lastPlayedMeta.discNumber !== meta.discNumber);
          if (changedAlbum || changedDisc) {
            if (randomVinylOnDisc) pickRandomVinylColor();
            if (changedDisc) {
              showDeckToast(`Disco ${meta.discNumber} de ${meta.totalDiscs} · Lado ${meta.side}`);
            } else if (track.album) {
              showDeckToast("Disco no prato: " + track.album);
            }
          }
          lastPlayedMeta = { albumId: albId, discNumber: meta.discNumber, side: meta.side };
        }

        if (bSig !== lastBoundSig) {
          currentSideBounds = bounds;
          lastBoundSig = bSig;
          renderVinylTexture(document.body.getAttribute("data-vinyl") || "emerald");
        }

        const trackFrac = dur > 0 ? Math.max(0, Math.min(0.995, pos / dur)) : 0;
        const bStart = bounds[meta.sideIndex] || 0;
        const bEnd = bounds[meta.sideIndex + 1] || 1;
        sideFracForArm = bStart + trackFrac * (bEnd - bStart);

        const discPrefix = meta.totalDiscs > 1 ? `Disco ${meta.discNumber}/${meta.totalDiscs} · ` : "";
        els.trackCounterRow.classList.remove("hidden");
        els.trackCounterText.textContent = meta.canFlip
          ? `${discPrefix}Side ${meta.side} · ${meta.sideIndex + 1} de ${meta.sideCount} (Total ${track.trackIndex + 1}/${track.tracks.length})`
          : `${discPrefix}Faixa ${track.trackIndex + 1} de ${track.tracks.length}`;
        els.counterFill.style.width = `${Math.round(((meta.sideIndex + 1) / Math.max(1, meta.sideCount)) * 100)}%`;

        if (els.trackSidePill) {
          els.trackSidePill.textContent = meta.totalDiscs > 1 ? `D${meta.discNumber} · LADO ${meta.side}` : ("LADO " + meta.side);
          els.trackSidePill.classList.toggle("side-b", meta.side === "B");
        }
        if (els.labelSideBadge) els.labelSideBadge.textContent = meta.totalDiscs > 1 ? `D${meta.discNumber} · ${meta.side}` : ("SIDE " + meta.side);
        if (bridge && bridge.syncRemoteUi) {
          bridge.syncRemoteUi(Number(els.dimmerBar ? els.dimmerBar.value : 10), document.body.getAttribute("data-layout") || "studio", meta.side || "A", document.body.classList.contains("focus-mode"));
        }
        if (els.btnFlipSide) {
          els.btnFlipSide.textContent = "SIDE " + meta.side;
          els.btnFlipSide.classList.toggle("side-b", meta.side === "B");
          els.btnFlipSide.disabled = !meta.canFlip;
        }
        if (els.btnSleeveFlip) {
          els.btnSleeveFlip.classList.toggle("hidden", !meta.canFlip);
          els.btnSleeveFlip.textContent = meta.side === "A" ? "Virar p/ B" : "Virar p/ A";
        }
        if (els.lyricsAlbumSub) {
          els.lyricsAlbumSub.textContent = (track.album || "") + (meta.totalDiscs > 1 ? ` · Disco ${meta.discNumber}/${meta.totalDiscs}` : "") + (meta.canFlip ? ` · Side ${meta.side}` : "");
        }
      } else {
        sideFracForArm = dur > 0 ? Math.max(0, Math.min(0.995, pos / dur)) : 0.12;
        if (lastBoundSig !== "0,1") {
          currentSideBounds = [0, 1];
          lastBoundSig = "0,1";
          renderVinylTexture(document.body.getAttribute("data-vinyl") || "emerald");
        }
        els.trackCounterRow.classList.add("hidden");
        if (els.btnSleeveFlip) els.btnSleeveFlip.classList.add("hidden");
        if (els.btnFlipSide) {
          els.btnFlipSide.textContent = "SIDE A";
          els.btnFlipSide.classList.remove("side-b");
          els.btnFlipSide.disabled = true;
        }
        if (els.labelSideBadge) els.labelSideBadge.textContent = "SIDE A";
        if (els.lyricsAlbumSub) els.lyricsAlbumSub.textContent = track.album || "";
      }

      maybeFetchLyrics(track.title, track.artist, track.album, dur);
      const lyrTab = document.getElementById("tab-lyrics");
      if (deckLyricsOpen || pureLyricsOpen || (lyrTab && lyrTab.classList.contains("active"))) {
        updateActiveLyricLine(pos);
      }
      if (trackChanged) {
        renderLocalQueue(state.activeKind === "local" ? track : null);
      }
    } else {
      lastTrackSig = "idle|" + (tidalAccount.signedIn ? 1 : 0);
      els.sourceBadge.textContent = tidalAccount.signedIn ? "TIDAL conectado" : "Pronto";
      els.eqDots.classList.remove("playing");
      els.trackTitle.textContent = "Nenhuma música tocando";
      els.trackArtist.textContent = "Conecte sua conta TIDAL ou abra um álbum";
      els.trackAlbum.textContent = "";
      applyArt("");
      els.seekBar.value = 0;
      els.timeElapsed.textContent = "0:00";
      els.timeTotal.textContent = "0:00";
      els.trackCounterRow.classList.add("hidden");
      els.localQueueBar.classList.add("hidden");
      if (els.btnSleeveFlip) els.btnSleeveFlip.classList.add("hidden");
      if (els.lyricsAlbumSub) els.lyricsAlbumSub.textContent = "";
    }

    els.vinylDisc.classList.toggle("playing", armActive);
    els.vinylDisc.classList.toggle("paused", !armActive);
    if (plinthEl) plinthEl.classList.toggle("playing-spin", armActive);
    if (els.lyricsFloatingDisc) {
      els.lyricsFloatingDisc.classList.toggle("playing", armActive);
      els.lyricsFloatingDisc.classList.toggle("paused", !armActive);
    }

    if (track && state.activeKind !== "none") {
      const vinylCount = activeMeta ? activeMeta.discCount : ((Array.isArray(track.tracks) && track.tracks.length > 0) ? track.tracks.length : 1);
      currentVinylInch = vinylCount <= 2 ? 7 : (vinylCount <= 6 ? 10 : 12);
    } else {
      currentVinylInch = 12;
    }
    document.body.setAttribute("data-vinyl-size", String(currentVinylInch));

    if (!needleDragging) {
      if (armActive) {
        const { min: armMin, max: armMax } = getArmAngles();
        const armDeg = armMin + sideFracForArm * (armMax - armMin);
        els.tonearm.classList.add("engaged");
        els.tonearm.classList.remove("resting");
        els.tonearm.style.transform = "rotate(" + armDeg.toFixed(2) + "deg)";
      } else {
        els.tonearm.classList.remove("engaged");
        els.tonearm.classList.add("resting");
        els.tonearm.style.transform = "";
      }
    }

    els.strobeDot.classList.toggle("on", armActive);
    els.powerLed.classList.toggle("on", armActive);
    els.iconPlay.classList.toggle("hidden", isPlaying || isLoading);
    els.iconPause.classList.toggle("hidden", !(isPlaying || isLoading));

    syncSpinPlayback();
    updateAmbientAudio();
    syncDeckActionButtons();
  }

  function renderLocalQueue(track) {
    if (!track || !Array.isArray(track.tracks) || track.tracks.length === 0) {
      els.localQueueBar.classList.add("hidden");
      lastQueueSig = "";
      return;
    }
    els.localQueueBar.classList.remove("hidden");
    const sig = (track.albumId || track.album || "") + "|" + track.tracks.length;
    if (sig === lastQueueSig && els.localQueueBar.children.length === track.tracks.length) {
      Array.from(els.localQueueBar.children).forEach((btn, idx) => {
        btn.classList.toggle("active", idx === track.trackIndex);
      });
      return;
    }
    lastQueueSig = sig;
    els.localQueueBar.innerHTML = "";
    track.tracks.forEach((t, idx) => {
      const btn = document.createElement("button");
      btn.className = "queue-chip" + (idx === track.trackIndex ? " active" : "");
      btn.textContent = (idx + 1) + ". " + (t.title || t.fileName);
      btn.addEventListener("click", () => {
        if (bridge) {
          if (t.tidalTrackId) bridge.playTidalQueue(JSON.stringify(track.tracks), idx, track.album);
          else if (t.spotifyTrackId && bridge.playSpotifyQueue) bridge.playSpotifyQueue(JSON.stringify(track.tracks), idx, track.album);
          else if (t.ytmVideoId) bridge.playYtmQueue(JSON.stringify(track.tracks), idx, track.album);
          else bridge.playLocalAlbum(track.albumId, idx);
        }
      });
      els.localQueueBar.appendChild(btn);
    });
  }

  function updateLibrarySummary() {
    const localAlbums = Array.isArray(currentLibrary.albums) ? currentLibrary.albums : [];
    const totalCount = localAlbums.length + tidalShelfAlbums.length;
    if (els.albumCountInline) els.albumCountInline.textContent = String(totalCount);
    if (els.btnNextAlbumShelf) {
      els.btnNextAlbumShelf.classList.toggle("hidden", localAlbums.length < 2);
    }
    if (currentLibrary.scanning) {
      els.libraryStatus.textContent = "Escaneando subpastas... (" + currentLibrary.scannedFolders + " pastas com músicas)";
    } else if (totalCount > 0) {
      const parts = [];
      if (localAlbums.length > 0) parts.push(`${localAlbums.length} locais`);
      if (tidalShelfAlbums.length > 0) parts.push(`${tidalShelfAlbums.length} TIDAL`);
      els.libraryStatus.textContent = `${totalCount} discos na estante (${parts.join(" · ")})`;
    } else {
      els.libraryStatus.textContent = "Selecione sua pasta mestre de músicas ou salve álbuns do TIDAL na Estante.";
    }
  }

  function renderLibrary() {
    libraryDirty = false;
    updateLibrarySummary();
    const localAlbums = (Array.isArray(currentLibrary.albums) ? currentLibrary.albums : []).map((a) => ({ ...a, isTidal: false }));
    const savedTidal = tidalShelfAlbums.map((a) => ({ ...a, isTidal: !a.isYtm && !a.isSpotify }));
    let combined = shelfFilter === "local"
      ? localAlbums
      : (shelfFilter === "tidal" ? savedTidal : localAlbums.concat(savedTidal));

    const q = (els.librarySearch.value || "").trim().toLowerCase();
    if (q) {
      combined = combined.filter((a) =>
        (a.title || "").toLowerCase().includes(q) ||
        (a.artist || "").toLowerCase().includes(q) ||
        (a.folderName || "").toLowerCase().includes(q)
      );
    }

    const activeAlbumId = currentState && currentState.track ? (currentState.track.albumId || "") : "";
    els.albumGrid.innerHTML = "";

    if (shelfFilter === "artists" && !shelfSelectedArtist) {
      const map = new Map();
      combined.forEach((alb) => {
        const key = (alb.artist || "Artista desconhecido").trim();
        const kLow = key.toLowerCase();
        if (!map.has(kLow)) map.set(kLow, { name: key, albums: [], artistId: alb.artistId || "" });
        const g = map.get(kLow);
        g.albums.push(alb);
        if (!g.artistId && alb.artistId) g.artistId = alb.artistId;
      });
      const artists = Array.from(map.values()).sort((a, b) => a.name.localeCompare(b.name));
      artists.forEach((group) => {
        const card = document.createElement("div");
        card.className = "album-card";
        card.tabIndex = 0;
        const first = group.albums[0];
        let coverSrc = (first.isTidal || first.isYtm || first.isSpotify) ? (first.coverUrl || "") : (first.hasCover && bridge ? bridge.getAlbumCover(first.id) : "");
        card.innerHTML = `<div class="album-cover">${coverSrc ? `<img src="${coverSrc}" />` : "ARTISTA"}<span class="tidal-kind-badge artist">ARTISTA</span></div><div class="album-name">${escapeHtml(group.name)}</div><div class="album-sub">${group.albums.length} ${group.albums.length === 1 ? "álbum na Estante" : "álbuns na Estante"}</div>`;
        const openGrp = () => {
          shelfSelectedArtist = group.name;
          renderLibrary();
        };
        card.addEventListener("click", openGrp);
        card.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") openGrp(); });
        els.albumGrid.appendChild(card);
      });
      return;
    }

    if (shelfFilter === "artists" && shelfSelectedArtist) {
      combined = combined.filter((a) => (a.artist || "").trim().toLowerCase() === shelfSelectedArtist.toLowerCase());
      const backCard = document.createElement("div");
      backCard.className = "album-card";
      backCard.tabIndex = 0;
      backCard.innerHTML = `<div class="album-cover">←</div><div class="album-name">Todos os Artistas</div><div class="album-sub">${escapeHtml(shelfSelectedArtist)}</div>`;
      const goBack = () => { shelfSelectedArtist = ""; renderLibrary(); };
      backCard.addEventListener("click", goBack);
      backCard.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") goBack(); });
      els.albumGrid.appendChild(backCard);

      if (tidalAccount && tidalAccount.signedIn) {
        const tidalCard = document.createElement("div");
        tidalCard.className = "album-card";
        tidalCard.tabIndex = 0;
        tidalCard.innerHTML = `<div class="album-cover">TIDAL<span class="tidal-kind-badge">ONLINE</span></div><div class="album-name">Mais no TIDAL</div><div class="album-sub">Ver álbuns de ${escapeHtml(shelfSelectedArtist)}</div>`;
        const goTidal = () => openTidalArtistPage("", shelfSelectedArtist);
        tidalCard.addEventListener("click", goTidal);
        tidalCard.addEventListener("keydown", (e) => { if (e.key === "Enter" || e.key === " ") goTidal(); });
        els.albumGrid.appendChild(tidalCard);
      }
    }

    const filtered = combined.slice().sort((a, b) => {
      if (librarySort === "tracks") return (b.trackCount || 0) - (a.trackCount || 0);
      return (a.title || a.folderName || "").localeCompare(b.title || b.folderName || "");
    });

    filtered.forEach((album) => {
      const isActive = !album.isTidal && !album.isYtm && !album.isSpotify && activeAlbumId && album.id === activeAlbumId;
      const card = document.createElement("div");
      card.className = "album-card" + (isActive ? " playing-album" : "");
      card.tabIndex = 0;

      const stage = document.createElement("div");
      stage.className = "shelf-sleeve-stage";

      const vinylPeek = document.createElement("div");
      vinylPeek.className = "shelf-vinyl-peek";

      const cov = document.createElement("div");
      cov.className = "album-cover";
      if (album.isTidal || album.isYtm || album.isSpotify) {
        if (album.coverUrl) {
          const img = document.createElement("img");
          img.src = album.coverUrl;
          cov.appendChild(img);
        } else {
          cov.textContent = album.isSpotify ? "SPOTIFY" : (album.isYtm ? "YT MUSIC" : "TIDAL");
        }
        const badge = document.createElement("span");
        badge.className = "tidal-kind-badge";
        badge.textContent = album.isSpotify ? "SPOTIFY" : (album.isYtm ? "YT MUSIC" : "TIDAL");
        cov.appendChild(badge);
      } else if (album.hasCover && bridge) {
        const dataUrl = bridge.getAlbumCover(album.id);
        if (dataUrl) {
          const img = document.createElement("img");
          img.src = dataUrl;
          cov.appendChild(img);
        } else {
          cov.textContent = "VINYL";
        }
      } else {
        cov.textContent = "VINYL";
      }

      if (isActive) {
        const tag = document.createElement("span");
        tag.className = "album-playing-tag";
        tag.textContent = "No prato";
        cov.appendChild(tag);
      }

      stage.appendChild(vinylPeek);
      stage.appendChild(cov);

      const name = document.createElement("div");
      name.className = "album-name";
      name.textContent = album.title || album.folderName;

      const sub = document.createElement("div");
      sub.className = "album-sub";
      const sidesText = (album.trackCount || 0) >= 2 ? " · Lado A/B" : "";
      sub.textContent = (album.artist || (album.isTidal ? "TIDAL" : "Local")) + (album.trackCount ? " · " + album.trackCount + " faixas" + sidesText : "");

      card.appendChild(stage);
      card.appendChild(name);
      card.appendChild(sub);

      const playAlbum = () => {
        if (album.isSpotify) {
          if (Array.isArray(album.tracks) && album.tracks.length > 0 && bridge && bridge.playSpotifyQueue) {
            bridge.playSpotifyQueue(JSON.stringify(album.tracks), 0, album.title);
            openTab("player");
          }
        } else if (album.isYtm) {
          if (Array.isArray(album.tracks) && album.tracks.length > 0 && bridge && bridge.playYtmQueue) {
            bridge.playYtmQueue(JSON.stringify(album.tracks), 0, album.title);
            openTab("player");
          }
        } else if (album.isTidal) {
          if (album.hasAlbumId && album.id && !album.id.startsWith("tidal-")) {
            openTidalCollection("album", album.id, album.title);
          } else if (Array.isArray(album.tracks) && album.tracks.length > 0 && bridge) {
            bridge.playTidalQueue(JSON.stringify(album.tracks), 0, album.title);
            openTab("player");
          }
        } else {
          if (bridge) bridge.playLocalAlbum(album.id, 0);
          openTab("player");
        }
      };

      const openMenu = () => {
        const acts = [{ label: "▶ Tocar disco na vitrola", primary: true, onClick: playAlbum }];
        if (album.artist && tidalAccount && tidalAccount.signedIn && !album.isYtm) {
          acts.push({ label: `👤 Ver álbuns de ${album.artist} no TIDAL`, onClick: () => openTidalArtistPage(album.artistId || "", album.artist) });
        }
        if (album.isTidal || album.isYtm || album.isSpotify) {
          acts.push({ label: "🗑 Remover da Estante", onClick: () => toggleTidalShelfAlbum(album) });
        }
        openActionSheet(album.title || album.folderName, album.artist || "", acts);
      };
      const wasLong = attachCardMenuBehavior(card, openMenu);
      card.addEventListener("click", () => { if (!wasLong() && !isMenuGuarded()) playAlbum(); });
      card.addEventListener("keydown", (e) => { if (!e.repeat && !isMenuGuarded() && (e.key === "Enter" || e.key === " ")) playAlbum(); });

      els.albumGrid.appendChild(card);
    });
  }

  function maybeFetchLyrics(title, artist, album, duration) {
    const qTitle = cleanMeta(title);
    const qArtist = cleanMeta(artist);
    const key = (qTitle + "|" + qArtist).toLowerCase();
    if (!qTitle || key === lastLyricsKey) return;
    lastLyricsKey = key;
    parsedLrc = [];
    plainLyrics = "";
    els.lyricsBody.innerHTML = '<p class="lyrics-empty">Buscando letra...</p>';
    els.deckLyricsBody.innerHTML = '<p class="lyrics-empty">Buscando letra...</p>';
    if (els.pureLyricsBody) els.pureLyricsBody.innerHTML = '<p class="lyrics-empty">Buscando letra...</p>';

    const exactUrl = "https://lrclib.net/api/get?track_name=" + encodeURIComponent(qTitle) +
      "&artist_name=" + encodeURIComponent(qArtist) +
      (album ? "&album_name=" + encodeURIComponent(album) : "") +
      (duration > 0 ? "&duration=" + Math.round(duration) : "");

    fetch(exactUrl)
      .then((r) => (r.ok ? r.json() : null))
      .then((data) => {
        if (data && (data.syncedLyrics || data.plainLyrics)) return data;
        const searchQ = (qArtist && qArtist !== "Local Folder" && qArtist !== "Unknown Artist" ? qArtist + " " : "") + qTitle;
        return fetch("https://lrclib.net/api/search?q=" + encodeURIComponent(searchQ))
          .then((r2) => (r2.ok ? r2.json() : null))
          .then((arr) => (Array.isArray(arr) && arr.length > 0 ? arr[0] : null));
      })
      .then((data) => {
        if (lastLyricsKey !== key) return;
        if (data && data.syncedLyrics) {
          parsedLrc = parseLrc(data.syncedLyrics);
          renderLyrics();
        } else if (data && data.plainLyrics) {
          plainLyrics = data.plainLyrics;
          renderLyrics();
        } else {
          const msg = '<p class="lyrics-empty">Letra não encontrada para esta faixa.</p>';
          els.lyricsBody.innerHTML = msg;
          els.deckLyricsBody.innerHTML = msg;
          if (els.pureLyricsBody) els.pureLyricsBody.innerHTML = msg;
        }
      })
      .catch(() => {
        if (lastLyricsKey === key) {
          const msg = '<p class="lyrics-empty">Sem conexão para buscar letras.</p>';
          els.lyricsBody.innerHTML = msg;
          els.deckLyricsBody.innerHTML = msg;
          if (els.pureLyricsBody) els.pureLyricsBody.innerHTML = msg;
        }
      });
  }

  function parseLrc(raw) {
    const lines = [];
    raw.split(/\r?\n/).forEach((line) => {
      const m = /^\[(\d+):(\d+(?:\.\d+)?)\]\s*(.*)$/.exec(line.trim());
      if (m) {
        const time = Number(m[1]) * 60 + Number(m[2]);
        const text = m[3].trim();
        if (text) lines.push({ time, text });
      }
    });
    return lines;
  }

  function renderLyricsInto(container) {
    container.innerHTML = "";
    if (parsedLrc.length > 0) {
      parsedLrc.forEach((item, idx) => {
        const p = document.createElement("p");
        p.className = "lyric-line seekable";
        p.dataset.idx = String(idx);
        p.textContent = item.text;
        p.addEventListener("click", () => {
          if (bridge) bridge.seek(item.time);
        });
        container.appendChild(p);
      });
    } else if (plainLyrics) {
      plainLyrics.split(/\r?\n/).forEach((line) => {
        const p = document.createElement("p");
        p.className = "lyric-line";
        p.textContent = line || " ";
        container.appendChild(p);
      });
    }
  }

  function renderLyrics() {
    renderLyricsInto(els.lyricsBody);
    renderLyricsInto(els.deckLyricsBody);
    if (els.pureLyricsBody) renderLyricsInto(els.pureLyricsBody);
  }

  function updateActiveLyricLine(posSec) {
    if (parsedLrc.length === 0) return;
    const isStreaming = currentState && currentState.track && (currentState.track.tidalTrackId || currentState.track.ytmVideoId || currentState.track.spotifyTrackId || currentState.track.sourceName === "TIDAL" || currentState.track.sourceName === "YT Music" || currentState.track.sourceName === "Spotify");
    const baseOffset = isStreaming ? 1.0 : 0.3;
    const effPos = posSec + baseOffset + lyricsSyncOffset;
    let activeIdx = -1;
    for (let i = 0; i < parsedLrc.length; i++) {
      if (parsedLrc[i].time <= effPos) activeIdx = i;
      else break;
    }
    [els.lyricsBody, els.deckLyricsBody, els.pureLyricsBody].forEach((container) => {
      if (!container) return;
      const nodes = container.querySelectorAll(".lyric-line");
      nodes.forEach((node, idx) => {
        const isAct = idx === activeIdx;
        if (node.classList.contains("active") !== isAct) {
          node.classList.toggle("active", isAct);
          if (isAct && container.offsetParent !== null) {
            node.scrollIntoView({ behavior: "smooth", block: "center" });
          }
        }
      });
    });
  }

  // Fire TV Bluetooth Remote / D-Pad Navigation & Range Slider Escape
  let lastRangePointerMs = 0;

  function isElVisible(el) {
    if (!el || el.disabled || el.classList.contains("hidden")) return false;
    const r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0;
  }

  function focusEl(el) {
    if (!el || !isElVisible(el)) return false;
    el.focus({ preventScroll: false });
    if (typeof el.scrollIntoView === "function") {
      try { el.scrollIntoView({ block: "nearest", inline: "nearest" }); } catch (ignored) {}
    }
    return document.activeElement === el;
  }

  function getDockControls() {
    const ids = ["dimmerBar", "btnPrev", "btnPlayPause", "btnNext", "seekBar", "volumeBar", "btnDockLyrics", "btnDockLayout"];
    return ids.map((id) => document.getElementById(id)).filter(isElVisible);
  }

  function focusUpperFromDock() {
    const layout = document.body.getAttribute("data-layout");
    if (layout === "pure" && focusEl(document.getElementById("btnPureToStudio"))) return true;
    if (document.body.classList.contains("focus-mode") && focusEl(document.getElementById("btnExitFocus"))) return true;
    const activeTab = document.querySelector(".tab-view.active");
    if (activeTab) {
      if (activeTab.id === "tab-player") {
        const candidates = [
          document.querySelector("#localQueueBar .queue-chip.active"),
          document.querySelector("#localQueueBar .queue-chip"),
          document.getElementById("btnPlinthPower"),
          document.getElementById("btnQuickTidal"),
          document.getElementById("btnFlipSide"),
        ];
        for (const c of candidates) {
          if (focusEl(c)) return true;
        }
      } else {
        const focusables = Array.from(activeTab.querySelectorAll('button, input, [tabindex="0"]')).filter(isElVisible);
        if (focusables.length > 0 && focusEl(focusables[focusables.length - 1])) return true;
      }
    }
    return focusEl(document.querySelector(".rail-btn.active")) || focusEl(document.querySelector(".rail-btn"));
  }

  function stepRangeValue(el, dir) {
    const min = Number(el.min || 0);
    const max = Number(el.max || 100);
    const cur = Number(el.value || 0);
    const step = el.id === "seekBar" ? Math.max(5, Math.round(max / 30)) : (el.id === "lyricsSyncSlider" ? 0.2 : 5);
    const rawNext = cur + dir * step;
    const next = Math.max(min, Math.min(max, el.id === "lyricsSyncSlider" ? Math.round(rawNext * 10) / 10 : rawNext));
    if (next !== cur) {
      el.value = String(next);
      el.dataset.dpadPrevVal = el.value;
      el.dispatchEvent(new Event("input", { bubbles: true }));
      el.dispatchEvent(new Event("change", { bubbles: true }));
    }
  }

  function clearRangeEditing(exceptEl) {
    document.querySelectorAll('input[type="range"].dpad-editing').forEach((n) => {
      if (n !== exceptEl) n.classList.remove("dpad-editing");
    });
  }

  function toggleRangeEditing(el) {
    if (!el) return;
    clearRangeEditing(el);
    const on = !el.classList.contains("dpad-editing");
    el.classList.toggle("dpad-editing", on);
    el.dataset.dpadPrevVal = el.value;
    if (on) showDeckToast("Ajustando com ← / → (OK ou ↑ para sair)");
  }

  document.querySelectorAll('input[type="range"]').forEach((slider) => {
    const markPtr = () => {
      lastRangePointerMs = Date.now();
      clearRangeEditing(null);
    };
    slider.addEventListener("pointerdown", markPtr, { passive: true });
    slider.addEventListener("touchstart", markPtr, { passive: true });
    slider.addEventListener("mousedown", markPtr, { passive: true });
    slider.addEventListener("focus", () => {
      slider.dataset.dpadPrevVal = slider.value;
    });
    slider.addEventListener("blur", () => {
      slider.classList.remove("dpad-editing");
    });
    slider.addEventListener("click", (e) => {
      if (Date.now() - lastRangePointerMs > 400) {
        e.preventDefault();
        e.stopPropagation();
        if (slider.dataset.dpadPrevVal != null && slider.value !== slider.dataset.dpadPrevVal) {
          slider.value = slider.dataset.dpadPrevVal;
        }
        toggleRangeEditing(slider);
      }
    });
  });

  document.addEventListener("keydown", (e) => {
    const t = e.target;
    const key = e.key;
    const kc = e.keyCode;

    if (document.body.getAttribute("data-layout") === "pure" || document.body.classList.contains("focus-mode")) {
      bumpDimTimer();
    }
    if (key === "Escape" || key === "BrowserBack" || key === "GoBack") {
      if (window.__onSpinDeckBack() === "handled") {
        e.preventDefault();
        e.stopPropagation();
      }
      return;
    }

    // Range sliders: never trap D-pad Up/Down/Left/Right
    if (t && t.tagName === "INPUT" && t.type === "range") {
      if (key === "Enter" || key === " " || kc === 13 || kc === 23) {
        e.preventDefault();
        e.stopPropagation();
        toggleRangeEditing(t);
        return;
      }
      if (key === "ArrowUp" || kc === 38) {
        e.preventDefault();
        e.stopPropagation();
        t.classList.remove("dpad-editing");
        if (t.closest(".bottom-dock")) {
          focusUpperFromDock();
        } else if (t.id === "lyricsSyncSlider") {
          focusEl(document.getElementById("btnScanDefault")) || focusEl(document.querySelector(".rail-btn.active"));
        } else {
          const mixers = [els.mixCrackle, els.mixRain, els.mixFire].filter(isElVisible);
          const idx = mixers.indexOf(t);
          if (idx > 0) focusEl(mixers[idx - 1]);
          else focusEl(document.querySelector(".room-card.active") || document.querySelector(".room-card"));
        }
        return;
      }
      if (key === "ArrowDown" || kc === 40) {
        e.preventDefault();
        e.stopPropagation();
        t.classList.remove("dpad-editing");
        if (!t.closest(".bottom-dock") && t.id !== "lyricsSyncSlider") {
          const mixers = [els.mixCrackle, els.mixRain, els.mixFire].filter(isElVisible);
          const idx = mixers.indexOf(t);
          if (idx >= 0 && idx < mixers.length - 1) focusEl(mixers[idx + 1]);
          else focusEl(els.chkAmbientExternal);
        }
        return;
      }
      if (key === "ArrowLeft" || key === "ArrowRight" || kc === 37 || kc === 39) {
        e.preventDefault();
        e.stopPropagation();
        const dir = (key === "ArrowRight" || kc === 39) ? 1 : -1;
        if (t.classList.contains("dpad-editing")) {
          stepRangeValue(t, dir);
        } else if (t.closest(".bottom-dock")) {
          const dock = getDockControls();
          const idx = dock.indexOf(t);
          if (idx >= 0) {
            if (dir < 0 && idx === 0) focusEl(document.querySelector(".rail-btn.active"));
            else if (idx + dir >= 0 && idx + dir < dock.length) focusEl(dock[idx + dir]);
          }
        } else if (dir < 0) {
          focusEl(document.querySelector(".rail-btn.active"));
        } else {
          toggleRangeEditing(t);
        }
        return;
      }
    }

    // Pitch Fader D-pad navigation & editing (Enter/OK -> Up/Down +/-1%)
    if (t === els.pitchTrack) {
      if (key === "Enter" || key === " " || kc === 13 || kc === 23) {
        e.preventDefault();
        e.stopPropagation();
        const on = !els.pitchTrack.classList.contains("dpad-editing");
        clearRangeEditing(null);
        els.pitchTrack.classList.toggle("dpad-editing", on);
        if (on) showDeckToast("Ajustando Pitch com ↑ / ↓ (OK ou Voltar para sair)");
        return;
      }
      if (key === "ArrowUp" || kc === 38) {
        e.preventDefault();
        e.stopPropagation();
        if (els.pitchTrack.classList.contains("dpad-editing")) {
          updatePitchUi(pitchSpeed + 0.01, true);
        } else {
          focusEl(els.btnFlipSide) || focusEl(document.getElementById("btnPlinthPower"));
        }
        return;
      }
      if (key === "ArrowDown" || kc === 40) {
        e.preventDefault();
        e.stopPropagation();
        if (els.pitchTrack.classList.contains("dpad-editing")) {
          updatePitchUi(pitchSpeed - 0.01, true);
        } else {
          focusEl(document.getElementById("volumeBar")) || focusEl(document.getElementById("btnDockLayout")) || focusEl(els.btnPureToStudio) || focusEl(els.btnPureLyrics);
        }
        return;
      }
      if (key === "ArrowLeft" || kc === 37) {
        e.preventDefault();
        e.stopPropagation();
        els.pitchTrack.classList.remove("dpad-editing");
        focusEl(els.btnSpeed45) || focusEl(document.getElementById("btnPlinthPower"));
        return;
      }
      if (key === "ArrowRight" || kc === 39) {
        e.preventDefault();
        e.stopPropagation();
        els.pitchTrack.classList.remove("dpad-editing");
        return;
      }
    }

    // Turntable hardware buttons (START/STOP, 33, 45, SIDE A/B, Prism LED) D-pad flow
    const hwIds = ["btnFlipSide", "btnPlinthPower", "btnSpeed33", "btnSpeed45", "prismRainbowHit"];
    if (t && hwIds.indexOf(t.id) >= 0) {
      const hasPrismLed = document.body.getAttribute("data-chassis") === "prism" && prismRainbowHit && isElVisible(prismRainbowHit);
      if (key === "ArrowRight" || kc === 39) {
        e.preventDefault();
        if (t.id === "btnPlinthPower") focusEl(els.btnSpeed33);
        else if (t.id === "btnSpeed33") focusEl(els.btnSpeed45);
        else if (t.id === "btnSpeed45" || t.id === "btnFlipSide" || t.id === "prismRainbowHit") focusEl(els.pitchTrack);
        return;
      }
      if (key === "ArrowLeft" || kc === 37) {
        e.preventDefault();
        if (t.id === "btnSpeed45") focusEl(els.btnSpeed33);
        else if (t.id === "btnSpeed33") focusEl(document.getElementById("btnPlinthPower"));
        else {
          focusEl(document.querySelector("#localQueueBar .queue-chip.active")) ||
            focusEl(document.querySelector("#localQueueBar .queue-chip")) ||
            focusEl(document.getElementById("btnQuickTidal")) ||
            focusEl(document.querySelector(".rail-btn.active"));
        }
        return;
      }
      if (key === "ArrowUp" || kc === 38) {
        e.preventDefault();
        if (t.id === "prismRainbowHit") focusEl(els.btnFlipSide);
        else if (t.id !== "btnFlipSide") focusEl(hasPrismLed ? prismRainbowHit : els.btnFlipSide);
        return;
      }
      if (key === "ArrowDown" || kc === 40) {
        e.preventDefault();
        if (t.id === "btnFlipSide") focusEl(hasPrismLed ? prismRainbowHit : document.getElementById("btnPlinthPower"));
        else if (t.id === "prismRainbowHit") focusEl(document.getElementById("btnPlinthPower"));
        else focusEl(document.getElementById("btnPlayPause")) || focusEl(els.btnPureToStudio) || focusEl(els.btnPureLyrics);
        return;
      }
    }

    // Pure-dock (Vitrola Pura: Letras / Estúdio) D-pad navigation
    if (t && (t === els.btnPureLyrics || t === els.btnPureToStudio)) {
      if (key === "ArrowLeft" || kc === 37) {
        e.preventDefault();
        if (t === els.btnPureToStudio) focusEl(els.btnPureLyrics);
        else focusEl(document.getElementById("btnPlinthPower"));
        return;
      }
      if (key === "ArrowRight" || kc === 39) {
        e.preventDefault();
        if (t === els.btnPureLyrics) focusEl(els.btnPureToStudio);
        return;
      }
      if (key === "ArrowUp" || kc === 38) {
        e.preventDefault();
        focusEl(els.pitchTrack) || focusEl(document.getElementById("btnPlinthPower")) || focusEl(els.btnFlipSide);
        return;
      }
      if (key === "ArrowDown" || kc === 40) {
        e.preventDefault();
        return;
      }
    }

    // Sleeve panel right-arrow steps across .sleeve-actions buttons, then jumps to turntable START/STOP
    if (t && t.closest && t.closest(".sleeve-panel") && (key === "ArrowRight" || kc === 39)) {
      const actionWrap = t.closest(".sleeve-actions");
      if (actionWrap) {
        const btns = Array.from(actionWrap.querySelectorAll("button")).filter(isElVisible);
        const idx = btns.indexOf(t);
        if (idx >= 0 && idx < btns.length - 1) {
          e.preventDefault();
          focusEl(btns[idx + 1]);
          return;
        }
      }
      e.preventDefault();
      focusEl(document.getElementById("btnPlinthPower")) || focusEl(els.btnFlipSide) || focusEl(els.pitchTrack);
      return;
    }

    // Bottom dock buttons: smooth D-pad Up escape & Left/Right rail integration
    const dockBtn = t && t.closest ? t.closest(".bottom-dock button") : null;
    if (dockBtn) {
      if (key === "ArrowUp" || kc === 38) {
        e.preventDefault();
        e.stopPropagation();
        focusUpperFromDock();
      } else if (key === "ArrowDown" || kc === 40) {
        e.preventDefault();
      } else if (key === "ArrowLeft" || key === "ArrowRight" || kc === 37 || kc === 39) {
        const dir = (key === "ArrowRight" || kc === 39) ? 1 : -1;
        const dock = getDockControls();
        const idx = dock.indexOf(dockBtn);
        if (idx >= 0) {
          e.preventDefault();
          if (dir < 0 && idx === 0) focusEl(document.querySelector(".rail-btn.active"));
          else if (idx + dir >= 0 && idx + dir < dock.length) focusEl(dock[idx + dir]);
        }
      }
    }
  }, true);

  if (els.pitchTrack) {
    els.pitchTrack.addEventListener("blur", () => els.pitchTrack.classList.remove("dpad-editing"));
    els.pitchTrack.addEventListener("click", (e) => {
      if (Date.now() - lastRangePointerMs > 400 && e.detail === 0) {
        e.preventDefault();
        const on = !els.pitchTrack.classList.contains("dpad-editing");
        els.pitchTrack.classList.toggle("dpad-editing", on);
        if (on) showDeckToast("Ajustando Pitch com ↑ / ↓ (OK ou Voltar para sair)");
      }
    });
  }

  window.__onSpinDeckMenuKey = function () {
    const ae = document.activeElement;
    const card = ae && ae.closest ? ae.closest(".album-card") : null;
    if (card && typeof card._openCardMenu === "function") {
      menuGuardUntil = Date.now() + 750;
      card._openCardMenu();
      return "opened";
    }
    if (document.getElementById("tab-player").classList.contains("active")) {
      const btnArtist = els.btnDeckArtist && isElVisible(els.btnDeckArtist) ? els.btnDeckArtist : null;
      const btnSave = els.btnDeckSaveShelf && isElVisible(els.btnDeckSaveShelf) ? els.btnDeckSaveShelf : null;
      if (btnArtist || btnSave) {
        menuGuardUntil = Date.now() + 750;
        const track = currentState && currentState.track ? currentState.track : null;
        const acts = [];
        if (btnArtist) acts.push({ label: `👤 Ver álbuns de ${track ? track.artist : "artista"}`, primary: true, onClick: triggerCurrentArtistView });
        if (btnSave) {
          const albObj = buildTrackTidalAlbumObj(track);
          if (albObj) acts.push({ label: isInTidalShelf(albObj.id) ? "★ Remover da Estante" : "+ Salvar álbum na Estante", onClick: () => toggleTidalShelfAlbum(albObj) });
        }
        openActionSheet(track ? (track.album || track.title) : "Opções", track ? track.artist : "", acts);
        return "opened";
      }
    }
    return "ignored";
  };

  function showExitPrompt() {
    openActionSheet("Sair do SpinDeck?", "Escolha como deseja continuar", [
      { label: "Cancelar", primary: true, onClick: () => {} },
      { label: "🎵 Continuar reproduzindo em background", onClick: () => { if (bridge && bridge.moveToBackground) bridge.moveToBackground(); } },
      { label: "✕ Fechar aplicativo", onClick: () => { if (bridge && bridge.closeApp) bridge.closeApp(); } }
    ], true);
  }

  window.__onSpinDeckBack = function () {
    if (els.cardActionSheet && !els.cardActionSheet.classList.contains("hidden")) {
      closeActionSheet();
      return "handled";
    }
    if (els.pitchTrack && els.pitchTrack.classList.contains("dpad-editing")) {
      els.pitchTrack.classList.remove("dpad-editing");
      return "handled";
    }
    const editingRange = document.querySelector('input[type="range"].dpad-editing');
    if (editingRange) {
      editingRange.classList.remove("dpad-editing");
      return "handled";
    }
    const ae = document.activeElement;
    if (ae && ae.tagName === "INPUT") {
      if (ae.type === "range" && ae.closest(".bottom-dock")) {
        focusUpperFromDock();
        return "handled";
      }
      ae.blur();
      focusEl(document.querySelector(".rail-btn.active"));
      return "handled";
    }
    if (document.getElementById("tab-tidal").classList.contains("active") && currentArtistPage) {
      hideArtistHeader();
      loadTidalTab(lastTidalNonArtistState || tidalTab || "albums");
      return "handled";
    }
    if (document.body.getAttribute("data-layout") === "pure") {
      setLayout("studio");
      return "handled";
    }
    if (document.body.classList.contains("focus-mode")) {
      setFocusMode(false);
      return "handled";
    }
    if (deckLyricsOpen) {
      setDeckLyrics(false);
      return "handled";
    }
    if (!document.getElementById("tab-player").classList.contains("active")) {
      openTab("player");
      return "handled";
    }
    showExitPrompt();
    return "handled";
  };

  window.__onSpinDeckState = applyState;
  window.__onSpinDeckLibrary = function (lib) {
    currentLibrary = lib || currentLibrary;
    const libTab = document.getElementById("tab-library");
    if (libTab && libTab.classList.contains("active")) {
      renderLibrary();
    } else {
      libraryDirty = true;
      updateLibrarySummary();
    }
  };

  let pendingUpdateUrl = "";
  let manualUpdateCheck = false;

  window.__onSpinDeckUpdateStatus = function (res) {
    if (!res) return;
    if (res.currentVersion && els.appVersionLabel) {
      els.appVersionLabel.textContent = "v" + res.currentVersion;
    }
    if (res.hasUpdate && res.downloadUrl) {
      pendingUpdateUrl = res.downloadUrl;
      const mb = res.sizeBytes ? ` (${(res.sizeBytes / (1024 * 1024)).toFixed(1)} MB)` : "";
      if (els.updateStatusText) {
        els.updateStatusText.textContent = `Nova versão v${res.latestVersion} disponível${mb}!`;
      }
      if (els.btnInstallUpdate) {
        els.btnInstallUpdate.classList.remove("hidden");
        els.btnInstallUpdate.textContent = `Baixar e Instalar v${res.latestVersion}`;
      }
      if (els.updateToastText && els.updateToastBanner) {
        els.updateToastText.textContent = `SpinDeck v${res.latestVersion} disponível`;
        els.updateToastBanner.classList.remove("hidden");
      }
    } else if (res.ok) {
      pendingUpdateUrl = "";
      if (els.btnInstallUpdate) els.btnInstallUpdate.classList.add("hidden");
      if (els.updateStatusText && manualUpdateCheck) {
        els.updateStatusText.textContent = `Você já está na última versão (v${res.currentVersion}).`;
      }
    } else if (manualUpdateCheck && els.updateStatusText) {
      els.updateStatusText.textContent = res.error || "Não foi possível verificar atualizações.";
    }
    manualUpdateCheck = false;
  };

  window.__onSpinDeckUpdateProgress = function (pct) {
    if (els.updateStatusText) els.updateStatusText.textContent = `Baixando atualização... ${pct}%`;
    if (els.updateToastText) els.updateToastText.textContent = `Baixando atualização... ${pct}%`;
  };

  window.__onSpinDeckUpdateInstall = function (res) {
    if (res && res.ok) {
      if (res.needsPermission) {
        if (els.updateStatusText) els.updateStatusText.textContent = "Permita instalar apps desta fonte e toque em Baixar novamente.";
      } else {
        if (els.updateStatusText) els.updateStatusText.textContent = "Instalador aberto!";
      }
    } else if (res && res.error) {
      if (els.updateStatusText) els.updateStatusText.textContent = "Erro: " + res.error;
    }
  };

  function startUpdateDownload() {
    if (!pendingUpdateUrl || !bridge || !bridge.downloadAndInstallUpdate) return;
    if (els.updateStatusText) els.updateStatusText.textContent = "Iniciando download...";
    bridge.downloadAndInstallUpdate(pendingUpdateUrl);
  }
  if (els.btnCheckUpdate) {
    els.btnCheckUpdate.addEventListener("click", () => {
      manualUpdateCheck = true;
      if (els.updateStatusText) els.updateStatusText.textContent = "Consultando GitHub...";
      if (bridge && bridge.checkForUpdates) bridge.checkForUpdates();
    });
  }
  if (els.btnInstallUpdate) els.btnInstallUpdate.addEventListener("click", startUpdateDownload);
  if (els.btnBannerInstallUpdate) els.btnBannerInstallUpdate.addEventListener("click", startUpdateDownload);
  if (els.btnDismissUpdate && els.updateToastBanner) {
    els.btnDismissUpdate.addEventListener("click", () => els.updateToastBanner.classList.add("hidden"));
  }

  if (bridge) {
    try {
      if (bridge.getAppVersion && els.appVersionLabel) {
        els.appVersionLabel.textContent = "v" + bridge.getAppVersion();
      }
      window.__onSpinDeckTidalStatus(JSON.parse(bridge.getTidalStatus()));
      if (bridge.getYtmStatus) window.__onSpinDeckYtmStatus(JSON.parse(bridge.getYtmStatus()));
      if (bridge.getSpotifyStatus) window.__onSpinDeckSpotifyStatus(JSON.parse(bridge.getSpotifyStatus()));
      applyState(JSON.parse(bridge.getState()));
      currentLibrary = JSON.parse(bridge.getLibrary());
      libraryDirty = true;
      updateLibrarySummary();
      setTimeout(() => {
        if (bridge.checkForUpdates) bridge.checkForUpdates();
      }, 3000);
    } catch (e) {
    }
  }
})();
