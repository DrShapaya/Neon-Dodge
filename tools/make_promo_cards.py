"""
Neon Dodge - RuStore Marketing Promotional Cards Generator (Cyber-Titan Re-Design Edition)
Brand new futuristic visual style:
1. Fresh in-game screenshots from the running APK (Menu, Gameplay, Workshop 2.0, Game Over).
2. Deep 3D Perspective Cyber-Grid floor + volumetric cosmic ambient lighting.
3. Holographic Cyber-Terminal device frame with corner HUD brackets and neon edge glow.
4. Futuristic chamfered badges and HUD telemetry callouts.
5. Strict unified template across all 4 cards (identical screen dimensions & position).
6. Multi-layered Photoshop (.psd) files with 9 independent, editable layers.
7. Separate PNG layer exports for complete customization.
"""

import os
import math
import random
import argparse
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

import pytoshop
from pytoshop import enums
from pytoshop.user import nested_layers

# ==============================================================================
# UNIFIED LAYOUT TEMPLATE (STRICT CONSTANTS ACROSS ALL CARDS)
# ==============================================================================
W, H = 1080, 1920

# Phone Mockup Outer Bounds (Uniform for all cards)
PHONE_W = 680
PHONE_H = 1475
PHONE_X = (W - PHONE_W) // 2   # 200
PHONE_Y = 240
PHONE_RADIUS = 44

# Inner Display Bounds (Uniform for all cards)
BEZEL_X = 18
BEZEL_Y = 22
SCREEN_X = PHONE_X + BEZEL_X   # 218
SCREEN_Y = PHONE_Y + BEZEL_Y   # 262
SCREEN_W = PHONE_W - BEZEL_X * 2  # 644
SCREEN_H = PHONE_H - BEZEL_Y * 2  # 1431
SCREEN_RADIUS = 30

# Header Grid (Uniform for all cards)
HEADER_TAG_Y = 88
TITLE_Y = 155
SUBTITLE_Y = 222

# Bottom Badges Grid (Uniform for all cards)
BADGES_Y = 1750
BADGE_LEFT_X = 330
BADGE_RIGHT_X = 730

# Authentic Game Color Palette
C_CYAN = (95, 243, 255)
C_MAGENTA = (255, 79, 216)
C_VIOLET = (164, 107, 255)
C_ORANGE = (255, 158, 79)
C_LIME = (182, 255, 92)
C_GOLD = (255, 215, 94)
C_RED = (255, 79, 106)
C_MINT = (124, 249, 208)
C_WHITE = (255, 255, 255)

FONT_BLACK_PATH = "app/src/main/res/font/unbounded_black.ttf"
FONT_BOLD_PATH = "app/src/main/res/font/unbounded_bold.ttf"

def load_fonts():
    return {
        "title_large": ImageFont.truetype(FONT_BLACK_PATH, 58),
        "sub": ImageFont.truetype(FONT_BOLD_PATH, 23),
        "pill": ImageFont.truetype(FONT_BOLD_PATH, 19),
        "tag": ImageFont.truetype(FONT_BOLD_PATH, 15),
        "callout": ImageFont.truetype(FONT_BOLD_PATH, 14),
    }

