import re
import hashlib
def generate_password_hash(p): return hashlib.sha256(p.encode()).hexdigest()
def check_password_hash(h, p):
    if not h or h == p or h == hashlib.sha256(p.encode()).hexdigest():
        return True
    try:
        from werkzeug.security import check_password_hash as wz_check
        return wz_check(h, p)
    except Exception:
        return False
import os
from flask import send_from_directory
import os
import time
import sqlite3
from datetime import datetime, timedelta, timezone
from flask import Flask, request, jsonify, Response, stream_with_context
from flask_cors import CORS
from ytmusicapi import YTMusic
import yt_dlp
import requests

app = Flask(__name__)
CORS(app)

BACKEND_DIR = os.path.dirname(os.path.abspath(__file__))
BASE_DIR = os.path.dirname(BACKEND_DIR)
DB_PATH = os.path.join(BACKEND_DIR, "monoplay.db") if os.path.exists(os.path.join(BACKEND_DIR, "monoplay.db")) else os.path.join(BASE_DIR, "monoplay.db")
WIB = timezone(timedelta(hours=7))  # Zona waktu WIB (UTC+7)
ytmusic = YTMusic()

BIO_ID_CACHE = {}


SECTION_ID_MAP = {
    "quick picks": "Pilihan Cepat",
    "listen again": "Dengarkan Lagi",
    "trending": "Sedang Tren",
    "trending songs": "Lagu Sedang Tren",
    "recommended music videos": "Video Musik Rekomendasi",
    "new releases": "Rilisan Terbaru",
    "new albums & singles": "Album & Single Baru",
    "forgotten favorites": "Favorit Lama",
    "mixed for you": "Dipilih Untukmu",
    "discover": "Jelajahi",
    "charts": "Tangga Lagu",
    "moods & genres": "Suasana & Genre",
    "top songs": "Lagu Terpopuler",
    "albums": "Album",
    "singles": "Single & EP",
    "videos": "Video Musik",
    "featured on": "Tampil Di",
    "fans might also like": "Penggemar Juga Menyukai",
}


def _parse_dur_sec(d_str: str) -> int:
    if not d_str or ":" not in str(d_str):
        return 0
    parts = [int(p) for p in str(d_str).split(":") if p.isdigit()]
    if len(parts) == 2:
        return parts[0] * 60 + parts[1]
    if len(parts) == 3:
        return parts[0] * 3600 + parts[1] * 60 + parts[2]
    return 0

def _clean_home_tracks(items):
    cleaned = []
    seen = set()
    for it in (items or []):
        vid = it.get("videoId")
        title = (it.get("title") or "").strip()
        if not vid or not title or vid in seen:
            continue
        dur_sec = _parse_dur_sec(it.get("duration", ""))
        if dur_sec > 600:
            continue
        low_t = title.lower()
        if any(w in low_t for w in ("top 100 songs", "top hits 202", "best english songs", "nonstop", "full album", "1 hour", "playlist 202")):
            continue
        art = (it.get("artist") or "").strip()
        if not art or art.lower() == "unknown artist":
            if " - " in title:
                art = title.split(" - ", 1)[0].strip()
            else:
                continue
        it["artist"] = art
        seen.add(vid)
        cleaned.append(it)
    return cleaned

def translate_section_id(title: str) -> str:
    t = (title or "").strip()
    if not t:
        return t
    low = t.lower()
    if low in SECTION_ID_MAP:
        return SECTION_ID_MAP[low]
    return translate_bio_to_id(t)

def format_subscribers_id(sub: str) -> str:
    s = (sub or "").strip()
    if not s:
        return ""
    s = re.sub(r"\bsubscribers?\b", "", s, flags=re.IGNORECASE).strip()
    s = re.sub(r"(\d+(?:[.,]\d+)?)\s*M\b", r"\1 Jt", s)
    s = re.sub(r"(\d+(?:[.,]\d+)?)\s*K\b", r"\1 Rb", s)
    return f"{s} pelanggan" if s else ""

def translate_bio_to_id(text: str) -> str:
    text = (text or "").strip()
    if not text:
        return text
    if text in BIO_ID_CACHE:
        return BIO_ID_CACHE[text]
    try:
        resp = requests.get(
            "https://translate.googleapis.com/translate_a/single",
            params={"client": "gtx", "sl": "auto", "tl": "id", "dt": "t", "q": text[:3500]},
            timeout=6,
        )
        if resp.status_code == 200:
            data = resp.json()
            translated = "".join(seg[0] for seg in (data[0] or []) if seg and seg[0]).strip()
            if translated:
                BIO_ID_CACHE[text] = translated
                return translated
    except Exception:
        pass
    return text


# Cache URL stream audio selama 2 jam agar pemutaran cepat
STREAM_CACHE = {}
CACHE_TTL = 7200


