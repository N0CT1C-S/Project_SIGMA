use axum::{
    body::Body,
    extract::{Path as AxumPath, Query, State},
    http::{header, HeaderMap, StatusCode},
    response::{IntoResponse, Response},
    routing::{delete, get, post},
    Json, Router,
};
use chrono::{Datelike, Duration as ChronoDuration, FixedOffset, Utc};
use dashmap::DashMap;
use regex::Regex;
use rusqlite::{params, Connection, OptionalExtension};
use serde::Deserialize;
use serde_json::{json, Value};
use sha2::{Digest, Sha256};
use std::{
    collections::{HashMap, HashSet},
    sync::Arc,
    time::{Duration, Instant},
};
use tokio::process::Command;
use tower_http::cors::{Any, CorsLayer};

const CACHE_TTL_SECS: u64 = 7200;

#[derive(Clone)]
struct CachedUrl {
    url: String,
    ts: Instant,
}

#[derive(Clone)]
struct AppState {
    db_path: String,
    http: reqwest::Client,
    lyrics_cache: Arc<DashMap<String, Value>>,
    stream_cache: Arc<DashMap<String, CachedUrl>>,
    mv_cache: Arc<DashMap<String, CachedUrl>>,
    search_cache: Arc<DashMap<String, (std::time::Instant, Value)>>,
    artist_cache: Arc<DashMap<String, (std::time::Instant, Value)>>,
    home_cache: Arc<DashMap<String, (std::time::Instant, Value)>>,
}

fn wib_now() -> chrono::DateTime<FixedOffset> {
    let offset = FixedOffset::east_opt(7 * 3600).unwrap();
    Utc::now().with_timezone(&offset)
}

fn today_str() -> String {
    wib_now().format("%Y-%m-%d").to_string()
}

fn yesterday_str() -> String {
    (wib_now() - ChronoDuration::days(1))
        .format("%Y-%m-%d")
        .to_string()
}

fn now_wib_iso() -> String {
    wib_now().to_rfc3339()
}

fn hash_password(p: &str) -> String {
    let mut hasher = Sha256::new();
    hasher.update(p.as_bytes());
    hex::encode(hasher.finalize())
}

fn check_password(stored_hash: &str, plain: &str) -> bool {
    stored_hash.is_empty() || stored_hash == plain || stored_hash == hash_password(plain)
}

fn calculate_level(xp: i64) -> (i64, i64, &'static str) {
    let level = (xp / 100) + 1;
    let level_xp = xp % 100;
    let badge = if level >= 25 {
        "Sonic Architect"
    } else if level >= 15 {
        "Master Audiophile"
    } else if level >= 8 {
        "Night Melophile"
    } else if level >= 3 {
        "Sound Explorer"
    } else {
        "Listener"
    };
    (level, level_xp, badge)
}

fn open_db(path: &str) -> Result<Connection, rusqlite::Error> {
    let conn = Connection::open(path)?;
    conn.busy_timeout(Duration::from_secs(5))?;
    Ok(conn)
}

fn query_user_json(conn: &Connection, where_sql: &str, arg: &str) -> Result<Option<Value>, String> {
    let sql = format!(
        "SELECT id, username, xp, songs_played, current_streak, longest_streak, \
         COALESCE(last_listen_date, ''), today_listens, \
         COALESCE(avatar_url, ''), COALESCE(banner_url, ''), \
         COALESCE(email, ''), COALESCE(password_hash, '') \
         FROM users WHERE {where_sql} LIMIT 1"
    );

    let today = today_str();
    let yesterday = yesterday_str();

    conn.query_row(&sql, [arg], |r| {
        let username: String = r.get(1)?;
        let xp: i64 = r.get(2)?;
        let songs_played: i64 = r.get(3)?;
        let current_streak: i64 = r.get(4)?;
        let longest_streak: i64 = r.get(5)?;
        let last_date: String = r.get(6)?;
        let today_listens_raw: i64 = r.get(7)?;
        let avatar_url: String = r.get(8)?;
        let banner_url: String = r.get(9)?;
        let email: String = r.get(10)?;

        let active_streak = if last_date == today || last_date == yesterday {
            current_streak
        } else {
            0
        };
        let today_listens = if last_date == today {
            today_listens_raw
        } else {
            0
        };
        let (level, level_xp, badge) = calculate_level(xp);

        Ok(json!({
            "username": username,
            "email": email,
            "xp": xp,
            "level": level,
            "level_xp": level_xp,
            "badge": badge,
            "songs_played": songs_played,
            "current_streak": active_streak,
            "streak": active_streak,
            "longest_streak": longest_streak,
            "listened_today": last_date == today && today_listens >= 1,
            "today_listens": today_listens,
            "avatar_url": avatar_url,
            "banner_url": banner_url
        }))
    })
    .optional()
    .map_err(|e| e.to_string())
}


#[derive(Deserialize)]
struct LoginReq {
    username: Option<String>,
}

