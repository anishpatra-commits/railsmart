import json
import os
import sqlite3
import tempfile
import unittest

import import_data

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


class TestRailwayImporter(unittest.TestCase):
    def setUp(self):
        self.tmp_dir = tempfile.TemporaryDirectory()
        self.db_path = os.path.join(self.tmp_dir.name, "test_railway.db")
        self.conn = sqlite3.connect(self.db_path)
        import_data.init_db(self.conn)

    def tearDown(self):
        self.conn.close()
        self.tmp_dir.cleanup()

    def test_clean_time(self):
        self.assertIsNone(import_data.clean_time(None))
        self.assertIsNone(import_data.clean_time(""))
        self.assertIsNone(import_data.clean_time("None"))
        self.assertIsNone(import_data.clean_time("null"))
        self.assertEqual(import_data.clean_time("16:50:00"), "16:50:00")

    def test_import_real_stations_trains_overrides_and_search(self):
        stations_json = os.path.join(PROJECT_ROOT, "data", "stations.json")
        trains_json = os.path.join(PROJECT_ROOT, "data", "trains.json")
        overrides_csv = os.path.join(PROJECT_ROOT, "data", "overrides.csv")

        stn_count, _ = import_data.import_stations(self.conn, stations_json)
        self.assertGreater(stn_count, 5000)

        trn_count, _ = import_data.import_trains(self.conn, trains_json)
        self.assertGreater(trn_count, 1000)

        # Create a sample schedule file for train 12301 & 12302
        schedule_file = os.path.join(self.tmp_dir.name, "schedules.json")
        sample_schedules = [
            {"train_number": "12301", "station_code": "HWH", "arrival": "None", "departure": "16:50:00", "day": 1},
            {"train_number": "12301", "station_code": "CNB", "arrival": "04:50:00", "departure": "04:55:00", "day": 2},
            {"train_number": "12301", "station_code": "NDLS", "arrival": "10:05:00", "departure": "None", "day": 2},
            {"train_number": "12302", "station_code": "NDLS", "arrival": "None", "departure": "16:50:00", "day": 1},
            {"train_number": "12302", "station_code": "HWH", "arrival": "09:55:00", "departure": "None", "day": 2},
        ]
        with open(schedule_file, "w", encoding="utf-8") as f:
            json.dump(sample_schedules, f)

        sch_count, skipped = import_data.import_schedules(self.conn, schedule_file)
        self.assertEqual(sch_count, 5)
        self.assertEqual(skipped, 0)

        overrides_applied = import_data.apply_overrides(self.conn, overrides_csv)
        self.assertEqual(overrides_applied, 18)

        results = import_data.search_trains(self.db_path, "HWH", "NDLS")
        self.assertTrue(any(r["train_number"] == "12301" for r in results))
        train_12301 = next(r for r in results if r["train_number"] == "12301")
        self.assertTrue(train_12301["is_rajdhani"])
        self.assertEqual(train_12301["verification_notice"], "Verified on NTES")

        reverse = import_data.search_trains(self.db_path, "NDLS", "HWH")
        self.assertTrue(any(r["train_number"] == "12302" for r in reverse))
        self.assertFalse(any(r["train_number"] == "12301" for r in reverse))


if __name__ == "__main__":
    unittest.main()
