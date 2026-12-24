"""Host approximation of PhotoSignature with local test JPEGs. No Android decoder."""
from pathlib import Path
from io import BytesIO
from itertools import combinations
import sys
from PIL import Image, ImageEnhance, ImageDraw
from time import perf_counter

def sample(im):
    im = im.convert("RGB")
    aspect = im.width / im.height
    im.thumbnail((128,128))
    grid = im.resize((9,9),Image.Resampling.BILINEAR)
    pixels = [grid.getpixel((x,y)) for y in range(9) for x in range(9)]
    light = [(3*r+6*g+b)//10 for r,g,b in pixels]
    bits = sum(int(light[i]>light[i+1]+3)<<j for j in range(64) for i in [j+j//8])
    return aspect, pixels, light, bits

def match(a, b):
    pixels, light = b[1], b[2]
    textured = any(abs(light[i]-light[i-9]) > 8 for i in range(9,81)) and any(
        abs(light[i]-light[i-1]) > 8 for i in range(1,81) if i % 9)
    for turn in range(4):
        if turn == 0:
            rotated = b
        else:
            pixels = [pixels[(8-i%9)*9+i//9] for i in range(81)]
            if turn == 2 and not textured:
                continue
            light = [(3*r+6*g+c)//10 for r,g,c in pixels]
            bits = sum(int(light[j+j//8] > light[j+j//8+1]+3)<<j for j in range(64))
            rotated = (1/b[0] if turn%2 else b[0], pixels, light, bits)
        if compare(a, rotated):
            return True
    return False


def compare(a,b):
    delta = a[3]^b[3]
    if abs(a[0]-b[0])>.04*max(a[0], b[0]) or delta.bit_count()>8: return False
    if all((delta>>i)&65535 for i in (0,16,32,48)): return False
    if max(a[2])-min(a[2])<32: return False
    return sum((v-w)**2 for p,q in zip(a[1],b[1]) for v,w in zip(p,q)) <= 81*3*14**2

def recompressed(im):
    buf=BytesIO()
    im.save(buf,format="JPEG",quality=48)
    return Image.open(buf)

photos=sorted(Path(sys.argv[1]).glob("*.jpg"))
start=perf_counter()
rows=[]
outcomes=dict(jpeg=0, resize=0, crop=0, rotate=0, half=0, brightness=0, contrast=0)
for path in photos:
    with Image.open(path) as image:
        a=sample(image)
        rows.append(a)
        w,h=image.size
        for name,variant in dict(jpeg=recompressed(image),resize=image.resize((w//2,h//2)),
                                  crop=image.crop((w//40,h//40,w-w//40,h-h//40)),
                                  brightness=ImageEnhance.Brightness(image).enhance(.94),
                                  contrast=ImageEnhance.Contrast(image).enhance(1.08),
                                  half=image.transpose(Image.Transpose.ROTATE_180),
                                  rotate=image.transpose(Image.Transpose.ROTATE_90)).items():
            outcomes[name]+=match(a,sample(variant))
pairs=list(combinations(rows,2))
print(len(rows),outcomes,"cross-file hits",sum(match(a,b) for a,b in pairs),"of",len(pairs))

# Synthetic screens with the same layout and different records are hard negatives.
screens = []
hits = 0
strict_hits = 0

def strict(a,b):
    # Host-only experiment. Reject localized channel differences on aligned screens.
    return match(a,b) and max(abs(x-y) for p,q in zip(a[1],b[1]) for x,y in zip(p,q)) <= 4

for i in range(80):
    im = Image.new('RGB', (360, 720), 'white')
    draw = ImageDraw.Draw(im)
    draw.rectangle((0, 0, 360, 100), fill='#224488')
    for row in range(8):
        y = 120 + row*72
        draw.rectangle((10, y, 65, y+55), fill=(row*30, (i*47+row*25)%256, i*5 % 256))
        draw.text((80, y+16), f'Record {100*i+row}', fill='black')
    screens.append(sample(im))
    repeat = sample(recompressed(im))
    hits += match(screens[-1], repeat)
    strict_hits += strict(screens[-1], repeat)
print("screen repeats", hits, "of", len(screens), "distinct screen hits",
      sum(match(a,b) for a,b in combinations(screens,2)), "of", len(screens)*(len(screens)-1)//2)
print("elapsed s", round(perf_counter()-start,3))

print("host-only localized error gate", strict_hits, "repeats and", sum(strict(a,b) for a,b in combinations(screens,2)), "distinct hits")
