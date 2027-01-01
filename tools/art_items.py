# Arte original do Arcanum Vocis: cetro, codex (modelo 3D), frasco e icone.
import math
from PIL import Image, ImageDraw
A = 'src/main/resources/assets/voicechat_spells/'
OUT = (20, 22, 34, 255); SILVER = (206, 214, 226, 255); DARK_SILVER = (130, 140, 160, 255)
TEAL = (23, 96, 107, 255); DEEP = (7, 38, 46, 255); LIGHT_TEAL = (60, 160, 170, 255)
RUBY = (200, 40, 70, 255); PINK = (255, 140, 160, 255); GOLD = (232, 190, 90, 255); PAGE = (236, 226, 196, 255)

# Cetro: haste escura com aneis de prata, crescente e gema vermelha.
im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
d.line((2, 14, 10, 6), fill=OUT, width=3); d.line((2, 14, 10, 6), fill=TEAL)
for x, y in ((4, 12), (7, 9)):
    d.point([(x, y), (x + 1, y)], fill=SILVER)
d.arc((7, 0, 15, 8), 30, 250, fill=OUT, width=3); d.arc((8, 1, 14, 7), 30, 250, fill=SILVER)
d.rectangle((10, 3, 12, 5), fill=RUBY); d.point((10, 3), fill=PINK); d.point((1, 15), fill=SILVER)
im.save(A + 'textures/item/arcane_wand.png')

# Frasco de eter: losango de vidro com liquido turquesa.
im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
d.rectangle((6, 1, 9, 2), fill=GOLD); d.rectangle((7, 3, 8, 5), fill=SILVER)
d.polygon([(7, 5), (8, 5), (13, 10), (8, 15), (7, 15), (2, 10)], fill=(90, 220, 215, 255), outline=OUT)
d.polygon([(7, 6), (8, 6), (10, 8), (5, 8)], fill=(200, 245, 245, 255)); d.point([(5, 10), (6, 11), (9, 12)], fill=(255, 255, 255, 255))
im.save(A + 'textures/item/mana_potion.png')

def cover(size):
    im = Image.new('RGBA', (size, size), TEAL); d = ImageDraw.Draw(im); m = size // 16
    d.rectangle((0, 0, size - 1, size - 1), outline=DEEP, width=max(1, m))
    d.rectangle((2 * m, 2 * m, size - 2 * m - 1, size - 2 * m - 1), outline=SILVER)
    c = size / 2 - 0.5; r = size * 0.28
    d.ellipse((c - r, c - r, c + r, c + r), outline=SILVER)
    for i in range(3):
        a = -math.pi / 2 + i * 2 * math.pi / 3; b = a + 2 * math.pi / 3
        d.line((c + r * math.cos(a), c + r * math.sin(a), c + r * math.cos(b), c + r * math.sin(b)), fill=LIGHT_TEAL)
    d.rectangle((c - m, c - m, c + m, c + m), fill=RUBY)
    return im

# Textura do modelo 3D: capa, folhas, metal e gema (quartos de 16x16).
atlas = Image.new('RGBA', (32, 32)); atlas.paste(cover(16), (0, 0))
d = ImageDraw.Draw(atlas)
d.rectangle((16, 0, 31, 15), fill=PAGE)
for y in range(1, 16, 3):
    d.line((16, y, 31, y), fill=(196, 182, 148, 255))
d.rectangle((0, 16, 15, 31), fill=SILVER); d.line((0, 31, 15, 31), fill=DARK_SILVER); d.line((15, 16, 15, 31), fill=DARK_SILVER)
d.rectangle((16, 16, 31, 31), fill=RUBY); d.rectangle((18, 18, 22, 22), fill=PINK)
atlas.save(A + 'textures/item/grimoire_3d.png')
cover(16).save(A + 'textures/item/grimoire.png')

# Icone: circulo magico com ondas de voz.
im = Image.new('RGBA', (512, 512), DEEP); d = ImageDraw.Draw(im); c = 256
for r, col, w in ((232, SILVER, 10), (206, LIGHT_TEAL, 4), (130, SILVER, 6)):
    d.ellipse((c - r, c - r, c + r, c + r), outline=col, width=w)
for k in range(2):
    pts = [(c + 206 * math.cos(-math.pi / 2 + k * math.pi / 3 + i * 2 * math.pi / 3), c + 206 * math.sin(-math.pi / 2 + k * math.pi / 3 + i * 2 * math.pi / 3)) for i in range(3)]
    d.line(pts + [pts[0]], fill=LIGHT_TEAL, width=6)
for i, h in enumerate((34, 76, 130, 190, 130, 76, 34)):
    x = c - 120 + i * 40
    d.rounded_rectangle((x - 12, c - h / 2, x + 12, c + h / 2), radius=12, fill=RUBY if i == 3 else (255, 232, 190, 255))
im.resize((128, 128), Image.LANCZOS).save(A + 'icon.png')