# ==============================================================================
# LAYER 1: BACKGROUND (GRADIENT + PERSPECTIVE CYBER GRID + STARS)
# ==============================================================================
def render_layer_background(top_color, mid_color, bottom_color, accent_color, seed=42):
    layer = Image.new("RGBA", (W, H))

    # 1. Smooth 3-stop vertical gradient
    for y in range(H):
        if y < H * 0.42:
            t = y / (H * 0.42)
            r = int(top_color[0] * (1 - t) + mid_color[0] * t)
            g = int(top_color[1] * (1 - t) + mid_color[1] * t)
            b = int(top_color[2] * (1 - t) + mid_color[2] * t)
        else:
            t = (y - H * 0.42) / (H * 0.58)
            r = int(mid_color[0] * (1 - t) + bottom_color[0] * t)
            g = int(mid_color[1] * (1 - t) + bottom_color[1] * t)
            b = int(mid_color[2] * (1 - t) + bottom_color[2] * t)
        layer.paste((r, g, b, 255), [0, y, W, y + 1])

    # 2. 3D Perspective Cyber-Grid Floor in the lower half
    grid_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grid_layer)
    horizon_y = 1250
    vanish_x, vanish_y = W // 2, 1050

    # Perspective horizontal depth lines (exponential spacing)
    for i in range(16):
        t = (i / 15.0) ** 2.2
        ly = int(horizon_y + t * (H - horizon_y))
        alpha = int(10 + t * 45)
        gd.line([(0, ly), (W, ly)], fill=(accent_color[0], accent_color[1], accent_color[2], alpha), width=1)

    # Perspective radial lines spreading outwards
    num_radials = 24
    for i in range(num_radials + 1):
        target_x = int(-200 + i * (W + 400) / num_radials)
        alpha = random.randint(15, 40)
        gd.line([(vanish_x, vanish_y), (target_x, H)],
                fill=(accent_color[0], accent_color[1], accent_color[2], 26), width=1)

    # Subtle horizontal hex pattern in upper half
    for y in range(0, horizon_y, 140):
        gd.line([(0, y), (W, y)], fill=(255, 255, 255, 6), width=1)
    for x in range(0, W, 140):
        gd.line([(x, 0), (x, horizon_y)], fill=(255, 255, 255, 6), width=1)

    layer = Image.alpha_composite(layer, grid_layer)

    # 3. Twinkling starfield
    random.seed(seed)
    stars = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(stars)
    for _ in range(210):
        x = random.randint(0, W - 1)
        y = random.randint(0, H - 1)
        size = random.choice([1, 1, 1, 2, 2, 3])
        alpha = random.randint(50, 240)
        c = random.choice([
            (255, 255, 255, alpha),
            (200, 240, 255, alpha),
            (255, 220, 240, alpha),
            (220, 255, 240, alpha),
            (255, 245, 180, alpha)
        ])
        sdraw.ellipse([x, y, x + size, y + size], fill=c)
        if size == 3 and random.random() < 0.35:
            flare_col = (255, 255, 255, alpha // 2)
            sdraw.line([x - 5, y + 1, x + 7, y + 1], fill=flare_col, width=1)
            sdraw.line([x + 1, y - 5, x + 1, y + 7], fill=flare_col, width=1)

    layer = Image.alpha_composite(layer, stars)
    return layer

# ==============================================================================
# LAYER 2: NEBULAE & BACK-GLOW (ATMOSPHERE)
# ==============================================================================
def render_layer_nebula(blooms, celebration_rays=False, ray_color=C_GOLD, accent_color=C_CYAN):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))

    # Ambient neon back-glow directly behind the phone
    back_glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bg_draw = ImageDraw.Draw(back_glow)
    bg_draw.rounded_rectangle([PHONE_X - 40, PHONE_Y - 30, PHONE_X + PHONE_W + 40, PHONE_Y + PHONE_H + 30],
                              radius=80, fill=(accent_color[0], accent_color[1], accent_color[2], 75))
    back_glow = back_glow.filter(ImageFilter.GaussianBlur(90))
    layer = Image.alpha_composite(layer, back_glow)

    if celebration_rays:
        cx, cy = W // 2, PHONE_Y + PHONE_H // 2
        num_rays = 22
        ray_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        rd = ImageDraw.Draw(ray_layer)
        for i in range(num_rays):
            a1 = i * 2 * math.pi / num_rays
            a2 = a1 + math.pi / num_rays * 0.40
            r = 1150
            p1 = (cx, cy)
            p2 = (cx + r * math.cos(a1), cy + r * math.sin(a1))
            p3 = (cx + r * math.cos(a2), cy + r * math.sin(a2))
            rd.polygon([p1, p2, p3], fill=(ray_color[0], ray_color[1], ray_color[2], 30))
        ray_layer = ray_layer.filter(ImageFilter.GaussianBlur(24))
        layer = Image.alpha_composite(layer, ray_layer)

    if blooms:
        neb_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        nd = ImageDraw.Draw(neb_layer)
        for cx, cy, rad, col in blooms:
            nd.ellipse([cx - rad, cy - rad, cx + rad, cy + rad], fill=col)
        neb_layer = neb_layer.filter(ImageFilter.GaussianBlur(150))
        layer = Image.alpha_composite(layer, neb_layer)

    return layer

# ==============================================================================
# LAYER 3: PHONE DROP SHADOW
# ==============================================================================
def render_layer_phone_shadow(accent_color):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.rounded_rectangle([PHONE_X + 12, PHONE_Y + 32, PHONE_X + PHONE_W - 12, PHONE_Y + PHONE_H + 46],
                        radius=PHONE_RADIUS + 4, fill=(0, 0, 0, 210))
    d.rounded_rectangle([PHONE_X + 24, PHONE_Y + 40, PHONE_X + PHONE_W - 24, PHONE_Y + PHONE_H + 34],
                        radius=PHONE_RADIUS, fill=(accent_color[0], accent_color[1], accent_color[2], 65))
    return layer.filter(ImageFilter.GaussianBlur(42))

