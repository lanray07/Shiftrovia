"""Check real asset integrity and listing bounds; does not certify editorial/store approval."""
import csv, hashlib, json
from collections import Counter
from pathlib import Path
from PIL import Image

root=Path(__file__).resolve().parents[1]
folder=root/'deliverables/store-assets/screenshots'
rows=list(csv.DictReader((folder/'SCREENSHOT_MANIFEST.csv').open(encoding='utf8')))
counts=Counter()
for row in rows:
    path=folder/row['locale']/(row['screen']+'.png')
    with Image.open(path) as image:
        assert image.size==(2560,1600) and image.mode=='RGB',path
    assert hashlib.sha256(path.read_bytes()).hexdigest()==row['poster_sha256'],path
    source=root/'deliverables/native-validation'/row['source_commit'][:7]/'native-captures'/row['locale']/(row['screen']+'.png')
    assert source.exists() and hashlib.sha256(source.read_bytes()).hexdigest()==row['native_sha256'],source
    if row.get('execution_kind')=='physical-device':
        evidence=json.loads((source.parents[2]/'EVIDENCE.json').read_text(encoding='utf8'))
        assert evidence['sourceCommit']==row['source_commit'] and evidence['executionId']==row['execution_id']
        assert evidence['executionKind']=='physical-device' and evidence['failures']==0 and evidence['errors']==0
    assert row['headline'].strip()
    counts[row['locale']]+=1
assert counts and all(count==8 for count in counts.values())
for locale in counts:
    data=json.loads((root/'deliverables/store-assets/metadata'/locale/'draft.json').read_text(encoding='utf8'))
    assert data['reviewStatus']=='NOT TESTED'
    assert len(data['displayTitle'])<=200 and len(data['shortDescription'])<=1200 and len(data['longDescription'])<=4000
    assert 3<=len(data['featureBullets'])<=5
for size in (114,512):
    path=root/f'deliverables/brand-assets/icons/shiftrovia-amazon-{size}.png'
    with Image.open(path) as image:
        assert image.size==(size,size) and image.mode=='RGBA'
        assert all(image.getpixel(point)[3]==255 for point in [(0,0),(size-1,0),(0,size-1),(size-1,size-1)])
report={'structuralStatus':'PASS','screenshots':len(rows),'localeCounts':dict(sorted(counts.items())),'icons':[114,512],'editorialApproval':'NOT TESTED','physicalFireReview':'NOT TESTED','requirementsSource':'https://developer.amazon.com/docs/app-submission/add-store-listing-information'}
if all(row.get('execution_kind')=='physical-device' for row in rows):
    report['physicalFireReview']='Actual physical-device captures and scoped native test evidence verified; final human approval pending'
(root/'deliverables/store-assets/ASSET_VALIDATION.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
print(f'PASS: {len(rows)} screenshots / {len(counts)} locales, provenance, listing bounds and icon dimensions; editorial/physical approval pending')
