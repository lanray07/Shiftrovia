"""Compose store assets from real native PNG captures. Chromium shapes Arabic/Indic/CJK text.
No app UI is generated, redrawn or translated by this script.
"""
import argparse, base64, csv, hashlib, html, io, json
from pathlib import Path
from PIL import Image
from playwright.sync_api import sync_playwright

ROOT=Path(__file__).resolve().parents[1]
CAPTIONS=json.loads((ROOT/'tools/store-captions.json').read_text(encoding='utf8'))
NAMES=['01-dashboard','02-calendar','03-earnings','04-payslips','05-comparison','06-breakdown','07-ledger','08-planning']
def caption(locale):
    if locale in CAPTIONS:return CAPTIONS[locale]
    if locale.startswith('en-'):return CAPTIONS['en']
    return CAPTIONS[locale.split('-')[0]]
def data_url(path):return 'data:image/png;base64,'+base64.b64encode(path.read_bytes()).decode('ascii')
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--captures',required=True);parser.add_argument('--commit',required=True)
    origin=parser.add_mutually_exclusive_group(required=True);origin.add_argument('--run');origin.add_argument('--execution-id',help='Local physical-device run; does not claim a GitHub workflow run')
    args=parser.parse_args()
    source=Path(args.captures);output=ROOT/'deliverables/store-assets/screenshots';output.mkdir(parents=True,exist_ok=True)
    icon=ROOT/'deliverables/brand-assets/icons/shiftrovia-premium-512.png'
    rows=[]
    with sync_playwright() as p:
        browser=p.chromium.launch(executable_path='C:/Program Files/Google/Chrome/Application/chrome.exe',headless=True,args=['--disable-gpu'])
        page=browser.new_page(viewport={'width':2560,'height':1600},device_scale_factor=1)
        for folder in sorted(source.iterdir()):
            if not folder.is_dir():continue
            locale=folder.name;copy=caption(locale)
            if not all((folder/(name+'.png')).exists() for name in NAMES):raise RuntimeError(f'{locale}: eight native captures required')
            for index,name in enumerate(NAMES):
                raw=folder/(name+'.png');native=Image.open(raw);scale=min(2096/native.width,1200/native.height);width=round(native.width*scale);height=round(native.height*scale);x=(2560-width)//2;y=305
                direction='rtl' if locale.startswith('ar') else 'ltr'
                font={'ja':'Yu Gothic','ko':'Malgun Gothic','zh':'Microsoft YaHei','hi':'Nirmala UI'}.get(locale.split('-')[0],'Segoe UI')
                title=html.escape(copy['headlines'][index]);footer=html.escape(copy['footer'])
                svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="2560" height="1600" viewBox="0 0 2560 1600">
<rect width="2560" height="1600" fill="#FAF8F3"/>
<text x="200" y="64" fill="#147563" font-family="Segoe UI,sans-serif" font-size="30" font-weight="700" letter-spacing="7">SHIFTROVIA</text>
<image x="2240" y="40" width="120" height="120" href="{data_url(icon)}"/>
<foreignObject x="200" y="104" width="1980" height="180"><div xmlns="http://www.w3.org/1999/xhtml" id="headline" lang="{locale}" dir="{direction}" style="margin:0;font-family:'{font}','Segoe UI',sans-serif;font-size:78px;font-weight:650;line-height:1.08;letter-spacing:-1.5px;color:#172B42;">{title}</div></foreignObject>
<rect x="{x-14}" y="{y-14}" width="{width+28}" height="{height+28}" rx="30" fill="#172B42"/>
<defs><clipPath id="screen"><rect x="{x}" y="{y}" width="{width}" height="{height}" rx="18"/></clipPath></defs>
<image x="{x}" y="{y}" width="{width}" height="{height}" href="{data_url(raw)}" clip-path="url(#screen)"/>
<foreignObject x="200" y="1540" width="1960" height="46"><div xmlns="http://www.w3.org/1999/xhtml" lang="{locale}" dir="{direction}" style="font-family:'{font}','Segoe UI',sans-serif;font-size:25px;color:#52616E;">{footer}</div></foreignObject>
<text x="2350" y="1570" text-anchor="end" fill="#147563" font-family="Segoe UI,sans-serif" font-size="25">{index+1:02d} / 08</text></svg>'''
                page.set_content('<!doctype html><meta charset="UTF-8"><style>html,body{margin:0;width:2560px;height:1600px;overflow:hidden}</style>'+svg)
                page.evaluate('''async()=>{await document.fonts.ready;const box=document.getElementById('headline');let size=78;while(box.scrollHeight>180&&size>46){size-=2;box.style.fontSize=size+'px'}if(box.scrollHeight>180)throw Error('Headline clipping')}''')
                destination=output/locale/(name+'.png');destination.parent.mkdir(parents=True,exist_ok=True)
                page.screenshot(path=str(destination))
                with Image.open(destination) as result:result.convert('RGB').save(destination,optimize=True)
                rows.append({'locale':locale,'screen':name,'width':2560,'height':1600,'headline':copy['headlines'][index],'native_sha256':hashlib.sha256(raw.read_bytes()).hexdigest(),'poster_sha256':hashlib.sha256(destination.read_bytes()).hexdigest(),'source_commit':args.commit,'workflow_run':args.run or '', 'execution_id':args.execution_id or args.run,'execution_kind':'physical-device' if args.execution_id else 'GitHub Actions','review':'NOT TESTED: editorial/physical Fire approval pending'})
            print(locale+': 8 composed actual native screenshots',flush=True)
        browser.close()
    if not rows:raise RuntimeError('No actual native capture sets found')
    with (output/'SCREENSHOT_MANIFEST.csv').open('w',encoding='utf8',newline='') as stream:
        writer=csv.DictWriter(stream,fieldnames=list(rows[0]));writer.writeheader();writer.writerows(rows)
    print(f'{len(rows)} screenshots rendered')
if __name__=='__main__':main()
