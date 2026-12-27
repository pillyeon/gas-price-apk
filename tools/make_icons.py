#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""일산 기름값 앱 런처 아이콘 생성 (짙은 숯색 둥근 스쿼클 + 따뜻한 금색 주유기).

- 앱의 히어로 카드 색(#1E2124 숯색 + #D49B1A 금색)에 맞춘다.
- 레거시 아이콘: mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png (48/72/96/144/192)
- 어댑티브 아이콘 전경: 같은 폴더의 ic_launcher_foreground.png (108dp 기준 108/162/216/324/432)
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = sys.argv[1] if len(sys.argv) > 1 else '/workspace/work/gas-price-apk/app/src/main/res'
OUT_DIR = sys.argv[2] if len(sys.argv) > 2 else '/workspace/work/gas-price-apk-build'
DENSITIES = {'mdpi': 1.0, 'hdpi': 1.5, 'xhdpi': 2.0, 'xxhdpi': 3.0, 'xxxhdpi': 4.0}
SS = 4  # 슈퍼샘플링 배율

GOLD_TOP = (245, 193, 74)
GOLD_BOT = (201, 141, 20)
GOLD_LIGHT = (250, 214, 120)
GOLD_DEEP = (150, 101, 10)
CREAM = (251, 243, 223, 255)
INK = (30, 33, 36, 255)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def vgrad(S, top, bot):
    # 1칸짜리 세로 그라데이션을 만들어 늘린다 (픽셀 루프보다 훨씬 빠름)
    col = Image.new('RGB', (1, 256))
    px = col.load()
    for y in range(256):
        px[0, y] = lerp(top, bot, y / 255.0)
    return col.resize((S, S), Image.BILINEAR).convert('RGBA')


def fill_shape(base, mask, fill_top, fill_bot):
    """mask(L) 모양 안에 세로 그라데이션을 채워 base(RGBA) 위에 합성한다."""
    S = base.size[0]
    grad = vgrad(S, fill_top, fill_bot)
    grad.putalpha(mask)
    return Image.alpha_composite(base, grad)


def bezier(p0, p1, p2, n=24):
    pts = []
    for i in range(n + 1):
        t = i / float(n)
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1]
        pts.append((x, y))
    return pts


def draw_glyph(size, scale=1.0, with_shadow=True):
    """투명 배경에 금색 주유기(본체 + 표시창 + 호스 + 노즐)를 그린 size×size RGBA 이미지."""
    S = size * SS
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    u = S * scale / 100.0  # 100 단위 좌표계
    cx, cy = S / 2.0, S / 2.0

    def P(x, y):
        return (cx + (x - 50) * u, cy + (y - 50) * u)

    def R(x0, y0, x1, y1, radius, fill):
        a = P(x0, y0)
        b = P(x1, y1)
        d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=radius * u, fill=fill)

    d = ImageDraw.Draw(img)

    # ---------- 호스 (본체 오른쪽 위 → 바깥 루프 → 아래 노즐) ----------
    hose_w = 4.6 * u
    hose_pts = [P(58, 34), P(64, 34)]
    hose_pts += bezier(P(65, 34), P(74, 36), P(74, 47), 18)
    hose_pts += [P(74, 58)]
    d.line(hose_pts, fill=GOLD_LIGHT + (255,), width=max(2, int(round(hose_w))), joint='curve')
    for pt in (hose_pts[0], hose_pts[-1]):
        r = hose_w / 2.0
        d.ellipse((pt[0] - r, pt[1] - r, pt[0] + r, pt[1] + r), fill=GOLD_LIGHT + (255,))

    # ---------- 노즐 ----------
    # 호스 끝에 매달린 둥근 노즐 + 아래로 향한 주유구(가늘게 튀어나온 부분)
    nozzle_mask = Image.new('L', (S, S), 0)
    nm = ImageDraw.Draw(nozzle_mask)
    a = P(67.5, 57)
    b = P(80.5, 74)
    nm.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=3.2 * u, fill=255)
    # 노즐 끝(아래쪽) 뾰족한 주둥이
    sp0 = P(71.2, 74)
    sp1 = P(76.8, 83)
    nm.rounded_rectangle((sp0[0], sp0[1], sp1[0], sp1[1]), radius=1.6 * u, fill=255)
    img = fill_shape(img, nozzle_mask, GOLD_LIGHT, (233, 168, 40))
    d = ImageDraw.Draw(img)
    # 노즐 손잡이의 어두운 홈
    a = P(69.6, 61)
    b = P(78.4, 69)
    d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=2.0 * u, fill=GOLD_DEEP + (255,))

    # ---------- 받침대 ----------
    base_mask = Image.new('L', (S, S), 0)
    bm = ImageDraw.Draw(base_mask)
    a = P(20, 74.5)
    b = P(60, 82.5)
    bm.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=3.0 * u, fill=255)
    img = fill_shape(img, base_mask, (214, 152, 26), (160, 108, 12))
    d = ImageDraw.Draw(img)

    # ---------- 본체 ----------
    body_mask = Image.new('L', (S, S), 0)
    bdm = ImageDraw.Draw(body_mask)
    a = P(24, 18)
    b = P(58, 76)
    bdm.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=5.0 * u, fill=255)
    if with_shadow:
        sh = body_mask.filter(ImageFilter.GaussianBlur(radius=1.8 * u))
        shadow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
        shadow.paste((0, 0, 0, 110), (0, int(round(1.6 * u))), sh)
        img = Image.alpha_composite(img, shadow)
    img = fill_shape(img, body_mask, GOLD_TOP, GOLD_BOT)
    d = ImageDraw.Draw(img)

    # 본체 위쪽 은은한 하이라이트 (왼쪽 모서리)
    a = P(28, 22)
    b = P(31.5, 72)
    d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=1.6 * u, fill=(255, 232, 170, 110))

    # ---------- 표시창 (가격 표시: 1750) ----------
    a = P(31.5, 25)
    b = P(50.5, 41)
    d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=2.6 * u, fill=CREAM)
    text_font_path = '/usr/local/lib/python3.12/site-packages/matplotlib/mpl-data/fonts/ttf/DejaVuSans-Bold.ttf'
    if os.path.exists(text_font_path):
        label = '1750'
        max_w = 14.2 * u
        max_h = 9.0 * u
        fs = int(12.0 * u)
        font = None
        while fs > 4:
            font = ImageFont.truetype(text_font_path, fs)
            tb = d.textbbox((0, 0), label, font=font)
            tw, th = tb[2] - tb[0], tb[3] - tb[1]
            if tw <= max_w and th <= max_h:
                break
            fs -= 1
        center = P(41.0, 33.0)
        d.text((center[0], center[1]), label, font=font, fill=INK, anchor='mm')
    else:
        # 글꼴이 없을 때를 대비한 대체: 숫자 막대 세 칸
        for x0, x1 in ((34.2, 37.6), (39.4, 42.8), (44.6, 48.0)):
            p0 = P(x0, 29.2)
            p1 = P(x1, 36.8)
            d.rounded_rectangle((p0[0], p0[1], p1[0], p1[1]), radius=0.9 * u, fill=INK)

    # 본체 아래쪽 라벨 홈과 통풍구
    a = P(31.5, 47)
    b = P(50.5, 52.2)
    d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=1.6 * u, fill=GOLD_DEEP + (150,))
    a = P(31.5, 61)
    b = P(50.5, 64.2)
    d.rounded_rectangle((a[0], a[1], b[0], b[1]), radius=1.3 * u, fill=GOLD_DEEP + (110,))

    return img.resize((size, size), Image.LANCZOS)


