#!/usr/bin/env python3
"""Filtert een XMLTV-gids tot de zenders in een kanalenlijst.

Gebruik: scripts/filter-guide.py <kanalen.xml> <bron.xml[.gz]> <uit.xml>

Gebruikt door scripts/update-guide.sh (lokaal) en .github/workflows/guide.yml (GitHub Pages).
De weergavenaam komt uit de kanalenlijst, niet uit de bron. Het script faalt als een zender
geen programma's heeft, zodat een gewijzigde zender-id bij open-epg niet ongemerkt blijft.
"""
import collections
import gzip
import sys
import xml.etree.ElementTree as ET


def open_source(path):
    with open(path, "rb") as f:
        gzipped = f.read(2) == b"\x1f\x8b"
    return gzip.open(path) if gzipped else open(path, "rb")


def main(channels_path, source_path, output_path):
    wanted = {c.get("id"): c.text for c in ET.parse(channels_path).getroot().iter("channel")}
    with open_source(source_path) as source:
        src = ET.parse(source).getroot()

    out = ET.Element("tv", src.attrib)
    for ch in src.findall("channel"):
        if ch.get("id") in wanted:
            for name in ch.findall("display-name"):
                name.text = wanted[ch.get("id")]
            out.append(ch)
    counts = collections.Counter()
    for p in src.findall("programme"):
        if p.get("channel") in wanted:
            out.append(p)
            counts[p.get("channel")] += 1

    ET.indent(out)
    ET.ElementTree(out).write(output_path, encoding="utf-8", xml_declaration=True)
    for cid, name in wanted.items():
        print(f"{name:14} {counts[cid]:4} programma's")
    missing = [wanted[c] for c in wanted if counts[c] == 0]
    if missing:
        sys.exit(f"Geen programma's voor: {', '.join(missing)}")


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit("Gebruik: scripts/filter-guide.py <kanalen.xml> <bron.xml[.gz]> <uit.xml>")
    main(*sys.argv[1:])
