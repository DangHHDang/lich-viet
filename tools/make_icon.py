"""Draws the Lịch Việt launcher icon in the style of today's Android calendar icons: a full rounded square in a
warm red gradient, holding a white calendar sheet with two binder rings, a large day number and a gold crescent
moon for the lunar calendar.

    python make_icon.py <project folder>     writes app/res/drawable-{xhdpi,xxhdpi}/ic_launcher.png, and the dev
                                             build's icon with a DEV badge to app/res-dev/

If art/app_icon.png exists (the user's own icon, made with Gemini: a red rounded square on white), that is used
instead of the drawing: its red square is found, cut out with its rounded corners, and the white and the shadow
around it dropped.
    python make_icon.py preview <out.png>    the icon at phone sizes on a dark and a light home screen
"""
import os
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

S = 1024
SIZES = {'drawable-xhdpi': 96, 'drawable-xxhdpi': 144}
DAY = '15'  # rằm: the lunar 15th, the day a lunar calendar is most looked at
TOP, BOTTOM = (246, 92, 66), (196, 36, 30)
SHEET, SHEET_SHADE = (255, 255, 255), (242, 236, 230)
NUMBER, RING, MOON = (196, 36, 30), (120, 26, 20), (247, 184, 52)


def font(size):
    for name in ('segoeuib.ttf', 'arialbd.ttf'):
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default()


def rounded_mask(box, radius):
    m = Image.new('L', (S, S), 0)
    ImageDraw.Draw(m).rounded_rectangle(box, radius=radius, fill=255)
    return m


def icon():
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    # Background: a full rounded square, warm red from top to bottom.
    t = np.linspace(0, 1, S)[:, None, None]
    grad = (np.array(TOP) * (1 - t) + np.array(BOTTOM) * t) * np.ones((1, S, 1))
    bg = Image.fromarray(grad.astype(np.uint8), 'RGB').convert('RGBA')
    margin = int(S * 0.04)
    img.paste(bg, (0, 0), rounded_mask((margin, margin, S - margin, S - margin), int(S * 0.22)))

    # The sheet, with a soft shadow under it.
    box = (int(S * 0.22), int(S * 0.25), int(S * 0.78), int(S * 0.80))
    shadow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((box[0], box[1] + S * 0.025, box[2], box[3] + S * 0.025),
                                             radius=int(S * 0.08), fill=(90, 10, 5, 120))
    img = Image.alpha_composite(img, shadow.filter(ImageFilter.GaussianBlur(S * 0.02)))
    sheet = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(sheet)
    d.rounded_rectangle(box, radius=int(S * 0.08), fill=SHEET + (255,))
    # A faint fold line across the lower part, like a tear-off leaf.
    d.rectangle((box[0], int(S * 0.70), box[2], box[3]), fill=SHEET_SHADE + (255,))
    sheet.putalpha(ImageChops.multiply(sheet.getchannel('A'), rounded_mask(box, int(S * 0.08))))
    img = Image.alpha_composite(img, sheet)
    d = ImageDraw.Draw(img)

    # Binder rings over the sheet's top edge.
    for cx in (S * 0.38, S * 0.62):
        w, h = S * 0.045, S * 0.12
        d.rounded_rectangle((cx - w / 2, box[1] - h * 0.45, cx + w / 2, box[1] + h * 0.55), radius=w / 2, fill=RING)

    # The day number.
    d.text((S * 0.5, S * 0.505), DAY, font=font(int(S * 0.30)), fill=NUMBER, anchor='mm')

    # A crescent moon in the sheet's lower band, for the lunar calendar.
    moon = Image.new('L', (S, S), 0)
    md = ImageDraw.Draw(moon)
    cx, cy, r = S * 0.5, S * 0.745, S * 0.038
    md.ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    md.ellipse((cx - r + r * 0.55, cy - r - r * 0.25, cx + r + r * 0.55, cy + r - r * 0.25), fill=0)
    gold = Image.new('RGBA', (S, S), MOON + (255,))
    img.paste(gold, (0, 0), moon)
    for x in (S * 0.40, S * 0.60):
        d.ellipse((x - S * 0.012, cy - S * 0.012, x + S * 0.012, cy + S * 0.012), fill=(214, 200, 188))
    return img


def from_art(path):
    """The red rounded square of the user's icon, alone on a clear background."""
    src = Image.open(path).convert('RGBA')
    a = np.asarray(src.convert('RGB')).astype(int)
    red = (a[..., 0] > 140) & (a[..., 1] < 90) & (a[..., 2] < 90)
    ys, xs = np.where(red)
    l, t, r, b = xs.min(), ys.min(), xs.max() + 1, ys.max() + 1
    sq = src.crop((l, t, r, b)).resize((S, S), Image.LANCZOS)
    # Its corners measure about a fifth of the side; cut a touch inside so no white fringe is left.
    mask = Image.new('L', (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle((3, 3, S - 4, S - 4), radius=int(S * 0.195), fill=255)
    sq.putalpha(mask)
    return sq


def dev_badge(img):
    """The same icon with a dark DEV pill at its foot, for the dev build installed beside the users' app."""
    out = img.copy()
    d = ImageDraw.Draw(out)
    w, h = S * 0.50, S * 0.20
    box = ((S - w) / 2, S * 0.755, (S + w) / 2, S * 0.755 + h)
    d.rounded_rectangle(box, radius=h / 2, fill=(22, 26, 34, 245), outline=(255, 210, 77, 255), width=int(S * 0.012))
    d.text((S / 2, box[1] + h / 2), 'DEV', font=font(int(S * 0.135)), fill=(255, 210, 77, 255), anchor='mm')
    return out


def main():
    art = os.path.join(sys.argv[1] if sys.argv[1] != 'preview' else '.', 'art', 'app_icon.png')
    img = from_art(art) if os.path.exists(art) else icon()
    if len(sys.argv) >= 3 and sys.argv[1] == 'preview':
        if len(sys.argv) > 3 and sys.argv[3] == 'dev':
            img = dev_badge(img)
        sheet = Image.new('RGB', (760, 420), (24, 26, 32))
        ImageDraw.Draw(sheet).rectangle((0, 210, 760, 420), fill=(236, 238, 242))
        for row in range(2):
            x = 20
            for px in (192, 144, 96, 64):
                sheet.paste(img.resize((px, px), Image.LANCZOS), (x, row * 210 + (210 - px) // 2),
                            img.resize((px, px), Image.LANCZOS))
                x += px + 30
        sheet.save(sys.argv[2])
        return
    root = sys.argv[1]
    for folder, px in SIZES.items():
        out = os.path.join(root, 'app', 'res', folder)
        os.makedirs(out, exist_ok=True)
        img.resize((px, px), Image.LANCZOS).save(os.path.join(out, 'ic_launcher.png'), optimize=True)
        dev = os.path.join(root, 'app', 'res-dev', folder)
        os.makedirs(dev, exist_ok=True)
        dev_badge(img).resize((px, px), Image.LANCZOS).save(os.path.join(dev, 'ic_launcher.png'), optimize=True)
    print('ok')


main()
