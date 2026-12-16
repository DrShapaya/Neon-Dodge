"""Compose four RuStore cards around unmodified Android captures.

Run from the repository root:
    python tools/make_verified_store_cards.py path/to/captures path/to/output
"""
import argparse
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps

CARDS = (
    ("01-threat.png", "01_gameplay.png", "НЕОНОВЫЕ УГРОЗЫ", "Уходи из зоны поражения", (95, 243, 255)),
    ("02-close-pass.png", "02_enemies.png", "БЛИЗКИЙ ПРОЛЁТ", "Пролетай рядом и наращивай комбо", (255, 116, 216)),
    ("03-modes.png", "03_modes.png", "ТРИ РЕЖИМА", "Классика, Хардкор и Дзен", (164, 107, 255)),
    ("04-result.png", "04_records.png", "ИТОГ ЗАБЕГА", "Счёт, заработанный неон и награды", (255, 215, 94)),
)
FONT = Path("app/src/main/res/font")

def centered(draw, text, y, size, face, color):
    font = ImageFont.truetype(str(FONT / face), size)
    while draw.textlength(text, font=font) > 996:
        size -= 1
        font = ImageFont.truetype(str(FONT / face), size)
    draw.text((540, y), text, fill=color, anchor="mt", font=font)

def make(source, output):
    # Require four unique, same-size raw captures before writing any cards.
    if len({(source / card[0]).read_bytes() for card in CARDS}) != len(CARDS):
        raise ValueError("Use distinct captures for all four cards")
    frames = [Image.open(source / card[0]).convert("RGB") for card in CARDS]
    if len({frame.size for frame in frames}) != 1 or frames[0].width >= frames[0].height:
        raise ValueError("Use four portrait captures of the same device and resolution")
    output.mkdir(parents=True, exist_ok=True)
    for frame, (_, file, heading, sub, accent) in zip(frames, CARDS):
        img = Image.new("RGB", (1080, 1920))
        d = ImageDraw.Draw(img)
        for y in range(1920):
            a = max(0, 1 - abs(y - 630) / 1300)
            d.line((0, y, 1080, y), fill=tuple(round(b + c * a * .12) for b, c in zip((7, 9, 24), accent)))
        for x in range(24, 1060, 72):
            d.line((x, 0, x, 1920), fill=(20, 25, 42))
        centered(d, "NEON DODGE", 46, 30, "unbounded_bold.ttf", accent)
        centered(d, heading, 107, 56, "unbounded_black.ttf", (249, 251, 255))
        centered(d, sub, 187, 32, "unbounded_bold.ttf", (203, 215, 233))
        # Letterbox only. Do not crop or retouch the screenshot, including any ad/banner.
        rendered = ImageOps.contain(frame, (906, 1606), Image.Resampling.LANCZOS)
        x, y = (1080 - rendered.width) // 2, 255 + (1606 - rendered.height) // 2
        d.rounded_rectangle((x - 14, y - 14, x + rendered.width + 13,
                             y + rendered.height + 13), radius=18, outline=accent,
                            fill=(3, 5, 14), width=3)
        img.paste(rendered, (x, y))
        img.save(output / file, optimize=True)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("captures", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    make(args.captures, args.output)
