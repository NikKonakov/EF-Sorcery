#!/usr/bin/env python3
"""Animated textures for Nik's picks: the eye book and the talisman relic.

Every texture here is animated: a glow pulse, a faint aura around the item and
small particles that drift up off it. Talisman comes in 4 stages of curse.

Usage:  python3 gen_animated.py [--modid efsorcery] [--out ../]
"""
import argparse, json, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_textures import hx, shade, grid, overlay, outline, TALISMAN, save_anim, checker, slot
from gen_variations import (eye_book, eye_sigil, rays, stitches, BLOODSHOT,
                            CRIMSON_EYE, GOLD_EYE, BLOOD_EYE)
from PIL import Image, ImageDraw, ImageFont

N = 16              # frames per loop
FRAMETIME = 2       # ticks per frame -> 1.6 s loop

def pulse(t, amp, period=N):
    return 1.0 + amp * math.sin(2 * math.pi * t / period)

def ring(mask):
    """Transparent pixels touching the item (outside its outline)."""
    out = []
    for y in range(16):
        for x in range(16):
            if mask[y][x]:
                continue
            if any(0 <= x+dx < 16 and 0 <= y+dy < 16 and mask[y+dy][x+dx]
                   for dx, dy in ((1,0),(-1,0),(0,1),(0,-1))):
                out.append((x, y))
    return out

def put(im, x, y, col, a, over=False):
    if 0 <= x < 16 and 0 <= y < 16:
        r, g, b, _ = col
        base = im.getpixel((x, y))
        if over and base[3] == 255:          # blend a wisp over the item itself
            k = a / 255
            im.putpixel((x, y), tuple(round(base[i]*(1-k) + (r, g, b)[i]*k) for i in range(3)) + (255,))
        elif base[3] == 0 or base[3] < a:
            im.putpixel((x, y), (r, g, b, a))

