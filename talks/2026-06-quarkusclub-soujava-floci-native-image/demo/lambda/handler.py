"""
FraudCheck Lambda — triggered by the SQS transactions queue (real event source
mapping). For each transaction it evaluates four fraud rules, then writes the
scored record to DynamoDB (the board's system of record) and a raw receipt to S3.

Endpoint duality: running inside a Floci-spawned container, AWS calls must target
http://host.docker.internal:4566 (injected via the AWS_ENDPOINT_URL env var).
"""
import json
import os
from decimal import Decimal
from datetime import datetime, timezone
from math import radians, sin, cos, asin, sqrt

import boto3
from boto3.dynamodb.conditions import Key

# ── Config (all env-tunable so the presenter can adjust live) ─────────────────
ENDPOINT = os.environ.get("AWS_ENDPOINT_URL", "http://floci:4566")
TX_TABLE = os.environ.get("TX_TABLE", "transactions")
RECEIPTS_BUCKET = os.environ.get("RECEIPTS_BUCKET", "fraud-receipts")

HIGH_AMOUNT = float(os.environ.get("HIGH_AMOUNT", "5000"))
VELOCITY_MAX = int(os.environ.get("VELOCITY_MAX", "5"))
VELOCITY_WINDOW_S = int(os.environ.get("VELOCITY_WINDOW_S", "60"))
SPEED_KMH = float(os.environ.get("SPEED_KMH", "900"))   # implied speed that's "impossible"
BLOCKLIST = {
    c.strip().lower()
    for c in os.environ.get("BLOCKLIST", "Pyongyang,Tehran").split(",")
    if c.strip()
}

# ── AWS clients (boto3, pointed at Floci) ────────────────────────────────────
_session_kwargs = dict(
    endpoint_url=ENDPOINT,
    region_name="us-east-1",
    aws_access_key_id="test",
    aws_secret_access_key="test",
)
dynamodb = boto3.resource("dynamodb", **_session_kwargs)
table = dynamodb.Table(TX_TABLE)
s3 = boto3.client("s3", **_session_kwargs)

# ── City coordinate fallback (the app normally resolves lat/lng already) ──────
_CITIES = {}
try:
    with open(os.path.join(os.path.dirname(__file__), "cities.json")) as fh:
        for c in json.load(fh):
            _CITIES[c["name"].lower()] = (c["lat"], c["lng"])
except Exception as exc:  # noqa: BLE001
    print(f"[WARN] could not load cities.json: {exc}")


def _haversine_km(lat1, lng1, lat2, lng2):
    """Great-circle distance between two points, in kilometers."""
    r = 6371.0
    d_lat = radians(lat2 - lat1)
    d_lng = radians(lng2 - lng1)
    a = sin(d_lat / 2) ** 2 + cos(radians(lat1)) * cos(radians(lat2)) * sin(d_lng / 2) ** 2
    return 2 * r * asin(sqrt(a))


def _coords(tx):
    """Resolve (lat, lng) from the message, falling back to the city table."""
    lat, lng = tx.get("lat"), tx.get("lng")
    if lat is not None and lng is not None:
        return float(lat), float(lng)
    return _CITIES.get(str(tx.get("city", "")).lower(), (None, None))


def _history(user_id, limit=20):
    """This user's most recent prior transactions, newest first."""
    resp = table.query(
        KeyConditionExpression=Key("user_id").eq(user_id),
        ScanIndexForward=False,
        Limit=limit,
    )
    return resp.get("Items", [])