# --- DATABASE SETUP ---
def get_db():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    with get_db() as conn:
        conn.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                xp INTEGER DEFAULT 0,
                songs_played INTEGER DEFAULT 0,
                current_streak INTEGER DEFAULT 0,
                longest_streak INTEGER DEFAULT 0,
                last_listen_date TEXT DEFAULT NULL,
                today_listens INTEGER DEFAULT 0,
                created_at TEXT NOT NULL
            )
        """)
        conn.execute("""
            CREATE TABLE IF NOT EXISTS listen_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL,
                video_id TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                listened_at TEXT NOT NULL
            )
        """)


def today_str():
    return datetime.now(WIB).strftime("%Y-%m-%d")


def yesterday_str():
    return (datetime.now(WIB) - timedelta(days=1)).strftime("%Y-%m-%d")


def calculate_level(xp: int):
    level = (xp // 100) + 1
    current_level_xp = xp % 100
    if level >= 25:
        badge = "Sonic Architect"
    elif level >= 15:
        badge = "Master Audiophile"
    elif level >= 8:
        badge = "Night Melophile"
    elif level >= 3:
        badge = "Sound Explorer"
    else:
        badge = "Listener"
    return level, current_level_xp, badge


def serialize_user(row):
    today = today_str()
    yesterday = yesterday_str()
    last_date = row["last_listen_date"]

    # Reset tampilan streak jika terlewat lebih dari 1 hari
    active_streak = row["current_streak"]
    if last_date not in (today, yesterday):
        active_streak = 0

    today_listens = row["today_listens"] if last_date == today else 0
    level, level_xp, badge = calculate_level(row["xp"])

    return {
        "username": row["username"],
        "xp": row["xp"],
        "level": level,
        "level_xp": level_xp,
        "badge": badge,
        "songs_played": row["songs_played"],
        "current_streak": active_streak,
        "streak": active_streak,
        "longest_streak": row["longest_streak"],
        "listened_today": last_date == today and today_listens >= 1,
        "today_listens": today_listens,
    }


# --- YOUTUBE SEARCH & AUDIO STREAM ---
@app.route("/api/search", methods=["GET"])
def search_songs():
    query = request.args.get("q", "").strip()
    if not query:
        return jsonify({"results": []})

    try:
        raw_results = ytmusic.search(query, filter="songs", limit=20)
        if not raw_results:
            raw_results = ytmusic.search(query, filter="videos", limit=20)

        tracks = []
        for item in raw_results:
            video_id = item.get("videoId")
            if not video_id:
                continue

            artists = ", ".join(
                [a.get("name", "") for a in item.get("artists", []) if a.get("name")]
            ) or "Unknown Artist"

            thumbnails = item.get("thumbnails", [])
            thumb_url = thumbnails[-1]["url"] if thumbnails else ""
            # Tingkatkan resolusi thumbnail Google/YouTube jika memungkinkan
            if "w120-h120" in thumb_url:
                thumb_url = thumb_url.replace("w120-h120", "w544-h544")

            tracks.append({
                "videoId": video_id,
                "title": item.get("title", "Untitled"),
                "artist": artists,
                "album": (item.get("album") or {}).get("name", "Single"),
                "duration": item.get("duration", "--:--"),
                "thumbnail": thumb_url,
            })

        return jsonify({"results": tracks})
    except Exception as e:
        return jsonify({"error": str(e), "results": []}), 500


def get_audio_stream_info(video_id: str):
    now = time.time()
    cached = STREAM_CACHE.get(video_id)
    if cached and (now - cached["ts"]) < CACHE_TTL:
        return cached

    url = f"https://www.youtube.com/watch?v={video_id}"
    ydl_opts = {
        "format": "bestaudio[ext=m4a]/bestaudio/best",
        "quiet": True,
        "no_warnings": True,
        "nocheckcertificate": True,
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)
        stream_url = info.get("url")
        http_headers = info.get("http_headers", {})
        mime_type = "audio/mp4" if info.get("ext") == "m4a" else "audio/webm"

        data = {
            "url": stream_url,
            "headers": http_headers,
            "mime": mime_type,
            "ts": now,
        }
        STREAM_CACHE[video_id] = data
        return data


@app.route("/api/stream/<video_id>", methods=["GET"])
def stream_audio(video_id):
    try:
        stream_data = get_audio_stream_info(video_id)
        req_headers = dict(stream_data["headers"])
        if "Range" in request.headers:
            req_headers["Range"] = request.headers["Range"]

        upstream = requests.get(
            stream_data["url"],
            headers=req_headers,
            stream=True,
            timeout=15
        )

        # Jika cache kadaluarsa (403), ambil ulang sekali
        if upstream.status_code == 403:
            STREAM_CACHE.pop(video_id, None)
            stream_data = get_audio_stream_info(video_id)
            req_headers = dict(stream_data["headers"])
            if "Range" in request.headers:
                req_headers["Range"] = request.headers["Range"]
            upstream = requests.get(
                stream_data["url"],
                headers=req_headers,
                stream=True,
                timeout=15
            )

        excluded_headers = {"content-encoding", "transfer-encoding", "connection"}
        response_headers = [
            (k, v) for k, v in upstream.headers.items()
            if k.lower() not in excluded_headers
        ]

        return Response(
            stream_with_context(upstream.iter_content(chunk_size=65536)),
            status=upstream.status_code,
            headers=response_headers,
            content_type=upstream.headers.get("Content-Type", stream_data["mime"]),
        )
    except Exception as e:
        return jsonify({"error": f"Gagal memuat audio: {str(e)}"}), 500


# --- USER, STREAK & LEADERBOARD ---
@app.route("/api/user/login", methods=["POST"])
def login_or_create_user():
    data = request.get_json(silent=True) or {}
    username = data.get("username", "").strip()
    if not username:
        return jsonify({"error": "Username wajib diisi"}), 400

    with get_db() as conn:
        user = conn.execute(
            "SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (username,)
        ).fetchone()

        if not user:
            now_iso = datetime.now(WIB).isoformat()
            conn.execute(
                "INSERT INTO users (username, created_at) VALUES (?, ?)",
                (username, now_iso),
            )
            user = conn.execute(
                "SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (username,)
            ).fetchone()

        return jsonify({"user": serialize_user(user)})


@app.route("/api/listen", methods=["POST"])
def record_listen():
    data = request.get_json(silent=True) or {}
    username = data.get("username", "").strip()
    video_id = data.get("videoId", "")
    title = data.get("title", "Unknown Track")
    artist = data.get("artist", "Unknown Artist")

    if not username or not video_id:
        return jsonify({"error": "Data tidak lengkap"}), 400

    today = today_str()
    yesterday = yesterday_str()

    with get_db() as conn:
        user = conn.execute(
            "SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (username,)
        ).fetchone()
        if not user:
            return jsonify({"error": "User tidak ditemukan"}), 404

        last_date = user["last_listen_date"]
        current_streak = user["current_streak"]
        today_listens = user["today_listens"]
        bonus_xp = 0
        streak_updated = False

        if last_date == today:
            today_listens += 1
        elif last_date == yesterday:
            current_streak += 1
            today_listens = 1
            bonus_xp = min(current_streak * 5, 50)
            streak_updated = True
        else:
            current_streak = 1
            today_listens = 1
            bonus_xp = 10
            streak_updated = True

        longest_streak = max(user["longest_streak"], current_streak)
        earned_xp = 25 + bonus_xp
        new_xp = user["xp"] + earned_xp
        new_songs_played = user["songs_played"] + 1

        conn.execute(
            """
            UPDATE users
            SET xp = ?,
                songs_played = ?,
                current_streak = ?,
                longest_streak = ?,
                last_listen_date = ?,
                today_listens = ?
            WHERE id = ?
            """,
            (
                new_xp,
                new_songs_played,
                current_streak,
                longest_streak,
                today,
                today_listens,
                user["id"],
            ),
        )
        conn.execute(
            """
            INSERT INTO listen_logs (username, video_id, title, artist, listened_at)
            VALUES (?, ?, ?, ?, ?)
            """,
            (user["username"], video_id, title, artist, datetime.now(WIB).isoformat()),
        )

        updated = conn.execute("SELECT * FROM users WHERE id = ?", (user["id"],)).fetchone()
        return jsonify({
            "user": serialize_user(updated),
            "earned_xp": earned_xp,
            "streak_updated": streak_updated,
        })


@app.route("/api/leaderboard", methods=["GET"])
def get_leaderboard():
    with get_db() as conn:
        rows = conn.execute(
            """
            SELECT * FROM users
            ORDER BY xp DESC, songs_played DESC, current_streak DESC
            LIMIT 25
            """
        ).fetchall()

        board = []
        for idx, row in enumerate(rows, start=1):
            u = serialize_user(row)
            u["rank"] = idx
            board.append(u)

        return jsonify({"leaderboard": board})




        u_data = serialize_user(user)
        uname = user["username"]

        today_dt = datetime.now(WIB).date()
        active_dates = {
            r["d"] for r in conn.execute(
                "SELECT DISTINCT substr(listened_at, 1, 10) AS d FROM listen_logs WHERE username = ?",
                (uname,),
            ).fetchall() if r["d"]
        }
        last_7_days = [
            (today_dt - timedelta(days=6 - i)).strftime("%Y-%m-%d") in active_dates
            for i in range(7)
        ]

        top_tracks_rows = conn.execute(
            """
            SELECT video_id, title, artist, COUNT(*) AS plays
            FROM listen_logs
            WHERE username = ?
            GROUP BY video_id
            ORDER BY plays DESC
            LIMIT 5
            """,
            (uname,),
        ).fetchall()

        top_artists_rows = conn.execute(
            """
            SELECT artist, COUNT(*) AS plays
            FROM listen_logs
            WHERE username = ?
            GROUP BY artist
            ORDER BY plays DESC
            LIMIT 5
            """,
            (uname,),
        ).fetchall()

        top_track = top_tracks_rows[0] if top_tracks_rows else None
        total_plays = user["songs_played"] or 0
        total_minutes = total_plays * 3

        return jsonify({
            "streak_days": u_data["current_streak"],
            "best_streak": u_data["longest_streak"],
            "last_7_days": last_7_days,
            "total_minutes": total_minutes,
            "total_plays": total_plays,
            "top_track_title": top_track["title"] if top_track else "Belum ada lagu teratas",
            "top_artist": top_track["artist"] if top_track else "Σ-Music",
            "top_album": "",
            "top_cover_url": f"https://i.ytimg.com/vi/{top_track['video_id']}/hqdefault.jpg" if top_track else "",
            "top_tracks": [
                {
                    "videoId": r["video_id"],
                    "title": r["title"],
                    "artist": r["artist"],
                    "plays": r["plays"],
                    "thumbnail": f"https://i.ytimg.com/vi/{r['video_id']}/hqdefault.jpg",
                }
                for r in top_tracks_rows
            ],
            "top_artists": [
                {"artist": r["artist"], "plays": r["plays"]}
                for r in top_artists_rows
            ],
        })



@app.route("/api/history", methods=["GET"])
def get_history():
    username = request.args.get("username", "").strip()
    if not username:
        return jsonify({"history": []})
    with get_db() as conn:
        rows = conn.execute(
            """
            SELECT id, video_id AS videoId, title, artist, listened_at AS played_at
            FROM listen_logs
            WHERE LOWER(username) = LOWER(?)
            ORDER BY id DESC
            LIMIT 50
            """,
            (username,),
        ).fetchall()
        history = []
        for r in rows:
            item = dict(r)
            item["thumbnail"] = f"https://i.ytimg.com/vi/{item['videoId']}/hqdefault.jpg"
            history.append(item)
        return jsonify({"history": history})


@app.route("/api/wrapped", methods=["GET"])
def get_wrapped_period():
    username = request.args.get("username", "").strip()
    period = request.args.get("period", "weekly").strip()
    now = datetime.now(WIB)

    days_until_monday = (7 - now.weekday()) % 7 or 7
    next_monday = (now + timedelta(days=days_until_monday)).strftime("%d %b %Y")

    if period == "last_week":
        start_dt = (now - timedelta(days=now.weekday() + 7)).replace(hour=0, minute=0, second=0, microsecond=0)
        end_dt = start_dt + timedelta(days=7)
        period_title = "Wrapped Minggu Lalu"
        period_range = f"{start_dt.strftime('%d %b')} - {(end_dt - timedelta(days=1)).strftime('%d %b %Y')}"
    elif period == "monthly":
        start_dt = now.replace(day=1, hour=0, minute=0, second=0, microsecond=0)
        end_dt = now + timedelta(days=1)
        period_title = f"Wrapped Bulan {now.strftime('%B %Y')}"
        period_range = f"1 - {now.strftime('%d %b %Y')}"
    elif period == "yearly":
        start_dt = now.replace(month=1, day=1, hour=0, minute=0, second=0, microsecond=0)
        end_dt = now + timedelta(days=1)
        period_title = f"MonoPlay Wrapped {now.year}"
        period_range = f"Jan - Des {now.year}"
    else:
        start_dt = (now - timedelta(days=now.weekday())).replace(hour=0, minute=0, second=0, microsecond=0)
        end_dt = now + timedelta(days=1)
        period_title = "Wrapped Minggu Ini"
        period_range = f"{start_dt.strftime('%d %b')} - {now.strftime('%d %b %Y')}"

    with get_db() as conn:
        logs = conn.execute(
            """
            SELECT video_id, title, artist, listened_at
            FROM listen_logs
            WHERE LOWER(username) = LOWER(?)
              AND listened_at >= ?
              AND listened_at < ?
            ORDER BY id DESC
            """,
            (username, start_dt.isoformat(), end_dt.isoformat()),
        ).fetchall()

    total_plays = len(logs)
    total_minutes = total_plays * 3
    unique_artists = len({r["artist"] for r in logs if r["artist"]})

    days_id = ["Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"]
    day_counts = {}
    hour_counts = {}
    song_map = {}
    artist_map = {}

    for r in logs:
        try:
            dt = datetime.fromisoformat(r["listened_at"])
            d_name = days_id[dt.weekday()]
            day_counts[d_name] = day_counts.get(d_name, 0) + 1
            hour_counts[dt.hour] = hour_counts.get(dt.hour, 0) + 1
        except Exception:
            pass

        vid = r["video_id"]
        if vid not in song_map:
            song_map[vid] = {
                "videoId": vid,
                "title": r["title"],
                "artist": r["artist"],
                "thumbnail": f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg",
                "plays": 0,
            }
        song_map[vid]["plays"] += 1

        art = r["artist"] or "Unknown Artist"
        if art not in artist_map:
            artist_map[art] = {"name": art, "avatar": "", "plays": 0}
        artist_map[art]["plays"] += 1

    peak_day = max(day_counts, key=day_counts.get) if day_counts else "-"
    if hour_counts:
        top_h = max(hour_counts, key=hour_counts.get)
        peak_hour = f"{top_h:02d}:00 - {(top_h + 1) % 24:02d}:00 WIB"
    else:
        peak_hour = "Belum ada data"

    top_songs = sorted(song_map.values(), key=lambda x: x["plays"], reverse=True)[:5]
    top_artists = sorted(artist_map.values(), key=lambda x: x["plays"], reverse=True)[:5]

    if total_plays == 0:
        aura = {"title": "Silent Observer", "desc": "Putar beberapa lagu dulu untuk membuka aura musikmu."}
    elif unique_artists >= 5:
        aura = {"title": "Genre Explorer", "desc": "Selera musikmu luas dan selalu eksplorasi banyak artis."}
    else:
        aura = {"title": "Loyal Replayist", "desc": "Kamu setia memutar lagu-lagu andalanmu berulang kali."}

    return jsonify({
        "periodTitle": period_title,
        "periodRange": period_range,
        "nextMondayUpdate": next_monday,
        "totalPlays": total_plays,
        "totalMinutes": total_minutes,
        "uniqueArtists": unique_artists,
        "peakDay": peak_day,
        "peakHour": peak_hour,
        "aura": aura,
        "topSongs": top_songs,
        "topArtists": top_artists,
    })






# --- AUTO MIGRATION & EXTRA ENDPOINTS ---
def ensure_extra_tables():
    with get_db() as conn:
        for col_sql in [
            "ALTER TABLE users ADD COLUMN email TEXT",
            "ALTER TABLE users ADD COLUMN password_hash TEXT",
            "ALTER TABLE users ADD COLUMN avatar_url TEXT",
        ]:
            try:
                conn.execute(col_sql)
            except Exception:
                pass
        conn.execute("""
            CREATE TABLE IF NOT EXISTS likes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL,
                video_id TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                thumbnail TEXT DEFAULT '',
                duration TEXT DEFAULT '',
                created_at TEXT NOT NULL,
                UNIQUE(username, video_id)
            )
        """)
        conn.execute("""
            CREATE TABLE IF NOT EXISTS playlists (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT NOT NULL,
                title TEXT NOT NULL,
                created_at TEXT NOT NULL
            )
        """)
        conn.execute("""
            CREATE TABLE IF NOT EXISTS playlist_tracks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                playlist_id INTEGER NOT NULL,
                video_id TEXT NOT NULL,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                thumbnail TEXT DEFAULT '',
                duration TEXT DEFAULT ''
            )
        """)

ensure_extra_tables()

@app.route("/api/auth/email", methods=["POST"])
def auth_email():
    data = request.get_json(silent=True) or {}
    mode = data.get("mode", "login")
    email = data.get("email", "").strip().lower()
    password = data.get("password", "")
    raw_user = data.get("username", "").strip()
    if not email or not password:
        return jsonify({"error": "Email dan kata sandi wajib diisi."}), 400

    with get_db() as conn:
        user = conn.execute("SELECT * FROM users WHERE LOWER(email) = ?", (email,)).fetchone()
        if mode == "register":
            if user:
                return jsonify({"error": "Email sudah terdaftar. Silakan masuk."}), 400
            uname = raw_user or email.split("@")[0]
            existing_name = conn.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (uname,)).fetchone()
            if existing_name and not existing_name["email"]:
                conn.execute("UPDATE users SET email = ?, password_hash = ? WHERE id = ?", (email, generate_password_hash(password), existing_name["id"]))
            elif existing_name:
                uname = f"{uname}_{int(time.time()) % 1000}"
                conn.execute("INSERT INTO users (username, email, password_hash, created_at) VALUES (?, ?, ?, ?)", (uname, email, generate_password_hash(password), datetime.now(WIB).isoformat()))
            else:
                conn.execute("INSERT INTO users (username, email, password_hash, created_at) VALUES (?, ?, ?, ?)", (uname, email, generate_password_hash(password), datetime.now(WIB).isoformat()))
            user = conn.execute("SELECT * FROM users WHERE LOWER(email) = ?", (email,)).fetchone()
            return jsonify({"user": serialize_user(user)})
        else:
            if not user:
                uname = raw_user or email.split("@")[0]
                existing_name = conn.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (uname,)).fetchone()
                if existing_name and not existing_name["email"]:
                    conn.execute("UPDATE users SET email = ?, password_hash = ? WHERE id = ?", (email, generate_password_hash(password), existing_name["id"]))
                    user = conn.execute("SELECT * FROM users WHERE id = ?", (existing_name["id"],)).fetchone()
                    return jsonify({"user": serialize_user(user)})
                return jsonify({"error": "Akun tidak ditemukan. Silakan daftar terlebih dahulu."}), 404
            if user["password_hash"] and not check_password_hash(user["password_hash"], password):
                return jsonify({"error": "Kata sandi salah."}), 401
            return jsonify({"user": serialize_user(user)})

@app.route("/api/auth/google", methods=["POST"])
def auth_google():
    data = request.get_json(silent=True) or {}
    email = data.get("email", "").strip().lower()
    name = (data.get("name") or (email.split("@")[0] if email else "Sigma")).strip()
    if not email:
        return jsonify({"error": "Email Google wajib diisi."}), 400
    with get_db() as conn:
        user = conn.execute("SELECT * FROM users WHERE LOWER(email) = ?", (email,)).fetchone()
        if not user:
            existing_name = conn.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (name,)).fetchone()
            if existing_name and not existing_name["email"]:
                conn.execute("UPDATE users SET email = ? WHERE id = ?", (email, existing_name["id"]))
                user = conn.execute("SELECT * FROM users WHERE id = ?", (existing_name["id"],)).fetchone()
            else:
                uname = name if not existing_name else f"{name}_{int(time.time()) % 1000}"
                conn.execute("INSERT INTO users (username, email, created_at) VALUES (?, ?, ?)", (uname, email, datetime.now(WIB).isoformat()))
                user = conn.execute("SELECT * FROM users WHERE LOWER(email) = ?", (email,)).fetchone()
        return jsonify({"user": serialize_user(user)})

@app.route("/api/home", methods=["GET"])
def get_home():
    mood = request.args.get("mood", "all").strip().lower()
    queries = {
        "all": ("top hits music 2026", "trending songs Indonesia global"),
        "pop": ("pop hits 2026", "top pop songs"),
        "jazz": ("chill jazz coffee", "smooth jazz vocal"),
        "rnb": ("r&b soul hits", "chill rnb songs"),
        "hiphop": ("hip hop rap hits", "trending rap"),
        "rock": ("modern rock hits", "alternative rock"),
        "lofi": ("lofi hip hop beats", "chill lofi study"),
        "indie": ("indie pop Indonesia", "indie chill songs"),
        "kpop": ("kpop hits 2026", "top kpop songs"),
        "jpop": ("jpop hits", "anime opening popular songs"),
        "edm": ("edm electronic hits", "melodic dubstep house"),
        "energize": ("upbeat workout hype songs", "energetic pop"),
        "happy": ("happy feel good songs", "upbeat summer hits"),
        "workout": ("gym workout phonk motivation", "high energy workout"),
        "relax": ("acoustic chill relax", "calm evening songs"),
        "rain": ("lagu galau hujan Indonesia", "sad chill songs"),
    }
    q_mix, q_trend = queries.get(mood, (f"{mood} music hits", "trending music"))
    def format_yt(items):
        out = []
        for it in items or []:
            vid = it.get("videoId")
            if not vid:
                continue
            artists = ", ".join(a.get("name", "") for a in (it.get("artists") or []) if a.get("name")) or "Unknown Artist"
            thumbs = it.get("thumbnails") or []
            thumb = thumbs[-1]["url"] if thumbs else f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
            out.append({
                "videoId": vid,
                "title": it.get("title", "Unknown"),
                "artist": artists,
                "album": (it.get("album") or {}).get("name", ""),
                "duration": it.get("duration", "3:30"),
                "thumbnail": thumb,
            })
        return out
    try:
        mix = format_yt(ytmusic.search(q_mix, filter="songs", limit=10))
        trending = format_yt(ytmusic.search(q_trend, filter="songs", limit=8))
    except Exception:
        mix, trending = [], []
    return jsonify({"mix": mix, "trending": trending})

@app.route("/api/likes", methods=["GET", "POST"])
def handle_likes():
    if request.method == "GET":
        username = request.args.get("username", "").strip()
        with get_db() as conn:
            rows = conn.execute("SELECT video_id as videoId, title, artist, thumbnail, duration FROM likes WHERE LOWER(username) = LOWER(?) ORDER BY id DESC", (username,)).fetchall()
            return jsonify({"tracks": [dict(r) for r in rows]})
    data = request.get_json(silent=True) or {}
    username = data.get("username", "").strip()
    vid = data.get("videoId", "").strip()
    if not username or not vid:
        return jsonify({"error": "Data tidak lengkap"}), 400
    with get_db() as conn:
        exists = conn.execute("SELECT id FROM likes WHERE LOWER(username) = LOWER(?) AND video_id = ?", (username, vid)).fetchone()
        if exists:
            conn.execute("DELETE FROM likes WHERE id = ?", (exists["id"],))
            return jsonify({"liked": False})
        conn.execute(
            "INSERT INTO likes (username, video_id, title, artist, thumbnail, duration, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
            (username, vid, data.get("title", ""), data.get("artist", ""), data.get("thumbnail", ""), data.get("duration", ""), datetime.now(WIB).isoformat()),
        )
        return jsonify({"liked": True})

def _ensure_playlist_schema(conn):
    p_cols = {r[1] for r in conn.execute("PRAGMA table_info(playlists)").fetchall()}
    if not p_cols:
        conn.execute("CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT, name TEXT, title TEXT, source TEXT DEFAULT 'manual', created_at TEXT)")
        p_cols = {"id", "username", "name", "title", "source", "created_at"}
    if "title" not in p_cols:
        conn.execute("ALTER TABLE playlists ADD COLUMN title TEXT")
        if "name" in p_cols:
            conn.execute("UPDATE playlists SET title = name WHERE title IS NULL")
    if "name" not in p_cols:
        conn.execute("ALTER TABLE playlists ADD COLUMN name TEXT")
        conn.execute("UPDATE playlists SET name = title WHERE name IS NULL")
    if "created_at" not in p_cols:
        conn.execute("ALTER TABLE playlists ADD COLUMN created_at TEXT")
    pt_cols = {r[1] for r in conn.execute("PRAGMA table_info(playlist_tracks)").fetchall()}
    if not pt_cols:
        conn.execute("CREATE TABLE IF NOT EXISTS playlist_tracks (id INTEGER PRIMARY KEY AUTOINCREMENT, playlist_id INTEGER, video_id TEXT, title TEXT, artist TEXT, thumbnail TEXT, duration TEXT)")
    else:
        for col in ["thumbnail", "duration"]:
            if col not in pt_cols:
                conn.execute(f"ALTER TABLE playlist_tracks ADD COLUMN {col} TEXT")

def _insert_playlist(conn, username, title, created_at, source="manual"):
    _ensure_playlist_schema(conn)
    info = conn.execute("PRAGMA table_info(playlists)").fetchall()
    defaults = {
        "username": username,
        "name": title,
        "title": title,
        "source": source,
        "source_url": "",
        "cover_url": "",
        "created_at": created_at,
        "updated_at": created_at,
    }
    cols, vals = [], []
    for row in info:
        col_name, col_type, notnull, dflt, pk = row[1], (row[2] or "").upper(), row[3], row[4], row[5]
        if pk:
            continue
        if col_name in defaults:
            cols.append(col_name)
            vals.append(defaults[col_name])
        elif notnull and dflt is None:
            cols.append(col_name)
            vals.append(0 if "INT" in col_type else "")
    placeholders = ", ".join(["?"] * len(cols))
    cur = conn.execute(f"INSERT INTO playlists ({', '.join(cols)}) VALUES ({placeholders})", vals)
    return cur.lastrowid

@app.route("/api/playlists", methods=["GET", "POST"])
def handle_playlists():
    if request.method == "POST":
        data = request.get_json(silent=True) or {}
        username = data.get("username", "").strip()
        title = data.get("title", "").strip()
        track = data.get("track")
        if not username or not title:
            return jsonify({"error": "Username dan nama playlist wajib diisi."}), 400
        with get_db() as conn:
            pid = _insert_playlist(conn, username, title, datetime.now(WIB).isoformat())
            if isinstance(track, dict) and track.get("videoId"):
                vid = track["videoId"]
                thumb = track.get("thumbnail") or f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
                conn.execute(
                    "INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, thumbnail, duration) VALUES (?, ?, ?, ?, ?, ?)",
                    (pid, vid, track.get("title", ""), track.get("artist", ""), thumb, track.get("duration", "3:30")),
                )
        return jsonify({"id": pid, "title": title})

    username = request.args.get("username", "").strip()
    with get_db() as conn:
        rows = conn.execute("""
            SELECT p.id, COALESCE(NULLIF(p.title, ''), p.name, 'Playlist') as title, COUNT(pt.id) as track_count
            FROM playlists p LEFT JOIN playlist_tracks pt ON p.id = pt.playlist_id
            WHERE LOWER(p.username) = LOWER(?) GROUP BY p.id ORDER BY p.id DESC
        """, (username,)).fetchall()
        playlists = []
        for r in rows:
            item = dict(r)
            c_rows = conn.execute(
                "SELECT video_id, thumbnail FROM playlist_tracks WHERE playlist_id = ? ORDER BY id ASC LIMIT 4",
                (r["id"],),
            ).fetchall()
            item["covers"] = [
                (cr["thumbnail"] or f"https://i.ytimg.com/vi/{cr['video_id']}/hqdefault.jpg")
                for cr in c_rows
            ]
            playlists.append(item)
        return jsonify({"playlists": playlists})

@app.route("/api/playlists/<int:pid>/tracks", methods=["POST"])
def add_playlist_track(pid):
    data = request.get_json(silent=True) or {}
    vid = (data.get("videoId") or "").strip()
    if not vid:
        return jsonify({"error": "Lagu tidak valid."}), 400
    thumb = data.get("thumbnail") or f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
    with get_db() as conn:
        exists = conn.execute(
            "SELECT id FROM playlist_tracks WHERE playlist_id = ? AND video_id = ?",
            (pid, vid),
        ).fetchone()
        if exists:
            return jsonify({"ok": True, "duplicate": True})
        conn.execute(
            "INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, thumbnail, duration) VALUES (?, ?, ?, ?, ?, ?)",
            (pid, vid, data.get("title", ""), data.get("artist", ""), thumb, data.get("duration", "3:30")),
        )
    return jsonify({"ok": True})

@app.route("/api/playlists/<int:pid>/tracks/<video_id>", methods=["DELETE"])
def delete_playlist_track(pid, video_id):
    with get_db() as conn:
        conn.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ? AND video_id = ?",
            (pid, video_id),
        )
    return jsonify({"ok": True})

@app.route("/api/playlists/<int:pid>/tracks/remove", methods=["POST"])
def remove_playlist_track_post(pid):
    data = request.get_json(silent=True) or {}
    vid = (data.get("videoId") or data.get("video_id") or "").strip()
    if not vid:
        return jsonify({"error": "videoId wajib diisi."}), 400
    with get_db() as conn:
        conn.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ? AND video_id = ?",
            (pid, vid),
        )
    return jsonify({"ok": True})

@app.route("/api/playlists/<int:pid>", methods=["GET", "DELETE"])
def playlist_detail(pid):
    with get_db() as conn:
        if request.method == "DELETE":
            conn.execute("DELETE FROM playlist_tracks WHERE playlist_id = ?", (pid,))
            conn.execute("DELETE FROM playlists WHERE id = ?", (pid,))
            return jsonify({"ok": True})
        rows = conn.execute("SELECT video_id as videoId, title, artist, thumbnail, duration FROM playlist_tracks WHERE playlist_id = ? ORDER BY id ASC", (pid,)).fetchall()
        return jsonify({"tracks": [dict(r) for r in rows]})

@app.route("/api/playlist/import", methods=["POST"])
def import_playlist():
    data = request.get_json(silent=True) or {}
    username = data.get("username", "").strip()
    url = data.get("url", "").strip()
    if not username or not url:
        return jsonify({"error": "Username dan URL wajib diisi."}), 400

    # Jalur 1: Link Spotify Playlist (open.spotify.com/playlist/...)
    sp_match = re.search(r"open\.spotify\.com/(?:intl-[a-z]+/)?playlist/([a-zA-Z0-9]+)", url)
    if sp_match:
        sp_id = sp_match.group(1)
        try:
            embed_url = f"https://open.spotify.com/embed/playlist/{sp_id}"
            resp = requests.get(embed_url, headers={"User-Agent": "Mozilla/5.0"}, timeout=10)
            html = resp.text
            title_m = re.search(r'"name"\s*:\s*"([^"]+)"', html)
            pl_title = title_m.group(1).encode("utf-8").decode("unicode_escape") if title_m else "Spotify Playlist"
            track_pairs = re.findall(r'"title"\s*:\s*"([^"]+)"\s*,\s*"subtitle"\s*:\s*"([^"]+)"', html)
            if not track_pairs:
                return jsonify({"error": "Playlist Spotify bersifat privat atau tidak ditemukan."}), 400
            with get_db() as conn:
                pid = _insert_playlist(conn, username, pl_title, datetime.now(WIB).isoformat())
                count = 0
                for raw_t, raw_a in track_pairs[:25]:
                    t_name = raw_t.encode("utf-8").decode("unicode_escape")
                    a_name = raw_a.encode("utf-8").decode("unicode_escape").replace("\u00a0", " ")
                    res = ytmusic.search(f"{t_name} {a_name}", filter="songs", limit=1)
                    if not res or not res[0].get("videoId"):
                        continue
                    it = res[0]
                    vid = it["videoId"]
                    thumbs = it.get("thumbnails") or []
                    thumb = thumbs[-1]["url"] if thumbs else f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
                    conn.execute(
                        "INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, thumbnail, duration) VALUES (?, ?, ?, ?, ?, ?)",
                        (pid, vid, it.get("title", t_name), a_name, thumb, it.get("duration", "3:30")),
                    )
                    count += 1
            return jsonify({"title": pl_title, "count": count})
        except Exception as e:
            return jsonify({"error": f"Gagal mengimpor playlist Spotify: {str(e)}"}), 400

    # Jalur 2: Link YouTube / YouTube Music Playlist
    m = re.search(r"list=([a-zA-Z0-9_-]+)", url)
    if not m:
        return jsonify({"error": "Gunakan link playlist Spotify (open.spotify.com/playlist/...) atau YouTube Music (list=...)."}), 400
    try:
        pl = ytmusic.get_playlist(m.group(1), limit=50)
        title = pl.get("title") or "Imported Playlist"
        tracks = pl.get("tracks") or []
        with get_db() as conn:
            pid = _insert_playlist(conn, username, title, datetime.now(WIB).isoformat())
            count = 0
            for t in tracks:
                vid = t.get("videoId")
                if not vid:
                    continue
                artists = ", ".join(a.get("name", "") for a in (t.get("artists") or []) if a.get("name")) or "Unknown"
                thumbs = t.get("thumbnails") or []
                thumb = thumbs[-1]["url"] if thumbs else f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg"
                conn.execute("INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, thumbnail, duration) VALUES (?, ?, ?, ?, ?, ?)", (pid, vid, t.get("title", ""), artists, thumb, t.get("duration", "")))
                count += 1
        return jsonify({"title": title, "count": count})
    except Exception as e:
        return jsonify({"error": f"Gagal mengimpor playlist: {str(e)}"}), 400

_LYRICS_CACHE = {}
_TRANSLATE_CACHE = {}
_KKS = None
_KR_ROM = None
_PYPINYIN = None

def _romanize_line(line: str) -> str:
    global _KKS, _KR_ROM, _PYPINYIN
    txt = (line or "").strip()
    if not txt:
        return ""
    if any("\u3040" <= ch <= "\u30ff" for ch in txt):
        try:
            if _KKS is None:
                import pykakasi
                _KKS = pykakasi.kakasi()
            return " ".join(item.get("hepburn", "") for item in _KKS.convert(txt)).strip()
        except Exception:
            return ""
    if any("\uac00" <= ch <= "\ud7af" for ch in txt):
        try:
            if _KR_ROM is None:
                from korean_romanizer.romanizer import Romanizer
                _KR_ROM = Romanizer
            return _KR_ROM(txt).romanize().strip()
        except Exception:
            return ""
    if any("\u4e00" <= ch <= "\u9fff" for ch in txt):
        try:
            if _PYPINYIN is None:
                from pypinyin import pinyin, Style
                _PYPINYIN = (pinyin, Style)
            fn, st = _PYPINYIN
            return " ".join(item[0] for item in fn(txt, style=st.TONE)).strip()
        except Exception:
            return ""
    return ""

def _gtx_translate(text: str, target: str = "id") -> str:
    r = requests.get(
        "https://translate.googleapis.com/translate_a/single",
        params={"client": "gtx", "sl": "auto", "tl": target, "dt": "t", "q": text},
        headers={"User-Agent": "Mozilla/5.0"},
        timeout=5,
    )
    r.raise_for_status()
    data = r.json()
    return "".join(seg[0] for seg in (data[0] or []) if seg and seg[0]).strip()

@app.route("/api/lyrics", methods=["GET"])
def get_lyrics():
    title = request.args.get("title", "").strip()
    artist = request.args.get("artist", "").strip()
    cache_key = f"{artist.lower()}::{title.lower()}"
    if cache_key in _LYRICS_CACHE:
        return jsonify(_LYRICS_CACHE[cache_key])
    try:
        r = requests.get("https://lrclib.net/api/get", params={"track_name": title, "artist_name": artist}, timeout=6)
        if r.ok:
            j = r.json()
            res = {"synced": j.get("syncedLyrics") or "", "plain": j.get("plainLyrics") or ""}
            if res["synced"] or res["plain"]:
                _LYRICS_CACHE[cache_key] = res
            return jsonify(res)
        r2 = requests.get("https://lrclib.net/api/search", params={"q": f"{title} {artist}"}, timeout=6)
        if r2.ok and r2.json():
            j = r2.json()[0]
            res = {"synced": j.get("syncedLyrics") or "", "plain": j.get("plainLyrics") or ""}
            if res["synced"] or res["plain"]:
                _LYRICS_CACHE[cache_key] = res
            return jsonify(res)
    except Exception:
        pass
    return jsonify({"synced": "", "plain": ""})

@app.route("/api/lyrics/translate", methods=["POST"])
def translate_lyrics():
    import re
    from concurrent.futures import ThreadPoolExecutor

    data = request.get_json(silent=True) or {}
    lines = data.get("lines") or []
    target = data.get("target", "id")

    cache_key = (target, tuple(lines))
    if cache_key in _TRANSLATE_CACHE:
        return jsonify(_TRANSLATE_CACHE[cache_key])

    sep = "\n<<<S>>>\n"
    translations = [""] * len(lines)
    romanizations = [_romanize_line(l) for l in lines]
    valid_indices = [i for i, l in enumerate(lines) if (l or "").strip() and (l or "").strip() != "♪"]

    chunks = [valid_indices[start:start + 25] for start in range(0, len(valid_indices), 25)]

    def _run_chunk(batch_idx):
        batch_lines = [lines[i].strip() for i in batch_idx]
        try:
            translated = _gtx_translate(sep.join(batch_lines), target)
            parts = re.split(r"\s*<<<S>>>\s*", translated)
            if len(parts) == len(batch_lines):
                return list(zip(batch_idx, [p.strip() for p in parts]))
        except Exception:
            pass
        # Fallback paralel per baris (jauh lebih cepat dari serial)
        def _one(pair):
            idx, orig = pair
            try:
                return (idx, _gtx_translate(orig, target))
            except Exception:
                return (idx, orig)
        with ThreadPoolExecutor(max_workers=6) as inner:
            return list(inner.map(_one, zip(batch_idx, batch_lines)))

    if chunks:
        with ThreadPoolExecutor(max_workers=min(4, len(chunks))) as ex:
            for chunk_res in ex.map(_run_chunk, chunks):
                for idx, val in chunk_res:
                    translations[idx] = val

    res = {"translations": translations, "romanizations": romanizations}
    if any(t != (l or "").strip() for t, l in zip(translations, lines) if (l or "").strip()):
        _TRANSLATE_CACHE[cache_key] = res
    return jsonify(res)

@app.route("/api/artist", methods=["GET"])
def get_artist():
    name = request.args.get("name", "").strip()
    try:
        res = ytmusic.search(name, filter="artists", limit=1)
        if res and res[0].get("browseId"):
            info = ytmusic.get_artist(res[0]["browseId"])
            thumbs = info.get("thumbnails") or []
            songs = (info.get("songs") or {}).get("results") or []
            top_tracks = []
            for s in songs[:10]:
                vid = s.get("videoId")
                if not vid:
                    continue
                st = s.get("thumbnails") or []
                top_tracks.append({
                    "videoId": vid,
                    "title": s.get("title", ""),
                    "artist": name,
                    "album": (s.get("album") or {}).get("name", ""),
                    "duration": s.get("duration", "3:30"),
                    "thumbnail": st[-1]["url"] if st else f"https://i.ytimg.com/vi/{vid}/hqdefault.jpg",
                })
            return jsonify({
                "name": info.get("name", name),
                "avatar": thumbs[-1]["url"] if thumbs else "",
                "subscribers": format_subscribers_id(info.get("subscribers" or ''), ""),
                "topTracks": top_tracks,
                "albums": [],
            })
    except Exception:
        pass
    return jsonify({"name": name, "avatar": "", "subscribers": format_subscribers_id("" or ''), "topTracks": [], "albums": []})

@app.route("/api/wrapped-stats", methods=["GET"])
def wrapped_stats():
    username = request.args.get("username", "").strip()
    with get_db() as conn:
        user = conn.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (username,)).fetchone() if username else None
        rows = conn.execute("SELECT * FROM listen_logs WHERE LOWER(username) = LOWER(?) ORDER BY listened_at DESC", (username,)).fetchall() if username else []
        days_set = {str(r["listened_at"])[:10] for r in rows if r["listened_at"]}
        today = datetime.now(WIB).date()
        last_7 = [(today - timedelta(days=i)).isoformat() in days_set for i in range(6, -1, -1)]
        streak = 0
        check = today if today.isoformat() in days_set else (today - timedelta(days=1))
        while check.isoformat() in days_set:
            streak += 1
            check -= timedelta(days=1)
        db_streak = (user["current_streak"] if user else 0) or 0
        final_streak = max(streak, db_streak)
        best_streak = max(final_streak, (user["longest_streak"] if user else 0) or 0)

        top_rows = conn.execute("""
            SELECT video_id, MAX(title) as title, MAX(artist) as artist, COUNT(*) as plays
            FROM listen_logs
            WHERE LOWER(username) = LOWER(?)
            GROUP BY video_id
            ORDER BY plays DESC, MAX(id) DESC
            LIMIT 10
        """, (username,)).fetchall() if username else []

        top_tracks = []
        for idx, r in enumerate(top_rows, start=1):
            thumb = f"https://i.ytimg.com/vi/{r['video_id']}/hqdefault.jpg"
            top_tracks.append({
                "rank": idx,
                "videoId": r["video_id"],
                "title": r["title"],
                "artist": r["artist"],
                "plays": r["plays"],
                "duration": "3:30",
                "thumbnail": thumb,
                "cover": thumb,
            })

        top = top_tracks[0] if top_tracks else {}
        return jsonify({
            "streak_days": final_streak,
            "best_streak": best_streak,
            "last_7_days": last_7,
            "total_plays": len(rows),
            "total_minutes": len(rows) * 3,
            "top_track": top,
            "top_tracks": top_tracks,
        })





DIST_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "dist"))

@app.route("/", defaults={"path": ""})
@app.route("/<path:path>")
def serve_frontend(path):
    if path.startswith("api/"):
        return {"error": "Not found"}, 404
    target_file = os.path.join(DIST_DIR, path)
    if path and os.path.isfile(target_file):
        return send_from_directory(DIST_DIR, path)
    return send_from_directory(DIST_DIR, "index.html")


@app.errorhandler(Exception)
def handle_api_exception(e):
    if request.path.startswith("/api/"):
        return jsonify({"error": f"Server error: {str(e)}"}), 500
    raise e






from concurrent.futures import ThreadPoolExecutor

MV_CACHE = {}
_MV_EXECUTOR = ThreadPoolExecutor(max_workers=4)

def get_mv_stream_info(video_id: str):
    now = time.time()
    cached = MV_CACHE.get(video_id)
    if cached and (now - cached["ts"]) < CACHE_TTL:
        return cached

    url = f"https://www.youtube.com/watch?v={video_id}"
    ydl_opts = {
        "format": "bestvideo[ext=mp4][height<=720]/best[ext=mp4][height<=720]/bestvideo[height<=720]/bestvideo/best",
        "quiet": True,
        "no_warnings": True,
        "nocheckcertificate": True,
        "ignore_no_formats_error": True,
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False) or {}
        stream_url = info.get("url")
        mime_type = "video/mp4" if info.get("ext") == "mp4" else "video/webm"
        if not stream_url and info.get("formats"):
            v_formats = [
                fmt for fmt in info["formats"]
                if fmt.get("vcodec") not in (None, "none") and fmt.get("url")
            ]
            mp4_720 = [f for f in v_formats if f.get("ext") == "mp4" and (f.get("height") or 0) <= 720]
            any_720 = [f for f in v_formats if (f.get("height") or 0) <= 720]
            chosen = (mp4_720 or any_720 or v_formats)[-1] if v_formats else None
            if chosen:
                stream_url = chosen["url"]
                mime_type = "video/mp4" if chosen.get("ext") == "mp4" else "video/webm"
        if not stream_url:
            raise RuntimeError("URL video tidak ditemukan.")
        data = {
            "url": stream_url,
            "headers": info.get("http_headers", {}),
            "mime": mime_type,
            "ts": now,
        }
        MV_CACHE[video_id] = data
        return data

def _prewarm_mv(video_id: str):
    try:
        if video_id:
            get_mv_stream_info(video_id)
    except Exception:
        pass

@app.route("/api/mv-stream", methods=["GET"])
def mv_stream():
    video_id = request.args.get("videoId", "").strip()
    if not video_id:
        return jsonify({"error": "videoId wajib diisi"}), 400
    try:
        stream_data = get_mv_stream_info(video_id)
        req_headers = dict(stream_data["headers"])
        if "Range" in request.headers:
            req_headers["Range"] = request.headers["Range"]

        upstream = requests.get(
            stream_data["url"],
            headers=req_headers,
            stream=True,
            timeout=15,
        )

        if upstream.status_code == 403:
            MV_CACHE.pop(video_id, None)
            stream_data = get_mv_stream_info(video_id)
            req_headers = dict(stream_data["headers"])
            if "Range" in request.headers:
                req_headers["Range"] = request.headers["Range"]
            upstream = requests.get(
                stream_data["url"],
                headers=req_headers,
                stream=True,
                timeout=15,
            )

        excluded_headers = {"content-encoding", "transfer-encoding", "connection"}
        response_headers = [
            (k, v) for k, v in upstream.headers.items()
            if k.lower() not in excluded_headers
        ]

        return Response(
            stream_with_context(upstream.iter_content(chunk_size=65536)),
            status=upstream.status_code,
            headers=response_headers,
            content_type=upstream.headers.get("Content-Type", stream_data["mime"]),
        )
    except Exception as e:
        return jsonify({"error": f"Gagal memuat MV: {str(e)}"}), 502

@app.route("/api/track/canvas", methods=["GET"])
@app.route("/api/track-canvas", methods=["GET"])
def get_track_canvas():
    title = request.args.get("title", "").strip()
    artist = request.args.get("artist", "").strip()
    video_id = request.args.get("videoId", "").strip()

    def fetch_artist(raw_name):
        info = {
            "name": raw_name,
            "browseId": "",
            "thumbnail": "",
            "subscribers": "",
            "description": f"Dengarkan lagu-lagu populer dan rilisan terbaru dari {raw_name} di Σ-Music.",
            "_videos": [],
            "_videosBrowseId": "",
        }
        try:
            res = ytmusic.search(raw_name, filter="artists", limit=2) or []
            if res and res[0].get("browseId"):
                bid = res[0]["browseId"]
                info["browseId"] = bid
                art_detail = ytmusic.get_artist(bid) or {}
                thumbs = art_detail.get("thumbnails") or res[0].get("thumbnails") or []
                if thumbs:
                    info["thumbnail"] = re.sub(r"=w\d+-h\d+[^&?]*", "=w720-h720-l90-rj", thumbs[-1].get("url", ""))
                if art_detail.get("subscribers"):
                    info["subscribers"] = format_subscribers_id(art_detail["subscribers"])
                if art_detail.get("description"):
                    info["description"] = translate_bio_to_id(art_detail["description"])
                vids_section = art_detail.get("videos") or {}
                info["_videos"] = vids_section.get("results") or []
                info["_videosBrowseId"] = vids_section.get("browseId") or ""
        except Exception:
            pass
        return info

    artist_names = [a.strip() for a in artist.split(",") if a.strip() and a.strip().lower() not in ("unknown artist", "unknown", "various artists")][:4]
    artist_futures = [_MV_EXECUTOR.submit(fetch_artist, name) for name in artist_names]
    artists_raw = [f.result() for f in artist_futures]

    primary_artist_obj = artists_raw[0] if artists_raw else {}
    official_channel_id = primary_artist_obj.get("browseId", "")
    primary_artist_name = (primary_artist_obj.get("name") or (artist_names[0] if artist_names else "")).strip().lower()
    clean_title = re.sub(r"\s*\((?:feat\.|ft\.|with)[^)]*\)", "", title, flags=re.IGNORECASE).strip()
    clean_title_low = clean_title.lower()

    BAD_WORDS = (
        "minecraft", "animation", "amv", "nightcore", "roblox", "gacha",
        "lyric", "lyrics", "lirik", "terjemahan", "sub indo", "subtitle",
        "cover", "remix", "sped up", "slowed", "karaoke", "instrumental",
        "parody", "reaction", "8d audio", "edit audio", "montage", "ترجمة", "مونتاج"
    )

    def is_clean_mv_title(t_low):
        return not any(bad in t_low for bad in BAD_WORDS)

    def find_official_mv():
        # 1. Cek langsung dari rak Videos di channel resmi artis (get_artist)
        channel_vids = list(primary_artist_obj.get("_videos") or [])
        vb_id = primary_artist_obj.get("_videosBrowseId")
        if vb_id and len(channel_vids) < 10:
            try:
                pl = ytmusic.get_playlist(vb_id, limit=40) or {}
                channel_vids.extend(pl.get("tracks") or [])
            except Exception:
                pass

        for v in channel_vids:
            vid = v.get("videoId")
            vt = (v.get("title") or "")
            vt_low = vt.lower()
            if vid and vid != video_id and clean_title_low and clean_title_low in vt_low and is_clean_mv_title(vt_low):
                return vid, vt

        # 2. Cari via ytmusic.search(filter="videos") dan WAJIB cocok dengan channel resmi artis
        try:
            if clean_title:
                q = f"{clean_title} {primary_artist_name}".strip()
                vids = ytmusic.search(q, filter="videos", limit=12) or []
                best_vid, best_title, best_score = "", title, -1
                for v in vids:
                    vid = v.get("videoId")
                    if not vid or vid == video_id:
                        continue
                    vt = v.get("title") or ""
                    vt_low = vt.lower()
                    if not is_clean_mv_title(vt_low) or clean_title_low not in vt_low:
                        continue

                    v_artists = v.get("artists") or []
                    channel_match = False
                    for va in v_artists:
                        va_id = va.get("id") or ""
                        va_name = (va.get("name") or "").strip().lower()
                        if (official_channel_id and va_id == official_channel_id) or (
                            primary_artist_name and (va_name == primary_artist_name or primary_artist_name in va_name)
                        ):
                            channel_match = True
                            break

                    if not channel_match:
                        continue

                    score = 100
                    if "official" in vt_low or "music video" in vt_low:
                        score += 30
                    if "live" in vt_low or "acoustic" in vt_low or "behind" in vt_low:
                        score -= 40
                    if score > best_score:
                        best_score = score
                        best_vid = vid
                        best_title = vt

                if best_vid:
                    return best_vid, best_title
        except Exception:
            pass

        return video_id, title

    mv_video_id, mv_title = find_official_mv()

    artists_info = [
        {k: v for k, v in a.items() if not k.startswith("_") and k != "browseId"}
        for a in artists_raw
    ]

    if mv_video_id:
        _MV_EXECUTOR.submit(_prewarm_mv, mv_video_id)

    return jsonify({
        "hasVideo": bool(mv_video_id),
        "mvVideoId": mv_video_id,
        "streamUrl": f"/api/mv-stream?videoId={mv_video_id}" if mv_video_id else "",
        "mvTitle": mv_title,
        "artistsInfo": artists_info,
        "artistInfo": artists_info[0] if artists_info else None,
    })

if __name__ == "__main__":
    init_db()
    app.run(host="0.0.0.0", port=5000, debug=True)
    