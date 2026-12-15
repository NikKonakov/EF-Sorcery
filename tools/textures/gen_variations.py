#!/usr/bin/env python3
"""Variations of the two picked items: the eye book and the bone relic.

Usage:  python3 gen_variations.py [--modid efsorcery] [--out ../]
Run gen_textures.py first (this script adds files next to its output).
"""
import argparse, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_textures import (hx, shade, grid, overlay, outline, sparkle, BOOK, BONE,
                          book_palette, save_anim, checker, slot)
from PIL import Image, ImageDraw, ImageFont

# ------------------------------------------------------------ eye book
def eye_sigil(p=3, state='open'):
    if state == 'closed':
        return [".......", ".......", "vvVVVvv", "..vvv..", "......."]
    if state == 'half':
        return [".......", ".vvvvv.", "vVwkwVv", ".vvvvv.", "......."]
    r1, r2, r3 = list(".vVVVv."), list("vVwwwVv"), list(".vVVVv.")
    for r in (r1, r2, r3):
        r[p] = 'k'
    return ["..vvv..", ''.join(r1), ''.join(r2), ''.join(r3), "..vvv.."]

BLOODSHOT = ["..vvv..", ".vrVwv.", "vwVkVrv", ".vwVwv.", "..vvv.."]

def eye_book(cover='violet', eye=None, sigil=None, extra=None, glow=1.0):
    pal = book_palette('violet', glow)
    if cover == 'black':
        cov, sp, met = hx('221c28'), hx('17121c'), hx('a7acbd')
        pal.update({'c': cov, 'C': shade(cov, 1.5), 'd': shade(cov, 0.65), 's': sp, 'S': shade(sp, 1.6),
                    'g': shade(met, 0.65), 'G': met})
    if eye:
        pal.update(eye)
    im = grid(BOOK, pal)
    overlay(im, sigil or eye_sigil(), pal, 5, 5)
    if extra:
        extra(im, pal)
    return outline(im)

def rays(im, pal):
    for x, y, c in [(8, 3, 'V'), (8, 11, 'V'), (5, 4, 'v'), (11, 4, 'v'), (5, 10, 'v'), (11, 10, 'v')]:
        im.putpixel((x, y), pal[c])

def stitches(im, pal):
    st = hx('a88b5a')
    for x in (6, 8, 10):
        im.putpixel((x, 3), st); im.putpixel((x, 11), st)
    for y in (2, 4, 6, 8, 10, 12):
        im.putpixel((3, y), st)

CRIMSON_EYE = {'v': hx('7a141b'), 'V': hx('e0323c'), 'w': hx('ffd2d2')}
GOLD_EYE = {'v': hx('8a6420'), 'V': hx('e8c25a'), 'w': hx('fff3c2')}
BLOOD_EYE = {'w': hx('f2e6e6'), 'r': hx('c0303a')}

# ------------------------------------------------------------ bone relic
BONE_WHOLE = list(BONE)
BONE_WHOLE[1] = "...........hmh.."
BONE_WHOLE[2] = "..........hbbbm."
BONE_WHOLE[3] = "..........hbbm.."
VEIN_PATH = [(3, 11), (4, 10), (5, 9), (7, 8), (8, 7), (9, 6), (10, 5), (11, 4), (12, 3)]

def bone_pal(kind='plain', glow=1.0):
    g = hx('8f5cff')
    pal = {'h': hx('efe7d2'), 'b': hx('cbbf9f'), 'm': hx('988b6d'), 'd': hx('6e6450')}
    if kind == 'charred':
        pal = {'h': hx('6b6058'), 'b': hx('4a423c'), 'm': hx('302a27'), 'd': hx('1e1a18')}
        g = hx('a874ff')
    elif kind == 'spectral':
        pal = {'h': hx('e6f2f4'), 'b': hx('b7cdd3'), 'm': hx('7e98a1'), 'd': hx('566a72')}
        g = hx('3fd6d0')
    elif kind == 'crimson':
        g = hx('d8303b')
    pal['v'] = shade(g, 0.75*glow); pal['V'] = shade(g, 1.15*glow); pal['w'] = shade(g, 1.6*glow)
    pal['glow'] = g
    return pal

def bone(kind='plain', rows=BONE, extra=None, glow=1.0, sparks=((13, 6), (4, 6)), flow=None):
    pal = bone_pal(kind, glow)
    im = grid(rows, {k: v for k, v in pal.items() if k != 'glow'})
    if flow is not None:       # glow travelling along the vein
        for i, (x, y) in enumerate(VEIN_PATH):
            im.putpixel((x, y), pal['v'])
        for off, key in ((0, 'w'), (-1, 'V'), (1, 'V')):
            j = flow + off
            if 0 <= j < len(VEIN_PATH):
                im.putpixel(VEIN_PATH[j], pal[key])
    if extra:
        extra(im)
    im = outline(im)
    sparkle(im, list(sparks), shade(pal['glow'], 1.3*glow))
    return im

def wraps(im):
    dark, light = hx('3b2340'), hx('6a4478')
    for x, y in [(10, 3), (11, 4), (4, 9), (5, 10)]:
        im.putpixel((x, y), light)
    for x, y in [(11, 3), (12, 4), (5, 9), (6, 10)]:
        im.putpixel((x, y), dark)

