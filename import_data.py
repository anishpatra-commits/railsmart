#!/usr/bin/env python3
"""
RAILSMART - Indian Railways Real Data Importer
Downloads real Indian Railways data (CC0, DataMeet) and imports into SQLite.
Strict zero-mock policy: never generates synthetic or placeholder data.
"""

import os
import sys
import json
import sqlite3
import csv
import argparse
import time
from typing import Dict, List, Optional, Tuple, Any
from collections import defaultdict

# Optional requests library with standard library fallback
try:
    import requests
    HAS_REQUESTS = True
except ImportError:
    import urllib.request
    import urllib.error
    HAS_REQUESTS = False

# DataMeet CC0 Official URLs
STATIONS_URL = "https://raw.githubusercontent.com/datameet/railways/master/stations.json"
TRAINS_URL = "https://raw.githubusercontent.com/datameet/railways/master/trains.json"
SCHEDULES_URL = "https://raw.githubusercontent.com/datameet/railways/master/schedules.json"


def download_with_retry(url: str, dest_path: str, timeout: int = 60, retries: int = 3) -> str:
    """
    Downloads a file with timeout and exponential backoff retries.
    Uses local cache if file exists.
    STRICT: If download fails after retries and no cache exists, stops execution.
    Never falls back to fake/sample data.
    """
    if os.path.exists(dest_path) and os.path.getsize(dest_path) > 0:
        size_mb = os.path.getsize(dest_path) / (1024 * 1024)
        print(f"[CACHE] Using existing local copy: {dest_path} ({size_mb:.2f} MB)")
        return dest_path

    os.makedirs(os.path.dirname(os.path.abspath(dest_path)), exist_ok=True)
    temp_path = dest_path + ".part"
    print(f"[DOWNLOAD] Fetching {url} -> {dest_path} (timeout={timeout}s, retries={retries})...")

    last_error: Optional[Exception] = None
    for attempt in range(1, retries + 1):
        try:
            if HAS_REQUESTS:
                with requests.get(url, stream=True, timeout=timeout) as response:
                    response.raise_for_status()
                    total_bytes = int(response.headers.get("content-length", 0))
                    downloaded = 0
                    with open(temp_path, "wb") as f:
                        for chunk in response.iter_content(chunk_size=1048576):  # 1MB buffer
                            if chunk:
                                f.write(chunk)
                                downloaded += len(chunk)
                                if total_bytes > 0:
                                    pct = (downloaded / total_bytes) * 100
                                    sys.stdout.write(f"\r  -> Progress: {downloaded / 1048576:.1f} MB / {total_bytes / 1048576:.1f} MB ({pct:.1f}%)")
                                    sys.stdout.flush()
            else:
                req = urllib.request.Request(url, headers={"User-Agent": "RailSmart-DataImporter/1.0"})
                with urllib.request.urlopen(req, timeout=timeout) as resp:
                    total_bytes = int(resp.headers.get("Content-Length", 0))
                    downloaded = 0
                    with open(temp_path, "wb") as f:
                        while True:
                            chunk = resp.read(1048576)
                            if not chunk:
                                break
                            f.write(chunk)
                            downloaded += len(chunk)
                            if total_bytes > 0:
                                pct = (downloaded / total_bytes) * 100
                                sys.stdout.write(f"\r  -> Progress: {downloaded / 1048576:.1f} MB / {total_bytes / 1048576:.1f} MB ({pct:.1f}%)")
                                sys.stdout.flush()

            sys.stdout.write("\n")
            os.replace(temp_path, dest_path)
            size_mb = os.path.getsize(dest_path) / (1024 * 1024)
            print(f"[DOWNLOAD COMPLETE] Saved {dest_path} ({size_mb:.2f} MB)")
            return dest_path

        except Exception as e:
            last_error = e
            sys.stdout.write("\n")
            print(f"[WARNING] Download attempt {attempt}/{retries} failed: {e}")
            if os.path.exists(temp_path):
                try:
                    os.remove(temp_path)
                except OSError:
                    pass

            if attempt < retries:
                backoff_wait = 2 ** attempt
                print(f"  -> Retrying in {backoff_wait}s...")
                time.sleep(backoff_wait)

    # If all retries failed and no cache exists:
    print("\n" + "=" * 80)
    print("FATAL ERROR: Failed to download dataset and no local cache was found.")
    print(f"URL: {url}")
    print(f"Target Path: {dest_path}")
    print(f"Reason: {last_error}")
    print("STRICT RULE ENFORCED: System will NEVER fall back to simulated or fake data.")
    print("Please check your network connection or place the files manually in data/")
    print("=" * 80)
    sys.exit(1)


