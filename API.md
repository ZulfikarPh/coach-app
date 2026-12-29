# API Contract — Personal Multi-Sport Coach App

Base URL:
- Android Emulator: `http://10.0.2.2:8000/api`
- HP Fisik (Wi-Fi lokal): `http://<IP-LAPTOP>:8000/api`
- Auth: Laravel Sanctum (`Authorization: Bearer <token>`) untuk semua endpoint kecuali `POST /login`.
- Header wajib: `Accept: application/json`.
- Format tanggal: ISO-8601 (`YYYY-MM-DD` atau `YYYY-MM-DDTHH:MM:SSZ`).

---

## 1. POST `/login`
Request (`application/json`):
```json
{
  "email": "zulfikar@coach.local",
  "password": "password",
  "device_name": "infinix-note-50-pro"
}
```
Response `200`:
```json
{
  "token": "1|xxxx",
  "user": {
    "id": 1,
    "name": "Zulfikar",
    "email": "zulfikar@coach.local"
  }
}
```

## 2. POST `/logout`
Auth: `Bearer <token>`  
Response `200`:
```json
{
  "message": "Logged out successfully."
}
```

## 3. GET `/user`
Auth: `Bearer <token>`  
Response `200`:
```json
{
  "id": 1,
  "name": "Zulfikar",
  "email": "zulfikar@coach.local"
}
```

## 4. GET `/dashboard`
Auth: `Bearer <token>`  
Response `200`:
```json
{
  "active_goal": {
    "id": 1,
    "title": "Argo Lasem",
    "sport_type": "trail_run",
    "event_date": "2027-02-28",
    "priority": "high"
  },
  "stats_7d": {
    "total_distance_km": 15.11,
    "run_count": 2,
    "avg_hr": 148,
    "max_hr_cap_zone2": 139
  },
  "latest_checkin": {
    "checkin_date": "2026-12-27",
    "doms_score": 4,
    "stairs_pain": 3,
    "sleep_hours": 7.0,
    "energy_score": 8
  },
  "upcoming_sessions": [
    {
      "id": 1,
      "scheduled_date": "2026-12-29",
      "sport_type": "run",
      "title": "Easy Run Zone 2",
      "target_distance_km": 4.0,
      "target_duration_min": 32,
      "target_hr_max": 139,
      "status": "scheduled",
      "coach_note": "Tukar dari Hill Repeats untuk recovery menjelang 20,27 km."
    }
  ],
  "gears": [
    {
      "id": 1,
      "name": "Adidas Adizero Evo SL cuki",
      "type": "shoes",
      "total_distance_km": 48.01
    },
    {
      "id": 2,
      "name": "Zevma Rausta Speed",
      "type": "shoes",
      "total_distance_km": 83.62
    }
  ]
}
```

## 5. POST `/activities/import`
Auth: `Bearer <token>`  
Content-Type: `multipart/form-data`

Fields:
- `file`: file `.gpx`, `.tcx`, atau `.csv` (wajib)
- `sport_type`: `run` | `trail_run` | `futsal` | `cycling` | `strength` | `walk` (opsional, default `run`)
- `gear_id`: integer (opsional)
- `title`: string (opsional)
- `notes`: string (opsional)

Response `201`:
```json
{
  "imported_count": 1,
  "activities": [
    {
      "id": 25,
      "title": "Long Run Tahun Baru 2027",
      "sport_type": "run",
      "activity_date": "2027-01-01T05:00:00Z",
      "distance_km": 20.27,
      "duration_sec": 9730,
      "avg_pace_sec_per_km": 480,
      "elevation_gain_m": 65.0,
      "avg_hr": 138,
      "max_hr": 152,
      "first_2km_avg_hr": 131,
      "fast_start_warning": false
    }
  ]
}
```

## 6. POST `/checkins`
Auth: `Bearer <token>`  
Content-Type: `application/json`

Request:
```json
{
  "checkin_date": "2026-12-28",
  "doms_score": 3,
  "stairs_pain": 2,
  "sleep_hours": 7.5,
  "energy_score": 8,
  "resting_hr": 58,
  "notes": "Paha depan lumayan reda saat turun tangga."
}
```
Response `201`: object `daily_checkin` yang tersimpan (menggunakan `updateOrCreate` berdasarkan `user_id` + `checkin_date`).

