from pathlib import Path
from urllib.request import urlopen
from hashlib import sha1, sha256
import sys
from concurrent.futures import ThreadPoolExecutor
d=Path(sys.argv[1]).resolve()
d.mkdir(parents=True, exist_ok=True)
archive = d / "tesseract4android-4.9.0.aar"
if not archive.exists():
    url = "https://jitpack.io/cz/adaptech/tesseract4android/tesseract4android/4.9.0/tesseract4android-4.9.0.aar"
    with urlopen(url, timeout=25) as response:
        artifact = response.read(14_000_000)
    if sha256(artifact).hexdigest() != "bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a":
        raise ValueError("Unexpected Tesseract4Android artifact")
    archive.write_bytes(artifact)
if sha256(archive.read_bytes()).hexdigest() != "bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a":
    raise ValueError("Unexpected Tesseract4Android artifact")
models={'eng':'bbef4675053b5b468cdb477053e28b1c698ba08e','deu':'97ed7b2b60f2771c07040660ef0f6daf596dc7bf','fra':'d9e2b2160be0d1ca3b8f1bf2730fae476ef3b4a6','spa':'72e901f13ca52cfe34cf239a368b9ed3c0ddaf26','por':'e9f373e95c66b4bf557c263721ef31f78e5bc301','ind':'3013f50cd2af9aceca00e865ed889144865f0848'}
raw='https://raw.githubusercontent.com/'
notices={'wrapper.txt':'adaptech-cz/Tesseract4Android/4.9.0/LICENSE','tesseract.txt':'tesseract-ocr/tesseract/5.5.1/LICENSE','tessdata_fast.txt':'tesseract-ocr/tessdata_fast/main/LICENSE','leptonica.txt':'DanBloomberg/leptonica/1.85.0/leptonica-license.txt','libpng.txt':'pnggroup/libpng/v1.6.48/LICENSE','libjpeg.txt':'https://www.ijg.org/files/jpegsrc.v9f.tar.gz'}
def get(item):
 name,path=item
 u=path if path.startswith('https:') else raw+path
 with urlopen(u,timeout=20) as f: data=f.read()
 if name in models:
  assert sha1(f'blob {len(data)}\0'.encode()+data).hexdigest()==models[name]
  folder='tessdata'
  name+='.traineddata'
 else:
  folder='licenses/tesseract'
  if name=='libjpeg.txt':
   import tarfile,io
   with tarfile.open(fileobj=io.BytesIO(data),mode='r:gz') as t: data=t.extractfile('jpeg-9f/README').read()
 for mode in ['latin','english']:
  if mode=='english' and folder=='tessdata' and name!='eng.traineddata': continue
  p=d/mode/folder/name
  p.parent.mkdir(parents=True,exist_ok=True)
  p.write_bytes(data)
 print(name,len(data))
with ThreadPoolExecutor(6) as p:
 list(p.map(get,[(l,'tesseract-ocr/tessdata_fast/main/'+l+'.traineddata') for l in models]+list(notices.items())))
