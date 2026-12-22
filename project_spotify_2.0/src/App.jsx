import React, { useState, useEffect, useRef } from "react";
import {
  Search,
  X,
  Play,
  Pause,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
  Flame,
  Trophy,
  ArrowRightLeft,
  Sparkles,
  CheckCircle2,
  AlertCircle,
  User,
  Crown,
  ListMusic,
  ListPlus,
  Trash2,
  Loader2,
  Mic2,
  History,
  Heart,
  Maximize2,
  Languages,
  Home,
} from "lucide-react";
import {
  API_BASE,
  apiLogin,
  apiGetPlaylists,
  apiImportPlaylist,
  apiGetPlaylistTracks,
  apiDeletePlaylist,
  apiCreatePlaylist,
  apiAddTrackToPlaylist,
  apiGetLeaderboard,
  apiSearch,
  apiRecordListen,
  apiGetHistory,
  apiGetHome,
  apiGetLikes,
  apiToggleLike,
  apiTranslateLyrics,
  apiGetTrackCanvas,
} from "./api";
import HomeFeed from "./HomeFeed";
import NowPlayingCanvas from "./NowPlayingCanvas";
import NowPlayingDrawer from "./NowPlayingDrawer";
import ArtistView from "./ArtistView";
import AuthModal from "./AuthModal";
import WrappedView from "./WrappedView";
import SigmaStreakWrapped from "./components/SigmaStreakWrapped";

function parseLrc(lrcText) {
  if (!lrcText) return [];
  const lines = [];
  const regex = /\[(\d{2}):(\d{2})\.(\d{2,3})\](.*)/;
  for (const raw of String(lrcText).split(/\r?\n/)) {
    const m = raw.match(regex);
    if (m) {
      const min = parseInt(m[1], 10);
      const sec = parseInt(m[2], 10);
      const ms = parseInt(m[3].padEnd(3, "0"), 10);
      const text = m[4].trim();
      if (text) {
        lines.push({ time: min * 60 + sec + ms / 1000, text });
      }
    }
  }
  return lines;
}

