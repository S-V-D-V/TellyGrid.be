#!/usr/bin/env python3
"""Bundelt de zenderlogo's uit ChannelLogoCatalog.kt in app/src/main/assets/channel-logos/.

Gebruik: scripts/update-channel-logos.py [--force]

Elk logo wordt één keer gedownload. Een bestaand bestand blijft staan, tenzij je --force
meegeeft. Het script schrijft enkel geldige PNG's en verwijdert logo's die niet meer in de
catalogus staan. Faalt een download, haal die zender dan uit ChannelLogoCatalog.kt: de app
toont dan de zendernaam in de plaats.
"""
import pathlib
import re
import struct
import sys
import time
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
CATALOG = ROOT / "app/src/main/java/io/github/lozza/tellygrid/data/ChannelLogoCatalog.kt"
ASSETS = ROOT / "app/src/main/assets/channel-logos"
USER_AGENT = "TellyGrid.be (https://github.com/S-V-D-V)"
PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def png_size(data):
    """Breedte en hoogte uit de IHDR-chunk, of None als dit geen PNG is."""
    if len(data) < 24 or not data.startswith(PNG_SIGNATURE) or data[12:16] != b"IHDR":
        return None
    return struct.unpack(">II", data[16:24])


def download(url):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": "image/png"})
    with urllib.request.urlopen(request, timeout=20) as response:
        return response.read()


def main(force):
    logos = dict(re.findall(r'"([^"]+)"\s+to\s+"(https://[^"]+)"', CATALOG.read_text()))
    ASSETS.mkdir(parents=True, exist_ok=True)

    for stale in sorted(ASSETS.glob("*.png")):
        if stale.stem not in logos:
            stale.unlink()
            print(f"verwijderd     {stale.name}")

    failed = []
    for channel_id, url in logos.items():
        target = ASSETS / f"{channel_id}.png"
        if target.exists() and not force:
            continue
        try:
            data = download(url)
        except OSError as error:
            failed.append(f"{channel_id}: {error}")
            continue
        size = png_size(data)
        if size is None:
            failed.append(f"{channel_id}: geen PNG ({url})")
            continue
        partial = target.with_suffix(".part")
        partial.write_bytes(data)
        partial.replace(target)
        print(f"{channel_id:14} {size[0]}x{size[1]}  {url}")
        time.sleep(0.2)

    if failed:
        sys.exit("Mislukt, haal deze zenders uit ChannelLogoCatalog.kt:\n  " + "\n  ".join(failed))


if __name__ == "__main__":
    main(force="--force" in sys.argv[1:])
