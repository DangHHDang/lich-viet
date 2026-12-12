"""Turns the festive pictures in art/ (made with Gemini from the prompts in the 1.0.3 notes) into the day page's
decorations in app/res/drawable-nodpi.

    python import_art.py <project folder>            writes res/drawable-nodpi/decor_*.png
    python import_art.py <project folder> <out.png>  also saves a preview on red, cream and night paper

Cut-outs drawn on white (peach and apricot branches, the flag) lose their white background: only white joined to
the picture's edge goes, so white inside a flower stays, and the soft edge is un-blended from white so no white
fringe shows on the red Tết paper. Night scenes drawn on navy are keyed against that navy and their edges fade out,
so they melt into the night paper even where the colours differ slightly. Each picture is cropped to its subject
first; the crop boxes keep Gemini's small corner mark out of the picture.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

NAVY = (23, 33, 59)  # the night paper, 0xFF17213B


def remove_white(img, specks=True):
    rgb = np.asarray(img.convert('RGB')).astype(np.float32)
    lo, hi = rgb.min(axis=2), rgb.max(axis=2)
    near = ((lo > 228) & (hi - lo < 22)).astype(np.uint8) * 255
    mask = Image.fromarray(near).copy()  # a copy: an image over a numpy buffer ignores floodfill
    w, h = mask.size
    border = [(x, 0) for x in range(w)] + [(x, h - 1) for x in range(w)] + \
             [(0, y) for y in range(h)] + [(w - 1, y) for y in range(h)]
    for p in border:
        if mask.getpixel(p) == 255:
            ImageDraw.floodfill(mask, p, 128)
    # White joined to the edge, plus specks of pure white caught between petals.
    bg = np.asarray(mask) == 128
    if specks:
        bg = bg | ((lo > 246) & (hi - lo < 10))
    zone = np.asarray(Image.fromarray(bg.astype(np.uint8) * 255).filter(ImageFilter.MaxFilter(9))) > 0
    a = np.where(zone, np.clip((255 - lo) / 48.0, 0, 1), 1.0)
    a[bg] = np.clip((255 - lo[bg]) / 48.0, 0, 1) * 0  # background itself fully clear
    # Un-blend the edge from white, so a half-clear pixel keeps the picture's own colour.
    safe = np.maximum(a, 1e-3)[..., None]
    col = np.clip((rgb - (1 - a)[..., None] * 255) / safe, 0, 255)
    return Image.fromarray(np.dstack([col, a * 255]).astype(np.uint8), 'RGBA')


def key_navy(img, sides, feather):
    """Clears the navy sky by its distance from navy, and fades the given sides ('ltrb') over feather pixels."""
    rgb = np.asarray(img.convert('RGB')).astype(np.float32)
    h, w = rgb.shape[:2]
    bgc = np.median(np.concatenate([rgb[:6, :6].reshape(-1, 3), rgb[:6, -6:].reshape(-1, 3)]), axis=0)
    dist = np.sqrt(((rgb - bgc) ** 2).sum(axis=2))
    a = np.clip((dist - 10) / 55.0, 0, 1)
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    ramp = np.ones((h, w), np.float32)
    for side in sides:
        d = {'l': xs, 'r': w - 1 - xs, 't': ys, 'b': h - 1 - ys}[side]
        t = np.clip(d / feather, 0, 1)
        ramp = np.minimum(ramp, t * t * (3 - 2 * t))
    a = a * ramp
    safe = np.maximum(a, 1e-3)[..., None]
    col = np.clip((rgb - (1 - a)[..., None] * bgc) / safe, 0, 255)
    return Image.fromarray(np.dstack([col, a * 255]).astype(np.uint8), 'RGBA')


def fade(img, sides, feather):
    """Fades whole sides of a scene that keeps its own sky (Noel), no keying."""
    arr = np.asarray(img.convert('RGBA')).astype(np.float32)
    h, w = arr.shape[:2]
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    ramp = np.ones((h, w), np.float32)
    for side in sides:
        d = {'l': xs, 'r': w - 1 - xs, 't': ys, 'b': h - 1 - ys}[side]
        t = np.clip(d / feather, 0, 1)
        ramp = np.minimum(ramp, t * t * (3 - 2 * t))
    arr[..., 3] *= ramp
    return Image.fromarray(arr.astype(np.uint8), 'RGBA')


def round_bottom(img, radius):
    mask = Image.new('L', img.size, 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius=radius, fill=255)
    d.rectangle((0, 0, img.width, img.height // 2), fill=255)
    a = np.minimum(np.asarray(img.getchannel('A')), np.asarray(mask))
    img.putalpha(Image.fromarray(a))
    return img


def tight(img, pad=6):
    box = img.getchannel('A').point(lambda v: 255 if v > 10 else 0).getbbox()
    if box is None:
        return img
    l, t, r, b = box
    return img.crop((max(0, l - pad), max(0, t - pad), min(img.width, r + pad), min(img.height, b + pad)))


def width(img, w):
    return img.resize((w, round(img.height * w / img.width)), Image.LANCZOS)


def build(art):
    def load(name, box=None):
        im = Image.open(os.path.join(art, name + '.png')).convert('RGB')
        if box:
            W, H = im.size
            im = im.crop((int(box[0] * W), int(box[1] * H), int(box[2] * W), int(box[3] * H)))
        return im

    out = {}
    out['decor_dao'] = width(tight(remove_white(load('tet_dao'))), 420)
    out['decor_mai'] = width(tight(remove_white(load('tet_mai'))), 420)
    out['decor_flag'] = width(tight(remove_white(load('flag'))), 260)
    # Ông Táo's carp (23 Chạp); optional, the app shows the apricot branch until it exists.
    if os.path.exists(os.path.join(art, 'ca_chep.png')):
        # Keep pure white inside the picture (the waves' foam), and fade the waves where the picture cuts them off.
        carp = remove_white(load('ca_chep'), specks=False)
        out['decor_cachep'] = width(tight(fade(carp, 'lb', carp.width * 0.10)), 420)
    # The other holidays' corner pictures, each optional: drawn on white, white kept inside the picture.
    for name in ('gio_to', 'phat_dan', 'doan_ngo', 'vu_lan', 'valentine', 'phu_nu_83', 'thieu_nhi', 'phu_nu_vn',
                 'nha_giao'):
        if os.path.exists(os.path.join(art, name + '.png')):
            pic = remove_white(load(name), specks=False)
            if name == 'phu_nu_vn':
                pic = fade(pic, 'b', pic.height * 0.08)  # the áo dài's hem is cut by the frame
            out['decor_' + name] = width(tight(pic), 300)  # shown about 250px wide on the Q20
    # The months' flowers for ordinary days (thang_01 … thang_12), each optional, drawn on white like the above.
    for month in range(1, 13):
        name = 'thang_%02d' % month
        if os.path.exists(os.path.join(art, name + '.png')):
            out['decor_' + name] = width(tight(remove_white(load(name), specks=False)), 300)
    # Rằm tháng Giêng, optional: a night scene on navy like Trung thu.
    if os.path.exists(os.path.join(art, 'ram_gieng.png')):
        out['decor_ram_gieng'] = width(tight(key_navy(load('ram_gieng', (0, 0, 1, 0.86)), 'lrtb', 40)), 340)
    # Trung thu: everything above the mark in the bottom-right corner; the lantern's tassel tips fade out.
    moon = key_navy(load('trungthu', (0, 0.03, 1, 0.85)), 'lb', 40)
    out['decor_trungthu'] = width(tight(moon), 340)
    # Fireworks: the bursts, cut above the corner mark; the lowest trails fade out.
    fw = key_navy(load('fireworks', (0.03, 0.04, 0.97, 0.80)), 'lrtb', 50)
    out['decor_fireworks'] = width(tight(fw), 640)
    # Noel: the trees, snowman and snow from just above the tree tops; its sky fades into the night paper and
    # its bottom corners are rounded like the page's 18dp corners (about 38px at 720px).
    noel = width(load('noel', (0, 0.30, 1, 1)), 720)
    out['decor_noel'] = round_bottom(fade(noel, 't', noel.height * 0.35), 38)
    return out


def preview(pics, path):
    night = ('decor_trungthu', 'decor_fireworks', 'decor_noel', 'decor_ram_gieng')
    backs = {'decor_dao': (185, 31, 23), 'decor_mai': (185, 31, 23), 'decor_cachep': (185, 31, 23),
             'decor_flag': (251, 246, 236)}
    y, sheet = 10, Image.new('RGB', (760, 6000), (40, 40, 44))
    for name, p in pics.items():
        bg = backs.get(name, NAVY if name in night else (251, 246, 236))
        tile = Image.new('RGB', (740, p.height + 20), bg)
        tile.paste(p, ((740 - p.width) // 2, 10), p)
        sheet.paste(tile, (10, y))
        y += tile.height + 10
    sheet.crop((0, 0, 760, y)).save(path)


def main():
    root = sys.argv[1]
    pics = build(os.path.join(root, 'art'))
    res = os.path.join(root, 'app', 'res', 'drawable-nodpi')
    os.makedirs(res, exist_ok=True)
    for name, p in pics.items():
        # 256 colours with dithering: about a quarter of the size, and the glows and fades still look smooth.
        small = p.quantize(colors=256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)
        small.save(os.path.join(res, name + '.png'), optimize=True)
        print(name, p.size)
    if len(sys.argv) > 2:
        preview(pics, sys.argv[2])


main()
