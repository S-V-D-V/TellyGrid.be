"""Cuts the test fixture app/src/test/resources/flanders-guide.xml out of a full open-epg guide.

It keeps each channel's id and name and its first two programmes with title and times only: enough
to prove the channel list and the guide use the same ids, and no more of the guide data than that.

Usage: python3 tools/make_guide_fixture.py <guide.xml> app/src/test/resources/flanders-guide.xml
"""
import sys
import xml.etree.ElementTree as ET

PER_CHANNEL = 2

src, out = sys.argv[1], sys.argv[2]
tv = ET.parse(src).getroot()
fixture = ET.Element("tv", {"generator-info-name": "flanders-guide fixture, cut from open-epg by tools/make_guide_fixture.py"})
channels = tv.findall("channel")
for ch in channels:
    c = ET.SubElement(fixture, "channel", {"id": ch.get("id")})
    ET.SubElement(c, "display-name").text = ch.findtext("display-name")
kept = {ch.get("id"): 0 for ch in channels}
for p in tv.findall("programme"):
    cid = p.get("channel")
    if kept.get(cid, PER_CHANNEL) >= PER_CHANNEL:
        continue
    kept[cid] += 1
    q = ET.SubElement(fixture, "programme", {"start": p.get("start"), "stop": p.get("stop"), "channel": cid})
    ET.SubElement(q, "title").text = p.findtext("title")
ET.indent(fixture)
ET.ElementTree(fixture).write(out, encoding="utf-8", xml_declaration=True)
print(f"{len(channels)} channels, {sum(kept.values())} programmes -> {out}")
