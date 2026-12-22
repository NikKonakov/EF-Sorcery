#!/usr/bin/env python3
"""EF:Sorcery item texture generator (prototype art).

Draws 16x16 item textures from ASCII grids, adds a vanilla-style colored
outline, writes PNGs, item model JSONs, .mcmeta animations, a lang file and a
scaled preview sheet.

Usage:  python3 gen_textures.py [--modid efsorcery] [--out ../]
"""
import argparse, colorsys, json, os
from PIL import Image, ImageDraw, ImageFont

def hx(s):
    s = s.lstrip('#'); return (int(s[0:2],16), int(s[2:4],16), int(s[4:6],16), 255)

def shade(c, f, hue=0.0):
    """Darken/lighten with a small hue shift (vanilla-like ramps)."""
    r, g, b = [x/255 for x in c[:3]]
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    h = (h + hue) % 1.0
    l = max(0, min(1, l * f))
    r, g, b = colorsys.hls_to_rgb(h, l, s)
    return (round(r*255), round(g*255), round(b*255), 255)

def grid(rows, pal):
    assert len(rows) == 16, len(rows)
    im = Image.new('RGBA', (16, 16), (0,0,0,0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), pal[ch])
    return im

def overlay(im, rows, pal, ox, oy):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((ox+x, oy+y), pal[ch])

def outline(im, f=0.42):
    """Add a 1px outline (4-neighbour) colored as a darker shade of the edge."""
    out = im.copy()
    px = im.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3]:
                continue
            nb = [px[x+dx, y+dy] for dx, dy in ((1,0),(-1,0),(0,1),(0,-1))
                  if 0 <= x+dx < 16 and 0 <= y+dy < 16 and px[x+dx, y+dy][3]]
            if nb:
                darkest = min(nb, key=lambda c: sum(c[:3]))
                out.putpixel((x, y), shade(darkest, f, hue=0.02))
    return out

def sparkle(im, pts, col):
    for x, y in pts:
        if 0 <= x < 16 and 0 <= y < 16 and im.getpixel((x, y))[3] == 0:
            im.putpixel((x, y), col)

# ---------------------------------------------------------------- book
BOOK = [
 "................",
 "..sSCCCCCCCCC...",
 "..sSGGCccccGGp..",
 "..gGGccccccdGq..",
 "..sSCccccccccdp.",
 "..sSCcccccccdq..",
 "..sSCcccccccdp..",
 "..sSCcccccccdq..",
 "..sSCcccccccdp..",
 "..sSCcccccccdq..",
 "..gGCcccccccdp..",
 "..sSGccccccdGq..",
 "..sSGGdddddGGp..",
 "...ppppppppppq..",
 "................",
 "................",
]
BOOK[4] = "..sSCcccccccdp.."  # keep every row 16 wide

SIGIL_EYE = ["..vvv..", ".vVkVv.", "vVwkwVv", ".vVkVv.", "..vvv.."]
SIGIL_BOLT = ["....Rr.", "...Rr..", "..RwRr.", "...rR..", "..rR...", ".rR....", "r......"]
LOCK = [".lll.", ".l.l.", "GGGGG", "GgVgG", "ggggg"]

def book_palette(theme, glow=1.0):
    if theme == 'violet':
        cover, spine, metal = hx('4a2850'), hx('3a1f40'), hx('c9a24a')
    elif theme == 'chained':
        cover, spine, metal = hx('2f3346'), hx('24283a'), hx('b9a35a')
    else:  # crimson / black flash
        cover, spine, metal = hx('2a1a1c'), hx('1e1214'), hx('b8353b')
    g = hx('8f5cff')
    return {
        's': spine, 'S': shade(spine, 1.45),
        'c': cover, 'C': shade(cover, 1.35), 'd': shade(cover, 0.7),
        'p': hx('e3d9bf'), 'q': hx('b9ad8f'),
        'g': shade(metal, 0.7), 'G': metal,
        'v': shade(g, 0.6*glow), 'V': shade(g, 1.0*glow), 'w': shade(hx('efe4ff'), min(1, 0.85+0.15*glow)),
        'k': hx('120818'),
        'l': hx('6f7488'), 'L': hx('a7acbd'),
        'r': hx('6e0f14'), 'R': hx('e0323c'),
    }

def make_book(theme, glow=1.0):
    pal = book_palette(theme, glow)
    im = grid(BOOK, pal)
    if theme == 'violet':
        overlay(im, SIGIL_EYE, pal, 5, 5)
    elif theme == 'chained':
        for x in range(2, 14):
            im.putpixel((x, 7), pal['L' if x % 2 else 'l'])
        overlay(im, LOCK, pal, 6, 5)
    else:
        overlay(im, SIGIL_BOLT, pal, 5, 4)
    return outline(im)

