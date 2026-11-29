#!/usr/bin/env python3
"""Narrows the word space in the app's Onest, app/src/main/res/font/onest.ttf (D-612).

    python3 scripts/onest-space.py

Onest's space is 270 of 1000 units; beside Air's tighter letters the gaps between words read wide, and Compose has
no word spacing on Android 8. The space and the no-break space get SPACE units at weight 400; the font's own
variation (HVAR) still adds its few units at heavier weights. Running it again leaves the file as it is. The font
is under the SIL Open Font License 1.1 with no Reserved Font Name, which allows a modified version.
"""
from pathlib import Path

from fontTools.ttLib import TTFont

SPACE = 230
FONT = Path(__file__).resolve().parent.parent / "app/src/main/res/font/onest.ttf"


def main():
    font = TTFont(FONT, recalcTimestamp=False)
    hmtx = font["hmtx"]
    for glyph in (font.getBestCmap()[0x20], font.getBestCmap()[0xA0]):
        hmtx[glyph] = (SPACE, hmtx[glyph][1])
    font.save(FONT)
    print("space", SPACE, FONT)


if __name__ == "__main__":
    main()