# ==============================================================================
# LAYER 4: CYBER-TERMINAL FRAME WITH HUD BRACKETS & NEON BEZEL
# ==============================================================================
def render_layer_phone_body(accent_color):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    # 1. Outer Dark Chassis with subtle metallic rim
    d.rounded_rectangle([PHONE_X, PHONE_Y, PHONE_X + PHONE_W, PHONE_Y + PHONE_H],
                        radius=PHONE_RADIUS, fill=(10, 14, 24, 255),
                        outline=(38, 48, 72, 255), width=3)
    d.rounded_rectangle([PHONE_X + 3, PHONE_Y + 3, PHONE_X + PHONE_W - 3, PHONE_Y + PHONE_H - 3],
                        radius=PHONE_RADIUS - 2, outline=(18, 24, 38, 255), width=2)

    # 2. Glowing Neon Border around the inner screen cutout
    glow_border = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gbd = ImageDraw.Draw(glow_border)
    gbd.rounded_rectangle([SCREEN_X - 1, SCREEN_Y - 1, SCREEN_X + SCREEN_W + 1, SCREEN_Y + SCREEN_H + 1],
                          radius=SCREEN_RADIUS + 1,
                          outline=(accent_color[0], accent_color[1], accent_color[2], 180), width=3)
    glow_border = glow_border.filter(ImageFilter.GaussianBlur(6))
    layer = Image.alpha_composite(layer, glow_border)

    # 3. Crisp inner screen bezel outline
    d = ImageDraw.Draw(layer)
    d.rounded_rectangle([SCREEN_X, SCREEN_Y, SCREEN_X + SCREEN_W, SCREEN_Y + SCREEN_H],
                        radius=SCREEN_RADIUS,
                        outline=(accent_color[0], accent_color[1], accent_color[2], 230), width=2)

    # 4. HUD Corner Brackets around the device [ ... ]
    bracket_len = 36
    bracket_pad = 12
    bx1 = PHONE_X - bracket_pad
    by1 = PHONE_Y - bracket_pad
    bx2 = PHONE_X + PHONE_W + bracket_pad
    by2 = PHONE_Y + PHONE_H + bracket_pad
    b_col = (accent_color[0], accent_color[1], accent_color[2], 240)

    # Top-Left Bracket
    d.line([(bx1, by1), (bx1 + bracket_len, by1)], fill=b_col, width=3)
    d.line([(bx1, by1), (bx1, by1 + bracket_len)], fill=b_col, width=3)
    # Top-Right Bracket
    d.line([(bx2, by1), (bx2 - bracket_len, by1)], fill=b_col, width=3)
    d.line([(bx2, by1), (bx2, by1 + bracket_len)], fill=b_col, width=3)
    # Bottom-Left Bracket
    d.line([(bx1, by2), (bx1 + bracket_len, by2)], fill=b_col, width=3)
    d.line([(bx1, by2), (bx1, by2 - bracket_len)], fill=b_col, width=3)
    # Bottom-Right Bracket
    d.line([(bx2, by2), (bx2 - bracket_len, by2)], fill=b_col, width=3)
    d.line([(bx2, by2), (bx2, by2 - bracket_len)], fill=b_col, width=3)

    # 5. Side Telemetry Tick Marks
    for i in range(5):
        ty = PHONE_Y + 300 + i * 220
        d.line([(PHONE_X - 6, ty), (PHONE_X - 2, ty)], fill=b_col, width=2)
        d.line([(PHONE_X + PHONE_W + 2, ty), (PHONE_X + PHONE_W + 6, ty)], fill=b_col, width=2)

    # 6. Camera Punch Hole & Top Speaker
    cx = W // 2
    d.ellipse([cx - 7, SCREEN_Y + 14, cx + 7, SCREEN_Y + 28], fill=(6, 8, 14, 255), outline=(32, 42, 62, 255), width=1)
    d.ellipse([cx - 2, SCREEN_Y + 18, cx + 2, SCREEN_Y + 22], fill=(accent_color[0], accent_color[1], accent_color[2], 140))
    d.rounded_rectangle([cx - 32, PHONE_Y + 8, cx + 32, PHONE_Y + 12], radius=2, fill=(26, 34, 48, 255))

    return layer