# ---------------------------------------------------------------- relics
BONE = [
 "................",
 "............h...",
 "...........hbh..",
 "..........hbbm..",
 ".........hbbm...",
 "........hbVm....",
 ".......hbVm.....",
 "......hbvm......",
 ".....hbVm.......",
 "....hbbm........",
 "..hhbbm.........",
 ".hbbbmm.........",
 ".hbbmmd.........",
 "..hmmd..........",
 "................",
 "................",
]
TALISMAN = [
 "................",
 ".......kk.......",
 "......k..k......",
 ".....PPPPPq.....",
 ".....Ppggpq.....",
 ".....Pgppgq.....",
 ".....PpgGpq.....",
 ".....PppGpq.....",
 ".....PgGggq.....",
 ".....PppGpq.....",
 ".....Ppgpgq.....",
 ".....Pgpppq.....",
 ".....PprrPq.....",
 ".....Pp.pq......",
 "................",
 "................",
]
SHARD = [
 "................",
 "........a.......",
 ".......aAb......",
 "......aAwbb.....",
 ".....aAVwbbc....",
 ".....aAVVbcc....",
 "....aAVwVbcc....",
 "....aAVVbbccc...",
 "...aAVVbbbcc....",
 "...aAVbbbcc.....",
 "....aAbbcc......",
 ".....abbc.......",
 "......ac........",
 "................",
 "................",
 "................",
]

def relic(kind, glow=1.0, spark_phase=0):
    g = hx('8f5cff')
    if kind == 'bone':
        pal = {'h': hx('efe7d2'), 'b': hx('cbbf9f'), 'm': hx('988b6d'), 'd': hx('6e6450'),
               'v': shade(g, 0.75*glow), 'V': shade(g, 1.15*glow)}
        im = outline(grid(BONE, pal))
        sparkle(im, [(13, 6), (4, 6)] if spark_phase % 2 == 0 else [(14, 4), (3, 8)], shade(g, 1.3*glow))
    elif kind == 'talisman':
        pal = {'k': hx('3b2a2a'), 'P': hx('efe6c8'), 'p': hx('d8cca6'), 'q': hx('b3a47c'),
               'g': hx('4a1f78'), 'G': shade(g, 1.0*glow), 'r': hx('a3262f')}
        im = outline(grid(TALISMAN, pal))
    else:
        pal = {'a': hx('7a5bd0'), 'A': hx('4a2c88'), 'V': shade(g, 1.0*glow),
               'w': shade(hx('f0e0ff'), min(1, 0.8+0.2*glow)), 'b': hx('2a1648'), 'c': hx('170b29')}
        im = outline(grid(SHARD, pal))
        pts = [[(12, 3), (3, 12)], [(13, 5), (2, 10)], [(11, 1), (4, 13)], [(13, 8), (2, 7)]][spark_phase % 4]
        sparkle(im, pts, shade(g, 1.35*glow))
    return im