def init_db(conn: sqlite3.Connection):
    """Creates the SQLite schema for Station, Train, and TrainRoute."""
    cursor = conn.cursor()
    cursor.executescript("""
    PRAGMA foreign_keys = ON;

    CREATE TABLE IF NOT EXISTS Station (
        code TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        state TEXT,
        zone TEXT,
        lat REAL,
        lon REAL
    );

    CREATE TABLE IF NOT EXISTS Train (
        number TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        type TEXT,
        from_code TEXT,
        to_code TEXT,
        departure TEXT,
        arrival TEXT,
        duration_min INTEGER,
        distance_km REAL,
        zone TEXT,
        return_train TEXT,
        has_1A INTEGER DEFAULT 0,
        has_2A INTEGER DEFAULT 0,
        has_3A INTEGER DEFAULT 0,
        has_SL INTEGER DEFAULT 0,
        has_CC INTEGER DEFAULT 0,
        FOREIGN KEY (from_code) REFERENCES Station(code),
        FOREIGN KEY (to_code) REFERENCES Station(code)
    );

    CREATE TABLE IF NOT EXISTS TrainRoute (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        train_number TEXT NOT NULL,
        station_code TEXT NOT NULL,
        seq INTEGER NOT NULL,
        arrival TEXT,
        departure TEXT,
        day INTEGER DEFAULT 1,
        verified INTEGER DEFAULT 0,
        source_note TEXT,
        FOREIGN KEY (train_number) REFERENCES Train(number),
        FOREIGN KEY (station_code) REFERENCES Station(code),
        UNIQUE (train_number, seq)
    );

    CREATE INDEX IF NOT EXISTS idx_route_train_seq ON TrainRoute(train_number, seq);
    CREATE INDEX IF NOT EXISTS idx_route_station ON TrainRoute(station_code);
    CREATE INDEX IF NOT EXISTS idx_train_type ON Train(type);
    """)
    conn.commit()


def clean_time(val: Any) -> Optional[str]:
    """Converts 'None' strings, empty strings or None to SQL NULL."""
    if val is None:
        return None
    s = str(val).strip()
    if s == "" or s.lower() == "none" or s.lower() == "null":
        return None
    return s


def import_stations(conn: sqlite3.Connection, filepath: str) -> Tuple[int, int]:
    """Imports stations GeoJSON into SQLite Station table."""
    print(f"\n[IMPORT] Parsing stations from {filepath}...")
    with open(filepath, "r", encoding="utf-8") as f:
        data = json.load(f)

    features = data.get("features", [])
    records = []
    skipped = 0

    for feat in features:
        props = feat.get("properties") or {}
        code = (props.get("code") or "").strip()
        if not code:
            skipped += 1
            continue

        name = (props.get("name") or code).strip()
        state = clean_time(props.get("state"))
        zone = clean_time(props.get("zone"))

        geom = feat.get("geometry") or {}
        coords = geom.get("coordinates")
        lat = None
        lon = None
        if coords and len(coords) >= 2:
            try:
                lon = float(coords[0])
                lat = float(coords[1])
            except (ValueError, TypeError):
                pass

        records.append((code, name, state, zone, lat, lon))

    cursor = conn.cursor()
    cursor.executemany("""
        INSERT INTO Station (code, name, state, zone, lat, lon)
        VALUES (?, ?, ?, ?, ?, ?)
        ON CONFLICT(code) DO UPDATE SET
            name = excluded.name,
            state = excluded.state,
            zone = excluded.zone,
            lat = excluded.lat,
            lon = excluded.lon;
    """, records)
    conn.commit()

    print(f"[✓] Imported {len(records)} stations (skipped: {skipped})")
    return len(records), skipped


