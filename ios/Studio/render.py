"""Render local HTML compositions with Chromium. No network or account needed."""
import json, argparse, hashlib
from pathlib import Path
from playwright.sync_api import sync_playwright
base=Path(__file__).resolve().parent
parser=argparse.ArgumentParser()
parser.add_argument('captures',type=Path)
parser.add_argument('destination',type=Path)
parser.add_argument('--channel',default='msedge')
a=parser.parse_args()
mark=base/'mark.png'
if not mark.exists():
    mark=base.parent/'App/Assets.xcassets/AppIcon.appiconset/shiftrovia-apple-1024.png'
def table(name):
    rows={}
    for line in (base/(name+'.txt')).read_text(encoding='utf8').splitlines():
        key,*items=line.split('|')
        assert len(items)==8 and all(items)
        rows[key]=items
    return rows
titles=table('headlines')
captions=table('captions')
order='home calendar earnings overtime payslips comparison upcoming voice'.split()
def digest(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
with sync_playwright() as pw:
    browser=pw.chromium.launch(channel=a.channel or None)
    page=browser.new_page(device_scale_factor=1)
    page.goto((base/'layout.html').as_uri())
    for m in sorted(a.captures.rglob('manifest.json')):
        manifest=json.loads(m.read_text(encoding='utf8'))
        frames=[]
        for item in manifest:
            locale=item['locale']
            key=locale if locale in titles else locale.split('-')[0]
            source=m.parent/item['name']
            assert digest(source)==item['sha256']
            idx=order.index(source.stem)
            family='iPad' if item['model'].startswith('iPad') else 'iPhone'
            width,height=item['width'],item['height']
            assert (width,height) in [(1320,2868),(2064,2752)]
            folder=a.destination/family/locale
            folder.mkdir(parents=True,exist_ok=True)
            dst=folder/(str(idx+1).zfill(2)+'-'+source.name)
            page.set_viewport_size(dict(width=width,height=height))
            title=titles[key][idx]
            caption=captions[key][idx]
            size=page.evaluate('data=>compose(data)',dict(locale=locale,title=title,caption=caption,light=idx%2==1,
                pad=family=='iPad',icon=mark.as_uri(),screen=source.resolve().as_uri()))
            page.screenshot(path=str(dst),type='png')
            frames.append(dict(**item,heading=title,caption=caption,headingVH=size,output=dst.name,outputHash=digest(dst)))
        assert len(frames)==8
        (folder/'draft.json').write_text(json.dumps(frames,indent=2,ensure_ascii=False),encoding='utf8')
        print(folder,flush=True)
    browser.close()