def make_legacy(size):
    S = size * SS
    # 숯색 세로 그라데이션 (#2C333A → #171B1F)
    grad = vgrad(S, (44, 51, 58), (23, 27, 31))
    # 은은한 위쪽 광택
    hi = Image.new('L', (S, S), 0)
    hd = ImageDraw.Draw(hi)
    hd.ellipse((-S * 0.25, -S * 0.8, S * 1.25, S * 0.42), fill=60)
    hi = hi.filter(ImageFilter.GaussianBlur(radius=S * 0.06))
    white_layer = Image.new('RGBA', (S, S), (255, 255, 255, 255))
    grad = Image.composite(white_layer, grad, hi)

    # 둥근 스쿼클 마스크
    mask = Image.new('L', (S, S), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle((0, 0, S - 1, S - 1), radius=int(S * 0.235), fill=255)

    icon = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    icon.paste(grad, (0, 0), mask)
    glyph = draw_glyph(S, scale=0.98)
    icon = Image.alpha_composite(icon, glyph)
    return icon.resize((size, size), Image.LANCZOS)


def make_foreground(size):
    # 어댑티브 아이콘 108dp 캔버스 안에서 안전 영역(가운데 66dp)에 들어오도록 scale 0.88
    S = size * SS
    glyph = draw_glyph(S, scale=0.88)
    return glyph.resize((size, size), Image.LANCZOS)


def main():
    for name, mul in DENSITIES.items():
        folder = os.path.join(ROOT, 'mipmap-' + name)
        os.makedirs(folder, exist_ok=True)
        legacy_px = int(round(48 * mul))
        make_legacy(legacy_px).save(os.path.join(folder, 'ic_launcher.png'), 'PNG', optimize=True)
        fg_px = int(round(108 * mul))
        make_foreground(fg_px).save(os.path.join(folder, 'ic_launcher_foreground.png'), 'PNG', optimize=True)
        print(name, 'legacy', legacy_px, 'foreground', fg_px)
    os.makedirs(OUT_DIR, exist_ok=True)
    make_legacy(512).save(os.path.join(OUT_DIR, 'icon-preview-512.png'))
    make_foreground(512).save(os.path.join(OUT_DIR, 'icon-foreground-preview-512.png'))


if __name__ == '__main__':
    main()