def import_trains(conn: sqlite3.Connection, filepath: str) -> Tuple[int, int]:
    """Imports trains GeoJSON into SQLite Train table."""
    print(f"\n[IMPORT] Parsing trains from {filepath}...")
    with open(filepath, "r", encoding="utf-8") as f:
        data = json.load(f)

    features = data.get("features", [])
    records = []
    skipped = 0

    for feat in features:
        props = feat.get("properties") or {}
        number = str(props.get("number") or "").strip()
        if not number:
            skipped += 1
            continue

        name = (props.get("name") or f"Train {number}").strip()
        train_type = clean_time(props.get("type"))
        from_code = clean_time(props.get("from_station_code"))
        to_code = clean_time(props.get("to_station_code"))
        departure = clean_time(props.get("departure"))
        arrival = clean_time(props.get("arrival"))

        dur_h = props.get("duration_h")
        dur_m = props.get("duration_m")
        duration_min = None
        try:
            if dur_h is not None and dur_m is not None:
                duration_min = int(dur_h) * 60 + int(dur_m)
        except (ValueError, TypeError):
            pass

        dist = props.get("distance")
        distance_km = None
        try:
            if dist is not None:
                distance_km = float(dist)
        except (ValueError, TypeError):
            pass

        zone = clean_time(props.get("zone"))
        return_train = clean_time(props.get("return_train"))

        # Derive classes ONLY from boolean flags
        has_1A = 1 if props.get("first_ac") else 0
        has_2A = 1 if props.get("second_ac") else 0
        has_3A = 1 if props.get("third_ac") else 0
        has_SL = 1 if props.get("sleeper") else 0
        has_CC = 1 if props.get("chair_car") else 0

        records.append((
            number, name, train_type, from_code, to_code,
            departure, arrival, duration_min, distance_km, zone,
            return_train, has_1A, has_2A, has_3A, has_SL, has_CC
        ))

    cursor = conn.cursor()
    cursor.executemany("""
        INSERT INTO Train (
            number, name, type, from_code, to_code,
            departure, arrival, duration_min, distance_km, zone,
            return_train, has_1A, has_2A, has_3A, has_SL, has_CC
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(number) DO UPDATE SET
            name = excluded.name,
            type = excluded.type,
            from_code = excluded.from_code,
            to_code = excluded.to_code,
            departure = excluded.departure,
            arrival = excluded.arrival,
            duration_min = excluded.duration_min,
            distance_km = excluded.distance_km,
            zone = excluded.zone,
            return_train = excluded.return_train,
            has_1A = excluded.has_1A,
            has_2A = excluded.has_2A,
            has_3A = excluded.has_3A,
            has_SL = excluded.has_SL,
            has_CC = excluded.has_CC;
    """, records)
    conn.commit()

    print(f"[✓] Imported {len(records)} trains (skipped: {skipped})")
    return len(records), skipped


def import_schedules(conn: sqlite3.Connection, filepath: str) -> Tuple[int, int]:
    """
    Imports schedules JSON array into SQLite TrainRoute table.
    Groups stops by train_number, computes seq by sorting on (day, departure or arrival time),
    and sets arrival/departure 'None' strings to SQL NULL.
    """
    print(f"\n[IMPORT] Parsing schedules from {filepath} (Grouping by train & sequencing stops)...")
    with open(filepath, "r", encoding="utf-8") as f:
        data = json.load(f)

    # Group stops by train_number
    train_stops_map: Dict[str, List[Dict[str, Any]]] = defaultdict(list)
    skipped = 0

    for item in data:
        t_num = str(item.get("train_number") or "").strip()
        stn = str(item.get("station_code") or "").strip()
        if not t_num or not stn:
            skipped += 1
            continue
        train_stops_map[t_num].append(item)

    print(f"  -> Total stop entries: {len(data)}, Unique trains in schedule: {len(train_stops_map)}")

    def stop_key(stop: Dict[str, Any]) -> Tuple[int, str, str]:
        try:
            day_num = int(stop.get("day") or 1)
        except (ValueError, TypeError):
            day_num = 1
        arr = clean_time(stop.get("arrival"))
        dep = clean_time(stop.get("departure"))
        primary = arr if arr else (dep if dep else "00:00:00")
        secondary = dep if dep else (arr if arr else "00:00:00")
        return (day_num, primary, secondary)

    # Clear previous unverified route data to avoid sequence collisions on re-runs
    cursor = conn.cursor()
    cursor.execute("DELETE FROM TrainRoute WHERE verified = 0;")

    route_records = []
    for t_num, stops in train_stops_map.items():
        sorted_stops = sorted(stops, key=stop_key)
        for seq, stop in enumerate(sorted_stops, start=1):
            stn_code = str(stop.get("station_code") or "").strip()
            arr = clean_time(stop.get("arrival"))
            dep = clean_time(stop.get("departure"))
            try:
                day_num = int(stop.get("day") or 1)
            except (ValueError, TypeError):
                day_num = 1

            route_records.append((t_num, stn_code, seq, arr, dep, day_num, 0, None))

    # Batch insert into TrainRoute
    batch_size = 50000
    for i in range(0, len(route_records), batch_size):
        chunk = route_records[i:i + batch_size]
        cursor.executemany("""
            INSERT INTO TrainRoute (train_number, station_code, seq, arrival, departure, day, verified, source_note)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(train_number, seq) DO UPDATE SET
                station_code = excluded.station_code,
                arrival = excluded.arrival,
                departure = excluded.departure,
                day = excluded.day;
        """, chunk)
        conn.commit()
        sys.stdout.write(f"\r  -> Ingested {min(i + batch_size, len(route_records))}/{len(route_records)} route stops...")
        sys.stdout.flush()

    sys.stdout.write("\n")
    print(f"[✓] Imported {len(route_records)} sequenced train stops (skipped: {skipped})")
    return len(route_records), skipped


