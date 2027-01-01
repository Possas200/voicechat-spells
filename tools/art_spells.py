# Ilustracoes originais (120x52) para os feiticos novos: um circulo magico com um simbolo sobre um ceu escuro.
import math, random, re
from PIL import Image, ImageDraw
java = open('src/main/java/com/voicechatspells/magic/Spell.java').read()
colors = {m.group(1): int(m.group(2), 16) for m in re.finditer(r'case ([A-Z_]+) -> 0x([0-9A-F]+);', java)}
NEW = ['stairway', 'frost_walk', 'strength', 'night_sight', 'cleanse', 'grand_teleport', 'twin_gates', 'one_way_gate',
       'apocalypse', 'judgement', 'absolute_zero', 'black_hole', 'excalibur', 'sanctuary', 'chronos', 'daybreak', 'nightfall', 'royal_castle',
       'vein_mining', 'tree_felling', 'archmagic_vein_mining', 'archmagic_tree_felling', 'singularity']
for name in NEW:
    random.seed(name)
    value = colors[name.upper()]
    c = (value >> 16, value >> 8 & 255, value & 255, 255)
    w = (255, 255, 255, 255)
    im = Image.new('RGBA', (120, 52), (24, 14, 46, 255))
    d = ImageDraw.Draw(im)
    for _ in range(40):
        d.point((random.randrange(120), random.randrange(52)), fill=(190, 180, 230, 255))
    d.ellipse((36, 2, 84, 50), outline=c, width=2)
    d.ellipse((41, 7, 79, 45), outline=c)
    for i in range(8):
        a = i * math.pi / 4
        d.line((60 + 19 * math.cos(a), 26 + 19 * math.sin(a), 60 + 24 * math.cos(a), 26 + 24 * math.sin(a)), fill=c)
    if name == 'stairway':
        for i in range(6):
            d.rectangle((46 + i * 5, 36 - i * 4, 50 + i * 5, 40), fill=c)
    elif name in ('frost_walk', 'absolute_zero'):
        for i in range(6):
            a = i * math.pi / 3
            d.line((60, 26, 60 + 15 * math.cos(a), 26 + 15 * math.sin(a)), fill=w, width=2)
    elif name == 'strength':
        d.rectangle((51, 18, 69, 30), fill=c); d.rectangle((55, 30, 65, 38), fill=c)
        for i in range(4):
            d.rectangle((51 + i * 5, 14, 54 + i * 5, 18), fill=w)
    elif name == 'night_sight':
        d.ellipse((46, 18, 74, 34), outline=w, width=2); d.ellipse((55, 21, 65, 31), fill=c)
    elif name in ('cleanse', 'sanctuary'):
        d.rectangle((56, 13, 64, 39), fill=w); d.rectangle((47, 22, 73, 30), fill=w)
    elif name in ('grand_teleport', 'one_way_gate'):
        d.ellipse((52, 11, 68, 41), outline=w, width=3)
        d.polygon([(38, 22), (52, 26), (38, 30)], fill=c)
    elif name == 'twin_gates':
        d.ellipse((44, 12, 56, 40), outline=w, width=3); d.ellipse((64, 12, 76, 40), outline=c, width=3)
    elif name == 'apocalypse':
        for x, y in ((48, 14), (64, 22), (54, 32), (74, 12)):
            d.line((x + 14, y - 12, x, y), fill=(255, 190, 60, 255), width=3); d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=c)
    elif name == 'judgement':
        d.polygon([(64, 8), (52, 28), (60, 28), (54, 46), (72, 22), (62, 22), (70, 8)], fill=c)
    elif name == 'black_hole':
        d.ellipse((50, 16, 70, 36), fill=(0, 0, 0, 255), outline=w)
        d.arc((42, 20, 78, 32), 0, 360, fill=c, width=2)
    elif name == 'excalibur':
        d.rectangle((58, 6, 62, 36), fill=w); d.rectangle((50, 34, 70, 37), fill=c); d.rectangle((58, 37, 62, 46), fill=c)
    elif name == 'chronos':
        d.ellipse((48, 14, 72, 38), outline=w, width=2); d.line((60, 26, 60, 17), fill=w, width=2); d.line((60, 26, 67, 30), fill=c, width=2)
    if name == 'daybreak':
        d.ellipse((50, 16, 70, 36), fill=c)
        for i in range(8):
            a = i * math.pi / 4
            d.line((60 + 12 * math.cos(a), 26 + 12 * math.sin(a), 60 + 19 * math.cos(a), 26 + 19 * math.sin(a)), fill=w, width=2)
    elif name == 'nightfall':
        d.ellipse((50, 14, 72, 36), fill=w); d.ellipse((57, 10, 79, 32), fill=(24, 14, 46, 255))
    elif name == 'royal_castle':
        for x in (44, 70):
            d.rectangle((x, 22, x + 8, 42), fill=w); d.polygon([(x - 2, 22), (x + 4, 12), (x + 10, 22)], fill=c)
        d.rectangle((52, 30, 70, 42), fill=w); d.ellipse((54, 16, 68, 30), fill=c); d.rectangle((60, 28, 62, 34), fill=(110, 60, 50, 255))
    if name in ('vein_mining', 'archmagic_vein_mining'):
        # cristais de minerio ligados em diagonal, e uma picareta
        gems = [(50, 34), (57, 27), (64, 20)] if name == 'vein_mining' else [(46, 38), (53, 31), (60, 24), (67, 17), (68, 32), (52, 17)]
        for x, y in gems:
            d.polygon([(x, y - 6), (x + 5, y), (x, y + 6), (x - 5, y)], fill=c, outline=w)
        d.line((48, 14, 72, 40), fill=(140, 100, 60, 255), width=3)
        d.arc((56, 30, 82, 52) if name == 'vein_mining' else (58, 28, 84, 52), 150, 300, fill=w, width=3)
    elif name in ('tree_felling', 'archmagic_tree_felling'):
        # arvores a cair, com o machado
        trunk = (140, 100, 60, 255)
        trees = [(60, 26)] if name == 'tree_felling' else [(48, 30), (60, 22), (73, 30)]
        for x, y in trees:
            d.rectangle((x - 2, y + 4, x + 2, y + 16), fill=trunk)
            d.ellipse((x - 9, y - 12, x + 9, y + 6), fill=c, outline=(40, 90, 50, 255))
        d.line((44, 44, 76, 34), fill=w, width=1)
        d.line((70, 44, 80, 22), fill=trunk, width=3)
        d.polygon([(76, 20), (86, 18), (84, 30), (79, 27)], fill=w)
    elif name == 'singularity':
        d.ellipse((46, 12, 74, 40), fill=(0, 0, 0, 255), outline=c, width=2)
        d.arc((32, 18, 88, 34), 0, 360, fill=c, width=2)
        d.arc((38, 8, 82, 44), 200, 340, fill=w, width=2)
        d.arc((38, 8, 82, 44), 20, 160, fill=(255, 154, 60, 255), width=2)
    im.save(f'src/main/resources/assets/voicechat_spells/textures/gui/spells/{name}.png')