# ---------------------------------------------------------------- GUI icons (book tabs)
# Five paper charms, each with its sign in ink (picked by the author on 2026-12-22). They bring their
# own outline, 'k', because the torn one is open at its edges.
CHARMS = {
 'tab_path': [
 "...kkkkkkkkkk...",
 "..kppppppppqqk..",
 "..kpmmmmmmmmqk..",
 "..kppppppppqqk..",
 "..kipppipppiqk..",
 "..kiippippiiqk..",
 "..kpiipipiipqk..",
 "..kppiiiiippqk..",
 "..kpppiiipppqk..",
 "..kppppippppqk..",
 "..kppppippppqk..",
 "..kppppippppqk..",
 "..kpppiiippqqk..",
 "..kqpqqppqqpqk..",
 "..kkqkkqqkkqkk..",
 "....k..kk..k....",
],
 'tab_ce': [
 "...kkkkkkkkkk...",
 "..kppppppppqqk..",
 "..kpmmmmmmmmqk..",
 "..kppppppppqqk..",
 "..kppppvppppqk..",
 "..kpppvvppppqk..",
 "..kpppvvvpvpqk..",
 "..kpvpvvvvvpqk..",
 "..kpvvvllvvvqk..",
 "..kpvvllllvvqk..",
 "..kpvvlpplvvqk..",
 "..kppvlpplvpqk..",
 "..kpppvvvvpqqk..",
 "..kqpqqppqqpqk..",
 "..kkqkkqqkkqkk..",
 "....k..kk..k....",
],
 'tab_style': [
 "...kkkkkkkkkk...",
 "..kppppppppqqk..",
 "..kpmmmmmmmmqk..",
 "..kppppppppqqk..",
 "..kiipiipiipqk..",
 "..kiipiipiipik..",
 "..kiipiipiipik..",
 "..kiiiiiiiipik..",
 "..kpppppppppik..",
 "..kiiiiiipiiik..",
 "..kiiiiiiiiiqk..",
 "..kpiiiiiiipqk..",
 "..kpiiiiiiiqqk..",
 "..kqpqqppqqpqk..",
 "..kkqkkqqkkqkk..",
 "....k..kk..k....",
],
 'tab_feats': [
 "...kkkkkkkkkk...",
 "..kppppppppqqk..",
 "..kpmmmmmmmmqk..",
 "..kppppppppqqk..",
 "..kppppgppppqk..",
 "..kppppgppppqk..",
 "..kpppgggpppqk..",
 "..kgggggggggqk..",
 "..kpgggggggpqk..",
 "..kppgggggppqk..",
 "..kppgggggppqk..",
 "..kpgggpgggpqk..",
 "..kpgpppppgqqk..",
 "..kqpqqppqqpqk..",
 "..kkqkkqqkkqkk..",
 "....k..kk..k....",
],
 'tab_technique': [
 "...kkkkkkkkkk...",
 "..kppppppppqqk..",
 "..kpmmmmmmmmqk..",
 "..kppppppppqqk..",
 "..kppplllppqk...",
 "..kpplvvvlpk....",
 "..kplvppvkk.....",
 "..kpppvkk....k..",
 "..kpkkk....kkqk.",
 "..kk.....kkvpqk.",
 "......kkkvvppqk.",
 ".....kpplvpppqk.",
 ".....kppppppqqk.",
 ".....kpplvppqqk.",
 ".....kqpppqkpqk.",
 "......kkkkk.kk..",
],
}
BANG = [
 "................",
 "................",
 ".......Yy.......",
 ".......Yy.......",
 ".......Yy.......",
 ".......Yy.......",
 ".......Yy.......",
 ".......Yy.......",
 "........y.......",
 "................",
 ".......Yy.......",
 ".......yy.......",
 "................",
 "................",
 "................",
 "................",
]

def icons():
    # paper p q, its shade and outline k, the red band m; ink i, violet ink v l, gold ink g
    palette = {'k': hx('1b1230'), 'p': hx('f1e4c3'), 'q': hx('d9c295'), 'i': hx('2a1b52'), 'v': hx('6a2fe0'),
               'l': hx('a06bff'), 'm': hx('c8324f'), 'g': hx('d08a1c')}
    tabs = {name: grid(rows, palette) for name, rows in CHARMS.items()}
    return tabs | {'new_badge': outline(grid(BANG, {'Y': hx('ffe46b'), 'y': hx('e0a92c')}), 0.3)}

