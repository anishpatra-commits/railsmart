import unittest
from flask import Flask

from models_railway import db, Station, Train, TrainRoute, search_railway_trains


class TestRailwayModels(unittest.TestCase):
    def setUp(self):
        self.app = Flask(__name__)
        self.app.config["SQLALCHEMY_DATABASE_URI"] = "sqlite:///:memory:"
        self.app.config["SQLALCHEMY_TRACK_MODIFICATIONS"] = False
        db.init_app(self.app)
        self.ctx = self.app.app_context()
        self.ctx.push()
        db.create_all()

        db.session.add_all([
            Station(code="NDLS", name="New Delhi", state="Delhi", zone="NR"),
            Station(code="CNB", name="Kanpur Central", state="Uttar Pradesh", zone="NCR"),
            Station(code="HWH", name="Howrah Junction", state="West Bengal", zone="ER"),
        ])
        db.session.add(
            Train(
                number="12302",
                name="New Delhi Howrah Rajdhani",
                type="Raj",
                from_code="NDLS",
                to_code="HWH",
                departure="16:50:00",
                arrival="09:55:00",
                duration_min=1025,
                has_1A=1,
                has_2A=1,
                has_3A=1,
                has_SL=0,
                has_CC=0,
            )
        )
        db.session.add_all([
            TrainRoute(train_number="12302", station_code="NDLS", seq=1, departure="16:50:00", day=1, verified=1),
            TrainRoute(train_number="12302", station_code="CNB", seq=2, arrival="21:32:00", departure="21:37:00", day=1, verified=1),
            TrainRoute(train_number="12302", station_code="HWH", seq=3, arrival="09:55:00", day=2, verified=1),
        ])
        db.session.commit()

    def tearDown(self):
        db.session.remove()
        db.drop_all()
        self.ctx.pop()

    def test_train_properties_and_search(self):
        train = db.session.get(Train, "12302")
        self.assertIsNotNone(train)
        self.assertEqual(train.classes, ["1A", "2A", "3A"])
        self.assertTrue(train.is_rajdhani)

        results = search_railway_trains("NDLS", "HWH")
        self.assertEqual(len(results), 1)
        self.assertEqual(results[0]["train_number"], "12302")
        self.assertEqual(results[0]["verification_notice"], "Verified on NTES")
        self.assertEqual(results[0]["stops_count"], 2)

        sub_results = search_railway_trains("CNB", "HWH")
        self.assertEqual(len(sub_results), 1)
        self.assertEqual(sub_results[0]["stops_count"], 1)

        reverse = search_railway_trains("HWH", "NDLS")
        self.assertEqual(reverse, [])


if __name__ == "__main__":
    unittest.main()
