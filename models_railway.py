"""
RAILSMART - Flask-SQLAlchemy Database Models for Real Indian Railways Data.
Includes Station, Train, TrainRoute, and search integration with NTES verification badges.
"""

from typing import List, Dict, Any, Optional
from flask_sqlalchemy import SQLAlchemy

db = SQLAlchemy()


class Station(db.Model):
    """
    Indian Railways Station Model.
    Table: Station
    """
    __tablename__ = "Station"

    code = db.Column(db.String(10), primary_key=True, index=True)
    name = db.Column(db.String(150), nullable=False, index=True)
    state = db.Column(db.String(100), nullable=True)
    zone = db.Column(db.String(15), nullable=True)
    lat = db.Column(db.Float, nullable=True)
    lon = db.Column(db.Float, nullable=True)

    # Relationships
    origin_trains = db.relationship("Train", foreign_keys="Train.from_code", backref="origin_station", lazy="dynamic")
    destination_trains = db.relationship("Train", foreign_keys="Train.to_code", backref="destination_station", lazy="dynamic")
    route_stops = db.relationship("TrainRoute", backref="station", lazy="dynamic")

    def to_dict(self) -> Dict[str, Any]:
        return {
            "code": self.code,
            "name": self.name,
            "state": self.state,
            "zone": self.zone,
            "lat": self.lat,
            "lon": self.lon
        }


class Train(db.Model):
    """
    Indian Railways Train Model.
    Table: Train
    """
    __tablename__ = "Train"

    number = db.Column(db.String(10), primary_key=True, index=True)
    name = db.Column(db.String(150), nullable=False)
    type = db.Column(db.String(30), nullable=True, index=True)
    from_code = db.Column(db.String(10), db.ForeignKey("Station.code"), nullable=True)
    to_code = db.Column(db.String(10), db.ForeignKey("Station.code"), nullable=True)
    departure = db.Column(db.String(10), nullable=True)
    arrival = db.Column(db.String(10), nullable=True)
    duration_min = db.Column(db.Integer, nullable=True)
    distance_km = db.Column(db.Float, nullable=True)
    zone = db.Column(db.String(15), nullable=True)
    return_train = db.Column(db.String(10), nullable=True)

    # Boolean class flags
    has_1A = db.Column(db.Integer, default=0)
    has_2A = db.Column(db.Integer, default=0)
    has_3A = db.Column(db.Integer, default=0)
    has_SL = db.Column(db.Integer, default=0)
    has_CC = db.Column(db.Integer, default=0)

    # Relationships
    routes = db.relationship("TrainRoute", backref="train", lazy="dynamic", order_by="TrainRoute.seq")

    @property
    def classes(self) -> List[str]:
        """Derives available classes strictly from the boolean flags."""
        res = []
        if self.has_1A: res.append("1A")
        if self.has_2A: res.append("2A")
        if self.has_3A: res.append("3A")
        if self.has_SL: res.append("SL")
        if self.has_CC: res.append("CC")
        return res

    @property
    def is_rajdhani(self) -> bool:
        """Identifies if this service is a Rajdhani express."""
        return (self.type == "Raj") or ("rajdhani" in (self.name or "").lower())

    def to_dict(self) -> Dict[str, Any]:
        return {
            "number": self.number,
            "name": self.name,
            "type": self.type,
            "from_code": self.from_code,
            "to_code": self.to_code,
            "departure": self.departure,
            "arrival": self.arrival,
            "duration_min": self.duration_min,
            "distance_km": self.distance_km,
            "zone": self.zone,
            "return_train": self.return_train,
            "classes": self.classes,
            "is_rajdhani": self.is_rajdhani
        }


class TrainRoute(db.Model):
    """
    Chronological stops for each train.
    Table: TrainRoute
    """
    __tablename__ = "TrainRoute"

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    train_number = db.Column(db.String(10), db.ForeignKey("Train.number"), nullable=False, index=True)
    station_code = db.Column(db.String(10), db.ForeignKey("Station.code"), nullable=False, index=True)
    seq = db.Column(db.Integer, nullable=False)
    arrival = db.Column(db.String(10), nullable=True)
    departure = db.Column(db.String(10), nullable=True)
    day = db.Column(db.Integer, default=1)
    verified = db.Column(db.Integer, default=0)
    source_note = db.Column(db.String(255), nullable=True)

    __table_args__ = (
        db.UniqueConstraint("train_number", "seq", name="uq_train_seq"),
    )

    def to_dict(self) -> Dict[str, Any]:
        return {
            "id": self.id,
            "train_number": self.train_number,
            "station_code": self.station_code,
            "seq": self.seq,
            "arrival": self.arrival,
            "departure": self.departure,
            "day": self.day,
            "verified": bool(self.verified),
            "source_note": self.source_note
        }


def search_railway_trains(from_station: str, to_station: str) -> List[Dict[str, Any]]:
    """
    Search helper for Flask routes:
    Returns trains stopping at both stations with seq(from) < seq(to).
    """
    from_code = from_station.strip().upper()
    to_code = to_station.strip().upper()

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
    WHERE r1.station_code = :from_code AND r2.station_code = :to_code
    ORDER BY r1.day, departure_time;
    """

    result_proxy = db.session.execute(db.text(query), {"from_code": from_code, "to_code": to_code})
    rows = result_proxy.fetchall()
    results = []

    for r in rows:
        classes = []
        if r.has_1A: classes.append("1A")
        if r.has_2A: classes.append("2A")
        if r.has_3A: classes.append("3A")
        if r.has_SL: classes.append("SL")
        if r.has_CC: classes.append("CC")

        is_raj = (r.type == "Raj" or "rajdhani" in (r.name or "").lower())
        segment_verified = (r.from_verified == 1 and r.to_verified == 1)

        verification_notice = None
        if is_raj:
            verification_notice = "Verified on NTES" if segment_verified else "Verify on NTES"

        results.append({
            "train_number": r.number,
            "train_name": r.name,
            "train_type": r.type,
            "from_station_code": r.from_station_code,
            "from_station_name": r.from_station_name,
            "departure_time": r.departure_time,
            "departure_day": r.departure_day,
            "to_station_code": r.to_station_code,
            "to_station_name": r.to_station_name,
            "arrival_time": r.arrival_time,
            "arrival_day": r.arrival_day,
            "classes": classes,
            "is_rajdhani": is_raj,
            "verification_notice": verification_notice,
            "stops_count": r.to_seq - r.from_seq
        })

    return results