def fx(frames_fn, color, n_particles=4, aura=0, seed=1, amp=0.25, wisps=(), n=N, period=N):
    """frames_fn(glow, t) -> outlined 16x16 image. Returns n animated frames."""
    base0 = frames_fn(1.0, 0)
    mask = [[base0.getpixel((x, y))[3] > 0 for x in range(16)] for y in range(16)]
    halo = ring(mask)
    rng = random.Random(seed)
    # spawn points: halo pixels on the upper two thirds and the sides
    spawn = [p for p in halo if p[1] <= 12]
    parts = []
    for i in range(n_particles):
        sx, sy = rng.choice(spawn)
        period = rng.choice((8, 16))
        parts.append(dict(x=sx, y=sy, phase=rng.randrange(period), period=period,
                          life=rng.randint(4, min(7, period)), drift=rng.choice((-1, 0, 0, 1)), over=False))
    for i, (wx, wy) in enumerate(wisps):     # wisps rise from a point on the item, over the item
        parts.append(dict(x=wx, y=wy, phase=(i * 5) % 8, period=8, life=6, drift=(0, -1, 1)[i % 3] if i else 0,
                          over=True))
    frames = []
    for t in range(n):
        g = pulse(t, amp, period)
        im = frames_fn(g, t)
        if aura:
            a = int(aura * (0.65 + 0.35 * math.sin(2 * math.pi * t / period)))
            for x, y in halo:
                put(im, x, y, color, a)
        for p in parts:
            age = (t + p['phase']) % p['period']
            if age >= p['life']:
                continue
            x = p['x'] + p['drift'] * (age // 2)
            y = p['y'] - age
            if not (0 <= x < 16 and 0 <= y < 16) or (mask[y][x] and not p['over']):
                continue
            k = age / max(1, p['life'] - 1)
            col = shade(color, 1.75 - 0.7 * k)
            put(im, x, y, col, int(255 * (1 - (0.75 if p['over'] else 0.55) * k)), p['over'])
        frames.append(im)
    return frames

# ------------------------------------------------------------ talisman stages
STAGES = {
    1: dict(name='sealed', P='efe6c8', p='d8cca6', q='b3a47c', g='5a3a7a', G='6a4a9a', r='a3262f', k='3b2a2a',
            x='8a7590', X='2a1a30', stains=[], burns=[], parts=3, aura=0, amp=0.15, glyph=0.9),
    2: dict(name='stirring', P='e6dbb8', p='cbbd94', q='a6966c', g='4a1f78', G='8f5cff', r='a3262f', k='3b2a2a',
            x='8a7590', X='2a1a30', stains=[(6, 12), (9, 11), (10, 7), (5, 10)], burns=[], parts=6, aura=50,
            amp=0.25, glyph=1.0),
    3: dict(name='corrupted', P='c4b6b9', p='a091a3', q='776884', g='2a0f4a', G='b48cff', r='7a1a22', k='2a1a26',
            x='6e5577', X='2a1a30',
            stains=[(6, 12), (9, 11), (10, 7), (5, 10), (5, 6), (6, 5), (10, 10), (7, 11)],
            burns=[(5, 13), (6, 13), (9, 13), (10, 12), (5, 3), (10, 3), (5, 12)], parts=9, aura=90,
            amp=0.3, glyph=1.1),
    4: dict(name='consumed', P='634878', p='4a335e', q='33223f', g='9a6bff', G='efe0ff', r='e0323c', k='1a1020',
            x='2c1b38', X='120a18',
            stains=[(6, 12), (9, 11), (10, 7), (5, 10), (5, 6), (6, 5), (10, 10), (7, 11), (9, 4)],
            burns=[(5, 13), (9, 13), (10, 12), (5, 3), (10, 3), (5, 12), (10, 9), (5, 8)], parts=11, aura=120,
            amp=0.35, glyph=1.2, torn=[(6, 13), (8, 13), (10, 13), (10, 11)]),
}

# Shape changes per stage: rows bend (shift right), bits tear off, the string
# loosens then burns, and in the last stages thorns grow out of the paper.
GEOM = {
    1: dict(shift={}, cut=[], string=None, thorns=[], bits=[]),
    2: dict(shift={y: 1 for y in range(10, 14)}, cut=[(10, 3)],
            string=[".......kk.......", "......k...k....."], thorns=[], bits=[]),
    3: dict(shift={y: 1 for y in range(7, 14)}, cut=[(5, 3), (5, 13), (10, 3)],
            string=[".......k........", "......k........."],
            thorns=[(5, 10, 'T'), (4, 11, 't'), (12, 5, 'T')], bits=[]),
    4: dict(shift={y: 1 for y in range(6, 14)}, cut=[(5, 3), (10, 3), (9, 11)],
            string=["................", "......k........."],
            thorns=[(4, 5, 'T'), (3, 4, 't'), (12, 8, 'T'), (13, 7, 't'), (5, 12, 'T'), (4, 13, 't')],
            bits=[(13, 2, 'q')]),
}

def talisman(stage, glow=1.0):
    s, geo = STAGES[stage], GEOM[stage]
    rows = [list(r) for r in TALISMAN]
    if geo['string']:
        rows[1], rows[2] = list(geo['string'][0]), list(geo['string'][1])
    for x, y in s['stains']:
        if rows[y][x] in 'Ppq': rows[y][x] = 'x'
    for x, y in s['burns']:
        if rows[y][x] in 'Ppqx': rows[y][x] = 'X'
    for x, y in s.get('torn', []) + geo['cut']:
        rows[y][x] = '.'
    for y, dx in geo['shift'].items():
        rows[y] = ['.'] * dx + rows[y][:16 - dx]
    for x, y, c in geo['thorns'] + geo['bits']:
        rows[y][x] = c
    gl = glow * s['glyph']
    pal = {c: hx(s[c]) for c in 'Ppqrkx X'.replace(' ', '')}
    pal['T'] = hx('1a0f24'); pal['t'] = shade(hx('8f5cff'), glow)
    pal['g'] = shade(hx(s['g']), gl if stage == 4 else 1.0)
    pal['G'] = shade(hx(s['G']), gl)
    if stage == 4:
        pal['r'] = shade(hx(s['r']), gl)
    return outline(grid([''.join(r) for r in rows], pal))

EYE_WISPS = [(8, 4), (7, 4), (9, 4)]   # just above the eye

# Eye cycle, 96 frames x 2 ticks = 9.6 s: blink, wait, look left/right, blink, open wide.
BLINK = [('half', 3), ('closed', 3), ('closed', 3), ('half', 3)]
EYE_CYCLE = ([('open', 3)] * 24 + BLINK + [('open', 3)] * 12
             + [('open', 2)] * 8 + [('open', 3)] * 4 + [('open', 4)] * 8 + [('open', 3)] * 4
             + [('open', 3)] * 8 + BLINK + [('open', 3)] * 4 + [('wide', 3)] * 12 + [('open', 3)] * 4)
assert len(EYE_CYCLE) == 96
WIDE = ["..vvv..", ".vVwVv.", "vVwkwVv", "vwkkkwv", "vVwkwVv", ".vVwVv.", "..vvv.."]
BLANK = ["......."] * 5

def book_frame(kw, state, glow):
    kw = dict(kw)
    st, p = state
    if st == 'wide':
        orig = kw.pop('extra', None)
        def extra(im, pal, orig=orig):
            if orig: orig(im, pal)
            overlay(im, WIDE, pal, 5, 4)
        kw['extra'], kw['sigil'] = extra, BLANK
    elif st != 'open' or p != 3 or 'sigil' not in kw:
        kw['sigil'] = eye_sigil(p, st)
    return eye_book(glow=glow, **kw)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--modid', default='efsorcery')
    ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    a = ap.parse_args()
    root = os.path.join(a.out, 'assets', a.modid)
    tex, mdl = os.path.join(root, 'textures', 'item'), os.path.join(root, 'models', 'item')
    os.makedirs(tex, exist_ok=True); os.makedirs(mdl, exist_ok=True)

    VIOLET, CRIMSON, GOLD = hx('8f5cff'), hx('e0323c'), hx('e8c25a')
    anims = {}
    for st, s in STAGES.items():
        anims[f"cursed_relic_talisman_{st}_{s['name']}"] = fx(lambda g, t, st=st: talisman(st, g), VIOLET,
                                                             s['parts'], s['aura'], seed=10 + st, amp=s['amp'])
    books = {
        'eye': (dict(), VIOLET), 'eye_crimson': (dict(eye=CRIMSON_EYE), CRIMSON),
        'eye_gold': (dict(eye=GOLD_EYE), GOLD), 'eye_black': (dict(cover='black'), VIOLET),
        'eye_rays': (dict(extra=rays), VIOLET), 'eye_stitched': (dict(extra=stitches), VIOLET),
        'eye_bloodshot': (dict(eye=BLOOD_EYE, sigil=BLOODSHOT), CRIMSON),
    }
    for n, (kw, col) in books.items():
        anims[f"sorcery_book_{n}_fx"] = fx(lambda g, t, kw=kw: book_frame(kw, EYE_CYCLE[t], g), col, 3, 40,
                                           seed=len(n), wisps=EYE_WISPS, n=len(EYE_CYCLE), period=32)

    for n, fr in anims.items():
        save_anim(fr, os.path.join(tex, n + '.png'))
        with open(os.path.join(tex, n + '.png.mcmeta'), 'w') as f:
            json.dump({"animation": {"frametime": FRAMETIME, "interpolate": False}}, f, indent=2)
        with open(os.path.join(mdl, n + '.json'), 'w') as f:
            json.dump({"parent": "minecraft:item/generated",
                       "textures": {"layer0": f"{a.modid}:item/{n}"}}, f, indent=2)
    for name, t in (('sorcery_book', 'sorcery_book_eye_fx'), ('cursed_relic', 'cursed_relic_talisman_2_stirring')):
        with open(os.path.join(mdl, name + '.json'), 'w') as f:
            json.dump({"parent": "minecraft:item/generated",
                       "textures": {"layer0": f"{a.modid}:item/{t}"}}, f, indent=2)
    preview(anims, os.path.join(a.out, 'preview'))

def merge(top, fxframe):
    """Book with a new sigil on top, keeping aura/particles from fxframe."""
    out = fxframe.copy()
    for y in range(5, 10):           # only the eye area changes
        for x in range(5, 12):
            if top.getpixel((x, y))[3] == 255:
                out.putpixel((x, y), top.getpixel((x, y)))
    return out

def preview(anims, outdir):
    try:
        font = ImageFont.load_default(size=15); small = ImageFont.load_default(size=12)
    except TypeError:
        font = small = ImageFont.load_default()
    tal = [k for k in anims if 'talisman' in k]
    bk = [k for k in anims if k.startswith('sorcery_book') and 'blink' not in k and 'look' not in k]
    rows = [('Talisman: stages of curse (1 = barely, 4 = fully)', tal),
            ('Eye book: eye cycle (blink, wait, look, blink, open wide) + particles', bk)]
    sc, cw = 7, 150
    W, H = cw * 7 + 30, 2 * (28 + 16*sc + 70) + 10

    def lab(n):
        n = n.replace('cursed_relic_talisman_', '').replace('sorcery_book_', '').replace('_fx', '')
        return n.replace('_', ' ')

    def frame(t, big=True):
        im = Image.new('RGBA', (W, H), hx('1c1c21')); d = ImageDraw.Draw(im)
        y = 10
        for title, keys in rows:
            d.text((15, y), title, fill=hx('ffffff'), font=font); y += 26
            for i, k in enumerate(keys):
                x = 15 + i*cw
                fr = anims[k][t % len(anims[k])]
                bg = checker(16*sc, 16*sc); bg.alpha_composite(fr.resize((16*sc, 16*sc), Image.NEAREST))
                im.alpha_composite(bg, (x, y))
                im.alpha_composite(slot(fr, 2), (x + 16*sc - 36, y + 16*sc + 4))
                d.text((x, y + 16*sc + 8), lab(k), fill=hx('d0d0d0'), font=small)
            y += 16*sc + 72
        return im.convert('RGB')
    frame(4).save(os.path.join(outdir, 'preview_animated.png'))
    fr = [frame(t) for t in range(max(len(v) for v in anims.values()))]
    fr[0].save(os.path.join(outdir, 'preview_animated.gif'), save_all=True, append_images=fr[1:],
               duration=100, loop=0)

if __name__ == '__main__':
    main()