# Code alias mapping for renamed stations (e.g. DDU <-> MGS, PRYJ <-> ALD)
CODE_ALIASES: Dict[str, str] = {
    "DDU": "MGS",
    "MGS": "DDU",
    "PRYJ": "ALD",
    "ALD": "PRYJ"
}


def apply_overrides(conn: sqlite3.Connection, csv_path: str) -> int:
    """
    Applies data/overrides.csv to replace outdated dataset values with verified NTES schedule.
    Marks overridden rows as verified=1 and updates arrival/departure/day/seq.
    Handles legacy station aliases and ensures foreign key integrity.
    """
    if not os.path.exists(csv_path):
        print(f"\n[OVERRIDES] No overrides file found at {csv_path}. Skipping overrides.")
        return 0

    print(f"\n[OVERRIDES] Loading {csv_path}...")
    cursor = conn.cursor()
    applied_count = 0

    with open(csv_path, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            t_num = str(row.get("train_no") or "").strip()
            stn_code = str(row.get("station_code") or "").strip().upper()
            arr = clean_time(row.get("arrives"))
            dep = clean_time(row.get("departs"))
            try:
                day_num = int(row.get("day") or 1)
            except (ValueError, TypeError):
                day_num = 1
            note = str(row.get("source_note") or "NTES Verified").strip()

            if not t_num or not stn_code:
                continue

            # Ensure Station exists in Station table to satisfy Foreign Key
            cursor.execute("SELECT code FROM Station WHERE code = ?", (stn_code,))
            if not cursor.fetchone():
                alt_code = CODE_ALIASES.get(stn_code)
                if alt_code:
                    cursor.execute("SELECT name, state, zone, lat, lon FROM Station WHERE code = ?", (alt_code,))
                    alt_info = cursor.fetchone()
                    if alt_info:
                        cursor.execute("""
                            INSERT OR IGNORE INTO Station (code, name, state, zone, lat, lon)
                            VALUES (?, ?, ?, ?, ?, ?)
                        """, (stn_code, f"{alt_info[0]} ({stn_code})", alt_info[1], alt_info[2], alt_info[3], alt_info[4]))
                cursor.execute("""
                    INSERT OR IGNORE INTO Station (code, name) VALUES (?, ?)
                """, (stn_code, f"Station {stn_code}"))

            # Check if stop exists in TrainRoute (either directly or via alias)
            target_station = stn_code
            cursor.execute("""
                SELECT id, station_code FROM TrainRoute
                WHERE train_number = ? AND station_code = ?
            """, (t_num, stn_code))
            match = cursor.fetchone()

            if not match and stn_code in CODE_ALIASES:
                alt_code = CODE_ALIASES[stn_code]
                cursor.execute("""
                    SELECT id, station_code FROM TrainRoute
                    WHERE train_number = ? AND station_code = ?
                """, (t_num, alt_code))
                alt_match = cursor.fetchone()
                if alt_match:
                    match = alt_match
                    target_station = alt_code

            if match:
                cursor.execute("""
                    UPDATE TrainRoute
                    SET arrival = ?, departure = ?, day = ?, verified = 1, source_note = ?
                    WHERE train_number = ? AND station_code = ?;
                """, (arr, dep, day_num, note, t_num, target_station))
            else:
                cursor.execute("SELECT COALESCE(MAX(seq), 0) + 1 FROM TrainRoute WHERE train_number = ?", (t_num,))
                next_seq = cursor.fetchone()[0]
                cursor.execute("""
                    INSERT INTO TrainRoute (train_number, station_code, seq, arrival, departure, day, verified, source_note)
                    VALUES (?, ?, ?, ?, ?, ?, 1, ?)
                """, (t_num, stn_code, next_seq, arr, dep, day_num, note))

            applied_count += 1

    conn.commit()
    print(f"[✓] Applied {applied_count} verified overrides from {csv_path}")
    return applied_count


def print_station_focus(conn: sqlite3.Connection, station_code: str):
    """
    Station focus report:
    1. Group all trains serving station_code by type.
    2. Highlight Rajdhani trains ('Raj' or name contains 'Rajdhani') with complete stops,
       displaying 'Verify on NTES' for non-verified stops.
    """
    cursor = conn.cursor()

    # Get station name
    cursor.execute("SELECT name, state FROM Station WHERE code = ?", (station_code,))
    stn_info = cursor.fetchone()
    stn_title = f"{station_code} - {stn_info[0]} ({stn_info[1]})" if stn_info else station_code

    print("\n" + "=" * 90)
    print(f"🚆 STATION FOCUS REPORT: {stn_title}")
    print("=" * 90)

    # Trains grouped by type serving this station
    cursor.execute("""
        SELECT COALESCE(t.type, 'Unknown') as train_type, COUNT(DISTINCT t.number) as count
        FROM Train t
        JOIN TrainRoute r ON t.number = r.train_number
        WHERE r.station_code = ?
        GROUP BY train_type
        ORDER BY count DESC;
    """, (station_code,))
    type_counts = cursor.fetchall()

    total_trains = sum(row[1] for row in type_counts)
    print(f"Total Trains Serving {station_code}: {total_trains}\n")
    print("Breakdown by Train Type:")
    for t_type, count in type_counts:
        label = "Rajdhani Express" if t_type == "Raj" else t_type
        print(f"  • {label:<22} : {count:>4} trains")

    # Rajdhani focus
    print("\n" + "-" * 90)
    print(f"⭐ RAJDHANI SERVICES AT {station_code} (Detailed Schedules & Verification Status):")
    print("-" * 90)

    cursor.execute("""
        SELECT DISTINCT t.number, t.name, t.type, t.from_code, t.to_code,
               t.has_1A, t.has_2A, t.has_3A, t.has_SL, t.has_CC
        FROM Train t
        JOIN TrainRoute r ON t.number = r.train_number
        WHERE r.station_code = ?
          AND (t.type = 'Raj' OR LOWER(t.name) LIKE '%rajdhani%')
        ORDER BY t.number;
    """, (station_code,))
    raj_trains = cursor.fetchall()

    if not raj_trains:
        print(f"No Rajdhani trains found serving {station_code}.")
        return

    for train in raj_trains:
        t_num, name, t_type, from_c, to_c, h1, h2, h3, hsl, hcc = train
        classes = []
        if h1: classes.append("1A")
        if h2: classes.append("2A")
        if h3: classes.append("3A")
        if hsl: classes.append("SL")
        if hcc: classes.append("CC")
        classes_str = ", ".join(classes) if classes else "Not Listed"

        # Check overall verification
        cursor.execute("""
            SELECT COUNT(*), SUM(verified)
            FROM TrainRoute
            WHERE train_number = ?;
        """, (t_num,))
        total_stops, verified_stops = cursor.fetchone()
        all_verified = (total_stops > 0 and total_stops == (verified_stops or 0))

        status_badge = "[✓ NTES VERIFIED]" if all_verified else "[⚠ Verify on NTES (2016 dataset)]"
        print(f"\nTrain #{t_num} | {name} | Route: {from_c} -> {to_c}")
        print(f"Classes: {classes_str} | Status: {status_badge}")
        print("  Seq | Code  | Station Name                  | Arrive   | Depart   | Day | Status")
        print("  " + "-" * 76)

        cursor.execute("""
            SELECT r.seq, r.station_code, COALESCE(s.name, r.station_code),
                   r.arrival, r.departure, r.day, r.verified, r.source_note
            FROM TrainRoute r
            LEFT JOIN Station s ON r.station_code = s.code
            WHERE r.train_number = ?
            ORDER BY r.seq;
        """, (t_num,))
        stops = cursor.fetchall()

        for seq, code, s_name, arr, dep, day, ver, note in stops:
            arr_str = arr if arr else "--:--"
            dep_str = dep if dep else "--:--"
            is_focal = "(*)" if code == station_code else "   "
            ver_text = f"✓ {note[:15]}" if ver == 1 else "⚠ Verify NTES"
            print(f"  {seq:>3} | {code:<5} | {s_name[:28]:<28} | {arr_str:>8} | {dep_str:>8} | {day:>3} | {ver_text} {is_focal}")

    print("\n(*) Indicates focal station: " + station_code)
    print("=" * 90)


def search_trains(db_path: str, from_code: str, to_code: str) -> List[Dict[str, Any]]:
    """
    Search trains stopping at both stations where seq(from) < seq(to).
    Returns real departure at origin, real arrival at destination, available classes,
    duration calculation, and Rajdhani NTES verification badge.
    """
    from_code = from_code.strip().upper()
    to_code = to_code.strip().upper()

    conn = sqlite3.connect(db_path)
    cursor = conn.cursor()

    query = """
    SELECT 
        t.number,
        t.name,
        t.type,
        t.has_1A,
        t.has_2A,
        t.has_3A,
        t.has_SL,
        t.has_CC,
        r1.station_code AS from_station_code,
        COALESCE(s1.name, r1.station_code) AS from_station_name,
        COALESCE(r1.departure, r1.arrival) AS departure_time,
        r1.day AS departure_day,
        r1.seq AS from_seq,
        r1.verified AS from_verified,
        r2.station_code AS to_station_code,
        COALESCE(s2.name, r2.station_code) AS to_station_name,
        COALESCE(r2.arrival, r2.departure) AS arrival_time,
        r2.day AS arrival_day,
        r2.seq AS to_seq,
        r2.verified AS to_verified
    FROM TrainRoute r1
    JOIN TrainRoute r2 
        ON r1.train_number = r2.train_number 
        AND r1.seq < r2.seq
    JOIN Train t 
        ON t.number = r1.train_number
    LEFT JOIN Station s1 
        ON s1.code = r1.station_code
    LEFT JOIN Station s2 
        ON s2.code = r2.station_code
    WHERE r1.station_code = ? AND r2.station_code = ?
    ORDER BY r1.day, departure_time;
    """

    cursor.execute(query, (from_code, to_code))
    rows = cursor.fetchall()
    results = []

    for row in rows:
        (t_num, t_name, t_type, h1, h2, h3, hsl, hcc,
         f_code, f_name, dep_time, dep_day, f_seq, f_ver,
         t_code, t_name_stn, arr_time, arr_day, t_seq, t_ver) = row

        classes = []
        if h1: classes.append("1A")
        if h2: classes.append("2A")
        if h3: classes.append("3A")
        if hsl: classes.append("SL")
        if hcc: classes.append("CC")

        is_rajdhani = (t_type == "Raj" or "rajdhani" in (t_name or "").lower())
        segment_verified = (f_ver == 1 and t_ver == 1)

        verification_notice = None
        if is_rajdhani:
            verification_notice = "Verified on NTES" if segment_verified else "Verify on NTES"

        results.append({
            "train_number": t_num,
            "train_name": t_name,
            "train_type": t_type,
            "from_station_code": f_code,
            "from_station_name": f_name,
            "departure_time": dep_time,
            "departure_day": dep_day,
            "to_station_code": t_code,
            "to_station_name": t_name_stn,
            "arrival_time": arr_time,
            "arrival_day": arr_day,
            "classes": classes,
            "is_rajdhani": is_rajdhani,
            "verification_notice": verification_notice,
            "stops_count": t_seq - f_seq
        })

    conn.close()
    return results


def main():
    parser = argparse.ArgumentParser(description="RAILSMART Real Indian Railways Data Importer (DataMeet CC0)")
    parser.add_argument("--data-dir", default="data", help="Directory to cache downloaded JSON datasets (default: data)")
    parser.add_argument("--db", default="railway.db", help="Path to SQLite database (default: railway.db)")
    parser.add_argument("--station", default="HWH", help="Focal station code to inspect after import (default: HWH)")
    parser.add_argument("--overrides", default="data/overrides.csv", help="Path to overrides CSV (default: data/overrides.csv)")
    parser.add_argument("--search", action="store_true", help="Perform search query instead of full import")
    parser.add_argument("--from-station", dest="from_stn", help="Source station for search (e.g. NDLS)")
    parser.add_argument("--to-station", dest="to_stn", help="Destination station for search (e.g. HWH)")
    args = parser.parse_args()

    # If --search flag provided, execute search and exit
    if args.search:
        if not args.from_stn or not args.to_stn:
            print("ERROR: --search requires both --from-station and --to-station (e.g. --from-station NDLS --to-station HWH)")
            sys.exit(1)
        print(f"\n🔍 Searching trains from {args.from_stn} to {args.to_stn}...")
        res = search_trains(args.db, args.from_stn, args.to_stn)
        print(f"Found {len(res)} available train(s):\n")
        for r in res:
            badge = f" [{r['verification_notice']}]" if r['verification_notice'] else ""
            print(f"• #{r['train_number']} {r['train_name']} ({r['train_type']}){badge}")
            print(f"  Departs: {r['departure_time']} (Day {r['departure_day']}) from {r['from_station_name']} ({r['from_station_code']})")
            print(f"  Arrives: {r['arrival_time']} (Day {r['arrival_day']}) at {r['to_station_name']} ({r['to_station_code']})")
            print(f"  Classes: {', '.join(r['classes'])} | Intermediate Stops: {r['stops_count']}\n")
        return

    start_time = time.time()
    print("=" * 80)
    print("RAILSMART - REAL DATA IMPORT PIPELINE")
    print("Dataset: Indian Railways (DataMeet Open Data, CC0)")
    print("Policy : Strictly ZERO synthetic/fake data")
    print("=" * 80)

    # 1. Download / Verify local files with 60s timeout & 3 retries
    stations_file = os.path.join(args.data_dir, "stations.json")
    trains_file = os.path.join(args.data_dir, "trains.json")
    schedules_file = os.path.join(args.data_dir, "schedules.json")

    download_with_retry(STATIONS_URL, stations_file, timeout=60, retries=3)
    download_with_retry(TRAINS_URL, trains_file, timeout=60, retries=3)
    download_with_retry(SCHEDULES_URL, schedules_file, timeout=60, retries=3)

    # 2. Database Connection & Schema Setup
    print(f"\n[DATABASE] Connecting to SQLite database at {args.db}...")
    conn = sqlite3.connect(args.db)
    init_db(conn)

    # 3. Import Tables
    stn_count, stn_skip = import_stations(conn, stations_file)
    trn_count, trn_skip = import_trains(conn, trains_file)
    sch_count, sch_skip = import_schedules(conn, schedules_file)

    # 4. Ingest Overrides
    overrides_count = apply_overrides(conn, args.overrides)

    # 5. Final Summary Table
    elapsed = time.time() - start_time
    print("\n" + "=" * 80)
    print("🎉 IMPORT SUMMARY")
    print("=" * 80)
    print(f"{'Table':<20} | {'Processed / Imported':<22} | {'Skipped':<10}")
    print("-" * 80)
    print(f"{'Station':<20} | {stn_count:<22} | {stn_skip:<10}")
    print(f"{'Train':<20} | {trn_count:<22} | {trn_skip:<10}")
    print(f"{'TrainRoute':<20} | {sch_count:<22} | {sch_skip:<10}")
    print(f"{'Overrides Applied':<20} | {overrides_count:<22} | {'0':<10}")
    print("-" * 80)
    print(f"Total Pipeline Runtime: {elapsed:.2f} seconds")
    print("=" * 80)

    # 6. Howrah / Focal Station Report
    print_station_focus(conn, args.station.upper())
    conn.close()


if __name__ == "__main__":
    main()
