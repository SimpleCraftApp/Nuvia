"""Host approximation of PhotoSignature with local test JPEGs. No Android decoder."""
from pathlib import Path
from io import BytesIO
from itertools import combinations
import sys
from PIL import Image

def sample(im):
    im = im.convert("RGB")
    aspect = im.width / im.height
    im.thumbnail((128,128))
    pixels = list(im.resize((9,8),Image.Resampling.BILINEAR).getdata())
    light = [(3*r+6*g+b)//10 for r,g,b in pixels]
    bits = sum(int(light[i]>light[i+1]+3)<<j for j in range(64) for i in [j+j//8])
    return aspect, pixels, light, bits

def match(a,b):
    delta = a[3]^b[3]
    if abs(a[0]-b[0])>.04*max(a[0], b[0]) or delta.bit_count()>8: return False
    if all((delta>>i)&65535 for i in (0,16,32,48)): return False
    if max(a[2])-min(a[2])<32: return False
    return sum((v-w)**2 for p,q in zip(a[1],b[1]) for v,w in zip(p,q)) <= 72*3*14**2

def recompressed(im):
    buf=BytesIO()
    im.save(buf,format="JPEG",quality=48)
    return Image.open(buf)

photos=sorted(Path(sys.argv[1]).glob("*.jpg"))
rows=[]
outcomes=dict(jpeg=0, resize=0, crop=0, rotate=0)
for path in photos:
    with Image.open(path) as image:
        a=sample(image)
        rows.append(a)
        w,h=image.size
        for name,variant in dict(jpeg=recompressed(image),resize=image.resize((w//2,h//2)),
                                  crop=image.crop((w//40,h//40,w-w//40,h-h//40)),
                                  rotate=image.transpose(Image.Transpose.ROTATE_90)).items():
            outcomes[name]+=match(a,sample(variant))
pairs=list(combinations(rows,2))
print(len(rows),outcomes,"cross-file hits",sum(match(a,b) for a,b in pairs),"of",len(pairs))