# ---------------------------------------------------------------- output
def save_anim(frames, path):
    strip = Image.new('RGBA', (16, 16*len(frames)))
    for i, f in enumerate(frames):
        strip.paste(f, (0, 16*i))
    strip.save(path)
    return strip

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--modid', default='efsorcery')
    ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
    a = ap.parse_args()
    root = os.path.join(a.out, 'assets', a.modid)
    tex = os.path.join(root, 'textures', 'item'); os.makedirs(tex, exist_ok=True)
    mdl = os.path.join(root, 'models', 'item'); os.makedirs(mdl, exist_ok=True)
    gui = os.path.join(root, 'textures', 'gui', 'sprites', 'book'); os.makedirs(gui, exist_ok=True)
    lang = os.path.join(root, 'lang'); os.makedirs(lang, exist_ok=True)

    items = {
        'sorcery_book_eye': make_book('violet'),
        'sorcery_book_chained': make_book('chained'),
        'sorcery_book_crimson': make_book('crimson'),
        'cursed_relic_bone': relic('bone'),
        'cursed_relic_talisman': relic('talisman'),
        'cursed_relic_shard': relic('shard'),
    }
    for n, im in items.items():
        im.save(os.path.join(tex, n + '.png'))

    # animated versions (pulse)
    pulse = [0.75, 0.85, 1.0, 1.15, 1.25, 1.15, 1.0, 0.85]
    anims = {
        'sorcery_book_eye_anim': [make_book('violet', g) for g in pulse],
        'cursed_relic_shard_anim': [relic('shard', g, i // 2) for i, g in enumerate(pulse)],
        'cursed_relic_bone_anim': [relic('bone', g, i // 4) for i, g in enumerate(pulse)],
    }
    for n, fr in anims.items():
        save_anim(fr, os.path.join(tex, n + '.png'))
        with open(os.path.join(tex, n + '.png.mcmeta'), 'w') as f:
            json.dump({"animation": {"frametime": 3, "interpolate": True}}, f, indent=2)

    # models: one per texture, so any variant can be tried; the two real items point at the defaults
    def model(name, tex_name, parent='minecraft:item/generated'):
        with open(os.path.join(mdl, name + '.json'), 'w') as f:
            json.dump({"parent": parent, "textures": {"layer0": f"{a.modid}:item/{tex_name}"}}, f, indent=2)
    for n in list(items) + list(anims):
        model(n, n)
    model('sorcery_book', 'sorcery_book_eye_anim')
    model('cursed_relic', 'cursed_relic_shard_anim')

    with open(os.path.join(lang, 'en_us.json'), 'w') as f:
        json.dump({f"item.{a.modid}.sorcery_book": "Sorcery Book",
                   f"item.{a.modid}.cursed_relic": "Cursed Relic"}, f, indent=2)

    ic = icons()
    for n, im in ic.items():
        im.save(os.path.join(gui, n + '.png'))

    preview(items, anims, ic, os.path.join(a.out, 'preview'))

def slot(im, scale):
    """Item drawn at real size inside a vanilla-like inventory slot, then scaled."""
    s = Image.new('RGBA', (18, 18), hx('8b8b8b'))
    d = ImageDraw.Draw(s)
    d.line([(0, 0), (17, 0)], fill=hx('373737')); d.line([(0, 0), (0, 17)], fill=hx('373737'))
    d.line([(0, 17), (17, 17)], fill=hx('ffffff')); d.line([(17, 0), (17, 17)], fill=hx('ffffff'))
    s.alpha_composite(im, (1, 1))
    return s.resize((18*scale, 18*scale), Image.NEAREST)

def checker(w, h, c=8):
    bg = Image.new('RGBA', (w, h), hx('2b2b30'))
    d = ImageDraw.Draw(bg)
    for y in range(0, h, c):
        for x in range(0, w, c):
            if (x//c + y//c) % 2: d.rectangle([x, y, x+c-1, y+c-1], fill=hx('34343a'))
    return bg

def preview(items, anims, ic, outdir):
    os.makedirs(outdir, exist_ok=True)
    try:
        font = ImageFont.load_default(size=15); small = ImageFont.load_default(size=12)
    except TypeError:
        font = small = ImageFont.load_default()
    big, cell_w, cell_h = 10, 200, 260
    rows = [list(items.items())[:3], list(items.items())[3:], list(ic.items())]
    titles = ['Sorcery Book', 'Cursed Relic', 'Book screen icons (GUI sprites)']
    W = cell_w*max(len(row) for row in rows) + 40
    H = sum(cell_h + 40 for _ in rows) + 20
    sheet = Image.new('RGBA', (W, H), hx('1c1c21'))
    d = ImageDraw.Draw(sheet)
    y = 10
    for title, row in zip(titles, rows):
        d.text((20, y), title, fill=hx('ffffff'), font=font); y += 28
        for i, (n, im) in enumerate(row):
            x = 20 + i*cell_w
            sc = big if title != titles[2] else 7
            bg = checker(16*sc, 16*sc)
            bg.alpha_composite(im.resize((16*sc, 16*sc), Image.NEAREST))
            sheet.alpha_composite(bg, (x, y))
            sheet.alpha_composite(slot(im, 3), (x + 16*sc - 54, y + 16*sc + 8))
            d.text((x, y + 16*sc + 14), n.replace('sorcery_book_', 'book: ').replace('cursed_relic_', 'relic: '),
                   fill=hx('d0d0d0'), font=small)
        y += cell_h + 12
    sheet.convert('RGB').save(os.path.join(outdir, 'preview_sheet.png'))

    # animated GIF of the pulsing textures
    frames = []
    n = len(next(iter(anims.values())))
    for i in range(n):
        f = Image.new('RGBA', (3*170 + 10, 180), hx('1c1c21'))
        for j, fr in enumerate(anims.values()):
            bg = checker(160, 160)
            bg.alpha_composite(fr[i].resize((160, 160), Image.NEAREST))
            f.alpha_composite(bg, (10 + j*170, 10))
        frames.append(f.convert('RGB'))
    frames[0].save(os.path.join(outdir, 'preview_anim.gif'), save_all=True, append_images=frames[1:],
                   duration=150, loop=0)

if __name__ == '__main__':
    main()