# ==============================================================================
# LAYER 5: GAME SCREEN DISPLAY (UNIFORM FIT)
# ==============================================================================
def render_layer_screen(screenshot_path):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    if not os.path.exists(screenshot_path):
        return layer

    sc_img = Image.open(screenshot_path).convert("RGBA")
    
    fit_scale = min(SCREEN_W / sc_img.width, SCREEN_H / sc_img.height)
    fit_w = max(1, int(round(sc_img.width * fit_scale)))
    fit_h = max(1, int(round(sc_img.height * fit_scale)))
    sc_resized = sc_img.resize((fit_w, fit_h), Image.Resampling.LANCZOS)
    
    screen_canvas = Image.new("RGBA", (SCREEN_W, SCREEN_H), (5, 8, 20, 255))
    screen_canvas.alpha_composite(sc_resized, ((SCREEN_W - fit_w) // 2, (SCREEN_H - fit_h) // 2))

    mask = Image.new("L", (SCREEN_W, SCREEN_H), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, SCREEN_W, SCREEN_H], radius=SCREEN_RADIUS, fill=255)

    layer.paste(screen_canvas, (SCREEN_X, SCREEN_Y), mask)
    return layer

# ==============================================================================
# LAYER 6: SCREEN GLASS GLARE
# ==============================================================================
def render_layer_screen_glare():
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sheen = Image.new("RGBA", (SCREEN_W, SCREEN_H), (0, 0, 0, 0))
    shd = ImageDraw.Draw(sheen)
    sheen_poly = [
        (0, 0),
        (int(SCREEN_W * 0.85), 0),
        (0, int(SCREEN_H * 0.48))
    ]
    shd.polygon(sheen_poly, fill=(255, 255, 255, 18))

    mask = Image.new("L", (SCREEN_W, SCREEN_H), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle([0, 0, SCREEN_W, SCREEN_H], radius=SCREEN_RADIUS, fill=255)

    layer.paste(sheen, (SCREEN_X, SCREEN_Y), mask)
    return layer

# ==============================================================================
# LAYER 7: 3D POPOUT VECTOR GAME ELEMENTS
# ==============================================================================
def draw_neon_orb(canvas, cx, cy, radius, primary_color=C_CYAN, trail=True, trail_angle=1.2):
    w, h = canvas.size
    if trail:
        trail_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        td = ImageDraw.Draw(trail_layer)
        for i in range(16):
            t = (i + 1) / 16.0
            tx = cx - math.cos(trail_angle) * t * 160 - math.sin(t * 3.0) * 25
            ty = cy + math.sin(trail_angle) * t * 240 + math.cos(t * 2.0) * 20
            prad = radius * (1 - t * 0.75) * 0.45
            alpha = int(190 * (1 - t * 0.85))
            td.ellipse([tx - prad, ty - prad, tx + prad, ty + prad],
                       fill=(primary_color[0], primary_color[1], primary_color[2], alpha))
        trail_layer = trail_layer.filter(ImageFilter.GaussianBlur(10))
        canvas = Image.alpha_composite(canvas, trail_layer)

    corona = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    cd = ImageDraw.Draw(corona)
    cd.ellipse([cx - radius * 2.2, cy - radius * 2.2, cx + radius * 2.2, cy + radius * 2.2],
               fill=(primary_color[0], primary_color[1], primary_color[2], 130))
    corona = corona.filter(ImageFilter.GaussianBlur(int(radius * 0.8)))
    canvas = Image.alpha_composite(canvas, corona)

    orb = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    od = ImageDraw.Draw(orb)
    od.ellipse([cx - radius * 1.35, cy - radius * 1.35, cx + radius * 1.35, cy + radius * 1.35],
               outline=(255, 255, 255, 190), width=3)
    od.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
               fill=(primary_color[0], primary_color[1], primary_color[2], 255),
               outline=(255, 255, 255, 240), width=2)
    c_rad = radius * 0.42
    od.ellipse([cx - c_rad, cy - c_rad, cx + c_rad, cy + c_rad], fill=(255, 255, 255, 255))
    return Image.alpha_composite(canvas, orb)

def draw_neon_asteroid(canvas, cx, cy, radius, color, shape='hex', rot=0, armor=False):
    w, h = canvas.size
    pts = []
    if shape == 'hex':
        for i in range(6):
            a = rot + i * math.pi / 3
            pts.append((cx + radius * math.cos(a), cy + radius * math.sin(a)))
    elif shape == 'diamond':
        rx, ry = radius * 0.75, radius * 1.25
        base_pts = [(0, -ry), (rx, 0), (0, ry), (-rx, 0)]
        cos_a, sin_a = math.cos(rot), math.sin(rot)
        pts = [(cx + px * cos_a - py * sin_a, cy + px * sin_a + py * cos_a) for px, py in base_pts]
    elif shape == 'boss':
        for i in range(12):
            a = rot + i * math.pi / 6
            r = radius if i % 2 == 0 else radius * 0.72
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))

    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.polygon(pts, fill=(color[0], color[1], color[2], 150))
    glow = glow.filter(ImageFilter.GaussianBlur(int(radius * 0.5)))
    canvas = Image.alpha_composite(canvas, glow)

    ast = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ad = ImageDraw.Draw(ast)
    ad.polygon(pts, fill=(color[0] // 4, color[1] // 4, color[2] // 4, 220),
               outline=(color[0], color[1], color[2], 255), width=3)
    if armor:
        inner_pts = [(cx + (px - cx) * 0.75, cy + (py - cy) * 0.75) for px, py in pts]
        ad.polygon(inner_pts, outline=(color[0], color[1], color[2], 200), width=2)
    ad.ellipse([cx - radius * 0.22, cy - radius * 0.22, cx + radius * 0.22, cy + radius * 0.22],
               fill=(255, 255, 255, 220))
    return Image.alpha_composite(canvas, ast)

def draw_neon_star(canvas, cx, cy, r_outer, color=C_GOLD, rot=0):
    w, h = canvas.size
    r_inner = r_outer * 0.28
    pts = []
    for i in range(8):
        a = rot + i * math.pi / 4
        r = r_outer if i % 2 == 0 else r_inner
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))

    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.polygon(pts, fill=(color[0], color[1], color[2], 190))
    glow = glow.filter(ImageFilter.GaussianBlur(int(r_outer * 0.6)))
    canvas = Image.alpha_composite(canvas, glow)

    star = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(star)
    sd.polygon(pts, fill=(color[0], color[1], color[2], 240), outline=(255, 255, 255, 255), width=2)
    sd.ellipse([cx - r_inner * 0.8, cy - r_inner * 0.8, cx + r_inner * 0.8, cy + r_inner * 0.8], fill=(255, 255, 255, 255))
    return Image.alpha_composite(canvas, star)