export default function App() {
  const [username, setUsername] = useState(
    () => localStorage.getItem("monoplay_user") || "",
  );
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [userStats, setUserStats] = useState(null);
  const [leaderboard, setLeaderboard] = useState([]);
  const [toast, setToast] = useState(null);

  const [query, setQuery] = useState("");
  const [tracks, setTracks] = useState([]);
  const [sectionTitle, setSectionTitle] = useState("Hasil Pencarian");
  const [loadingSearch, setLoadingSearch] = useState(false);
  const [activeTab, setActiveTab] = useState("home");

  const [playlistUrl, setPlaylistUrl] = useState("");
  const [importingPlaylist, setImportingPlaylist] = useState(false);
  const [playlistModalTrack, setPlaylistModalTrack] = useState(null);
  const [newPlaylistTitle, setNewPlaylistTitle] = useState("");
  const [savedPlaylists, setSavedPlaylists] = useState([]);
  const [historyList, setHistoryList] = useState([]);

  const [selectedMood, setSelectedMood] = useState("all");
  const [mixTracks, setMixTracks] = useState([]);
  const [trendingTracks, setTrendingTracks] = useState([]);
  const [loadingHome, setLoadingHome] = useState(false);
  const [likedTracks, setLikedTracks] = useState([]);

  const [nowPlayingOpen, setNowPlayingOpen] = useState(false);
  const [showCanvasPanel, setShowCanvasPanel] = useState(false);
  const [canvasData, setCanvasData] = useState(null);
  const [loadingCanvas, setLoadingCanvas] = useState(false);

  const [artistProfile, setArtistProfile] = useState(null);
  const [loadingArtist, setLoadingArtist] = useState(false);

  const [shuffleOn, setShuffleOn] = useState(false);
  const [repeatMode, setRepeatMode] = useState("off");
  const [sleepMinutes, setSleepMinutes] = useState(0);

  const [syncedLyrics, setSyncedLyrics] = useState([]);
  const [plainLyrics, setPlainLyrics] = useState("");
  const [loadingLyrics, setLoadingLyrics] = useState(false);
  const [showTranslation, setShowTranslation] = useState(false);
  const [lyricsDisplayMode, setLyricsDisplayMode] = useState("orig"); // orig | tr | rom | both
  const [lyricTranslateError, setLyricTranslateError] = useState(false);
  const activeTrackIdRef = useRef("");
  const [translatedLyrics, setTranslatedLyrics] = useState([]);
  const [romanizedLyrics, setRomanizedLyrics] = useState([]);
  const [translatingLyrics, setTranslatingLyrics] = useState(false);
  const translationCacheRef = useRef({});

  const [currentTrack, setCurrentTrack] = useState(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolume] = useState(0.85);
  const [isMuted, setIsMuted] = useState(false);

  const audioRef = useRef(null);
  const countedTrackRef = useRef(null);
  const activeLineRef = useRef(null);

  const showToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(null), 3500);
  };

  useEffect(() => {
    fetchLeaderboard();
    if (username) {
      loginUser(username);
      fetchPlaylists(username);
      fetchLikes(username);
      fetchHistory(username);
    }
    loadHomeFeed("all");
  }, []);

  useEffect(() => {
    if (!sleepMinutes) return;
    const t = setTimeout(
      () => {
        if (audioRef.current) audioRef.current.pause();
        setIsPlaying(false);
        setSleepMinutes(0);
        showToast("Sleep timer selesai. Musik dijeda.");
      },
      sleepMinutes * 60 * 1000,
    );
    return () => clearTimeout(t);
  }, [sleepMinutes]);

  useEffect(() => {
    if (!currentTrack) return;
    let cancelled = false;
    const controller = new AbortController();

    setLoadingLyrics(true);
    setSyncedLyrics([]);
    setPlainLyrics("");
    setShowTranslation(false);
    activeTrackIdRef.current = currentTrack?.videoId || "";
    setTranslatedLyrics([]);
    setRomanizedLyrics([]);
    setLyricTranslateError(false);
    setLyricsDisplayMode("orig");
    setShowTranslation(false);

    fetch(
      `${API_BASE}/api/lyrics?videoId=${encodeURIComponent(currentTrack.videoId)}&title=${encodeURIComponent(currentTrack.title)}&artist=${encodeURIComponent(currentTrack.artist)}&duration=${encodeURIComponent(currentTrack.duration || duration || 0)}`,
      { signal: controller.signal },
    )
      .then((r) => r.json())
      .then((d) => {
        if (cancelled) return;
        setSyncedLyrics(parseLrc(d.synced));
        setPlainLyrics(d.plain || "");
      })
      .catch((err) => {
        if (err.name !== "AbortError") {
          // gagal ambil lirik
        }
      })
      .finally(() => {
        if (!cancelled) setLoadingLyrics(false);
      });

    setLoadingCanvas(true);
    setCanvasData(null);
    apiGetTrackCanvas(
      currentTrack.title,
      currentTrack.artist,
      currentTrack.videoId,
    )
      .then((d) => {
        if (!cancelled) setCanvasData(d);
      })
      .catch(() => {
        if (!cancelled) setCanvasData(null);
      })
      .finally(() => {
        if (!cancelled) setLoadingCanvas(false);
      });

    return () => {
      cancelled = true;
      controller.abort();
    };
  }, [currentTrack?.videoId]);

  const computedLyricLines = (() => {
    if (syncedLyrics.length > 0) {
      return syncedLyrics.map((item) => ({ text: item.text, time: item.time }));
    }
    const rawPlain = String(plainLyrics || "")
      .split(/\r?\n/)
      .map((s) => s.trim())
      .filter(Boolean);
    if (rawPlain.length === 0) return [];
    const totalDur = duration > 15 ? duration : 210;
    const startSec = Math.min(10, totalDur * 0.05);
    const usableDur = Math.max(20, totalDur - startSec - 8);
    const weights = rawPlain.map((t) => Math.max(4, t.length));
    const totalWeight = weights.reduce((a, b) => a + b, 0);
    let accTime = startSec;
    return rawPlain.map((t, i) => {
      const lineTime = Math.round(accTime * 10) / 10;
      accTime += (weights[i] / totalWeight) * usableDur;
      return { text: t, time: lineTime };
    });
  })();

  const activeLyricIndex = computedLyricLines.reduce(
    (acc, line, idx) => (currentTime >= line.time - 0.25 ? idx : acc),
    -1,
  );

  useEffect(() => {
    if (activeTab === "lyrics" && activeLineRef.current) {
      activeLineRef.current.scrollIntoView({
        behavior: "smooth",
        block: "center",
      });
    }
  }, [activeLyricIndex, activeTab]);

  const fetchTranslationsIfNeeded = async () => {
    if (!currentTrack || computedLyricLines.length === 0) return false;
    const reqTrackId = currentTrack.videoId;
    activeTrackIdRef.current = reqTrackId;
    const cacheKey = `${reqTrackId}:id`;
    if (translationCacheRef.current[cacheKey]) {
      const cached = translationCacheRef.current[cacheKey];
      setTranslatedLyrics(cached.translations || []);
      setRomanizedLyrics(cached.romanizations || []);
      setLyricTranslateError(false);
      return true;
    }
    setTranslatingLyrics(true);
    setLyricTranslateError(false);
    try {
      const lines = computedLyricLines.map((l) => l.text);
      const data = await apiTranslateLyrics(lines, "id");
      // Abaikan response jika pengguna sudah pindah lagu
      if (activeTrackIdRef.current !== reqTrackId) return false;
      const translations = data.translations || [];
      const romanizations = data.romanizations || [];
      const hasUsefulData =
        translations.some((t, i) => t && t.trim() !== (lines[i] || "").trim()) ||
        romanizations.some((r) => r && r.trim().length > 0);
      if (hasUsefulData) {
        translationCacheRef.current[cacheKey] = { translations, romanizations };
      }
      setTranslatedLyrics(translations);
      setRomanizedLyrics(romanizations);
      return true;
    } catch {
      if (activeTrackIdRef.current === reqTrackId) {
        setLyricTranslateError(true);
        showToast("Gagal menerjemahkan lirik.");
      }
      return false;
    } finally {
      if (activeTrackIdRef.current === reqTrackId) {
        setTranslatingLyrics(false);
      }
    }
  };

  const handleSetLyricsMode = async (mode) => {
    if (mode === "orig") {
      setLyricsDisplayMode("orig");
      setShowTranslation(false);
      return;
    }
    setLyricsDisplayMode(mode);
    setShowTranslation(true);
    const hasLoaded = translatedLyrics.length > 0 || romanizedLyrics.length > 0;
    if (!hasLoaded) {
      await fetchTranslationsIfNeeded();
    }
  };

  const handleToggleTranslate = async () => {
    if (lyricsDisplayMode !== "orig") {
      await handleSetLyricsMode("orig");
    } else {
      await handleSetLyricsMode("both");
    }
  };

  const handleAuthSuccess = (userObj) => {
    setUsername(userObj.username);
    setUserStats(userObj);
    localStorage.setItem("monoplay_user", userObj.username);
    fetchLeaderboard();
    fetchPlaylists(userObj.username);
    fetchLikes(userObj.username);
    fetchHistory(userObj.username);
    showToast(`Selamat datang, ${userObj.username}!`);
  };

  const handleLogout = () => {
    localStorage.removeItem("monoplay_user");
    setUsername("");
    setUserStats(null);
    setSavedPlaylists([]);
    setLikedTracks([]);
    setHistoryList([]);
    showToast("Berhasil keluar dari akun.");
  };

  const loginUser = async (nameToLogin) => {
    const clean = (nameToLogin || "").trim();
    if (!clean) return;
    try {
      const data = await apiLogin(clean);
      if (data.user) {
        setUsername(data.user.username);
        setUserStats(data.user);
        localStorage.setItem("monoplay_user", data.user.username);
        fetchLeaderboard();
        fetchPlaylists(data.user.username);
        fetchLikes(data.user.username);
        fetchHistory(data.user.username);
      }
    } catch {
      showToast("Gagal login ke server.");
    }
  };

  const fetchLeaderboard = async () => {
    try {
      const data = await apiGetLeaderboard();
      setLeaderboard(data.leaderboard || []);
    } catch {}
  };

  const fetchPlaylists = async (user) => {
    try {
      const data = await apiGetPlaylists(user);
      setSavedPlaylists(data.playlists || []);
    } catch {}
  };

  const fetchLikes = async (user) => {
    try {
      const data = await apiGetLikes(user);
      setLikedTracks(data.tracks || []);
    } catch {}
  };

  const fetchHistory = async (user) => {
    try {
      const data = await apiGetHistory(user);
      setHistoryList(data.history || []);
    } catch {}
  };

  const loadHomeFeed = async (mood = "all") => {
    setSelectedMood(mood);
    setLoadingHome(true);
    try {
      const data = await apiGetHome(mood);
      setMixTracks(data.mix || []);
      setTrendingTracks(data.trending || []);
    } catch {
    } finally {
      setLoadingHome(false);
    }
  };

  const handleSearch = async (e, overrideQuery = null) => {
    if (e) e.preventDefault();
    const q = (overrideQuery ?? query).trim();
    if (!q) return;
    setLoadingSearch(true);
    setSectionTitle(`Hasil untuk "${q}"`);
    setActiveTab("discover");
    try {
      const data = await apiSearch(q);
      setTracks(data.results || []);
    } catch {
      showToast("Gagal mencari lagu.");
    } finally {
      setLoadingSearch(false);
    }
  };

  const openAddToPlaylist = (track) => {
    if (!username) {
      showToast("Masuk dulu untuk menambahkan lagu ke playlist.");
      return;
    }
    setNewPlaylistTitle("");
    setPlaylistModalTrack(track);
  };

  const handleSelectPlaylistForTrack = async (pl) => {
    if (!playlistModalTrack) return;
    try {
      const res = await apiAddTrackToPlaylist(pl.id, playlistModalTrack);
      showToast(
        res.duplicate
          ? `Lagu sudah ada di "${pl.title}".`
          : `Ditambahkan ke "${pl.title}"!`,
      );
      fetchPlaylists(username);
      setPlaylistModalTrack(null);
    } catch (err) {
      showToast(err.message || "Gagal menambahkan ke playlist.");
    }
  };

  const handleCreatePlaylistWithTrack = async (e) => {
    e.preventDefault();
    if (!newPlaylistTitle.trim() || !username) return;
    try {
      const created = await apiCreatePlaylist(
        username,
        newPlaylistTitle.trim(),
        playlistModalTrack,
      );
      showToast(`Playlist "${created.title}" dibuat!`);
      setNewPlaylistTitle("");
      setPlaylistModalTrack(null);
      fetchPlaylists(username);
    } catch (err) {
      showToast(err.message || "Gagal membuat playlist.");
    }
  };

  const handleImportPlaylist = async (e) => {
    e.preventDefault();
    if (!username) {
      showToast("Masukkan username dulu sebelum transfer playlist.");
      return;
    }
    if (!playlistUrl.trim()) return;
    setImportingPlaylist(true);
    try {
      const data = await apiImportPlaylist(username, playlistUrl.trim());
      showToast(
        `Playlist "${data.title}" (${data.count} lagu) berhasil ditransfer!`,
      );
      setPlaylistUrl("");
      fetchPlaylists(username);
      setActiveTab("playlists");
    } catch (err) {
      showToast(err.message || "Gagal mentransfer playlist.");
    } finally {
      setImportingPlaylist(false);
    }
  };

  const openSavedPlaylist = async (pl) => {
    setLoadingSearch(true);
    setSectionTitle(pl.title);
    setActiveTab("discover");
    try {
      const data = await apiGetPlaylistTracks(pl.id);
      setTracks(data.tracks || []);
    } catch {
      showToast("Gagal membuka playlist.");
    } finally {
      setLoadingSearch(false);
    }
  };

  const handleDeletePlaylist = async (e, id) => {
    e.stopPropagation();
    try {
      await apiDeletePlaylist(id);
      if (username) fetchPlaylists(username);
      showToast("Playlist dihapus.");
    } catch {}
  };

  const handleToggleLike = async (track) => {
    if (!username) {
      showToast("Isi username dulu untuk menyukai lagu.");
      return;
    }
    try {
      await apiToggleLike(username, track);
      fetchLikes(username);
    } catch {}
  };

  const openArtist = async (e, artistName) => {
    if (typeof e === "string") {
      artistName = e;
      e = null;
    }
    if (e && e.stopPropagation) e.stopPropagation();
    const cleanName = (artistName || "").trim();
    if (!cleanName) return;
    setLoadingArtist(true);
    setActiveTab("artist");
    try {
      const res = await fetch(
        `${API_BASE}/api/artist?name=${encodeURIComponent(cleanName)}`,
      );
      const data = await res.json();
      setArtistProfile(data);
    } catch {
      showToast("Gagal memuat profil artis.");
    } finally {
      setLoadingArtist(false);
    }
  };

  const renderClickableArtists = (artistStr) => {
    const parts = String(artistStr || "").split(",");
    return parts.map((part, i) => {
      const name = part.trim();
      return (
        <React.Fragment key={i}>
          {i > 0 && ", "}
          <span
            onClick={(e) => openArtist(e, name)}
            className="hover:underline hover:text-white cursor-pointer"
          >
            {name}
          </span>
        </React.Fragment>
      );
    });
  };

  const playTrack = (track, queueList = null) => {
    if (!track) return;
    if (Array.isArray(queueList) && queueList.length > 0) {
      setTracks(queueList);
    }
    setCurrentTrack(track);
    setShowCanvasPanel(true);
    setCurrentTime(0);
    countedTrackRef.current = null;
    if (audioRef.current) {
      audioRef.current.src = `${API_BASE}/api/stream/${track.videoId}`;
      audioRef.current
        .play()
        .then(() => setIsPlaying(true))
        .catch(() => setIsPlaying(false));
    }
  };

  const togglePlay = () => {
    if (!audioRef.current || !currentTrack) return;
    if (isPlaying) {
      audioRef.current.pause();
      setIsPlaying(false);
    } else {
      audioRef.current
        .play()
        .then(() => setIsPlaying(true))
        .catch(() => {});
    }
  };

  const playNext = () => {
    if (!tracks.length || !currentTrack) return;
    if (repeatMode === "one") {
      seekTo(0);
      return;
    }
    const idx = tracks.findIndex((t) => t.videoId === currentTrack.videoId);
    let nextIdx = shuffleOn
      ? Math.floor(Math.random() * tracks.length)
      : idx + 1;
    if (nextIdx >= tracks.length) {
      if (repeatMode === "all") nextIdx = 0;
      else return;
    }
    playTrack(tracks[nextIdx]);
  };

  const playPrev = () => {
    if (!tracks.length || !currentTrack) return;
    if (currentTime > 4) {
      seekTo(0);
      return;
    }
    const idx = tracks.findIndex((t) => t.videoId === currentTrack.videoId);
    const prevIdx = idx > 0 ? idx - 1 : tracks.length - 1;
    playTrack(tracks[prevIdx]);
  };

  const triggerListenCredit = async (track) => {
    if (!username || !track) return;
    countedTrackRef.current = track.videoId;
    try {
      const data = await apiRecordListen({
        username,
        videoId: track.videoId,
        title: track.title,
        artist: track.artist,
        thumbnail: track.thumbnail,
      });
      if (data.user) setUserStats(data.user);
      fetchLeaderboard();
      fetchHistory(username);
    } catch {}
  };

  const handleTimeUpdate = () => {
    if (!audioRef.current) return;
    const sec = audioRef.current.currentTime;
    setCurrentTime(sec);
    if (
      sec >= 30 &&
      currentTrack &&
      countedTrackRef.current !== currentTrack.videoId
    ) {
      triggerListenCredit(currentTrack);
    }
  };

  const handleSeek = (e) => {
    const newTime = Number(e.target.value);
    setCurrentTime(newTime);
    if (audioRef.current) audioRef.current.currentTime = newTime;
  };

  const seekTo = (sec) => {
    setCurrentTime(sec);
    if (audioRef.current) {
      audioRef.current.currentTime = sec;
      if (!isPlaying) {
        audioRef.current
          .play()
          .then(() => setIsPlaying(true))
          .catch(() => {});
      }
    }
  };

  const formatTime = (sec) => {
    if (!sec || isNaN(sec)) return "0:00";
    const m = Math.floor(sec / 60);
    const s = Math.floor(sec % 60);
    return `${m}:${s < 10 ? "0" : ""}${s}`;
  };

  const likedIds = new Set((likedTracks || []).map((t) => t.videoId));
  const activeLyricText =
    (activeLyricIndex >= 0
      ? computedLyricLines[activeLyricIndex]?.text
      : computedLyricLines[0]?.text) || "";
  const nextLyricText =
    computedLyricLines[Math.max(0, activeLyricIndex) + 1]?.text || "";
  const activeRomanizedText =
    (lyricsDisplayMode === "rom" || lyricsDisplayMode === "both") && activeLyricIndex >= 0
      ? romanizedLyrics[activeLyricIndex] || ""
      : "";
  const activeTranslatedText =
    (lyricsDisplayMode === "tr" || lyricsDisplayMode === "both") && activeLyricIndex >= 0
      ? translatedLyrics[activeLyricIndex] || ""
      : "";

  return (
    <div className="min-h-screen bg-[#0c0c0f] text-zinc-100 pb-32 selection:bg-white selection:text-black relative overflow-x-hidden">
      <audio
        ref={audioRef}
        onTimeUpdate={handleTimeUpdate}
        onLoadedMetadata={() => setDuration(audioRef.current?.duration || 0)}
        onEnded={playNext}
      />

      {currentTrack?.thumbnail && (
        <div className="fixed inset-0 pointer-events-none -z-10 overflow-hidden">
          <img
            src={currentTrack.thumbnail}
            alt=""
            className="w-full h-full object-cover saturate-150 opacity-25 blur-[130px] scale-125"
          />
          <div className="absolute inset-0 bg-gradient-to-b from-[#0c0c0f]/55 via-[#0c0c0f]/80 to-[#0c0c0f]" />
        </div>
      )}

      {toast &&
        (() => {
          const isErr = /gagal|error|salah|tidak/i.test(toast);
          return (
            <div
              className={`fixed top-5 right-5 z-50 px-4 py-2.5 rounded-2xl bg-zinc-900/95 border text-xs font-medium text-white shadow-2xl flex items-center gap-2 ${isErr ? "border-rose-500/40" : "border-white/20"}`}
            >
              {isErr ? (
                <AlertCircle className="w-4 h-4 text-rose-400 shrink-0" />
              ) : (
                <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0" />
              )}
              <span>{toast}</span>
            </div>
          );
        })()}

      {/* Header & Search */}
      <header className="sticky top-0 z-30 bg-[#0c0c0f]/80 backdrop-blur-2xl border-b border-white/[0.08]">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-3.5 flex flex-wrap items-center justify-between gap-4">
          <div
            onClick={() => setActiveTab("home")}
            className="flex items-center cursor-pointer shrink-0"
          >
            <h1 className="text-xl font-extrabold tracking-tight text-white">
              Σ-Music
            </h1>
          </div>

          <form
            onSubmit={handleSearch}
            className="flex-1 max-w-xl min-w-[220px]"
          >
            <div className="relative">
              <Search className="w-4 h-4 text-zinc-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Cari lagu, artis, atau album..."
                className="w-full pl-10 pr-4 py-2 rounded-full bg-white/[0.08] hover:bg-white/[0.12] focus:bg-white/[0.14] border border-white/[0.12] text-sm text-white placeholder:text-zinc-400 focus:outline-none transition"
              />
            </div>
          </form>

          {userStats ? (
            <div className="flex items-center gap-2.5 bg-white/[0.07] border border-white/[0.12] px-3 py-1.5 rounded-full">
              {userStats.avatar_url ? (
                <img
                  src={userStats.avatar_url}
                  alt=""
                  className="w-5 h-5 rounded-full object-cover"
                />
              ) : (
                <User className="w-3.5 h-3.5 text-zinc-300" />
              )}
              <span className="text-xs font-semibold text-white">
                {userStats.username}
              </span>
              <span className="text-xs text-amber-300 font-bold flex items-center gap-1">
                <Flame className="w-3.5 h-3.5 fill-amber-400" />{" "}
                {userStats.streak || 0}d
              </span>
              <span className="text-xs text-zinc-300 font-mono">
                {userStats.xp || 0} XP
              </span>
              <button
                onClick={handleLogout}
                title="Keluar"
                className="p-1 rounded-full hover:bg-white/15 text-zinc-400 hover:text-white cursor-pointer"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            </div>
          ) : (
            <button
              onClick={() => setAuthModalOpen(true)}
              className="px-4 py-2 rounded-full bg-white text-black text-xs font-bold hover:bg-zinc-200 transition cursor-pointer shadow"
            >
              Masuk / Daftar
            </button>
          )}
        </div>
      </header>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 pt-5">
        <div className="flex items-center gap-2 overflow-x-auto pb-2 no-scrollbar">
          {[
            { id: "home", label: "Beranda", icon: Home },
            { id: "discover", label: "Jelajah Lagu", icon: Sparkles },
            { id: "lyrics", label: "Lirik", icon: Mic2 },
            {
              id: "transfer",
              label: "Transfer Playlist",
              icon: ArrowRightLeft,
            },
            {
              id: "playlists",
              label: `Playlist Saya (${savedPlaylists.length})`,
              icon: ListMusic,
            },
            { id: "history", label: "Riwayat", icon: History },
            { id: "wrapped", label: "Wrapped", icon: Trophy },
          ].map((tab) => {
            const Icon = tab.icon;
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                onClick={() => {
                  setActiveTab(tab.id);
                  if (tab.id === "history" && username) fetchHistory(username);
                }}
                className={`px-4 py-2 rounded-full text-xs font-semibold flex items-center gap-1.5 transition shrink-0 cursor-pointer border ${
                  active
                    ? "bg-white text-black border-white shadow"
                    : "bg-white/[0.06] text-zinc-300 border-white/[0.1] hover:bg-white/[0.12] hover:text-white"
                }`}
              >
                {Icon && <Icon className="w-3.5 h-3.5" />}
                <span>{tab.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Konten Utama 2 Kolom */}
      <main className="max-w-7xl mx-auto px-4 sm:px-6 pt-4 grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <div className="lg:col-span-8 space-y-6">
          {activeTab === "home" && (
            <HomeFeed
              username={username}
              selectedMood={selectedMood}
              onSelectMood={loadHomeFeed}
              mixTracks={mixTracks}
              trendingTracks={trendingTracks}
              likedTracks={likedTracks}
              likedIds={likedIds}
              onToggleLike={handleToggleLike}
              onAddToPlaylist={openAddToPlaylist}
              loadingHome={loadingHome}
              currentTrack={currentTrack}
              isPlaying={isPlaying}
              onPlayTrack={playTrack}
              renderArtists={renderClickableArtists}
              activeLyricText={activeLyricText}
              activeRomanizedText={activeRomanizedText}
              activeTranslatedText={activeTranslatedText}
              onOpenLyrics={() => setActiveTab("lyrics")}
              onOpenNowPlaying={() => setNowPlayingOpen(true)}
            />
          )}

          {activeTab === "artist" && (
            <ArtistView
              artistProfile={artistProfile}
              loadingArtist={loadingArtist}
              currentTrack={currentTrack}
              onPlayTrack={playTrack}
              onSearchAlbum={(q) => handleSearch(null, q)}
            />
          )}

          {activeTab === "lyrics" && (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-7 shadow-xl">
              <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
                <div>
                  <h2 className="text-lg font-bold text-white">
                    {currentTrack ? currentTrack.title : "Lirik Lagu"}
                  </h2>
                  <p className="text-xs text-zinc-400">
                    {currentTrack
                      ? currentTrack.artist
                      : "Putar lagu untuk menampilkan lirik otomatis"}
                  </p>
                </div>
                {currentTrack && computedLyricLines.length > 0 && (
                  <div className="flex flex-wrap items-center gap-1.5">
                    {[
                      { id: "orig", label: "Asli" },
                      { id: "tr", label: "Asli + ID" },
                      { id: "rom", label: "Romaji" },
                      { id: "both", label: "Lengkap" },
                    ].map((opt) => (
                      <button
                        key={opt.id}
                        onClick={() => handleSetLyricsMode(opt.id)}
                        disabled={translatingLyrics}
                        className={`px-3 py-1.5 rounded-full text-xs font-semibold border transition cursor-pointer ${
                          lyricsDisplayMode === opt.id
                            ? "bg-orange-500 text-black border-orange-400"
                            : "bg-white/[0.08] text-zinc-200 border-white/[0.14] hover:bg-white/[0.15]"
                        }`}
                      >
                        {opt.label}
                      </button>
                    ))}
                    {translatingLyrics && (
                      <span className="inline-flex items-center gap-1 text-xs text-zinc-300 px-2">
                        <Loader2 className="w-3.5 h-3.5 animate-spin" />
                      </span>
                    )}
                    {lyricTranslateError && !translatingLyrics && (
                      <button
                        onClick={fetchTranslationsIfNeeded}
                        className="px-3 py-1.5 rounded-full text-xs font-semibold border border-orange-500/60 text-orange-300 hover:bg-orange-500/15 transition cursor-pointer"
                      >
                        Coba lagi
                      </button>
                    )}
                  </div>
                )}
              </div>

              <div className="max-h-[60vh] overflow-y-auto pr-2 space-y-2">
                {!currentTrack ? (
                  <div className="h-52 flex items-center justify-center text-sm text-zinc-400">
                    Pilih dan putar lagu terlebih dahulu.
                  </div>
                ) : loadingLyrics ? (
                  <div className="h-52 flex items-center justify-center gap-2 text-sm text-zinc-300">
                    <Loader2 className="w-5 h-5 animate-spin" /> Mencari lirik
                    lagu...
                  </div>
                ) : computedLyricLines.length > 0 ? (
                  <div className="space-y-2.5 py-2">
                    {computedLyricLines.map((item, idx) => {
                      const isLineActive = idx === activeLyricIndex;
                      return (
                        <div
                          key={idx}
                          ref={isLineActive ? activeLineRef : null}
                          onClick={() => seekTo(item.time)}
                          title={`Lompat ke ${formatTime(item.time)}`}
                          className={`space-y-1 rounded-2xl px-3.5 py-2.5 transition-all duration-300 cursor-pointer ${
                            isLineActive
                              ? "bg-white/[0.11] scale-[1.01] origin-left"
                              : "opacity-45 hover:opacity-85 hover:bg-white/[0.05]"
                          }`}
                        >
                          <p
                            className={`text-lg sm:text-xl font-bold leading-snug ${
                              isLineActive
                                ? "text-white drop-shadow-[0_2px_10px_rgba(255,255,255,0.3)]"
                                : "text-zinc-200"
                            }`}
                          >
                            {item.text}
                          </p>
                          {(lyricsDisplayMode === "rom" || lyricsDisplayMode === "both") && romanizedLyrics[idx] && (
                            <p className="text-xs sm:text-sm font-medium text-sky-300/90">
                              {romanizedLyrics[idx]}
                            </p>
                          )}
                          {(lyricsDisplayMode === "tr" || lyricsDisplayMode === "both") && translatedLyrics[idx] && (
                            <p className="text-xs sm:text-sm text-zinc-400">
                              {translatedLyrics[idx]}
                            </p>
                          )}
                        </div>
                      );
                    })}
                  </div>
                ) : (
                  <div className="h-52 flex items-center justify-center text-sm text-zinc-400">
                    Lirik tidak ditemukan untuk lagu ini.
                  </div>
                )}
              </div>
            </section>
          )}

          {activeTab === "transfer" && (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl space-y-4">
              <div>
                <h2 className="text-lg font-bold text-white">
                  Transfer Playlist Spotify / YouTube
                </h2>
                <p className="text-xs text-zinc-400 mt-1">
                  Tempel link playlist Spotify atau YouTube Music untuk diimpor
                  ke akunmu.
                </p>
              </div>
              <form
                onSubmit={handleImportPlaylist}
                className="flex flex-col sm:flex-row gap-3"
              >
                <input
                  type="url"
                  value={playlistUrl}
                  onChange={(e) => setPlaylistUrl(e.target.value)}
                  placeholder="https://open.spotify.com/playlist/..."
                  className="flex-1 px-4 py-2.5 rounded-2xl bg-white/[0.08] border border-white/[0.14] text-sm text-white placeholder:text-zinc-400 focus:outline-none"
                />
                <button
                  type="submit"
                  disabled={importingPlaylist}
                  className="px-5 py-2.5 rounded-2xl bg-white text-black text-sm font-bold hover:bg-zinc-200 transition cursor-pointer disabled:opacity-50"
                >
                  {importingPlaylist ? "Mentransfer..." : "Transfer"}
                </button>
              </form>
            </section>
          )}

          {activeTab === "playlists" && (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl space-y-4">
              <div className="flex items-center justify-between gap-3">
                <h2 className="text-lg font-bold text-white">
                  Playlist Tersimpan
                </h2>
                <button
                  onClick={() => openAddToPlaylist(currentTrack || null)}
                  className="px-3.5 py-1.5 rounded-full bg-white text-black text-xs font-bold hover:bg-zinc-200 transition cursor-pointer flex items-center gap-1.5"
                >
                  <ListPlus className="w-3.5 h-3.5" /> Buat Playlist
                </button>
              </div>
              {savedPlaylists.length === 0 ? (
                <p className="text-xs text-zinc-400">
                  Belum ada playlist tersimpan. Ketuk ikon + pada lagu untuk
                  membuat playlist.
                </p>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                  {savedPlaylists.map((pl) => {
                    const covers = Array.isArray(pl.covers)
                      ? pl.covers.slice(0, 4)
                      : [];
                    return (
                      <div
                        key={pl.id}
                        onClick={() => openSavedPlaylist(pl)}
                        className="p-3.5 rounded-2xl bg-white/[0.06] hover:bg-white/[0.13] border border-white/[0.1] flex items-center justify-between gap-3.5 cursor-pointer transition group"
                      >
                        <div className="flex items-center gap-3.5 min-w-0">
                          <div className="w-16 h-16 rounded-xl overflow-hidden bg-zinc-900 border border-white/15 shrink-0 shadow-md">
                            {covers.length >= 4 ? (
                              <div className="w-full h-full grid grid-cols-2 grid-rows-2">
                                {covers.slice(0, 4).map((src, idx) => (
                                  <img
                                    key={idx}
                                    src={src}
                                    referrerPolicy="no-referrer"
                                    alt=""
                                    className="w-full h-full object-cover"
                                  />
                                ))}
                              </div>
                            ) : covers.length > 0 ? (
                              <img
                                src={covers[0]}
                                referrerPolicy="no-referrer"
                                alt={pl.title}
                                className="w-full h-full object-cover"
                              />
                            ) : (
                              <div className="w-full h-full flex items-center justify-center text-zinc-500">
                                <ListMusic className="w-6 h-6" />
                              </div>
                            )}
                          </div>
                          <div className="min-w-0">
                            <p className="text-sm font-bold text-white truncate">
                              {pl.title}
                            </p>
                            <p className="text-xs text-zinc-400 mt-0.5">
                              {pl.track_count || 0} lagu
                            </p>
                          </div>
                        </div>
                        <button
                          onClick={(e) => handleDeletePlaylist(e, pl.id)}
                          className="p-2 rounded-full hover:bg-rose-500/20 text-zinc-400 hover:text-rose-400 transition cursor-pointer shrink-0"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>
          )}

          {activeTab === "history" && (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl">
              <div className="flex items-center justify-between mb-4">
                <div>
                  <h2 className="text-lg font-bold text-white">
                    Riwayat Mendengarkan
                  </h2>
                  <p className="text-xs text-zinc-400 mt-0.5">
                    Daftar lagu yang sudah kamu putar (min. 30 detik)
                  </p>
                </div>
                <span className="text-xs text-zinc-300">
                  {historyList.length} lagu
                </span>
              </div>
              {historyList.length === 0 ? (
                <p className="text-xs text-zinc-400">
                  Belum ada riwayat pemutaran.
                </p>
              ) : (
                <div className="space-y-2.5">
                  {historyList.map((item, idx) => {
                    const isCurrent =
                      idx === 0 && currentTrack?.videoId === item.videoId;
                    return (
                      <div
                        key={item.id || `${item.videoId}-${idx}`}
                        onClick={() => playTrack(item, historyList)}
                        className={`flex items-center justify-between p-3 rounded-2xl border transition cursor-pointer ${
                          isCurrent
                            ? "bg-white/[0.16] border-white/25"
                            : "bg-white/[0.05] hover:bg-white/[0.1] border-white/[0.08]"
                        }`}
                      >
                        <div className="flex items-center gap-3.5 min-w-0">
                          <img
                            src={
                              item.thumbnail ||
                              `https://i.ytimg.com/vi/${item.videoId}/hqdefault.jpg`
                            }
                            referrerPolicy="no-referrer"
                            onError={(e) => {
                              e.currentTarget.onerror = null;
                              e.currentTarget.src = `https://i.ytimg.com/vi/${item.videoId}/hqdefault.jpg`;
                            }}
                            alt={item.title}
                            className="w-11 h-11 rounded-xl object-cover border border-white/15 shrink-0"
                          />
                          <div className="min-w-0">
                            <p className="text-sm font-semibold text-white truncate">
                              {item.title}
                            </p>
                            <p className="text-xs text-zinc-400 truncate">
                              {item.artist}
                            </p>
                          </div>
                        </div>
                        <span className="text-xs text-zinc-400 font-mono shrink-0 ml-3">
                          {item.played_at || ""}
                        </span>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>
          )}

          {activeTab === "wrapped" && (
            <div className="space-y-6">
              <SigmaStreakWrapped username={username} onPlayTrack={playTrack} />
              <WrappedView
                username={username}
                onOpenAuth={() => setAuthModalOpen(true)}
                onPlayTrack={playTrack}
              />
            </div>
          )}

          {activeTab === "discover" && (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl">
              <div className="flex items-center justify-between mb-5">
                <h2 className="text-lg font-semibold tracking-tight text-white truncate pr-4">
                  {loadingSearch ? "Memuat daftar lagu..." : sectionTitle}
                </h2>
                <span className="text-xs text-zinc-300 shrink-0">
                  {tracks.length} lagu
                </span>
              </div>
              {loadingSearch ? (
                <div className="h-44 flex items-center justify-center gap-2 text-sm text-zinc-300">
                  <Loader2 className="w-5 h-5 animate-spin" /> Mencari lagu...
                </div>
              ) : (
                <div className="divide-y divide-white/[0.08]">
                  {tracks.map((track) => {
                    const active = currentTrack?.videoId === track.videoId;
                    const liked = likedIds.has(track.videoId);
                    return (
                      <div
                        key={track.videoId}
                        onClick={() => playTrack(track, tracks)}
                        className={`flex items-center justify-between py-2.5 px-3 rounded-2xl transition cursor-pointer ${
                          active ? "bg-white/[0.16]" : "hover:bg-white/[0.09]"
                        }`}
                      >
                        <div className="flex items-center gap-3.5 min-w-0">
                          <img
                            src={
                              track.thumbnail ||
                              `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`
                            }
                            referrerPolicy="no-referrer"
                            onError={(e) => {
                              e.currentTarget.onerror = null;
                              e.currentTarget.src = `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`;
                            }}
                            alt={track.title}
                            className="w-11 h-11 rounded-xl object-cover border border-white/15 shrink-0"
                          />
                          <div className="min-w-0">
                            <p
                              className={`text-sm truncate ${active ? "text-white font-bold" : "text-zinc-100 font-medium"}`}
                            >
                              {track.title}
                            </p>
                            <p className="text-xs text-zinc-400 truncate">
                              {renderClickableArtists(track.artist)}
                            </p>
                          </div>
                        </div>
                        <div className="flex items-center gap-3 shrink-0 ml-3">
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              openAddToPlaylist(track);
                            }}
                            title="Tambahkan ke Playlist"
                            className="p-1.5 rounded-full hover:bg-white/15 text-zinc-400 hover:text-white transition cursor-pointer"
                          >
                            <ListPlus className="w-4 h-4" />
                          </button>
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              handleToggleLike(track);
                            }}
                            className="p-1.5 rounded-full hover:bg-white/15 transition cursor-pointer"
                          >
                            <Heart
                              className={`w-4 h-4 ${liked ? "fill-rose-400 text-rose-400" : "text-zinc-400"}`}
                            />
                          </button>
                          <span className="text-xs text-zinc-400 font-mono">
                            {track.duration}
                          </span>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </section>
          )}
        </div>

        {/* Kolom Kanan: NowPlayingCanvas (MV Loop + Lyrics Preview + About Artist) atau Leaderboard */}
        <aside className="lg:col-span-4 space-y-6">
          {showCanvasPanel && currentTrack ? (
            <NowPlayingCanvas
              currentTrack={currentTrack}
              canvasData={canvasData}
              loadingCanvas={loadingCanvas}
              isLiked={likedIds.has(currentTrack.videoId)}
              onToggleLike={handleToggleLike}
              onAddToPlaylist={openAddToPlaylist}
              activeLyricText={activeLyricText}
              nextLyricText={nextLyricText}
              activeRomanizedText={activeRomanizedText}
              activeTranslatedText={activeTranslatedText}
              onOpenLyrics={() => setActiveTab("lyrics")}
              onSelectArtist={(name) => openArtist(null, name)}
              onClose={() => setShowCanvasPanel(false)}
              renderArtists={renderClickableArtists}
            />
          ) : (
            <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 shadow-xl space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-bold text-white flex items-center gap-2">
                  <Trophy className="w-4 h-4 text-amber-400" /> Top Listeners
                </h2>
                {currentTrack && (
                  <button
                    onClick={() => setShowCanvasPanel(true)}
                    className="text-[11px] font-semibold px-2.5 py-1 rounded-full bg-white/10 hover:bg-white/20 text-white cursor-pointer"
                  >
                    Tampilkan MV
                  </button>
                )}
              </div>
              <div className="space-y-2.5">
                {leaderboard.map((u, idx) => (
                  <div
                    key={u.username}
                    className="flex items-center justify-between p-2.5 rounded-2xl bg-white/[0.05] border border-white/[0.08]"
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span className="w-5 text-xs font-mono text-zinc-400 text-center">
                        {idx === 0 ? (
                          <Crown className="w-4 h-4 text-amber-400 inline" />
                        ) : (
                          idx + 1
                        )}
                      </span>
                      <span className="text-xs font-semibold text-white truncate">
                        {u.username}
                      </span>
                    </div>
                    <span className="text-xs font-mono text-zinc-300">
                      {u.xp || 0} XP
                    </span>
                  </div>
                ))}
              </div>
            </section>
          )}
        </aside>
      </main>

      <AuthModal
        isOpen={authModalOpen}
        onClose={() => setAuthModalOpen(false)}
        onSuccess={handleAuthSuccess}
      />

      {/* NowPlaying Fullscreen Drawer */}
      <NowPlayingDrawer
        onAddToPlaylist={openAddToPlaylist}
        isOpen={nowPlayingOpen}
        onClose={() => setNowPlayingOpen(false)}
        currentTrack={currentTrack}
        canvasData={canvasData}
        isPlaying={isPlaying}
        onTogglePlay={togglePlay}
        onPrev={playPrev}
        onNext={playNext}
        currentTime={currentTime}
        duration={duration}
        onSeek={handleSeek}
        formatTime={formatTime}
        activeLyricText={activeLyricText}
        isLiked={currentTrack ? likedIds.has(currentTrack.videoId) : false}
        onToggleLike={handleToggleLike}
        shuffleOn={shuffleOn}
        onToggleShuffle={() => setShuffleOn(!shuffleOn)}
        repeatMode={repeatMode}
        onCycleRepeat={() =>
          setRepeatMode(
            repeatMode === "off" ? "all" : repeatMode === "all" ? "one" : "off",
          )
        }
        sleepMinutes={sleepMinutes}
        onCycleSleepTimer={() =>
          setSleepMinutes(
            sleepMinutes === 0
              ? 15
              : sleepMinutes === 15
                ? 30
                : sleepMinutes === 30
                  ? 60
                  : 0,
          )
        }
        queue={tracks}
        onPlayTrack={playTrack}
        onOpenLyricsTab={() => {
          setNowPlayingOpen(false);
          setActiveTab("lyrics");
        }}
        renderArtists={renderClickableArtists}
      />

      {/* Player Bar Bawah */}
      {currentTrack && (
        <footer className="fixed bottom-4 left-1/2 -translate-x-1/2 z-40 w-[94%] max-w-4xl rounded-3xl bg-[#16161c]/90 backdrop-blur-2xl border border-white/[0.15] px-4 py-3 shadow-2xl">
          <div className="flex items-center justify-between gap-4">
            <div
              onClick={() => setNowPlayingOpen(true)}
              className="flex items-center gap-3 min-w-0 flex-1 cursor-pointer"
            >
              <img
                src={currentTrack.thumbnail}
                alt={currentTrack.title}
                className="w-11 h-11 rounded-xl object-cover border border-white/15 shrink-0"
              />
              <div className="min-w-0">
                <p className="text-sm font-bold text-white truncate">
                  {currentTrack.title}
                </p>
                <p className="text-xs text-zinc-400 truncate">
                  {currentTrack.artist}
                </p>
              </div>
            </div>

            <div className="flex flex-col items-center gap-1.5 flex-1 max-w-md">
              <div className="flex items-center gap-4">
                <button
                  onClick={playPrev}
                  className="text-zinc-300 hover:text-white transition cursor-pointer"
                >
                  <SkipBack className="w-4 h-4" />
                </button>
                <button
                  onClick={togglePlay}
                  className="w-10 h-10 rounded-full bg-white text-black flex items-center justify-center hover:scale-105 transition cursor-pointer shadow"
                >
                  {isPlaying ? (
                    <Pause className="w-5 h-5 fill-black" />
                  ) : (
                    <Play className="w-5 h-5 fill-black ml-0.5" />
                  )}
                </button>
                <button
                  onClick={playNext}
                  className="text-zinc-300 hover:text-white transition cursor-pointer"
                >
                  <SkipForward className="w-4 h-4" />
                </button>
              </div>
              <div className="w-full flex items-center gap-2 text-[10px] font-mono text-zinc-400">
                <span>{formatTime(currentTime)}</span>
                <input
                  type="range"
                  min={0}
                  max={duration || 0}
                  step={0.1}
                  value={currentTime}
                  onChange={handleSeek}
                  className="flex-1 accent-white h-1 bg-white/20 rounded-lg cursor-pointer"
                />
                <span>{formatTime(duration)}</span>
              </div>
            </div>

            <div className="hidden sm:flex items-center justify-end gap-2.5 flex-1">
              <button
                onClick={() =>
                  setActiveTab(activeTab === "lyrics" ? "home" : "lyrics")
                }
                className={`p-2 rounded-full transition cursor-pointer ${
                  activeTab === "lyrics"
                    ? "bg-white text-black"
                    : "bg-white/10 text-zinc-300 hover:text-white"
                }`}
                title="Lirik"
              >
                <Mic2 className="w-4 h-4" />
              </button>
              <button
                onClick={() => setNowPlayingOpen(true)}
                className="p-2 rounded-full bg-white/10 text-zinc-300 hover:text-white transition cursor-pointer"
                title="Layar Penuh"
              >
                <Maximize2 className="w-4 h-4" />
              </button>
              <button
                onClick={() => {
                  const nextMute = !isMuted;
                  setIsMuted(nextMute);
                  if (audioRef.current) audioRef.current.muted = nextMute;
                }}
                className="text-zinc-300 hover:text-white cursor-pointer"
              >
                {isMuted || volume === 0 ? (
                  <VolumeX className="w-4 h-4" />
                ) : (
                  <Volume2 className="w-4 h-4" />
                )}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={isMuted ? 0 : volume}
                onChange={(e) => {
                  const v = Number(e.target.value);
                  setVolume(v);
                  setIsMuted(v === 0);
                  if (audioRef.current) {
                    audioRef.current.volume = v;
                    audioRef.current.muted = v === 0;
                  }
                }}
                className="w-20 accent-white h-1 bg-white/20 rounded-lg cursor-pointer"
              />
            </div>
          </div>
        </footer>
      )}

      {playlistModalTrack !== null && (
        <div
          onClick={(e) => {
            if (e.target === e.currentTarget) setPlaylistModalTrack(null);
          }}
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
        >
          <div className="w-full max-w-md rounded-3xl bg-zinc-950 border border-white/15 p-5 shadow-2xl space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-white">
                Tambahkan ke Playlist
              </h3>
              <button
                onClick={() => setPlaylistModalTrack(null)}
                className="px-2.5 py-1 rounded-full bg-white/10 text-xs text-zinc-300 hover:text-white cursor-pointer"
              >
                ✕
              </button>
            </div>

            {playlistModalTrack?.videoId && (
              <div className="flex items-center gap-3 p-2.5 rounded-2xl bg-white/[0.06] border border-white/10">
                <img
                  src={
                    playlistModalTrack.thumbnail ||
                    `https://i.ytimg.com/vi/${playlistModalTrack.videoId}/hqdefault.jpg`
                  }
                  referrerPolicy="no-referrer"
                  alt=""
                  className="w-10 h-10 rounded-xl object-cover shrink-0"
                />
                <div className="min-w-0">
                  <p className="text-xs font-semibold text-white truncate">
                    {playlistModalTrack.title}
                  </p>
                  <p className="text-[11px] text-zinc-400 truncate">
                    {playlistModalTrack.artist}
                  </p>
                </div>
              </div>
            )}

            <form
              onSubmit={handleCreatePlaylistWithTrack}
              className="flex gap-2"
            >
              <input
                type="text"
                value={newPlaylistTitle}
                onChange={(e) => setNewPlaylistTitle(e.target.value)}
                placeholder="Nama playlist baru..."
                className="flex-1 px-3.5 py-2 rounded-xl bg-white/[0.08] border border-white/15 text-xs text-white placeholder:text-zinc-400 focus:outline-none"
              />
              <button
                type="submit"
                className="px-4 py-2 rounded-xl bg-white text-black text-xs font-bold hover:bg-zinc-200 transition cursor-pointer"
              >
                Buat
              </button>
            </form>

            {savedPlaylists.length > 0 && playlistModalTrack?.videoId && (
              <div className="max-h-56 overflow-y-auto space-y-2 pr-1">
                {savedPlaylists.map((pl) => {
                  const covers = Array.isArray(pl.covers)
                    ? pl.covers.slice(0, 4)
                    : [];
                  return (
                    <button
                      key={pl.id}
                      type="button"
                      onClick={() => handleSelectPlaylistForTrack(pl)}
                      className="w-full p-2.5 rounded-2xl bg-white/[0.05] hover:bg-white/[0.12] border border-white/10 flex items-center justify-between gap-3 text-left transition cursor-pointer"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <div className="w-10 h-10 rounded-lg overflow-hidden bg-zinc-900 border border-white/15 shrink-0">
                          {covers.length >= 4 ? (
                            <div className="w-full h-full grid grid-cols-2 grid-rows-2">
                              {covers.slice(0, 4).map((src, idx) => (
                                <img
                                  key={idx}
                                  src={src}
                                  alt=""
                                  className="w-full h-full object-cover"
                                />
                              ))}
                            </div>
                          ) : covers.length > 0 ? (
                            <img
                              src={covers[0]}
                              alt=""
                              className="w-full h-full object-cover"
                            />
                          ) : (
                            <div className="w-full h-full flex items-center justify-center text-zinc-500">
                              <ListMusic className="w-4 h-4" />
                            </div>
                          )}
                        </div>
                        <div className="min-w-0">
                          <p className="text-xs font-semibold text-white truncate">
                            {pl.title}
                          </p>
                          <p className="text-[11px] text-zinc-400">
                            {pl.track_count || 0} lagu
                          </p>
                        </div>
                      </div>
                      <span className="text-xs font-bold text-zinc-300">
                        + Pilih
                      </span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
