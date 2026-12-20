"""Create clean marketing screenshots by removing the live ad banner.

The app still contains ads; this only removes the ad region from promotional
mockups so the store cards focus on the game UI.
"""
from pathlib import Path
from PIL import Image, ImageStat


ROOT = Path(__file__).resolve().parents[1]
RAW = ROOT / "store" / "screenshots-raw"
# The inner display of the promo phone is 644x1431. Prepare captures for that
# viewport ratio so the generator can place them pixel-uniformly without a
# dark letterbox at the top or bottom.
TARGET_SCREEN_RATIO = 644 / 1431


def find_banner_bottom(image: Image.Image) -> int:
    small = image.convert("RGB").resize((64, 128))
    candidates = []
    for y in range(6, min(42, small.height)):
        row = small.crop((0, y, small.width, y + 1))
        mean = sum(ImageStat.Stat(row).mean) / 3.0
        if mean > 135:
            candidates.append(y)
    if not candidates:
        return 0
    bottom = max(candidates)
    # Leave a safety margin because ad creatives often have a soft shadow or
    # rounded bottom edge that is still bright for a few rows.
    return int(bottom / small.height * image.height) + 36


def sanitize(name: str) -> None:
    src = RAW / name
    dst = RAW / ("clean-" + name)
    image = Image.open(src).convert("RGB")
    top = find_banner_bottom(image)
    if top <= 0 or top >= image.height - 200:
        top = 0
    # Keep native pixels and aspect ratio. Crop the sides to the exact phone
    # viewport ratio; the card generator then performs one uniform fit with no
    # letterbox. This crop must never be stretched.
    content = image.crop((0, top, image.width, image.height))
    target_width = min(content.width, int(round(content.height * TARGET_SCREEN_RATIO)))
    left = (content.width - target_width) // 2
    content = content.crop((left, 0, left + target_width, content.height))
    content.save(dst, optimize=True)


if __name__ == "__main__":
    for filename in ("01-menu.png", "02-gameplay.png", "04-game-over.png"):
        sanitize(filename)
        print("saved", filename)