EMBER_PATHS = [[(3, 8), (3, 7), (2, 6), (2, 5), (2, 4)], [(10, 9), (11, 8), (12, 7), (12, 6), (13, 5)],
               [(8, 13), (8, 12), (9, 11), (10, 10), (11, 9)]]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--modid', default='efsorcery')
    ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    a = ap.parse_args()
    root = os.path.join(a.out, 'assets', a.modid)
    tex, mdl = os.path.join(root, 'textures', 'item'), os.path.join(root, 'models', 'item')
    os.makedirs(tex, exist_ok=True); os.makedirs(mdl, exist_ok=True)

    books = {
        'sorcery_book_eye': eye_book(),
        'sorcery_book_eye_crimson': eye_book(eye=CRIMSON_EYE),
        'sorcery_book_eye_gold': eye_book(eye=GOLD_EYE),
        'sorcery_book_eye_black': eye_book(cover='black'),
        'sorcery_book_eye_rays': eye_book(extra=rays),
        'sorcery_book_eye_stitched': eye_book(extra=stitches),
        'sorcery_book_eye_bloodshot': eye_book(eye=BLOOD_EYE, sigil=BLOODSHOT),
    }
    bones = {
        'cursed_relic_bone': bone(),
        'cursed_relic_bone_crimson': bone('crimson'),
        'cursed_relic_bone_charred': bone('charred'),
        'cursed_relic_bone_spectral': bone('spectral'),
        'cursed_relic_bone_wrapped': bone(extra=wraps, sparks=((13, 6),)),
        'cursed_relic_bone_whole': bone(rows=BONE_WHOLE),
    }
    blink = ['open'] * 5 + ['half', 'closed', 'half']
    look = [3, 3, 2, 2, 3, 3, 4, 4]
    anims = {
        'sorcery_book_eye_blink': ([eye_book(sigil=eye_sigil(3, s)) for s in blink], 4, False),
        'sorcery_book_eye_look': ([eye_book(sigil=eye_sigil(p)) for p in look], 5, False),
        'cursed_relic_bone_flow': ([bone(flow=i, sparks=()) for i in range(-1, len(VEIN_PATH) + 1)], 2, False),
        'cursed_relic_bone_embers': ([bone(sparks=[p[(i + k*2) % 5] for k, p in enumerate(EMBER_PATHS)])
                                      for i in range(5)], 3, False),
    }
    for n, im in {**books, **bones}.items():
        im.save(os.path.join(tex, n + '.png'))
    for n, (fr, ft, interp) in anims.items():
        save_anim(fr, os.path.join(tex, n + '.png'))
        with open(os.path.join(tex, n + '.png.mcmeta'), 'w') as f:
            json.dump({"animation": {"frametime": ft, "interpolate": interp}}, f, indent=2)
    def model(name, tex_name):
        with open(os.path.join(mdl, name + '.json'), 'w') as f:
            json.dump({"parent": "minecraft:item/generated",
                       "textures": {"layer0": f"{a.modid}:item/{tex_name}"}}, f, indent=2)
    for n in list(books) + list(bones) + list(anims):
        model(n, n)
    model('sorcery_book', 'sorcery_book_eye_anim')       # Nik's pick: eye book
    model('cursed_relic', 'cursed_relic_bone_anim')      # Nik's pick: bone relic

    sheet(books, bones, anims, os.path.join(a.out, 'preview'))

def label(n):
    return n.replace('sorcery_book_', 'book: ').replace('cursed_relic_', 'relic: ')

def sheet(books, bones, anims, outdir):
    try:
        font = ImageFont.load_default(size=15); small = ImageFont.load_default(size=12)
    except TypeError:
        font = small = ImageFont.load_default()
    sc, cw = 8, 160
    rows = [('Eye book: variations', list(books.items())), ('Bone relic: variations', list(bones.items()))]
    W = cw * 7 + 40
    H = 2 * (28 + 16*sc + 80) + 20
    im = Image.new('RGBA', (W, H), hx('1c1c21')); d = ImageDraw.Draw(im)
    y = 10
    for title, row in rows:
        d.text((20, y), title, fill=hx('ffffff'), font=font); y += 28
        for i, (n, t) in enumerate(row):
            x = 20 + i*cw
            bg = checker(16*sc, 16*sc); bg.alpha_composite(t.resize((16*sc, 16*sc), Image.NEAREST))
            im.alpha_composite(bg, (x, y))
            im.alpha_composite(slot(t, 2), (x + 16*sc - 36, y + 16*sc + 6))
            d.text((x, y + 16*sc + 10), f"{i+1}. " + label(n).split(': ')[1].replace('bone_', '').replace('eye_', ''), fill=hx('d0d0d0'), font=small)
        y += 16*sc + 80
    im.convert('RGB').save(os.path.join(outdir, 'preview_variations.png'))

    n = 18   # GIF: loop each animation over the same 18 ticks at ~real speed
    frames = []
    for t in range(n):
        f = Image.new('RGBA', (4*150 + 10, 190), hx('1c1c21')); fd = ImageDraw.Draw(f)
        for j, (name, (fr, ft, _)) in enumerate(anims.items()):
            cur = fr[(t // max(1, ft // 2)) % len(fr)]
            bg = checker(140, 140); bg.alpha_composite(cur.resize((140, 140), Image.NEAREST))
            f.alpha_composite(bg, (10 + j*150, 10))
            fd.text((10 + j*150, 158), label(name), fill=hx('d0d0d0'), font=small)
        frames.append(f.convert('RGB'))
    frames[0].save(os.path.join(outdir, 'preview_variations_anim.gif'), save_all=True,
                   append_images=frames[1:], duration=100, loop=0)

if __name__ == '__main__':
    main()