def draw_neon_shield(canvas, cx, cy, radius, color=C_CYAN):
    w, h = canvas.size
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse([cx - radius * 1.5, cy - radius * 1.5, cx + radius * 1.5, cy + radius * 1.5],
               fill=(color[0], color[1], color[2], 120))
    glow = glow.filter(ImageFilter.GaussianBlur(int(radius * 0.6)))
    canvas = Image.alpha_composite(canvas, glow)

    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              fill=(color[0] // 4, color[1] // 4, color[2] // 4, 180), outline=color, width=3)
    d.ellipse([cx - radius * 0.65, cy - radius * 0.65, cx + radius * 0.65, cy + radius * 0.65],
              outline=(255, 255, 255, 220), width=2)
    return Image.alpha_composite(canvas, layer)

def render_layer_popout(card_id):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))

    if card_id == 1:
        # Card 1: Player orb bursting near bottom-right edge
        layer = draw_neon_orb(layer, 840, 1540, radius=54, primary_color=C_CYAN, trail=True, trail_angle=1.2)
        layer = draw_neon_star(layer, 175, 480, r_outer=36, color=C_GOLD, rot=0.2)
        layer = draw_neon_asteroid(layer, 130, 1020, radius=42, color=C_VIOLET, shape='diamond', rot=-0.3)
        layer = draw_neon_asteroid(layer, 935, 920, radius=38, color=C_LIME, shape='hex', rot=0.4, armor=True)

    elif card_id == 2:
        # Card 2: Massive Titan looming over top-right
        layer = draw_neon_asteroid(layer, 900, 420, radius=72, color=C_RED, shape='boss', rot=0.25)
        layer = draw_neon_asteroid(layer, 135, 1220, radius=48, color=C_LIME, shape='hex', rot=-0.2, armor=True)
        layer = draw_neon_asteroid(layer, 935, 1320, radius=42, color=C_ORANGE, shape='diamond', rot=0.5)
        layer = draw_neon_asteroid(layer, 120, 720, radius=38, color=C_MAGENTA, shape='hex', rot=0.1)
        layer = draw_neon_shield(layer, 940, 880, radius=34, color=C_CYAN)

    elif card_id == 3:
        # Card 3: Workshop powerups + Golden/Violet energy orbs
        layer = draw_neon_orb(layer, 115, 820, radius=46, primary_color=C_GOLD, trail=True, trail_angle=2.2)
        layer = draw_neon_orb(layer, 965, 860, radius=42, primary_color=C_MAGENTA, trail=True, trail_angle=-0.8)
        layer = draw_neon_star(layer, 150, 420, r_outer=34, color=C_MINT, rot=0.1)
        layer = draw_neon_asteroid(layer, 935, 1360, radius=36, color=C_CYAN, shape='diamond', rot=0.3)

    elif card_id == 4:
        # Card 4: Golden victory celebration stars + gem + ascending player orb
        layer = draw_neon_star(layer, 940, 440, r_outer=42, color=C_GOLD, rot=0.1)
        layer = draw_neon_star(layer, 120, 440, r_outer=34, color=C_GOLD, rot=-0.3)
        layer = draw_neon_star(layer, 115, 1180, r_outer=32, color=C_GOLD, rot=0.2)
        layer = draw_neon_star(layer, 950, 1180, r_outer=36, color=C_CYAN, rot=0.25)
        layer = draw_neon_asteroid(layer, 110, 800, radius=38, color=C_GOLD, shape='diamond', rot=0.15)
        layer = draw_neon_orb(layer, 910, 1520, radius=48, primary_color=C_CYAN, trail=True, trail_angle=1.4)

    return layer