## 7. POST `/coach/evaluate`
Auth: `Bearer <token>`  
Content-Type: `application/json`

Laravel merakit ringkasan JSON (goal aktif, volume 7 hari, aktivitas terakhir, check-in terakhir, jadwal terdekat) lalu memanggil Gemini REST API dari server-side dan menyimpan log ke `coach_logs`.

Request:
```json
{
  "context_note": "Selasa nanti rencananya lari habis subuh, tapi kaki agak kaku."
}
```
Response `200`:
```json
{
  "coach_log_id": 5,
  "summary": "Ringkasan evaluasi kondisi dan rekomendasi.",
  "warnings": [
    "Volume 7 hari mendekati batas aman, hindari intensitas tinggi."
  ],
  "schedule_adjustments": [
    {
      "session_id": 1,
      "action": "modify",
      "new_title": "Easy Run 3 km",
      "new_target_distance_km": 3.0,
      "new_target_hr_max": 139,
      "reason": "Menjaga kaki segar sebelum long run Jumat."
    }
  ]
}
```
Error `422` (jika `GEMINI_API_KEY` belum diisi/masih placeholder):
```json
{
  "message": "GEMINI_API_KEY belum dikonfigurasi di file .env."
}
```

## 8. GET `/activities`
Auth: `Bearer <token>`  
Mengembalikan maksimal 50 aktivitas terbaru milik user (`activity_date` desc) beserta nama gear jika ada.

Response `200`:
```json
{
  "count": 1,
  "activities": [
    {
      "id": 25,
      "title": "Long Run Tahun Baru 2027",
      "sport_type": "run",
      "activity_date": "2027-01-01T05:00:00Z",
      "distance_km": 20.27,
      "duration_sec": 9730,
      "avg_pace_sec_per_km": 480,
      "elevation_gain_m": 65.0,
      "avg_hr": 138,
      "max_hr": 152,
      "first_2km_avg_hr": 131,
      "fast_start_warning": false,
      "gear": {
        "id": 1,
        "name": "Adidas Adizero Evo SL cuki"
      }
    }
  ]
}
```

## 9. POST `/coach/apply`
Auth: `Bearer <token>`  
Content-Type: `application/json`

Menerapkan array `schedule_adjustments` hasil `POST /coach/evaluate` ke tabel `scheduled_sessions` milik user.

Request:
```json
{
  "schedule_adjustments": [
    {
      "session_id": 1,
      "action": "modify",
      "new_title": "Easy Run 3 km",
      "new_target_distance_km": 3.0,
      "new_target_hr_max": 139,
      "reason": "Menjaga kaki segar sebelum long run Jumat."
    }
  ]
}
```
Response `200`:
```json
{
  "updated_count": 1,
  "sessions": [
    {
      "id": 1,
      "scheduled_date": "2026-12-29",
      "sport_type": "run",
      "title": "Easy Run 3 km",
      "target_distance_km": 3.0,
      "target_duration_min": 32,
      "target_hr_max": 139,
      "status": "modified",
      "coach_note": "Menjaga kaki segar sebelum long run Jumat."
    }
  ]
}
```

## 10. POST `/health-sync` (Android Health Connect)
Auth: `Bearer <token>`  
Content-Type: `application/json`

Sinkronisasi harian ke `daily_checkins` memakai `updateOrCreate` — hanya memperbarui kolom yang dikirim (tidak null) agar tidak menimpa skor DOMS/nyeri tangga/energi manual dari user.

Request:
```json
{
  "sync_date": "2026-12-28",
  "steps": 8420,
  "sleep_hours": 7.2,
  "resting_hr": 57,
  "notes": "Sinkronisasi otomatis Health Connect."
}
```
Response `200`:
```json
{
  "id": 1,
  "user_id": 1,
  "checkin_date": "2026-12-28",
  "doms_score": 1,
  "stairs_pain": 1,
  "sleep_hours": 7.2,
  "energy_score": null,
  "resting_hr": 57,
  "notes": "Sinkronisasi otomatis Health Connect.",
  "steps": 8420,
  "created_at": "2026-12-28T01:50:00Z",
  "updated_at": "2026-12-28T01:50:00Z"
}
```