def _evaluate(tx, history):
    """Run the four rules; return (verdict, [rule names], reason string)."""
    rules, reasons = [], []
    amount = float(tx.get("amount", 0) or 0)
    city = str(tx.get("city", ""))
    ts = int(tx.get("ts", 0))
    lat, lng = _coords(tx)

    # R1 — High amount
    if amount > HIGH_AMOUNT:
        rules.append("high_amount")
        reasons.append(f"amount ${amount:,.2f} > ${HIGH_AMOUNT:,.0f}")

    # R4 — Blocklisted location
    if city.lower() in BLOCKLIST:
        rules.append("blocklisted_location")
        reasons.append(f"location '{city}' is high-risk")

    # R2 — Impossible travel (vs the single most recent prior transaction)
    if history and lat is not None and lng is not None:
        prev = history[0]
        p_lat, p_lng = prev.get("lat"), prev.get("lng")
        p_ts = int(prev.get("ts", 0))
        if p_lat is not None and p_lng is not None:
            dist = _haversine_km(float(p_lat), float(p_lng), lat, lng)
            hours = (ts - p_ts) / 3_600_000.0
            if dist > 1.0 and (hours <= 0 or dist / hours > SPEED_KMH):
                speed = float("inf") if hours <= 0 else dist / hours
                rules.append("impossible_travel")
                speed_txt = "instant" if hours <= 0 else f"{speed:,.0f} km/h"
                reasons.append(
                    f"{dist:,.0f} km from {prev.get('city', '?')} in "
                    f"{max(hours, 0) * 60:,.1f} min ({speed_txt})"
                )

    # R3 — Velocity (this tx + prior tx inside the window)
    window_start = ts - VELOCITY_WINDOW_S * 1000
    recent = [h for h in history if int(h.get("ts", 0)) >= window_start]
    if len(recent) + 1 > VELOCITY_MAX:
        rules.append("velocity")
        reasons.append(
            f"{len(recent) + 1} tx in {VELOCITY_WINDOW_S}s (max {VELOCITY_MAX})"
        )

    verdict = "FRAUD" if rules else "OK"
    return verdict, rules, "; ".join(reasons)


def _store(tx, verdict, rules, reason):
    """Persist the scored transaction to DynamoDB + a receipt to S3."""
    ts = int(tx.get("ts", 0))
    tx_id = tx["tx_id"]
    user_id = tx["user_id"]
    lat, lng = _coords(tx)
    processed_at = datetime.now(timezone.utc).isoformat()

    item = {
        "user_id": user_id,
        "sort_key": f"{ts:013d}#{tx_id}",
        "tx_id": tx_id,
        "amount": Decimal(str(tx.get("amount", 0))),
        "city": tx.get("city", "unknown"),
        "lat": Decimal(str(lat)) if lat is not None else None,
        "lng": Decimal(str(lng)) if lng is not None else None,
        "ts": ts,
        "verdict": verdict,
        "rules": rules,
        "reason": reason,
        "processed_at": processed_at,
    }
    table.put_item(Item={k: v for k, v in item.items() if v is not None})

    receipt = {
        "tx": tx,
        "verdict": verdict,
        "rules": rules,
        "reason": reason,
        "processed_at": processed_at,
    }
    s3.put_object(
        Bucket=RECEIPTS_BUCKET,
        Key=f"receipts/{user_id}/{tx_id}.json",
        Body=json.dumps(receipt, default=str).encode("utf-8"),
        ContentType="application/json",
    )


def handler(event, context):
    processed, errors = [], []

    records = event.get("Records", [event])
    print(f"[INVOKE] received {len(records)} record(s) from SQS")

    for record in records:
        try:
            tx = json.loads(record["body"]) if "body" in record else record
            print(f"[RECV] {tx.get('tx_id')} user={tx.get('user_id')} "
                  f"${tx.get('amount')} {tx.get('city')}")

            history = _history(tx["user_id"])
            print(f"[HIST] {tx.get('tx_id')} found {len(history)} prior tx for {tx.get('user_id')}")

            verdict, rules, reason = _evaluate(tx, history)
            _store(tx, verdict, rules, reason)
            print(f"[STORE] {tx.get('tx_id')} -> DynamoDB:{TX_TABLE} + "
                  f"S3:{RECEIPTS_BUCKET}/receipts/{tx.get('user_id')}/{tx.get('tx_id')}.json")

            processed.append({"tx_id": tx["tx_id"], "verdict": verdict, "rules": rules})
            tag = "FRAUD" if verdict == "FRAUD" else "OK"
            print(f"[{tag}] {tx['tx_id']} user={tx['user_id']} "
                  f"${tx.get('amount')} {tx.get('city')} -> {reason or 'clean'}")
        except Exception as exc:  # noqa: BLE001
            errors.append(str(exc))
            print(f"[ERR] {exc}")

    print(f"[DONE] processed={len(processed)} errors={len(errors)}")
    return {"statusCode": 200, "body": json.dumps({"processed": processed, "errors": errors})}
