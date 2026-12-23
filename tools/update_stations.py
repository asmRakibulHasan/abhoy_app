#!/usr/bin/env python3
"""Rebuilds app/src/main/assets/stations.json from OpenStreetMap.

Usage: python3 tools/update_stations.py [folder with police.json, fire_station.json, hospital.json]
Without a folder it downloads the three lists from the Overpass API.

Data (c) OpenStreetMap contributors, ODbL. Phone numbers are volunteer entries, not verified.
"""
import json
import math
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

OUTPUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/stations.json"
KINDS = {"police": "Police", "fire_station": "Fire", "hospital": "Hospital"}
QUERY = """[out:json][timeout:90];area['ISO3166-1'='BD'][admin_level=2]->.a;
nwr[amenity=%s](area.a);out center tags;"""

# Places that carry the tag but cannot help in an emergency.
EXCLUDED = {
    "police": r"traff?ic|\bdc office|battalion|reserve force|police line|academy|prosecution|police super|commission|"
              r"comission|intelligence|garrison|garison|quarter|mosque|housing|training|barrack|school|hospital",
    "fire_station": r"mosque|training|quarter|school",
    "hospital": r"\beye\b|dental|dentist|homeo|physio|veterinary|animal|\bpets?\b|mosque|school|cabin block|"
                r"\bbuilding\b|ophthalm|hearing|mental|psychiatr|hostel|পুরাতন|চক্ষু|ডেন্টাল|হোমিও",
}
BANGLA = re.compile(r"[\u0980-\u09ff]")


def download(kind):
    body = urllib.parse.urlencode({"data": QUERY % kind}).encode()
    request = urllib.request.Request(
        "https://overpass-api.de/api/interpreter", body, {"User-Agent": "osm-station-export/1.0"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(request, timeout=120) as reply:
                return json.load(reply)
        except urllib.error.HTTPError as error:
            if error.code not in (429, 502, 504) or attempt == 4:
                raise
            time.sleep(15 * (attempt + 1))


def phone(tags):
    """First usable Bangladesh number as +880..., or None. Foreign and short numbers are dropped."""
    for key in ("phone", "contact:phone", "contact:mobile", "mobile"):
        for part in re.split(r"[;,/]", tags.get(key, "")):
            digits = re.sub(r"\D", "", re.split(r"ext", part, flags=re.I)[0])
            digits = re.sub(r"^(00)?880?", "", digits) if re.match(r"(00)?880", digits) else digits
            digits = digits.lstrip("0")
            if re.fullmatch(r"1[3-9]\d{8}", digits) or re.fullmatch(r"[2-9]\d{7,9}", digits):
                return "+880" + digits
    return None


def clean(name):
    name = re.sub(r",\s*(fire station|hospital|state police|federal police|general hospital)\b.*$", "", name, flags=re.I)
    return re.sub(r"\s+", " ", name).strip(" ,.")[:80]


def metres(a, b):
    x = math.radians(b["lon"] - a["lon"]) * math.cos(math.radians((a["lat"] + b["lat"]) / 2))
    return 6371000 * math.hypot(x, math.radians(b["lat"] - a["lat"]))


def same_place(a, b):
    """One station is often mapped twice, as a point and as a building."""
    if a["type"] != b["type"] or abs(a["lat"] - b["lat"]) > 0.002 or metres(a, b) > 150:
        return False
    if a["type"] != "Hospital":
        return True
    return not a.get("name") or not b.get("name") or a["name"].lower() == b["name"].lower()


def convert(kind, elements):
    for element in elements:
        tags = element.get("tags", {})
        names = " ".join(v for k, v in tags.items() if k == "name" or k.startswith("name:"))
        if re.search(EXCLUDED[kind], names, re.I) or tags.get("emergency") == "no":
            continue
        if any(k.startswith(("disused", "abandoned", "demolished")) for k in tags):
            continue
        point = element.get("center", element)
        name = clean(tags.get("name:en") or tags.get("name", ""))
        bangla = clean(tags.get("name:bn") or (name if BANGLA.search(name) else ""))
        station = {"type": KINDS[kind], "lat": round(point["lat"], 5), "lon": round(point["lon"], 5)}
        if name:
            station["name"] = name
        if bangla and bangla != name:
            station["nameBn"] = bangla
        if number := phone(tags):
            station["phone"] = number
        yield station


def main():
    folder = Path(sys.argv[1]) if len(sys.argv) > 1 else None
    stations, date = [], ""
    for kind in KINDS:
        data = json.loads((folder / f"{kind}.json").read_text()) if folder else download(kind)
        date = data["osm3s"]["timestamp_osm_base"][:10]
        kept = []
        # Entries with a phone and a name come first, so they win over their duplicates.
        for station in sorted(convert(kind, data["elements"]), key=lambda s: ("phone" not in s, "name" not in s)):
            if not any(same_place(station, other) for other in kept):
                kept.append(station)
        if len(kept) < 100:
            sys.exit(f"Only {len(kept)} {kind} entries: the download looks incomplete. Nothing was changed.")
        print(f"{kind}: {len(data['elements'])} in OSM, {len(kept)} kept, {sum('phone' in s for s in kept)} with phone")
        stations += kept
    stations.sort(key=lambda s: (s["type"], s["lat"], s["lon"]))
    lines = ",\n".join(json.dumps(s, ensure_ascii=False, separators=(",", ":")) for s in stations)
    OUTPUT.write_text(f'{{"date":"{date}","stations":[\n{lines}\n]}}\n', encoding="utf-8")


if __name__ == "__main__":
    main()