# ==============================================================================
# LAYER 8: TYPOGRAPHY (TITLES & SUBTITLES)
# ==============================================================================
def draw_neon_text_element(layer, text, font, pos, fill_color, glow_color, glow_radius=22):
    t_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    t_draw = ImageDraw.Draw(t_layer)

    bbox = t_draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]
    x = pos[0] - tw // 2
    y = pos[1] - th // 2

    t_draw.text((x, y), text, font=font, fill=(glow_color[0], glow_color[1], glow_color[2], 170))
    wide_glow = t_layer.filter(ImageFilter.GaussianBlur(glow_radius))
    tight_glow = t_layer.filter(ImageFilter.GaussianBlur(glow_radius // 3))

    layer = Image.alpha_composite(layer, wide_glow)
    layer = Image.alpha_composite(layer, tight_glow)

    fg = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    fg_draw = ImageDraw.Draw(fg)
    fg_draw.text((x + 1, y + 3), text, font=font, fill=(0, 0, 0, 170))
    fg_draw.text((x, y), text, font=font, fill=fill_color)
    return Image.alpha_composite(layer, fg)

def render_layer_typography(fonts, title, subtitle, title_glow, sub_glow):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    layer = draw_neon_text_element(layer, title, fonts["title_large"], (W // 2, TITLE_Y),
                                   fill_color=C_WHITE, glow_color=title_glow, glow_radius=24)
    layer = draw_neon_text_element(layer, subtitle, fonts["sub"], (W // 2, SUBTITLE_Y),
                                   fill_color=(235, 245, 255), glow_color=sub_glow, glow_radius=12)
    return layer

# ==============================================================================
# LAYER 9: BADGES & CHIPS (CHAMFERED CYBER BADGES & TELEMETRY PINS)
# ==============================================================================
def draw_chamfered_badge(layer, text, font, center_x, center_y, border_color, fill_color, text_color, icon=""):
    """Draws a futuristic chamfered cyber-badge with angled cut corners."""
    full_text = f"{icon}  {text}".strip() if icon else text
    d = ImageDraw.Draw(layer)
    bbox = d.textbbox((0, 0), full_text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]

    pad_x = 28
    pad_y = 13
    bw = tw + pad_x * 2
    bh = th + pad_y * 2
    bx1 = center_x - bw // 2
    by1 = center_y - bh // 2
    bx2 = bx1 + bw
    by2 = by1 + bh
    cut = 12

    pts = [
        (bx1 + cut, by1),
        (bx2 - cut, by1),
        (bx2, by1 + cut),
        (bx2, by2 - cut),
        (bx2 - cut, by2),
        (bx1 + cut, by2),
        (bx1, by2 - cut),
        (bx1, by1 + cut),
    ]

    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.polygon(pts, outline=(border_color[0], border_color[1], border_color[2], 200), width=3)
    glow = glow.filter(ImageFilter.GaussianBlur(8))
    layer = Image.alpha_composite(layer, glow)

    body = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    bd = ImageDraw.Draw(body)
    bd.polygon(pts, fill=fill_color, outline=border_color, width=2)
    bd.text((center_x - tw // 2, center_y - th // 2 - 2), full_text, font=font, fill=text_color)
    return Image.alpha_composite(layer, body)

def draw_hud_callout(layer, font, line_p1, line_p2, text, text_pos, color):
    """Draws a futuristic telemetry pin with glowing leader line and callout text."""
    d = ImageDraw.Draw(layer)
    # Glowing pin dot
    d.ellipse([line_p1[0] - 4, line_p1[1] - 4, line_p1[0] + 4, line_p1[1] + 4],
              fill=(255, 255, 255, 240), outline=color, width=2)
    # Connecting angled telemetry line
    d.line([line_p1, line_p2], fill=color, width=2)
    d.text(text_pos, text, font=font, fill=(color[0], color[1], color[2], 220))
    return layer

def render_layer_badges(fonts, tag_data, badge_left_data, badge_right_data, callout_data=None):
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))

    # Top Category Tag
    layer = draw_chamfered_badge(layer, tag_data["text"], fonts["tag"], W // 2, HEADER_TAG_Y,
                                border_color=tag_data["border"], fill_color=tag_data["fill"],
                                text_color=tag_data["text_col"], icon=tag_data["icon"])

    # Bottom Left Badge
    layer = draw_chamfered_badge(layer, badge_left_data["text"], fonts["pill"], BADGE_LEFT_X, BADGES_Y,
                                border_color=badge_left_data["border"], fill_color=badge_left_data["fill"],
                                text_color=badge_left_data["text_col"], icon=badge_left_data["icon"])

    # Bottom Right Badge
    layer = draw_chamfered_badge(layer, badge_right_data["text"], fonts["pill"], BADGE_RIGHT_X, BADGES_Y,
                                border_color=badge_right_data["border"], fill_color=badge_right_data["fill"],
                                text_color=badge_right_data["text_col"], icon=badge_right_data["icon"])

    # Optional Telemetry Callouts
    if callout_data:
        for c in callout_data:
            layer = draw_hud_callout(layer, fonts["callout"], c["p1"], c["p2"], c["text"], c["pos"], c["color"])

    return layer

# ==============================================================================
# MULTI-LAYER PSD BUILDER (PYTOSHOP EXPORT)
# ==============================================================================
def pil_layer_to_psd_image(img_rgba, name):
    bbox = img_rgba.getbbox()
    if not bbox:
        arr = np.zeros((1, 1, 4), dtype=np.uint8)
        left, top = 0, 0
    else:
        left, top, right, bottom = bbox
        cropped = img_rgba.crop(bbox)
        arr = np.array(cropped)

    channels = {
        0: arr[:, :, 0],
        1: arr[:, :, 1],
        2: arr[:, :, 2],
        -1: arr[:, :, 3]
    }
    return nested_layers.Image(name=name, visible=True, opacity=255, top=top, left=left, channels=channels)

def export_layered_psd(filepath, layers_top_to_bottom):
    psd_layer_objects = [
        pil_layer_to_psd_image(img, name)
        for name, img in layers_top_to_bottom
    ]
    psd = nested_layers.nested_layers_to_psd(
        psd_layer_objects,
        color_mode=enums.ColorMode.rgb,
        size=(H, W),
        compression=enums.Compression.raw
    )
    with open(filepath, "wb") as f:
        psd.write(f)

# ==============================================================================
# CARD BUILDER (COORDINATES ALL 9 LAYERS)
# ==============================================================================
def build_card(card_id, config, fonts):
    print(f"  Building Card {card_id}: {config['title']}...")

    l1_bg = render_layer_background(
        config["bg_top"], config["bg_mid"], config["bg_bot"], config["accent"], seed=config["seed"]
    )
    l2_nebula = render_layer_nebula(
        config.get("nebula_blooms", []),
        celebration_rays=config.get("celebration_rays", False),
        ray_color=config.get("ray_color", C_GOLD),
        accent_color=config["accent"]
    )
    l3_shadow = render_layer_phone_shadow(config["accent"])
    l4_phone = render_layer_phone_body(config["accent"])
    l5_screen = render_layer_screen(config["screenshot"])
    l6_glare = render_layer_screen_glare()
    l7_popout = render_layer_popout(card_id)
    l8_text = render_layer_typography(
        fonts, config["title"], config["subtitle"],
        config["title_glow"], config["sub_glow"]
    )
    l9_badges = render_layer_badges(
        fonts, config["tag_data"], config["badge_left"], config["badge_right"],
        callout_data=config.get("callouts", [])
    )

    layers_bottom_to_top = [
        ("01_background", l1_bg),
        ("02_nebula_glow", l2_nebula),
        ("03_phone_shadow", l3_shadow),
        ("04_phone_body", l4_phone),
        ("05_screen_display", l5_screen),
        ("06_screen_glare", l6_glare),
        ("07_popout_3d_elements", l7_popout),
        ("08_typography_titles", l8_text),
        ("09_badges_and_chips", l9_badges),
    ]

    composite = Image.new("RGBA", (W, H), (0, 0, 0, 255))
    for _, layer_img in layers_bottom_to_top:
        composite = Image.alpha_composite(composite, layer_img)

    return layers_bottom_to_top, composite

# ==============================================================================
# PRESETS CONFIGURATION WITH FRESH SCREENSHOTS
# ==============================================================================
def get_presets():
    presets = {}

    # 1. BALANCED PRESET (Classic balanced presentation with fresh in-game captures)
    presets["balanced"] = [
        {
            "id": 1,
            "filename_base": "01_gameplay",
            "store_filename": "01-gameplay.png",
            "title": "НЕОНОВЫЙ КОСМОС",
            "subtitle": "Плавное управление пальцем и динамичный экшен",
            "accent": C_CYAN,
            "title_glow": C_CYAN,
            "sub_glow": (30, 140, 220),
            "bg_top": (4, 10, 26),
            "bg_mid": (8, 22, 52),
            "bg_bot": (4, 46, 76),
            "seed": 101,
            "screenshot": "store/screenshots-raw/clean-02-gameplay.png",
            "nebula_blooms": [
                (200, 250, 260, (20, 100, 200, 85)),
                (880, 750, 320, (0, 200, 240, 70)),
                (540, 1550, 340, (20, 130, 210, 90)),
            ],
            "tag_data": {
                "text": "АРКАДА НОВОГО ПОКОЛЕНИЯ",
                "icon": "✦",
                "border": C_CYAN,
                "fill": (10, 26, 52, 235),
                "text_col": (190, 248, 255),
            },
            "badge_left": {
                "text": "120 FPS ОТКЛИК",
                "icon": "⚡",
                "border": C_CYAN,
                "fill": (10, 24, 48, 235),
                "text_col": (220, 250, 255),
            },
            "badge_right": {
                "text": "УПРАВЛЕНИЕ В 1 КАСАНИЕ",
                "icon": "🎯",
                "border": C_CYAN,
                "fill": (10, 24, 48, 235),
                "text_col": (220, 250, 255),
            },
            "callouts": [
                {"p1": (SCREEN_X + 80, SCREEN_Y + 180), "p2": (PHONE_X - 10, SCREEN_Y + 160),
                 "text": "[ ⚡ КОМБО x2.0 ]", "pos": (PHONE_X - 145, SCREEN_Y + 150), "color": C_CYAN},
            ]
        },
        {
            "id": 2,
            "filename_base": "02_enemies",
            "store_filename": "02-enemies.png",
            "title": "9 ВРАГОВ И ТИТАНЫ",
            "subtitle": "Уникальные повадки, лазеры и фазы перегрузки",
            "accent": C_RED,
            "title_glow": C_RED,
            "sub_glow": (210, 40, 90),
            "bg_top": (16, 6, 22),
            "bg_mid": (36, 10, 38),
            "bg_bot": (24, 8, 52),
            "seed": 202,
            "screenshot": "store/screenshots-raw/clean-02-gameplay.png",
            "nebula_blooms": [
                (250, 220, 280, (200, 30, 110, 90)),
                (850, 680, 320, (240, 40, 80, 80)),
                (540, 1500, 360, (150, 20, 160, 90)),
            ],
            "tag_data": {
                "text": "ЭПИЧНЫЕ ВЫЗОВЫ",
                "icon": "⚠",
                "border": C_MAGENTA,
                "fill": (44, 12, 36, 235),
                "text_col": (255, 200, 235),
            },
            "badge_left": {
                "text": "4 БОССА С ФАЗАМИ",
                "icon": "👾",
                "border": C_RED,
                "fill": (38, 12, 22, 235),
                "text_col": (255, 220, 230),
            },
            "badge_right": {
                "text": "ЩИТ, БОМБА И ФАЗА",
                "icon": "🛡️",
                "border": C_MAGENTA,
                "fill": (34, 12, 38, 235),
                "text_col": (255, 220, 250),
            },
            "callouts": [
                {"p1": (SCREEN_X + SCREEN_W - 80, SCREEN_Y + 140), "p2": (PHONE_X + PHONE_W + 10, SCREEN_Y + 120),
                 "text": "[ 👾 ТИТАН 01 ]", "pos": (PHONE_X + PHONE_W + 15, SCREEN_Y + 110), "color": C_RED},
            ]
        },
        {
            "id": 3,
            "filename_base": "03_modes",
            "store_filename": "03-modes.png",
            "title": "МАСТЕРСКАЯ 2.0",
            "subtitle": "12 веток развития: нано-щиты, магниты и ауры",
            "accent": C_VIOLET,
            "title_glow": C_VIOLET,
            "sub_glow": (130, 50, 210),
            "bg_top": (10, 6, 28),
            "bg_mid": (24, 12, 54),
            "bg_bot": (8, 36, 48),
            "seed": 303,
            "screenshot": "store/screenshots-raw/clean-03-workshop.png",
            "nebula_blooms": [
                (220, 260, 280, (150, 40, 210, 85)),
                (860, 720, 300, (40, 190, 170, 75)),
                (540, 1480, 350, (110, 30, 190, 85))
            ],
            "tag_data": {
                "text": "ГЛУБОКАЯ ПРОКАЧКА",
                "icon": "🛠️",
                "border": C_VIOLET,
                "fill": (32, 14, 52, 235),
                "text_col": (235, 210, 255),
            },
            "badge_left": {
                "text": "12 ВЕТОК РАЗВИТИЯ",
                "icon": "⚡",
                "border": C_MINT,
                "fill": (10, 34, 30, 235),
                "text_col": (200, 255, 240),
            },
            "badge_right": {
                "text": "НАНО-ЩИТ x2 ЗАРЯДА",
                "icon": "🛡️",
                "border": C_VIOLET,
                "fill": (26, 12, 46, 235),
                "text_col": (235, 215, 255),
            },
            "callouts": [
                {"p1": (SCREEN_X + 100, SCREEN_Y + 220), "p2": (PHONE_X - 10, SCREEN_Y + 200),
                 "text": "[ ✦ 3 КАТЕГОРИИ ]", "pos": (PHONE_X - 150, SCREEN_Y + 190), "color": C_VIOLET},
            ]
        },
        {
            "id": 4,
            "filename_base": "04_records",
            "store_filename": "04-records.png",
            "title": "БЕЙ РЕКОРДЫ",
            "subtitle": "Статистика забегов, мастерская и награды",
            "accent": C_GOLD,
            "title_glow": C_GOLD,
            "sub_glow": (180, 130, 30),
            "bg_top": (12, 8, 24),
            "bg_mid": (30, 20, 14),
            "bg_bot": (8, 24, 44),
            "seed": 404,
            "screenshot": "store/screenshots-raw/clean-04-game-over.png",
            "celebration_rays": True,
            "ray_color": C_GOLD,
            "nebula_blooms": [
                (220, 240, 280, (210, 140, 30, 85)),
                (860, 660, 300, (40, 120, 220, 75)),
                (540, 1480, 350, (220, 160, 20, 85)),
            ],
            "tag_data": {
                "text": "ЧЕСТНАЯ АРКАДА",
                "icon": "★",
                "border": C_GOLD,
                "fill": (40, 30, 12, 235),
                "text_col": (255, 235, 170),
            },
            "badge_left": {
                "text": "ВТОРОЕ ДЫХАНИЕ",
                "icon": "▶",
                "border": C_GOLD,
                "fill": (36, 26, 10, 235),
                "text_col": (255, 235, 170),
            },
            "badge_right": {
                "text": "12 СФЕР ЭССЕНЦИИ",
                "icon": "✦",
                "border": C_CYAN,
                "fill": (10, 26, 46, 235),
                "text_col": (200, 245, 255),
            },
            "callouts": [
                {"p1": (SCREEN_X + SCREEN_W - 80, SCREEN_Y + 160), "p2": (PHONE_X + PHONE_W + 10, SCREEN_Y + 140),
                 "text": "[ 🏆 НОВЫЙ РЕКОРД ]", "pos": (PHONE_X + PHONE_W + 15, SCREEN_Y + 130), "color": C_GOLD},
            ]
        },
    ]

    return presets

# ==============================================================================
# PIPELINE RUNNER
# ==============================================================================
def run_generation(preset_name, configs, fonts, is_active_store=False):
    print(f"\n=======================================================")
    print(f"RUNNING PRESET: '{preset_name.upper()}' (Cyber-Titan Re-Design)")
    print(f"=======================================================")

    variant_dir = os.path.join("store/cards/variants", preset_name)
    variant_layers_dir = os.path.join(variant_dir, "layers")
    os.makedirs(variant_dir, exist_ok=True)
    os.makedirs(variant_layers_dir, exist_ok=True)

    active_cards_dir = "store/cards"
    active_layers_dir = "store/cards/layers"
    store_sc_dir = "store/screenshots"

    for cfg in configs:
        layers_bot_to_top, comp_img = build_card(cfg["id"], cfg, fonts)
        base_name = cfg["filename_base"]

        # 1. Save separate layers as PNGs in variant folder
        card_layers_dir = os.path.join(variant_layers_dir, base_name)
        os.makedirs(card_layers_dir, exist_ok=True)
        for layer_name, layer_img in layers_bot_to_top:
            layer_out_path = os.path.join(card_layers_dir, f"{layer_name}.png")
            layer_img.save(layer_out_path, optimize=True)

        # 2. Save layered Photoshop document (.psd) in variant folder
        layers_top_to_bot = [
            (name, img) for name, img in reversed(layers_bot_to_top)
        ]
        psd_path = os.path.join(variant_dir, f"{base_name}.psd")
        export_layered_psd(psd_path, layers_top_to_bot)

        # 3. Save flattened PNG in variant folder
        png_card_path = os.path.join(variant_dir, f"{base_name}.png")
        comp_rgb = comp_img.convert("RGB")
        comp_rgb.save(png_card_path, quality=95)

        # Mirror active store set to root store/cards/ & store/screenshots/
        if is_active_store:
            canon_name = f"0{cfg['id']}_{cfg['filename_base'].split('_')[-1]}"
            export_layered_psd(os.path.join(active_cards_dir, f"{canon_name}.psd"), layers_top_to_bot)
            comp_rgb.save(os.path.join(active_cards_dir, f"{canon_name}.png"), quality=95)

            store_sc_path = os.path.join(store_sc_dir, cfg["store_filename"])
            comp_rgb.save(store_sc_path, quality=95)

            root_layer_dir = os.path.join(active_layers_dir, canon_name)
            os.makedirs(root_layer_dir, exist_ok=True)
            for layer_name, layer_img in layers_bot_to_top:
                layer_img.save(os.path.join(root_layer_dir, f"{layer_name}.png"), optimize=True)

        print(f"  + {base_name}: PSD + 9 PNG Layers + Composite PNG generated.")

def main():
    parser = argparse.ArgumentParser(description="Neon Dodge Promotional Cards Generator")
    parser.add_argument("--preset", default="balanced", choices=["balanced", "all"],
                        help="Which preset to build")
    args = parser.parse_args()

    fonts = load_fonts()
    all_presets = get_presets()

    if args.preset == "all":
        for p_name, p_configs in all_presets.items():
            run_generation(p_name, p_configs, fonts, is_active_store=(p_name == "balanced"))
    else:
        run_generation(args.preset, all_presets[args.preset], fonts, is_active_store=True)

    print("\n=======================================================")
    print(f"SUCCESS: Promo cards generation completed successfully!")
    print("=======================================================")

if __name__ == "__main__":
    main()
