"""Writes the Flemish channel list of the add-on, flanders.m3u, from the table flanders.tsv.

The table has one row per app that can open a channel, in the order the add-on tries them. The
rows of one channel sit together and agree on its number, name and group. An empty link opens the
app's start screen (app://<package>). status says how sure a link is: proven (the app's manifest
accepts it), tested (played on a TV), inferred (not tried on a TV yet) or home (no link).

  python3 lineup/make_m3u.py          write lineup/flanders.m3u and the copy bundled in the app
  python3 lineup/make_m3u.py --check  fail when the table has a mistake or a file is out of date
  python3 lineup/make_m3u.py --adb    print the adb commands that open each entry on a TV
"""
import csv
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
TABLE = HERE / "flanders.tsv"
OUTPUTS = [HERE / "flanders.m3u", HERE.parent / "app" / "src" / "main" / "assets" / "flanders.m3u"]
# The guide's channel list. It lives outside the add-on, so it is only checked when it is there.
GUIDE_CHANNELS = HERE.parent.parent / "epg" / "flanders.channels.xml"
GUIDE_URL = "https://s-v-d-v.github.io/TellyGrid.be/guide.xml"
# One logo per channel, bundled in the app and named after its tvg_id, so a TV never fetches one.
LOGOS = HERE.parent / "app" / "src" / "main" / "assets" / "logos"
LOGO_URL = "file:///android_asset/logos/{}.png"
COLUMNS = ["tvg_id", "number", "name", "group", "app", "link", "status"]
PACKAGE = re.compile(r"[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+")
LINK = re.compile(r"[a-z][a-z0-9+.-]*://[^\s\"]+")


def read_rows():
    with TABLE.open(newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f, delimiter="\t")
        if reader.fieldnames != COLUMNS:
            sys.exit(f"{TABLE.name}: the columns must be {COLUMNS}, not {reader.fieldnames}")
        return list(reader)


def mistakes(rows):
    found = []
    channels = {}
    apps = set()
    previous = None
    for line, r in enumerate(rows, start=2):
        at = f"{TABLE.name}:{line}"
        if None in r or None in r.values():
            found.append(f"{at}: needs exactly {len(COLUMNS)} tab-separated columns")
            continue
        empty = [k for k in COLUMNS if k != "link" and not r[k]]
        if empty:
            found.append(f"{at}: empty {', '.join(empty)}")
        if any('"' in v for v in r.values()):
            found.append(f'{at}: a " would break the M3U attributes')
        if not PACKAGE.fullmatch(r["app"]):
            found.append(f"{at}: {r['app']!r} is not an Android package name")
        link = r["link"]
        if link and (not LINK.fullmatch(link) or link.startswith(("file:", "content:", "app:"))):
            found.append(f"{at}: {link!r} is not a link an app can be given")
        if r["status"] not in (("proven", "tested", "inferred") if link else ("home",)):
            found.append(f"{at}: status must be home for an empty link, else proven, tested or inferred")
        key = r["tvg_id"]
        if (key, r["app"]) in apps:
            found.append(f"{at}: {key} has {r['app']} twice")
        apps.add((key, r["app"]))
        if key in channels:
            if previous != key:
                found.append(f"{at}: the rows of {key} must sit together")
            first = channels[key]
            if (first["number"], first["name"], first["group"]) != (r["number"], r["name"], r["group"]):
                found.append(f"{at}: number, name and group of {key} differ from its first row")
        else:
            channels[key] = r
            if not (LOGOS / f"{key}.png").is_file():
                found.append(f"{at}: no logo {LOGOS.relative_to(HERE.parent)}/{key}.png")
        previous = key
    numbers = [c["number"] for c in channels.values()]
    for n in sorted({n for n in numbers if numbers.count(n) > 1}):
        found.append(f"{TABLE.name}: number {n} is used by more than one channel")
    if GUIDE_CHANNELS.exists():
        guide = {c.get("id") for c in ET.parse(GUIDE_CHANNELS).getroot().iter("channel")}
        if guide != set(channels):
            found.append(f"{TABLE.name}: tvg_id differs from {GUIDE_CHANNELS.name}: only in the table "
                         f"{sorted(set(channels) - guide)}, only in the guide {sorted(guide - set(channels))}")
    return found


def m3u(rows):
    lines = [f'#EXTM3U url-tvg="{GUIDE_URL}"']
    for r in rows:
        lines.append(f'#EXTINF:-1 tvg-id="{r["tvg_id"]}" tvg-chno="{r["number"]}" '
                     f'tvg-logo="{LOGO_URL.format(r["tvg_id"])}" group-title="{r["group"]}" tvg-app="{r["app"]}",{r["name"]}')
        lines.append(r["link"] or f"app://{r['app']}")
    return "\n".join(lines) + "\n"


def adb(rows):
    """Opens each entry the way the add-on does: the link sent to that app only, or the app's start screen."""
    lines = []
    for r in rows:
        lines.append(f"# {r['name']} ({r['number']}), {r['app']}, {r['status']}")
        if r["link"]:
            lines.append(f"adb shell am start -W -a android.intent.action.VIEW -d '{r['link']}' {r['app']}")
        else:
            lines.append(f"adb shell monkey -p {r['app']} -c android.intent.category.LEANBACK_LAUNCHER "
                         f"-c android.intent.category.LAUNCHER 1")
    return "\n".join(lines) + "\n"


def main():
    rows = read_rows()
    found = mistakes(rows)
    if found:
        sys.exit("\n".join(found))
    if "--adb" in sys.argv[1:]:
        print(adb(rows), end="")
        return
    text = m3u(rows)
    names = ", ".join(str(p.relative_to(HERE.parent)) for p in OUTPUTS)
    if "--check" in sys.argv[1:]:
        stale = [str(p.relative_to(HERE.parent)) for p in OUTPUTS if not p.exists() or p.read_text(encoding="utf-8") != text]
        if stale:
            sys.exit(f"Out of date with {TABLE.name}, run lineup/make_m3u.py: {', '.join(stale)}")
        print(f"{names} match {TABLE.name}")
        return
    for p in OUTPUTS:
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(text, encoding="utf-8")
    print(f"Wrote {len(rows)} entries for {len({r['tvg_id'] for r in rows})} channels to {names}")


main()