async fn user_login(
    State(state): State<AppState>,
    Json(payload): Json<LoginReq>,
) -> impl IntoResponse {
    let username = payload.username.unwrap_or_default().trim().to_string();
    if username.is_empty() {
        return (
            StatusCode::BAD_REQUEST,
            Json(json!({ "error": "Username wajib diisi" })),
        );
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        if let Some(u) = query_user_json(&conn, "LOWER(username) = LOWER(?1)", &username)? {
            return Ok(json!({ "user": u }));
        }
        conn.execute(
            "INSERT INTO users (username, created_at) VALUES (?1, ?2)",
            params![username, now_wib_iso()],
        )
        .map_err(|e| e.to_string())?;
        let u = query_user_json(&conn, "LOWER(username) = LOWER(?1)", &username)?
            .ok_or_else(|| "Gagal membuat user".to_string())?;
        Ok(json!({ "user": u }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

#[derive(Deserialize)]
struct AuthEmailReq {
    mode: Option<String>,
    email: Option<String>,
    password: Option<String>,
    username: Option<String>,
}

async fn auth_email(
    State(state): State<AppState>,
    Json(payload): Json<AuthEmailReq>,
) -> impl IntoResponse {
    let mode = payload.mode.unwrap_or_else(|| "login".to_string()).trim().to_lowercase();
    let email = payload.email.unwrap_or_default().trim().to_lowercase();
    let password = payload.password.unwrap_or_default();
    let raw_user = payload.username.unwrap_or_default().trim().to_string();

    if email.is_empty() || password.is_empty() {
        return (
            StatusCode::BAD_REQUEST,
            Json(json!({ "error": "Email dan kata sandi wajib diisi." })),
        );
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<(StatusCode, Value), String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let existing_email: Option<(i64, String)> = conn
            .query_row(
                "SELECT id, COALESCE(password_hash, '') FROM users WHERE LOWER(email) = ?1 LIMIT 1",
                [&email],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()
            .map_err(|e| e.to_string())?;

        let uname = if raw_user.is_empty() {
            email.split('@').next().unwrap_or("Sigma").to_string()
        } else {
            raw_user
        };

        if mode == "register" {
            if existing_email.is_some() {
                return Ok((
                    StatusCode::BAD_REQUEST,
                    json!({ "error": "Email sudah terdaftar. Silakan masuk." }),
                ));
            }
            let existing_name: Option<(i64, String)> = conn
                .query_row(
                    "SELECT id, COALESCE(email, '') FROM users WHERE LOWER(username) = LOWER(?1) LIMIT 1",
                    [&uname],
                    |r| Ok((r.get(0)?, r.get(1)?)),
                )
                .optional()
                .map_err(|e| e.to_string())?;

            let pw_hash = hash_password(&password);
            if let Some((uid, old_email)) = existing_name {
                if old_email.is_empty() {
                    conn.execute(
                        "UPDATE users SET email = ?1, password_hash = ?2 WHERE id = ?3",
                        params![email, pw_hash, uid],
                    )
                    .map_err(|e| e.to_string())?;
                } else {
                    let unique_name = format!("{uname}_{}", Utc::now().timestamp() % 1000);
                    conn.execute(
                        "INSERT INTO users (username, email, password_hash, created_at) VALUES (?1, ?2, ?3, ?4)",
                        params![unique_name, email, pw_hash, now_wib_iso()],
                    )
                    .map_err(|e| e.to_string())?;
                }
            } else {
                conn.execute(
                    "INSERT INTO users (username, email, password_hash, created_at) VALUES (?1, ?2, ?3, ?4)",
                    params![uname, email, pw_hash, now_wib_iso()],
                )
                .map_err(|e| e.to_string())?;
            }
            let user = query_user_json(&conn, "LOWER(email) = ?1", &email)?
                .ok_or_else(|| "Gagal memuat user baru".to_string())?;
            return Ok((StatusCode::OK, json!({ "user": user })));
        }

        if let Some((_uid, pw_hash)) = existing_email {
            if !pw_hash.is_empty() && !check_password(&pw_hash, &password) {
                return Ok((StatusCode::UNAUTHORIZED, json!({ "error": "Kata sandi salah." })));
            }
            let user = query_user_json(&conn, "LOWER(email) = ?1", &email)?
                .ok_or_else(|| "Akun tidak ditemukan.".to_string())?;
            return Ok((StatusCode::OK, json!({ "user": user })));
        }

        let existing_name: Option<(i64, String)> = conn
            .query_row(
                "SELECT id, COALESCE(email, '') FROM users WHERE LOWER(username) = LOWER(?1) LIMIT 1",
                [&uname],
                |r| Ok((r.get(0)?, r.get(1)?)),
            )
            .optional()
            .map_err(|e| e.to_string())?;

        if let Some((uid, old_email)) = existing_name {
            if old_email.is_empty() {
                conn.execute(
                    "UPDATE users SET email = ?1, password_hash = ?2 WHERE id = ?3",
                    params![email, hash_password(&password), uid],
                )
                .map_err(|e| e.to_string())?;
                let user = query_user_json(&conn, "LOWER(email) = ?1", &email)?
                    .ok_or_else(|| "Akun tidak ditemukan.".to_string())?;
                return Ok((StatusCode::OK, json!({ "user": user })));
            }
        }

        Ok((
            StatusCode::NOT_FOUND,
            json!({ "error": "Akun tidak ditemukan. Silakan daftar terlebih dahulu." }),
        ))
    })
    .await;

    match res {
        Ok(Ok((code, body))) => (code, Json(body)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

#[derive(Deserialize)]
struct AuthGoogleReq {
    email: Option<String>,
    name: Option<String>,
}

async fn auth_google(
    State(state): State<AppState>,
    Json(payload): Json<AuthGoogleReq>,
) -> impl IntoResponse {
    let email = payload.email.unwrap_or_default().trim().to_lowercase();
    if email.is_empty() {
        return (
            StatusCode::BAD_REQUEST,
            Json(json!({ "error": "Email Google wajib diisi." })),
        );
    }
    let name = payload
        .name
        .unwrap_or_else(|| email.split('@').next().unwrap_or("Sigma").to_string())
        .trim()
        .to_string();

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        if let Some(u) = query_user_json(&conn, "LOWER(email) = ?1", &email)? {
            return Ok(json!({ "user": u }));
        }
        conn.execute(
            "INSERT INTO users (username, email, auth_provider, created_at) VALUES (?1, ?2, 'google', ?3)",
            params![name, email, now_wib_iso()],
        )
        .map_err(|e| e.to_string())?;
        let u = query_user_json(&conn, "LOWER(email) = ?1", &email)?
            .ok_or_else(|| "Gagal membuat akun Google".to_string())?;
        Ok(json!({ "user": u }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}


#[derive(Deserialize)]
struct ListenReq {
    username: Option<String>,
    video_id: Option<String>,
    id: Option<String>,
    title: Option<String>,
    artist: Option<String>,
    thumbnail: Option<String>,
    cover_url: Option<String>,
    duration_sec: Option<i64>,
}

async fn log_listen(
    State(state): State<AppState>,
    Json(payload): Json<ListenReq>,
) -> impl IntoResponse {
    let username = payload.username.unwrap_or_else(|| "Sigma".to_string()).trim().to_string();
    let video_id = payload.video_id.or(payload.id).unwrap_or_default().trim().to_string();
    let title = payload.title.unwrap_or_else(|| "Unknown".to_string()).trim().to_string();
    let artist = payload.artist.unwrap_or_else(|| "Unknown".to_string()).trim().to_string();
    let thumbnail = payload.thumbnail.or(payload.cover_url).unwrap_or_default();
    let duration_sec = payload.duration_sec.unwrap_or(210).max(30);

    if video_id.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "video_id wajib diisi" })));
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let today = today_str();
        let yesterday = yesterday_str();

        conn.execute(
            "INSERT INTO listen_logs (username, video_id, title, artist, listened_at, thumbnail, duration_sec) \
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
            params![username, video_id, title, artist, now_wib_iso(), thumbnail, duration_sec],
        )
        .map_err(|e| e.to_string())?;

        let u_row: Option<(i64, i64, i64, String, i64)> = conn
            .query_row(
                "SELECT id, current_streak, longest_streak, COALESCE(last_listen_date, ''), today_listens \
                 FROM users WHERE LOWER(username) = LOWER(?1) LIMIT 1",
                [&username],
                |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?, r.get(3)?, r.get(4)?)),
            )
            .optional()
            .map_err(|e| e.to_string())?;

        if let Some((uid, cur_streak, best_streak, last_date, today_listens)) = u_row {
            let (new_streak, new_today) = if last_date == today {
                (cur_streak.max(1), today_listens + 1)
            } else if last_date == yesterday {
                (cur_streak + 1, 1)
            } else {
                (1, 1)
            };
            let new_best = best_streak.max(new_streak);
            conn.execute(
                "UPDATE users SET xp = xp + 25, songs_played = songs_played + 1, \
                 current_streak = ?1, longest_streak = ?2, last_listen_date = ?3, today_listens = ?4 \
                 WHERE id = ?5",
                params![new_streak, new_best, today, new_today, uid],
            )
            .map_err(|e| e.to_string())?;
        }

        let user = query_user_json(&conn, "LOWER(username) = LOWER(?1)", &username)?;
        Ok(json!({ "ok": true, "user": user }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

#[derive(Deserialize)]
struct UserQuery {
    username: Option<String>,
    period: Option<String>,
}

async fn get_history(
    State(state): State<AppState>,
    Query(q): Query<UserQuery>,
) -> impl IntoResponse {
    let username = q.username.unwrap_or_default().trim().to_string();
    let db_path = state.db_path.clone();

    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let mut stmt = conn
            .prepare(
                "SELECT video_id, title, artist, COALESCE(thumbnail, ''), listened_at, COALESCE(duration_sec, 210) \
                 FROM listen_logs WHERE (?1 = '' OR LOWER(username) = LOWER(?1)) \
                 ORDER BY id DESC LIMIT 100",
            )
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([&username], |r| {
                let vid: String = r.get(0)?;
                let raw_thumb: String = r.get(3)?;
                let thumb = if raw_thumb.trim().is_empty() && !vid.trim().is_empty() {
                    format!("https://i.ytimg.com/vi/{}/hqdefault.jpg", vid.trim())
                } else {
                    raw_thumb
                };
                Ok(json!({
                    "id": vid,
                    "video_id": vid,
                    "title": r.get::<_, String>(1)?,
                    "artist": r.get::<_, String>(2)?,
                    "thumbnail": thumb,
                    "cover_url": thumb,
                    "listened_at": r.get::<_, String>(4)?,
                    "duration_sec": r.get::<_, i64>(5)?
                }))
            })
            .map_err(|e| e.to_string())?;

        let mut items = Vec::new();
        let mut seen = HashSet::new();
        for item in rows.flatten() {
            if let Some(vid) = item.get("video_id").and_then(|v| v.as_str()) {
                if seen.insert(vid.to_string()) {
                    items.push(item);
                }
            }
        }
        Ok(json!({ "tracks": items, "history": items }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn get_leaderboard(State(state): State<AppState>) -> impl IntoResponse {
    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let mut stmt = conn
            .prepare(
                "SELECT username, xp, current_streak, songs_played, COALESCE(avatar_url, '') \
                 FROM users ORDER BY xp DESC LIMIT 20",
            )
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([], |r| {
                Ok((
                    r.get::<_, String>(0)?,
                    r.get::<_, i64>(1)?,
                    r.get::<_, i64>(2)?,
                    r.get::<_, i64>(3)?,
                    r.get::<_, String>(4)?,
                ))
            })
            .map_err(|e| e.to_string())?;

        let mut board = Vec::new();
        for (idx, row) in rows.flatten().enumerate() {
            let (level, _, badge) = calculate_level(row.1);
            board.push(json!({
                "rank": idx + 1,
                "username": row.0,
                "xp": row.1,
                "level": level,
                "badge": badge,
                "streak": row.2,
                "songs_played": row.3,
                "avatar_url": row.4
            }));
        }
        Ok(json!({ "leaderboard": board }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn get_wrapped(
    State(state): State<AppState>,
    Query(q): Query<UserQuery>,
) -> impl IntoResponse {
    let username = q.username.unwrap_or_default().trim().to_string();
    let period = q.period.unwrap_or_else(|| "weekly".to_string()).to_lowercase();
    let db_path = state.db_path.clone();

    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let now = wib_now();
        let today = now.date_naive();
        let days_from_monday = today.weekday().num_days_from_monday() as i64;
        let (start_date, end_date) = match period.as_str() {
            "last_week" => {
                let start = today - ChronoDuration::days(days_from_monday + 7);
                let end = start + ChronoDuration::days(6);
                (start.format("%Y-%m-%d").to_string(), end.format("%Y-%m-%d").to_string())
            }
            "monthly" => {
                let start = format!("{:04}-{:02}-01", today.year(), today.month());
                (start, today.format("%Y-%m-%d").to_string())
            }
            "yearly" => {
                let start = format!("{:04}-01-01", today.year());
                (start, today.format("%Y-%m-%d").to_string())
            }
            _ => {
                let start = today - ChronoDuration::days(days_from_monday);
                (start.format("%Y-%m-%d").to_string(), today.format("%Y-%m-%d").to_string())
            }
        };

        let mut stmt = conn
            .prepare(
                "SELECT video_id, title, artist, COALESCE(thumbnail, ''), listened_at, COALESCE(duration_sec, 210) \
                 FROM listen_logs WHERE (?1 = '' OR LOWER(username) = LOWER(?1))",
            )
            .map_err(|e| e.to_string())?;

        let rows = stmt
            .query_map([&username], |r| {
                Ok((
                    r.get::<_, String>(0)?,
                    r.get::<_, String>(1)?,
                    r.get::<_, String>(2)?,
                    r.get::<_, String>(3)?,
                    r.get::<_, String>(4)?,
                    r.get::<_, i64>(5)?,
                ))
            })
            .map_err(|e| e.to_string())?;

        let mut total_plays = 0i64;
        let mut total_sec = 0i64;
        let mut artists = HashSet::new();
        let mut listened_dates = HashSet::new();
        let mut track_counts: HashMap<String, (i64, Value)> = HashMap::new();

        for (vid, title, artist, thumb, listened_at, dur) in rows.flatten() {
            let d = listened_at.get(0..10).unwrap_or("");
            if !d.is_empty() {
                listened_dates.insert(d.to_string());
            }
            if d >= start_date.as_str() && d <= end_date.as_str() {
                total_plays += 1;
                total_sec += dur;
                if !artist.is_empty() {
                    artists.insert(artist.clone());
                }
                let entry = track_counts.entry(vid.clone()).or_insert_with(|| {
                    (
                        0,
                        json!({
                            "id": vid,
                            "video_id": vid,
                            "title": title,
                            "artist": artist,
                            "thumbnail": thumb,
                            "cover_url": thumb
                        }),
                    )
                });
                entry.0 += 1;
            }
        }

        let mut sorted: Vec<(i64, Value)> = track_counts.into_values().collect();
        sorted.sort_by(|a, b| b.0.cmp(&a.0));
        let top_tracks: Vec<Value> = sorted
            .into_iter()
            .take(10)
            .map(|(cnt, mut v)| {
                v["play_count"] = json!(cnt);
                v
            })
            .collect();

        let last_7_days: Vec<bool> = (0..7)
            .rev()
            .map(|off| {
                let d = (today - ChronoDuration::days(off)).format("%Y-%m-%d").to_string();
                listened_dates.contains(&d)
            })
            .collect();

        let (streak_days, best_streak) = if !username.is_empty() {
            conn.query_row(
                "SELECT current_streak, longest_streak FROM users WHERE LOWER(username) = LOWER(?1) LIMIT 1",
                [&username],
                |r| Ok((r.get::<_, i64>(0)?, r.get::<_, i64>(1)?)),
            )
            .unwrap_or((0, 0))
        } else {
            (0, 0)
        };

        Ok(json!({
            "period": period,
            "total_plays": total_plays,
            "total_minutes": total_sec / 60,
            "unique_artists": artists.len(),
            "streak_days": streak_days,
            "best_streak": best_streak,
            "last_7_days": last_7_days,
            "top_tracks": top_tracks
        }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn get_wrapped_stats(
    State(state): State<AppState>,
    Query(q): Query<UserQuery>,
) -> impl IntoResponse {
    get_wrapped(State(state), Query(q)).await
}


#[derive(Deserialize)]
struct LikeToggleReq {
    username: Option<String>,
    video_id: Option<String>,
    id: Option<String>,
    title: Option<String>,
    artist: Option<String>,
    thumbnail: Option<String>,
    cover_url: Option<String>,
    duration: Option<String>,
}

async fn get_likes(
    State(state): State<AppState>,
    Query(q): Query<UserQuery>,
) -> impl IntoResponse {
    let username = q.username.unwrap_or_default().trim().to_string();
    let db_path = state.db_path.clone();

    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let mut stmt = conn
            .prepare(
                "SELECT video_id, title, artist, COALESCE(thumbnail, ''), COALESCE(duration, '') \
                 FROM liked_songs WHERE (?1 = '' OR LOWER(username) = LOWER(?1)) \
                 ORDER BY id DESC",
            )
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map([&username], |r| {
                let vid: String = r.get(0)?;
                let thumb: String = r.get(3)?;
                Ok(json!({
                    "id": vid,
                    "video_id": vid,
                    "title": r.get::<_, String>(1)?,
                    "artist": r.get::<_, String>(2)?,
                    "thumbnail": thumb,
                    "cover_url": thumb,
                    "duration": r.get::<_, String>(4)?
                }))
            })
            .map_err(|e| e.to_string())?;
        let tracks: Vec<Value> = rows.flatten().collect();
        Ok(json!({ "tracks": tracks, "likes": tracks }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn toggle_like(
    State(state): State<AppState>,
    Json(payload): Json<Value>,
) -> impl IntoResponse {
    let pick = |keys: &[&str]| -> String {
        for k in keys {
            if let Some(s) = payload.get(*k).and_then(|v| v.as_str()) {
                let t = s.trim();
                if !t.is_empty() { return t.to_string(); }
            }
        }
        String::new()
    };
    let mut username = pick(&["username"]);
    if username.is_empty() { username = "Sigma".to_string(); }
    let vid = pick(&["video_id", "videoId", "id"]);
    let title = pick(&["title"]);
    let artist = pick(&["artist"]);
    let thumb = pick(&["thumbnail", "cover_url", "coverUrl"]);
    let dur = pick(&["duration"]);

    if vid.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "video_id wajib diisi" })));
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let exists: Option<i64> = conn
            .query_row(
                "SELECT id FROM liked_songs WHERE LOWER(username) = LOWER(?1) AND video_id = ?2 LIMIT 1",
                params![username, vid],
                |r| r.get(0),
            )
            .optional()
            .map_err(|e| e.to_string())?;

        if exists.is_some() {
            conn.execute(
                "DELETE FROM liked_songs WHERE LOWER(username) = LOWER(?1) AND video_id = ?2",
                params![username, vid],
            )
            .map_err(|e| e.to_string())?;
            let _ = conn.execute(
                "DELETE FROM likes WHERE LOWER(username) = LOWER(?1) AND video_id = ?2",
                params![username, vid],
            );
            Ok(json!({ "liked": false }))
        } else {
            let now = now_wib_iso();
            conn.execute(
                "INSERT OR IGNORE INTO liked_songs (username, video_id, title, artist, duration, thumbnail, liked_at) \
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
                params![username, vid, title, artist, dur, thumb, now],
            )
            .map_err(|e| e.to_string())?;
            let _ = conn.execute(
                "INSERT OR IGNORE INTO likes (username, video_id, title, artist, thumbnail, duration, created_at) \
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
                params![username, vid, title, artist, thumb, dur, now],
            );
            Ok(json!({ "liked": true }))
        }
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}


#[derive(Deserialize)]
struct CreatePlaylistReq {
    username: Option<String>,
    title: Option<String>,
    name: Option<String>,
}

async fn get_playlists(
    State(state): State<AppState>,
    Query(q): Query<UserQuery>,
) -> impl IntoResponse {
    let username = q.username.unwrap_or_default().trim().to_string();
    let db_path = state.db_path.clone();

    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let mut stmt = conn
            .prepare(
                "SELECT id, COALESCE(title, name), COALESCE(cover_url, '') \
                 FROM playlists WHERE (?1 = '' OR LOWER(username) = LOWER(?1)) ORDER BY id DESC",
            )
            .map_err(|e| e.to_string())?;
        let pls: Vec<(i64, String, String)> = stmt
            .query_map([&username], |r| Ok((r.get(0)?, r.get(1)?, r.get(2)?)))
            .map_err(|e| e.to_string())?
            .flatten()
            .collect();

        let mut list = Vec::new();
        for (pid, title, cover) in pls {
            let count: i64 = conn
                .query_row(
                    "SELECT COUNT(*) FROM playlist_tracks WHERE playlist_id = ?1",
                    [pid],
                    |r| r.get(0),
                )
                .unwrap_or(0);
            let mut cstmt = conn
                .prepare("SELECT COALESCE(thumbnail, '') FROM playlist_tracks WHERE playlist_id = ?1 AND thumbnail != '' LIMIT 4")
                .map_err(|e| e.to_string())?;
            let covers: Vec<String> = cstmt
                .query_map([pid], |r| r.get(0))
                .map_err(|e| e.to_string())?
                .flatten()
                .collect();
            list.push(json!({
                "id": pid,
                "title": title,
                "name": title,
                "cover_url": cover,
                "cover_urls": covers,
                "track_count": count
            }));
        }
        Ok(json!({ "playlists": list }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn create_playlist(
    State(state): State<AppState>,
    Json(payload): Json<CreatePlaylistReq>,
) -> impl IntoResponse {
    let username = payload.username.unwrap_or_else(|| "Sigma".to_string()).trim().to_string();
    let title = payload.title.or(payload.name).unwrap_or_default().trim().to_string();
    if title.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Nama playlist wajib diisi" })));
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        conn.execute(
            "INSERT INTO playlists (username, name, title, source, cover_url, created_at) \
             VALUES (?1, ?2, ?2, 'local', '', ?3)",
            params![username, title, now_wib_iso()],
        )
        .map_err(|e| e.to_string())?;
        let pid = conn.last_insert_rowid();
        Ok(json!({ "id": pid, "title": title, "name": title, "track_count": 0 }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn get_playlist_detail(
    State(state): State<AppState>,
    AxumPath(pid): AxumPath<i64>,
) -> impl IntoResponse {
    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let mut stmt = conn
            .prepare(
                "SELECT video_id, title, artist, COALESCE(album, 'Single'), COALESCE(duration, '--:--'), COALESCE(thumbnail, '') \
                 FROM playlist_tracks WHERE playlist_id = ?1 ORDER BY position ASC, id ASC",
            )
            .map_err(|e| e.to_string())?;
        let tracks: Vec<Value> = stmt
            .query_map([pid], |r| {
                let vid: String = r.get(0)?;
                let thumb: String = r.get(5)?;
                Ok(json!({
                    "id": vid,
                    "video_id": vid,
                    "title": r.get::<_, String>(1)?,
                    "artist": r.get::<_, String>(2)?,
                    "album": r.get::<_, String>(3)?,
                    "duration": r.get::<_, String>(4)?,
                    "thumbnail": thumb,
                    "cover_url": thumb
                }))
            })
            .map_err(|e| e.to_string())?
            .flatten()
            .collect();
        Ok(json!({ "tracks": tracks }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn delete_playlist(
    State(state): State<AppState>,
    AxumPath(pid): AxumPath<i64>,
) -> impl IntoResponse {
    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM playlist_tracks WHERE playlist_id = ?1", [pid])
            .map_err(|e| e.to_string())?;
        conn.execute("DELETE FROM playlists WHERE id = ?1", [pid])
            .map_err(|e| e.to_string())?;
        Ok(json!({ "ok": true }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

#[derive(Deserialize)]
struct PlaylistTrackReq {
    video_id: Option<String>,
    id: Option<String>,
    title: Option<String>,
    artist: Option<String>,
    album: Option<String>,
    duration: Option<String>,
    thumbnail: Option<String>,
    cover_url: Option<String>,
}

async fn add_playlist_track(
    State(state): State<AppState>,
    AxumPath(pid): AxumPath<i64>,
    Json(payload): Json<PlaylistTrackReq>,
) -> impl IntoResponse {
    let vid = payload.video_id.or(payload.id).unwrap_or_default().trim().to_string();
    if vid.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "video_id wajib diisi" })));
    }
    let title = payload.title.unwrap_or_default();
    let artist = payload.artist.unwrap_or_default();
    let album = payload.album.unwrap_or_else(|| "Single".to_string());
    let dur = payload.duration.unwrap_or_else(|| "--:--".to_string());
    let thumb = payload.thumbnail.or(payload.cover_url).unwrap_or_default();

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        conn.execute(
            "INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, album, duration, thumbnail) \
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
            params![pid, vid, title, artist, album, dur, thumb],
        )
        .map_err(|e| e.to_string())?;
        Ok(json!({ "ok": true }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn remove_playlist_track_del(
    State(state): State<AppState>,
    AxumPath((pid, vid)): AxumPath<(i64, String)>,
) -> impl IntoResponse {
    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<Value, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        conn.execute(
            "DELETE FROM playlist_tracks WHERE playlist_id = ?1 AND video_id = ?2",
            params![pid, vid],
        )
        .map_err(|e| e.to_string())?;
        Ok(json!({ "ok": true }))
    })
    .await;

    match res {
        Ok(Ok(data)) => (StatusCode::OK, Json(data)),
        Ok(Err(e)) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e }))),
        Err(e) => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": e.to_string() }))),
    }
}

async fn remove_playlist_track_post(
    State(state): State<AppState>,
    AxumPath(pid): AxumPath<i64>,
    Json(payload): Json<PlaylistTrackReq>,
) -> impl IntoResponse {
    let vid = payload.video_id.or(payload.id).unwrap_or_default().trim().to_string();
    remove_playlist_track_del(State(state), AxumPath((pid, vid))).await
}


#[derive(Deserialize)]
struct LyricsQuery {
    title: Option<String>,
    artist: Option<String>,
    duration: Option<f64>,
}

async fn get_lyrics(
    State(state): State<AppState>,
    Query(q): Query<LyricsQuery>,
) -> impl IntoResponse {
    let title = q.title.unwrap_or_default().trim().to_string();
    let artist = q.artist.unwrap_or_default().trim().to_string();
    let target_dur = q.duration.filter(|d| *d > 0.0);
    let cache_key = match target_dur {
        Some(d) => format!("{}::{}::{}", artist.to_lowercase(), title.to_lowercase(), d.round() as i64),
        None => format!("{}::{}", artist.to_lowercase(), title.to_lowercase()),
    };

    if let Some(hit) = state.lyrics_cache.get(&cache_key) {
        return (StatusCode::OK, Json(hit.value().clone()));
    }

    let search_q = format!("{} {}", title, artist);
    let resp = state
        .http
        .get("https://lrclib.net/api/search")
        .query(&[("q", search_q.as_str())])
        .timeout(Duration::from_secs(6))
        .send()
        .await;

    if let Ok(r) = resp {
        if let Ok(candidates) = r.json::<Vec<Value>>().await {
            let feat_re = Regex::new(r"(?i)\((?:feat\.?|ft\.?|with)\s+([^)]+)\)").unwrap();
            let split_re = Regex::new(r"(?i)[,&]|\band\b|\b(?:feat|ft|featuring)\.?\b").unwrap();

            let mut feat_tokens = Vec::new();
            for cap in feat_re.captures_iter(&title) {
                for part in split_re.split(&cap[1]) {
                    let t = part.trim().to_lowercase();
                    if t.len() >= 2 {
                        feat_tokens.push(t);
                    }
                }
            }

            let mut required: Vec<String> = split_re
                .split(&artist)
                .map(|s| s.trim().to_lowercase())
                .filter(|s| s.len() >= 2)
                .collect();
            for ft in &feat_tokens {
                if !required.contains(ft) {
                    required.push(ft.clone());
                }
            }

            let clean_title = feat_re.replace_all(&title, "").trim().to_lowercase();
            let mut best_score = i64::MIN;
            let mut best_val: Option<Value> = None;

            for item in candidates {
                let synced = item.get("syncedLyrics").and_then(|v| v.as_str()).unwrap_or("");
                let plain = item.get("plainLyrics").and_then(|v| v.as_str()).unwrap_or("");
                if synced.is_empty() && plain.is_empty() {
                    continue;
                }
                let ct = item.get("trackName").and_then(|v| v.as_str()).unwrap_or("").to_lowercase();
                let ca = item.get("artistName").and_then(|v| v.as_str()).unwrap_or("").to_lowercase();
                let blob = format!("{} {}", ct, ca);

                let mut score = 0i64;
                if !clean_title.is_empty() && ct.contains(&clean_title) {
                    score += 40;
                }
                if ct.contains(&title.to_lowercase()) {
                    score += 25;
                }
                for tok in &required {
                    if blob.contains(tok) {
                        score += 35;
                    } else if feat_tokens.contains(tok) {
                        score -= 60;
                    }
                }
                let mut use_synced = synced;
                if let (Some(td), Some(cd)) = (target_dur, item.get("duration").and_then(|v| v.as_f64())) {
                    let diff = (td - cd).abs();
                    if diff <= 5.0 {
                        score += 50;
                    } else if diff <= 15.0 {
                        score += 20;
                    } else if diff > 8.0 {
                        score -= 40;
                        use_synced = "";
                    }
                }
                if !use_synced.is_empty() {
                    score += 15;
                }
                if score > best_score {
                    best_score = score;
                    best_val = Some(json!({ "synced": use_synced, "plain": plain }));
                }
            }

            if let Some(val) = best_val {
                state.lyrics_cache.insert(cache_key, val.clone());
                return (StatusCode::OK, Json(val));
            }
        }
    }

    (StatusCode::OK, Json(json!({ "synced": "", "plain": "" })))
}


async fn extract_media_url(
    cache: &DashMap<String, CachedUrl>,
    video_id: &str,
    format_sel: &str,
) -> Result<String, String> {
    if let Some(entry) = cache.get(video_id) {
        if entry.ts.elapsed() < Duration::from_secs(CACHE_TTL_SECS) {
            return Ok(entry.url.clone());
        }
    }

    let yt_url = format!("https://www.youtube.com/watch?v={video_id}");
    let output = Command::new("yt-dlp")
        .args(["-g", "--no-playlist", "--no-warnings", "--no-check-certificates", "-f", format_sel, &yt_url])
        .output()
        .await
        .map_err(|e| format!("gagal menjalankan yt-dlp: {e}"))?;

    if !output.status.success() {
        let stderr = String::from_utf8_lossy(&output.stderr);
        return Err(format!("yt-dlp error: {}", stderr.trim()));
    }

    let stdout = String::from_utf8_lossy(&output.stdout);
    let url = stdout
        .lines()
        .map(str::trim)
        .find(|l| l.starts_with("http"))
        .ok_or_else(|| "URL stream tidak ditemukan".to_string())?
        .to_string();

    cache.insert(
        video_id.to_string(),
        CachedUrl {
            url: url.clone(),
            ts: Instant::now(),
        },
    );
    Ok(url)
}

async fn proxy_media_response(
    client: &reqwest::Client,
    url: &str,
    req_headers: &HeaderMap,
) -> Response {
    let mut req = client.get(url);
    if let Some(range) = req_headers.get(header::RANGE) {
        req = req.header(header::RANGE, range);
    }

    match req.send().await {
        Ok(resp) => {
            let status = StatusCode::from_u16(resp.status().as_u16()).unwrap_or(StatusCode::OK);
            let mut builder = Response::builder().status(status);
            for h in [
                header::CONTENT_TYPE,
                header::CONTENT_LENGTH,
                header::CONTENT_RANGE,
                header::ACCEPT_RANGES,
            ] {
                if let Some(val) = resp.headers().get(&h) {
                    builder = builder.header(h, val);
                }
            }
            builder
                .body(Body::from_stream(resp.bytes_stream()))
                .unwrap_or_else(|_| (StatusCode::INTERNAL_SERVER_ERROR, "stream error").into_response())
        }
        Err(e) => (
            StatusCode::BAD_GATEWAY,
            Json(json!({ "error": format!("proxy gagal: {e}") })),
        )
            .into_response(),
    }
}

#[derive(Deserialize)]
struct StreamQuery {
    proxy: Option<String>,
}

async fn stream_audio(
    State(state): State<AppState>,
    AxumPath(video_id): AxumPath<String>,
    Query(q): Query<StreamQuery>,
    headers: HeaderMap,
) -> Response {
    let url = match extract_media_url(
        &state.stream_cache,
        video_id.trim(),
        "bestaudio[ext=m4a]/bestaudio[ext=webm]/bestaudio/best",
    )
    .await
    {
        Ok(u) => u,
        Err(e) => return (StatusCode::BAD_GATEWAY, Json(json!({ "error": e }))).into_response(),
    };
    if q.proxy.as_deref() == Some("0") {
        return (StatusCode::FOUND, [(header::LOCATION, url)]).into_response();
    }
    proxy_media_response(&state.http, &url, &headers).await
}

#[derive(Deserialize)]
struct MvQuery {
    video_id: Option<String>,
    id: Option<String>,
    proxy: Option<String>,
}

async fn mv_stream(
    State(state): State<AppState>,
    Query(q): Query<MvQuery>,
    headers: HeaderMap,
) -> Response {
    let id = q.video_id.or(q.id).unwrap_or_default().trim().to_string();
    if id.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "video_id wajib diisi" }))).into_response();
    }
    let url = match extract_media_url(
        &state.mv_cache,
        &id,
        "bestvideo[ext=mp4][vcodec^=avc][height<=720]/bestvideo[ext=mp4][vcodec^=avc][height<=480]/best[ext=mp4][height<=720]/best",
    )
    .await
    {
        Ok(u) => u,
        Err(e) => return (StatusCode::BAD_GATEWAY, Json(json!({ "error": e }))).into_response(),
    };
    if q.proxy.as_deref() == Some("1") {
        return proxy_media_response(&state.http, &url, &headers).await;
    }
    (StatusCode::FOUND, [(header::LOCATION, url)]).into_response()
}

#[derive(Deserialize)]
struct PrewarmBody {
    video_id: Option<String>,
    id: Option<String>,
    video_ids: Option<Vec<String>>,
    include_mv: Option<bool>,
}

async fn prewarm(
    State(state): State<AppState>,
    Json(body): Json<PrewarmBody>,
) -> impl IntoResponse {
    let mut ids: Vec<String> = Vec::new();
    if let Some(v) = body.video_id.or(body.id) {
        let t = v.trim();
        if !t.is_empty() {
            ids.push(t.to_string());
        }
    }
    if let Some(list) = body.video_ids {
        for v in list {
            let t = v.trim();
            if !t.is_empty() && !ids.contains(&t.to_string()) {
                ids.push(t.to_string());
            }
        }
    }
    ids.truncate(5);
    let queued = ids.len();
    let warm_mv = body.include_mv.unwrap_or(true);

    let stream_cache = state.stream_cache.clone();
    let mv_cache = state.mv_cache.clone();
    tokio::spawn(async move {
        for vid in ids {
            let _ = extract_media_url(
                &stream_cache,
                &vid,
                "bestaudio[ext=m4a]/bestaudio[ext=webm]/bestaudio/best",
            )
            .await;
            if warm_mv {
                let _ = extract_media_url(
                    &mv_cache,
                    &vid,
                    "bestvideo[ext=mp4][vcodec^=avc][height<=720]/bestvideo[ext=mp4][vcodec^=avc][height<=480]/best[ext=mp4][height<=720]/best",
                )
                .await;
            }
        }
    });

    Json(json!({ "ok": true, "queued": queued }))
}

async fn health() -> impl IntoResponse {
    Json(json!({ "ok": true, "runtime": "rust-axum" }))
}

#[tokio::main]
async fn main() {
    let db_path = if std::path::Path::new("/var/www/monoplay/backend/monoplay.db").exists() {
        "/var/www/monoplay/backend/monoplay.db".to_string()
    } else {
        "/var/www/monoplay/monoplay.db".to_string()
    };

    let state = AppState {
        db_path,
        http: reqwest::Client::new(),
        lyrics_cache: Arc::new(DashMap::new()),
        stream_cache: Arc::new(DashMap::new()),
        mv_cache: Arc::new(DashMap::new()),
        search_cache: Arc::new(DashMap::new()),
        artist_cache: Arc::new(DashMap::new()),
        home_cache: Arc::new(DashMap::new()),
    };

    let cors = CorsLayer::new()
        .allow_origin(Any)
        .allow_methods(Any)
        .allow_headers(Any);

    let app = Router::new()
        .route("/api/health", get(health))
        .route("/api/user/login", post(user_login))
        .route("/api/auth/email", post(auth_email))
        .route("/api/auth/google", post(auth_google))
        .route("/api/listen", post(log_listen))
        .route("/api/history", get(get_history))
        .route("/api/leaderboard", get(get_leaderboard))
        .route("/api/wrapped", get(get_wrapped))
        .route("/api/wrapped-stats", get(get_wrapped_stats))
        .route("/api/likes", get(get_likes).post(toggle_like))
        .route("/api/playlists", get(get_playlists).post(create_playlist))
        .route("/api/playlists/:pid", get(get_playlist_detail).delete(delete_playlist))
        .route("/api/playlists/:pid/tracks", post(add_playlist_track))
        .route("/api/playlists/:pid/tracks/remove", post(remove_playlist_track_post))
        .route("/api/playlists/:pid/tracks/:vid", delete(remove_playlist_track_del))
        .route("/api/lyrics", get(get_lyrics))
        .route("/api/stream/:video_id", get(stream_audio))
        .route("/api/mv-stream", get(mv_stream))
        .route("/api/prewarm", post(prewarm))
        .route("/api/search", get(search_songs))
        .route("/api/artist", get(get_artist))
        .route("/api/home", get(api_home))
        .route("/api/auth/verify-otp", post(verify_otp))
        .route("/api/playlist/import", post(import_playlist))
        .route("/api/lyrics/translate", post(translate_lyrics))
        .route("/api/track/canvas", get(get_track_canvas))
        .route("/api/track-canvas", get(get_track_canvas))
        .route("/api/profile/media", post(upload_profile_media))
        .layer(cors)
        .with_state(state);

    let listener = tokio::net::TcpListener::bind("127.0.0.1:5057")
        .await
        .expect("gagal bind port 5057");
    println!("sigma-backend (Rust) aktif di http://127.0.0.1:5057");
    axum::serve(listener, app).await.unwrap();
}



#[derive(Deserialize)]
struct SearchQuery {
    q: Option<String>,
}

#[derive(Deserialize)]
struct ArtistQuery {
    name: Option<String>,
}

fn ytmusic_context() -> Value {
    json!({
        "context": {
            "client": {
                "clientName": "WEB_REMIX",
                "clientVersion": "1.20250101.01.00",
                "hl": "id",
                "gl": "ID"
            }
        }
    })
}

fn best_thumb_url(thumbs: &Value, upgrade_to_544: bool) -> String {
    let url = thumbs
        .as_array()
        .and_then(|arr| arr.last())
        .and_then(|t| t.get("url"))
        .and_then(|u| u.as_str())
        .unwrap_or("")
        .to_string();
    if upgrade_to_544 && url.contains("w120-h120") {
        url.replace("w120-h120", "w226-h226")
    } else {
        url
    }
}

fn avatar_thumb_url(thumbs: &Value) -> String {
    if let Some(arr) = thumbs.as_array() {
        for t in arr {
            let w = t.get("width").and_then(|v| v.as_i64()).unwrap_or(0);
            if (200..=600).contains(&w) {
                if let Some(u) = t.get("url").and_then(|v| v.as_str()) {
                    return u.to_string();
                }
            }
        }
        if let Some(u) = arr.first().and_then(|t| t.get("url")).and_then(|v| v.as_str()) {
            return u.replace("w60-h60", "w226-h226").replace("w120-h120", "w226-h226");
        }
    }
    String::new()
}

fn extract_runs_text(node: Option<&Value>) -> String {
    node.and_then(|n| n.get("runs"))
        .and_then(|r| r.as_array())
        .map(|arr| {
            arr.iter()
                .filter_map(|x| x.get("text").and_then(|t| t.as_str()))
                .collect::<Vec<_>>()
                .join("")
        })
        .unwrap_or_default()
}

fn find_music_items(root: &Value) -> Vec<&Value> {
    let mut out = Vec::new();
    let mut stack = vec![root];
    while let Some(cur) = stack.pop() {
        match cur {
            Value::Object(map) => {
                if let Some(item) = map.get("musicResponsiveListItemRenderer") {
                    out.push(item);
                }
                for v in map.values() {
                    if matches!(v, Value::Object(_) | Value::Array(_)) {
                        stack.push(v);
                    }
                }
            }
            Value::Array(arr) => {
                for v in arr.iter().rev() {
                    if matches!(v, Value::Object(_) | Value::Array(_)) {
                        stack.push(v);
                    }
                }
            }
            _ => {}
        }
    }
    out
}

fn parse_track_item(item: &Value, default_artist: &str) -> Option<Value> {
    let video_id = item
        .pointer("/playlistItemData/videoId")
        .or_else(|| item.pointer("/overlay/musicItemThumbnailOverlayRenderer/content/musicPlayButtonRenderer/playNavigationEndpoint/watchEndpoint/videoId"))
        .and_then(|v| v.as_str())
        .filter(|s| !s.is_empty())?;

    let cols = item.get("flexColumns").and_then(|v| v.as_array())?;
    let title = cols
        .first()
        .and_then(|c| c.pointer("/musicResponsiveListItemFlexColumnRenderer/text"))
        .map(|t| extract_runs_text(Some(t)))
        .filter(|s| !s.is_empty())
        .unwrap_or_else(|| "Untitled".to_string());

    let meta_runs = cols
        .get(1)
        .and_then(|c| c.pointer("/musicResponsiveListItemFlexColumnRenderer/text/runs"))
        .and_then(|r| r.as_array());

    let mut artist = String::new();
    let mut album = "Single".to_string();
    let mut duration = "--:--".to_string();

    if let Some(runs) = meta_runs {
        let parts: Vec<String> = runs
            .iter()
            .filter_map(|r| r.get("text").and_then(|t| t.as_str()))
            .map(|s| s.trim().to_string())
            .filter(|s| !s.is_empty() && s != "•" && s != "·")
            .collect();

        for (i, part) in parts.iter().enumerate() {
            if part.contains(':') && part.chars().all(|c| c.is_ascii_digit() || c == ':') {
                duration = part.clone();
                continue;
            }
            if part.eq_ignore_ascii_case("song")
                || part.eq_ignore_ascii_case("lagu")
                || part.eq_ignore_ascii_case("video")
            {
                continue;
            }
            if artist.is_empty() {
                artist = part.clone();
            } else if i + 1 <= parts.len() && album == "Single" && !part.to_lowercase().contains("tayang") && !part.to_lowercase().contains("views") && !part.to_lowercase().contains("plays") {
                album = part.clone();
            }
        }
    }

    if artist.is_empty() {
        artist = if default_artist.is_empty() {
            "Unknown Artist".to_string()
        } else {
            default_artist.to_string()
        };
    }

    let thumb_raw = item
        .pointer("/thumbnail/musicThumbnailRenderer/thumbnail/thumbnails")
        .unwrap_or(&Value::Null);
    let mut thumb = best_thumb_url(thumb_raw, true);
    if thumb.is_empty() {
        thumb = format!("https://i.ytimg.com/vi/{}/hqdefault.jpg", video_id);
    }

    Some(json!({
        "videoId": video_id,
        "title": title,
        "artist": artist,
        "album": album,
        "duration": duration,
        "thumbnail": thumb
    }))
}

async fn ytmusic_search_raw(state: &AppState, query: &str, params: &str) -> Result<Value, String> {
    let mut body = ytmusic_context();
    body["query"] = Value::String(query.to_string());
    body["params"] = Value::String(params.to_string());

    let resp = state
        .http
        .post("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
        .header("Origin", "https://music.youtube.com")
        .json(&body)
        .timeout(Duration::from_secs(8))
        .send()
        .await
        .map_err(|e| e.to_string())?;

    resp.json::<Value>().await.map_err(|e| e.to_string())
}

async fn search_songs(
    State(state): State<AppState>,
    Query(q): Query<SearchQuery>,
) -> impl IntoResponse {
    let query = q.q.unwrap_or_default().trim().to_string();
    if query.is_empty() {
        return (StatusCode::OK, Json(json!({ "results": [] })));
    }

    let key = query.to_lowercase();
    if let Some(hit) = state.search_cache.get(&key) {
        if hit.0.elapsed() < Duration::from_secs(600) {
            return (StatusCode::OK, Json(hit.1.clone()));
        }
    }

    let songs_params = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";
    let videos_params = "EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D";

    let mut tracks = Vec::new();
    let mut seen = HashSet::new();

    if let Ok(data) = ytmusic_search_raw(&state, &query, songs_params).await {
        for item in find_music_items(&data) {
            if let Some(t) = parse_track_item(item, "") {
                let vid = t["videoId"].as_str().unwrap_or("").to_string();
                if seen.insert(vid) {
                    tracks.push(t);
                    if tracks.len() >= 20 {
                        break;
                    }
                }
            }
        }
    }

    if tracks.is_empty() {
        if let Ok(data) = ytmusic_search_raw(&state, &query, videos_params).await {
            for item in find_music_items(&data) {
                if let Some(t) = parse_track_item(item, "") {
                    let vid = t["videoId"].as_str().unwrap_or("").to_string();
                    if seen.insert(vid) {
                        tracks.push(t);
                        if tracks.len() >= 20 {
                            break;
                        }
                    }
                }
            }
        }
    }

    let payload = json!({ "results": tracks });
    if !tracks.is_empty() {
        state
            .search_cache
            .insert(key, (std::time::Instant::now(), payload.clone()));
    }
    (StatusCode::OK, Json(payload))
}

async fn get_artist(
    State(state): State<AppState>,
    Query(q): Query<ArtistQuery>,
) -> impl IntoResponse {
    let name = q.name.unwrap_or_default().trim().to_string();
    if name.is_empty() {
        return (
            StatusCode::OK,
            Json(json!({ "name": "", "avatar": "", "description": "", "topSongs": [] })),
        );
    }

    let key = name.to_lowercase();
    if let Some(hit) = state.artist_cache.get(&key) {
        if hit.0.elapsed() < Duration::from_secs(1800) {
            return (StatusCode::OK, Json(hit.1.clone()));
        }
    }

    let artists_params = "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D";
    let mut artist_title = name.clone();
    let mut avatar_url = String::new();
    let mut description = String::new();
    let mut top_songs = Vec::new();
    let mut browse_id = String::new();

    if let Ok(sdata) = ytmusic_search_raw(&state, &name, artists_params).await {
        for item in find_music_items(&sdata) {
            if let Some(bid) = item
                .pointer("/navigationEndpoint/browseEndpoint/browseId")
                .and_then(|v| v.as_str())
            {
                browse_id = bid.to_string();
                let thumbs = item
                    .pointer("/thumbnail/musicThumbnailRenderer/thumbnail/thumbnails")
                    .unwrap_or(&Value::Null);
                avatar_url = avatar_thumb_url(thumbs);
                if let Some(cols) = item.get("flexColumns").and_then(|v| v.as_array()) {
                    let t = cols
                        .first()
                        .and_then(|c| c.pointer("/musicResponsiveListItemFlexColumnRenderer/text"))
                        .map(|n| extract_runs_text(Some(n)))
                        .unwrap_or_default();
                    if !t.is_empty() {
                        artist_title = t;
                    }
                }
                break;
            }
        }
    }

    if !browse_id.is_empty() {
        let mut body = ytmusic_context();
        body["browseId"] = Value::String(browse_id);
        if let Ok(resp) = state
            .http
            .post("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .header("Origin", "https://music.youtube.com")
            .json(&body)
            .timeout(Duration::from_secs(8))
            .send()
            .await
        {
            if let Ok(bdata) = resp.json::<Value>().await {
                if avatar_url.is_empty() {
                    let thumbs = bdata
                        .pointer("/header/musicImmersiveHeaderRenderer/thumbnail/musicThumbnailRenderer/thumbnail/thumbnails")
                        .unwrap_or(&Value::Null);
                    avatar_url = avatar_thumb_url(thumbs);
                }
                let desc_node = bdata.pointer("/header/musicImmersiveHeaderRenderer/description");
                description = extract_runs_text(desc_node);

                let mut seen = HashSet::new();
                for item in find_music_items(&bdata) {
                    if let Some(t) = parse_track_item(item, &artist_title) {
                        let vid = t["videoId"].as_str().unwrap_or("").to_string();
                        if seen.insert(vid) {
                            top_songs.push(t);
                            if top_songs.len() >= 25 {
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    if top_songs.len() < 15 {
        let mut seen: HashSet<String> = top_songs
            .iter()
            .filter_map(|t| t["videoId"].as_str().map(|s| s.to_string()))
            .collect();
        let songs_params = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";
        let q_artist = artist_title.clone();
        if let Ok(sdata) = ytmusic_search_raw(&state, &q_artist, songs_params).await {
            for item in find_music_items(&sdata) {
                if let Some(t) = parse_track_item(item, &artist_title) {
                    let vid = t["videoId"].as_str().unwrap_or("").to_string();
                    if !vid.is_empty() && seen.insert(vid) {
                        top_songs.push(t);
                        if top_songs.len() >= 25 {
                            break;
                        }
                    }
                }
            }
        }
    }

    let payload = json!({
        "name": artist_title,
        "avatar": avatar_url,
        "description": description,
        "topSongs": top_songs
    });

    if !top_songs.is_empty() {
        state
            .artist_cache
            .insert(key, (std::time::Instant::now(), payload.clone()));
    }
    (StatusCode::OK, Json(payload))
}



#[derive(Deserialize)]
struct HomeQuery {
    mood: Option<String>,
    refresh: Option<String>,
}

fn simple_shuffle<T>(items: &mut [T], mut seed: u64) {
    if items.len() <= 1 {
        return;
    }
    for i in (1..items.len()).rev() {
        seed = seed.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
        let j = (seed as usize) % (i + 1);
        items.swap(i, j);
    }
}

async fn api_home(
    State(state): State<AppState>,
    Query(q): Query<HomeQuery>,
) -> impl IntoResponse {
    let mut mood = q.mood.unwrap_or_else(|| "all".to_string()).trim().to_lowercase();
    if mood == "hip-hop" {
        mood = "hiphop".to_string();
    }
    if mood.is_empty() {
        mood = "all".to_string();
    }
    let force_refresh = q.refresh.as_deref() == Some("1");

    if !force_refresh {
        if let Some(hit) = state.home_cache.get(&mood) {
            if hit.0.elapsed() < Duration::from_secs(600) {
                return (StatusCode::OK, Json(hit.1.clone()));
            }
        }
    }

    let pool: Vec<&str> = match mood.as_str() {
        "pop" => vec!["Clairo", "Rex Orange County", "Cigarettes After Sex", "Tame Impala", "Men I Trust", "NIKI", "Fujii Kaze"],
        "jazz" => vec!["Laufey", "Bill Evans", "Chet Baker", "Robert Glasper", "Ryo Fukui", "Norah Jones"],
        "rnb" => vec!["Frank Ocean", "Daniel Caesar", "SZA", "Steve Lacy", "Khalid", "DEAN", "Giveon"],
        "hiphop" => vec!["Kendrick Lamar", "Nujabes", "J. Cole", "Tyler The Creator", "Joji", "A$AP Rocky"],
        "rock" => vec!["Arctic Monkeys", "Radiohead", "The Strokes", "King Gnu", "ONE OK ROCK", "Muse", "Green Day"],
        "anime" => vec!["YOASOBI", "Kenshi Yonezu", "Eve", "Ado", "Aimer", "RADWIMPS", "LiSA", "Linked Horizon"],
        "classical" => vec!["Chopin nocturne", "Vivaldi four seasons", "Beethoven sonata", "Mozart requiem", "Joe Hisaishi", "Ryuichi Sakamoto"],
        _ => vec![
            "YOASOBI", "Kenshi Yonezu", "Clairo", "Arctic Monkeys", "Frank Ocean",
            "Laufey", "Tame Impala", "Nujabes", "RADWIMPS", "Fujii Kaze",
            "Daniel Caesar", "Radiohead", "Joe Hisaishi", "Cigarettes After Sex",
        ],
    };

    let mut seed = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_nanos() as u64)
        .unwrap_or(42);
    let mut picked = pool.clone();
    simple_shuffle(&mut picked, seed);

    let q1 = picked.first().copied().unwrap_or("pop hits");
    let q2 = picked.get(1).copied().unwrap_or(q1);
    let q_trend = picked.get(2).copied().unwrap_or(q1);

    let songs_params = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";
    let (r1, r2, rt) = tokio::join!(
        ytmusic_search_raw(&state, q1, songs_params),
        ytmusic_search_raw(&state, q2, songs_params),
        ytmusic_search_raw(&state, q_trend, songs_params),
    );

    let spam_words = [
        "top 10", "top 20", "top 50", "top 100", "top hits", "top songs",
        "top chart", "best english", "music 202", "hits 202", "viral 202",
        "full album", "nonstop", "compilation", "megamix", "1 hour", "2 hour",
        "playlist", "billboard", "chart", "mix 202",
        "ai cover", "ai music", "ai song", "ai version", "ai voice",
        "ai generated", "ai remix", "suno", "udio", "made with ai",
        "(ai)", "[ai]", "cover ai", "lagu ai",
        "english version", "eng version", "eng ver", "fan made",
        "fanmade", "parody", "fandub", "cover", "karaoke",
        "slowed", "sped up", "nightcore", "8d audio", "instrumental",
    ];

    let normalize = |datasets: Vec<Result<Value, String>>| -> Vec<Value> {
        let mut out = Vec::new();
        let mut seen = HashSet::new();
        for res in datasets {
            if let Ok(data) = res {
                for item in find_music_items(&data) {
                    if let Some(mut t) = parse_track_item(item, "") {
                        let vid = t["videoId"].as_str().unwrap_or("").to_string();
                        let title = t["title"].as_str().unwrap_or("").to_string();
                        if vid.is_empty() || title.is_empty() || !seen.insert(vid.clone()) {
                            continue;
                        }
                        let artist_low = t["artist"].as_str().unwrap_or("").to_lowercase();
                        let low = title.to_lowercase();
                        if spam_words.iter().any(|w| low.contains(w) || artist_low.contains(w)) {
                            continue;
                        }
                        t["id"] = Value::String(vid);
                        out.push(t);
                    }
                }
            }
        }
        out
    };

    let mut mix_tracks = normalize(vec![r1, r2]);
    seed = seed.wrapping_add(1337);
    simple_shuffle(&mut mix_tracks, seed);
    mix_tracks.truncate(12);

    let mut trending_tracks = normalize(vec![rt]);
    seed = seed.wrapping_add(7331);
    simple_shuffle(&mut trending_tracks, seed);
    trending_tracks.truncate(12);

    let payload = json!({
        "mood": mood,
        "mix": mix_tracks,
        "trending": trending_tracks
    });

    if !mix_tracks.is_empty() || !trending_tracks.is_empty() {
        state
            .home_cache
            .insert(mood, (std::time::Instant::now(), payload.clone()));
    }
    (StatusCode::OK, Json(payload))
}



fn fetch_user_json(conn: &rusqlite::Connection, user_id: i64) -> Option<Value> {
    conn.query_row(
        "SELECT id, COALESCE(username, ''), COALESCE(email, ''), COALESCE(avatar_url, ''), COALESCE(banner_url, ''), COALESCE(is_verified, 0) FROM users WHERE id = ?1",
        [user_id],
        |r| {
            Ok(json!({
                "id": r.get::<_, i64>(0)?,
                "username": r.get::<_, String>(1)?,
                "email": r.get::<_, String>(2)?,
                "avatar_url": r.get::<_, String>(3)?,
                "banner_url": r.get::<_, String>(4)?,
                "is_verified": r.get::<_, i64>(5)? == 1
            }))
        },
    ).ok()
}

#[derive(Deserialize)]
struct VerifyOtpReq {
    email: Option<String>,
    otp: Option<String>,
}

async fn verify_otp(
    State(state): State<AppState>,
    Json(payload): Json<VerifyOtpReq>,
) -> impl IntoResponse {
    let email = payload.email.unwrap_or_default().trim().to_lowercase();
    let otp = payload.otp.unwrap_or_default().trim().to_string();
    if email.is_empty() || otp.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Email dan kode OTP wajib diisi." })));
    }

    let db_path = state.db_path.clone();
    let res = tokio::task::spawn_blocking(move || -> Result<(StatusCode, Value), String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let row = conn.query_row(
            "SELECT id, COALESCE(otp_code, ''), COALESCE(otp_expires_at, '') FROM users WHERE LOWER(email) = ?1",
            [&email],
            |r| Ok((r.get::<_, i64>(0)?, r.get::<_, String>(1)?, r.get::<_, String>(2)?)),
        );
        let (uid, db_otp, exp) = match row {
            Ok(v) => v,
            Err(_) => return Ok((StatusCode::NOT_FOUND, json!({ "error": "Akun tidak ditemukan." }))),
        };
        if db_otp.is_empty() || db_otp != otp {
            return Ok((StatusCode::UNAUTHORIZED, json!({ "error": "Kode OTP salah." })));
        }
        if !exp.is_empty() {
            if let Ok(dt) = chrono::DateTime::parse_from_rfc3339(&exp) {
                if Utc::now() > dt.with_timezone(&Utc) {
                    return Ok((StatusCode::UNAUTHORIZED, json!({ "error": "Kode OTP sudah kedaluwarsa. Silakan daftar/kirim ulang." })));
                }
            }
        }
        conn.execute(
            "UPDATE users SET is_verified = 1, otp_code = NULL, otp_expires_at = NULL WHERE id = ?1",
            [uid],
        ).map_err(|e| e.to_string())?;
        let user = fetch_user_json(&conn, uid).unwrap_or_else(|| json!({ "id": uid }));
        Ok((StatusCode::OK, json!({ "user": user, "message": "Verifikasi berhasil!" })))
    }).await;

    match res {
        Ok(Ok((code, val))) => (code, Json(val)),
        _ => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": "Gagal memverifikasi OTP." }))),
    }
}

#[derive(Deserialize)]
struct ImportPlaylistReq {
    username: Option<String>,
    url: Option<String>,
}

async fn import_playlist(
    State(state): State<AppState>,
    Json(payload): Json<ImportPlaylistReq>,
) -> impl IntoResponse {
    let username = payload.username.unwrap_or_default().trim().to_string();
    let url = payload.url.unwrap_or_default().trim().to_string();
    if username.is_empty() || url.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Username dan URL wajib diisi." })));
    }

    let sp_re = Regex::new(r"open\.spotify\.com/(?:intl-[a-z]+/)?playlist/([a-zA-Z0-9]+)").unwrap();
    let yt_re = Regex::new(r"list=([a-zA-Z0-9_-]+)").unwrap();

    let mut pl_title = "Imported Playlist".to_string();
    let mut tracks_to_save: Vec<(String, String, String, String, String)> = Vec::new();

    if let Some(cap) = sp_re.captures(&url) {
        let sp_id = &cap[1];
        let embed_url = format!("https://open.spotify.com/embed/playlist/{}", sp_id);
        let html = match state.http.get(&embed_url)
            .header("User-Agent", "Mozilla/5.0")
            .timeout(Duration::from_secs(10))
            .send().await
        {
            Ok(r) => r.text().await.unwrap_or_default(),
            Err(e) => return (StatusCode::BAD_REQUEST, Json(json!({ "error": format!("Gagal mengambil Spotify: {}", e) }))),
        };
        if let Some(tc) = Regex::new(r#""name"\s*:\s*"([^"]+)""#).unwrap().captures(&html) {
            pl_title = tc[1].to_string();
        }
        let pair_re = Regex::new(r#""title"\s*:\s*"([^"]+)"\s*,\s*"subtitle"\s*:\s*"([^"]+)""#).unwrap();
        let pairs: Vec<(String, String)> = pair_re.captures_iter(&html)
            .take(25)
            .map(|c| (c[1].replace("\\u00a0", " "), c[2].replace("\\u00a0", " ")))
            .collect();
        if pairs.is_empty() {
            return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Playlist Spotify bersifat privat atau tidak ditemukan." })));
        }
        let songs_params = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D";
        for (t_name, a_name) in pairs {
            if let Ok(data) = ytmusic_search_raw(&state, &format!("{} {}", t_name, a_name), songs_params).await {
                if let Some(item) = find_music_items(&data).into_iter().next() {
                    if let Some(tr) = parse_track_item(item, &a_name) {
                        tracks_to_save.push((
                            tr["videoId"].as_str().unwrap_or("").to_string(),
                            tr["title"].as_str().unwrap_or(&t_name).to_string(),
                            a_name,
                            tr["thumbnail"].as_str().unwrap_or("").to_string(),
                            tr["duration"].as_str().unwrap_or("3:30").to_string(),
                        ));
                    }
                }
            }
        }
    } else if let Some(cap) = yt_re.captures(&url) {
        let list_id = &cap[1];
        let browse_id = if list_id.starts_with("VL") { list_id.to_string() } else { format!("VL{}", list_id) };
        let mut body = ytmusic_context();
        body["browseId"] = Value::String(browse_id);
        let resp = state.http
            .post("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36")
            .header("Origin", "https://music.youtube.com")
            .json(&body)
            .timeout(Duration::from_secs(10))
            .send().await;
        if let Ok(r) = resp {
            if let Ok(bdata) = r.json::<Value>().await {
                let ht = extract_runs_text(bdata.pointer("/header/musicDetailHeaderRenderer/title"))
                    .trim().to_string();
                if !ht.is_empty() {
                    pl_title = ht;
                }
                for item in find_music_items(&bdata).into_iter().take(50) {
                    if let Some(tr) = parse_track_item(item, "") {
                        tracks_to_save.push((
                            tr["videoId"].as_str().unwrap_or("").to_string(),
                            tr["title"].as_str().unwrap_or("").to_string(),
                            tr["artist"].as_str().unwrap_or("Unknown").to_string(),
                            tr["thumbnail"].as_str().unwrap_or("").to_string(),
                            tr["duration"].as_str().unwrap_or("").to_string(),
                        ));
                    }
                }
            }
        }
    } else {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Gunakan link playlist Spotify atau YouTube Music (list=...)." })));
    }

    let db_path = state.db_path.clone();
    let now = wib_now().to_rfc3339();
    let pl_title_db = pl_title.clone();
    let count = tokio::task::spawn_blocking(move || -> Result<usize, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        conn.execute(
            "INSERT INTO playlists (username, name, created_at) VALUES (?1, ?2, ?3)",
            rusqlite::params![username, pl_title_db, now],
        ).map_err(|e| e.to_string())?;
        let pid = conn.last_insert_rowid();
        let mut c = 0usize;
        for (vid, title, artist, thumb, dur) in tracks_to_save {
            if vid.is_empty() { continue; }
            let _ = conn.execute(
                "INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, thumbnail, duration) VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
                rusqlite::params![pid, vid, title, artist, thumb, dur],
            );
            c += 1;
        }
        Ok(c)
    }).await;

    match count {
        Ok(Ok(c)) => (StatusCode::OK, Json(json!({ "title": pl_title, "count": c }))),
        _ => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": "Gagal menyimpan playlist ke database." }))),
    }
}

#[derive(Deserialize)]
struct TranslateReq {
    lines: Option<Vec<String>>,
    target: Option<String>,
    #[serde(rename = "videoId")]
    video_id: Option<String>,
    id: Option<String>,
}

fn detect_sl(text: &str) -> &'static str {
    for c in text.chars() {
        let u = c as u32;
        if (0x3040..=0x30FF).contains(&u) { return "ja"; }
        if (0xAC00..=0xD7AF).contains(&u) || (0x1100..=0x11FF).contains(&u) { return "ko"; }
        if (0x4E00..=0x9FFF).contains(&u) { return "zh-CN"; }
    }
    "en"
}

async fn translate_lyrics(
    State(state): State<AppState>,
    Json(payload): Json<TranslateReq>,
) -> impl IntoResponse {
    let lines = payload.lines.unwrap_or_default();
    if lines.is_empty() {
        return (StatusCode::OK, Json(json!({ "translations": [], "romanizations": [] })));
    }
    let target = payload.target.unwrap_or_else(|| "id".to_string()).trim().to_string();
    let video_id = payload.video_id.or(payload.id).unwrap_or_default().trim().to_string();
    let clean_lines: Vec<String> = lines.into_iter().map(|l| l.trim().to_string()).collect();

    if !video_id.is_empty() && target == "id" {
        let db_path = state.db_path.clone();
        let vid = video_id.clone();
        let line_count = clean_lines.len();
        if let Ok(Some(mut cached)) = tokio::task::spawn_blocking(move || {
            let conn = open_db(&db_path).ok()?;
            let s: String = conn.query_row(
                "SELECT translated_id_json FROM lyrics_cache WHERE cache_key = ?1",
                [&vid],
                |r| r.get(0),
            ).ok()?;
            let v: Value = serde_json::from_str(&s).ok()?;
            let len = v.get("translations").and_then(|t| t.as_array()).map(|a| a.len()).unwrap_or(0);
            if len == line_count { Some(v) } else { None }
        }).await {
            cached["cached"] = Value::Bool(true);
            return (StatusCode::OK, Json(cached));
        }
    }

    let mut translations = clean_lines.clone();
    let romanizations = vec!["".to_string(); clean_lines.len()];

    let mut i = 0;
    while i < clean_lines.len() {
        if clean_lines[i].is_empty() {
            i += 1;
            continue;
        }
        let sl = detect_sl(&clean_lines[i]);
        let mut batch_idx = Vec::new();
        let mut batch_text = String::new();
        while i < clean_lines.len() && !clean_lines[i].is_empty() && detect_sl(&clean_lines[i]) == sl {
            let next_len = batch_text.len() + clean_lines[i].len() + 3;
            if !batch_idx.is_empty() && next_len > 380 {
                break;
            }
            if !batch_text.is_empty() {
                batch_text.push_str("\n");
            }
            batch_text.push_str(&clean_lines[i]);
            batch_idx.push(i);
            i += 1;
        }

        let langpair = format!("{}|{}", sl, target);
        if let Ok(resp) = state.http
            .get("https://api.mymemory.translated.net/get")
            .query(&[("q", batch_text.as_str()), ("langpair", langpair.as_str())])
            .timeout(Duration::from_secs(6))
            .send().await
        {
            if let Ok(j) = resp.json::<Value>().await {
                if let Some(tr) = j.pointer("/responseData/translatedText").and_then(|v| v.as_str()) {
                    let parts: Vec<&str> = tr.split('\n').collect();
                    if parts.len() == batch_idx.len() {
                        for (idx, part) in batch_idx.iter().zip(parts.iter()) {
                            translations[*idx] = part.trim().to_string();
                        }
                    }
                }
            }
        }
    }

    let result = json!({
        "translations": translations,
        "romanizations": romanizations
    });

    if !video_id.is_empty() && target == "id" {
        let db_path = state.db_path.clone();
        let res_str = result.to_string();
        let _ = tokio::task::spawn_blocking(move || {
            if let Ok(conn) = open_db(&db_path) {
                let _ = conn.execute(
                    "INSERT INTO lyrics_cache (cache_key, translated_id_json) VALUES (?1, ?2) ON CONFLICT(cache_key) DO UPDATE SET translated_id_json = excluded.translated_id_json",
                    rusqlite::params![video_id, res_str],
                );
            }
        }).await;
    }

    (StatusCode::OK, Json(result))
}

#[derive(Deserialize)]
struct CanvasQuery {
    title: Option<String>,
    artist: Option<String>,
    #[serde(rename = "videoId")]
    video_id: Option<String>,
}

async fn get_track_canvas(
    State(state): State<AppState>,
    Query(q): Query<CanvasQuery>,
) -> impl IntoResponse {
    let title = q.title.unwrap_or_default().trim().to_string();
    let artist = q.artist.unwrap_or_default().trim().to_string();
    let video_id = q.video_id.unwrap_or_default().trim().to_string();

    let primary_artist = artist
        .split(',')
        .map(|s| s.trim())
        .find(|s| !s.is_empty() && !s.eq_ignore_ascii_case("unknown artist"))
        .unwrap_or("")
        .to_string();

    let mut artists_out = Vec::new();
    let mut mv_video_id = String::new();
    let mut mv_title = String::new();

    if !primary_artist.is_empty() {
        let artists_params = "EgWKAQIgAWoKEAkQBRAKEAMQBA%3D%3D";
        let mut thumb = String::new();
        let mut browse_id = String::new();
        if let Ok(sdata) = ytmusic_search_raw(&state, &primary_artist, artists_params).await {
            if let Some(item) = find_music_items(&sdata).into_iter().next() {
                browse_id = item.pointer("/navigationEndpoint/browseEndpoint/browseId")
                    .and_then(|v| v.as_str()).unwrap_or("").to_string();
                let thumbs = item.pointer("/thumbnail/musicThumbnailRenderer/thumbnail/thumbnails").unwrap_or(&Value::Null);
                thumb = avatar_thumb_url(thumbs).replace("w60-h60", "w226-h226");
            }
        }
        artists_out.push(json!({
            "name": primary_artist,
            "browseId": browse_id,
            "thumbnail": thumb,
            "subscribers": "",
            "description": format!("Dengarkan lagu-lagu populer dan rilisan terbaru dari {} di Σ-Music.", primary_artist)
        }));
    }

    if !title.is_empty() {
        let videos_params = "EgWKAQIQAWoKEAkQBRAKEAMQBA%3D%3D";
        let sq = format!("{} {} official music video", title, primary_artist);
        if let Ok(vdata) = ytmusic_search_raw(&state, &sq, videos_params).await {
            for item in find_music_items(&vdata) {
                if let Some(tr) = parse_track_item(item, &primary_artist) {
                    let vid = tr["videoId"].as_str().unwrap_or("");
                    if !vid.is_empty() && vid != video_id {
                        mv_video_id = vid.to_string();
                        mv_title = tr["title"].as_str().unwrap_or("").to_string();
                        break;
                    }
                }
            }
        }
    }

    (StatusCode::OK, Json(json!({
        "artists": artists_out,
        "mvVideoId": mv_video_id,
        "mvTitle": mv_title
    })))
}

async fn upload_profile_media(
    State(state): State<AppState>,
    mut multipart: axum::extract::Multipart,
) -> impl IntoResponse {
    let mut username = String::new();
    let mut kind = "avatar".to_string();
    let mut orig_name = String::new();
    let mut file_bytes: Vec<u8> = Vec::new();

    while let Ok(Some(field)) = multipart.next_field().await {
        let name = field.name().unwrap_or("").to_string();
        if name == "username" {
            username = field.text().await.unwrap_or_default().trim().to_string();
        } else if name == "type" {
            kind = field.text().await.unwrap_or_else(|_| "avatar".to_string()).trim().to_lowercase();
        } else if name == "file" {
            orig_name = field.file_name().unwrap_or("img.jpg").to_string();
            if let Ok(data) = field.bytes().await {
                file_bytes = data.to_vec();
            }
        }
    }

    if kind != "avatar" && kind != "banner" {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Tipe media harus avatar atau banner." })));
    }
    if username.is_empty() || file_bytes.is_empty() {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Username dan file wajib diisi." })));
    }

    let ext = std::path::Path::new(&orig_name)
        .extension()
        .and_then(|s| s.to_str())
        .map(|s| format!(".{}", s.to_lowercase()))
        .unwrap_or_else(|| ".jpg".to_string());

    let allowed = if kind == "banner" {
        vec![".jpg", ".jpeg", ".png", ".webp", ".mp4", ".webm", ".mov"]
    } else {
        vec![".jpg", ".jpeg", ".png", ".webp"]
    };
    if !allowed.contains(&ext.as_str()) {
        return (StatusCode::BAD_REQUEST, Json(json!({ "error": "Format file tidak didukung." })));
    }

    let safe_user: String = username.chars().filter(|c| c.is_ascii_alphanumeric() || *c == '_' || *c == '-').collect::<String>().to_lowercase();
    let safe_user = if safe_user.is_empty() { "user".to_string() } else { safe_user };
    let ts = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH).map(|d| d.as_secs()).unwrap_or(0);
    let fname = format!("{}_{}_{}{}", safe_user, kind, ts, ext);
    let upload_dir = std::path::Path::new(&state.db_path)
        .parent()
        .unwrap_or_else(|| std::path::Path::new("."))
        .join("uploads");
    let _ = tokio::fs::create_dir_all(&upload_dir).await;
    let save_path = upload_dir.join(&fname);
    if tokio::fs::write(&save_path, &file_bytes).await.is_err() {
        return (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": "Gagal menyimpan file." })));
    }
    let media_url = format!("/uploads/{}", fname);
    let col = if kind == "avatar" { "avatar_url" } else { "banner_url" };
    let db_path = state.db_path.clone();
    let media_url_db = media_url.clone();

    let res = tokio::task::spawn_blocking(move || -> Result<Option<Value>, String> {
        let conn = open_db(&db_path).map_err(|e| e.to_string())?;
        let uid: i64 = match conn.query_row("SELECT id FROM users WHERE LOWER(username) = LOWER(?1)", [&username], |r| r.get(0)) {
            Ok(id) => id,
            Err(_) => return Ok(None),
        };
        conn.execute(&format!("UPDATE users SET {} = ?1 WHERE id = ?2", col), rusqlite::params![media_url_db, uid]).map_err(|e| e.to_string())?;
        Ok(fetch_user_json(&conn, uid))
    }).await;

    match res {
        Ok(Ok(Some(user))) => (StatusCode::OK, Json(json!({ "url": media_url, "type": kind, "user": user }))),
        Ok(Ok(None)) => (StatusCode::NOT_FOUND, Json(json!({ "error": "User tidak ditemukan." }))),
        _ => (StatusCode::INTERNAL_SERVER_ERROR, Json(json!({ "error": "Gagal update profil." }))),
    }
}


async fn serve_upload(
    State(state): State<AppState>,
    axum::extract::Path(fname): axum::extract::Path<String>,
) -> impl IntoResponse {
    if fname.contains("..") || fname.contains('/') || fname.contains('\\') {
        return (StatusCode::BAD_REQUEST, [(axum::http::header::CONTENT_TYPE, "text/plain")], Vec::new());
    }
    let path = std::path::Path::new(&state.db_path)
        .parent()
        .unwrap_or_else(|| std::path::Path::new("."))
        .join("uploads")
        .join(&fname);
    match tokio::fs::read(&path).await {
        Ok(bytes) => {
            let ct = if fname.ends_with(".mp4") {
                "video/mp4"
            } else if fname.ends_with(".webm") {
                "video/webm"
            } else if fname.ends_with(".png") {
                "image/png"
            } else if fname.ends_with(".webp") {
                "image/webp"
            } else {
                "image/jpeg"
            };
            (StatusCode::OK, [(axum::http::header::CONTENT_TYPE, ct)], bytes)
        }
        Err(_) => (StatusCode::NOT_FOUND, [(axum::http::header::CONTENT_TYPE, "text/plain")], Vec::new()),
    }
}
