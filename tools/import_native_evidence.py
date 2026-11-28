"""Validate a downloaded CI artifact before importing native test evidence."""
import argparse
import hashlib
import json
import shutil
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--archive', required=True)
parser.add_argument('--sha256', required=True)
parser.add_argument('--commit', required=True)
parser.add_argument('--run', required=True, type=int)
parser.add_argument('--tests', required=True, type=int, help='Exact expected executed native test count')
args = parser.parse_args()
archive = Path(args.archive)
assert hashlib.sha256(archive.read_bytes()).hexdigest() == args.sha256
destination = (root / 'deliverables/native-validation' / args.commit[:7]).resolve()
assert destination.parent == (root / 'deliverables/native-validation').resolve()
destination.mkdir(parents=True, exist_ok=True)
renamed = {}
with zipfile.ZipFile(archive) as bundle:
    for member in bundle.infolist():
        target = (destination / member.filename).resolve()
        assert target.is_relative_to(destination), member.filename
    for member in bundle.infolist():
        target = (destination / member.filename).resolve()
        if len(str(target)) >= 240:
            target = target.with_name(target.stem[:40] + '-' + hashlib.sha256(member.filename.encode()).hexdigest()[:12] + target.suffix)
            renamed[member.filename] = target.relative_to(destination).as_posix()
        if member.is_dir():
            target.mkdir(parents=True, exist_ok=True)
        else:
            target.parent.mkdir(parents=True, exist_ok=True)
            with bundle.open(member) as source, target.open('wb') as output:
                shutil.copyfileobj(source, output)
suites = list(destination.rglob('TEST-*.xml'))
assert len(suites) == 1, suites
suite = ET.parse(suites[0]).getroot()
counts = {key: int(suite.attrib[key]) for key in ('tests', 'failures', 'errors', 'skipped')}
assert args.tests>0
assert counts == {'tests': args.tests, 'failures': 0, 'errors': 0, 'skipped': 0}, counts
shutil.copy2(suites[0], destination / 'native-results.xml')
evidence = {'sourceCommit': args.commit, 'workflowRun': args.run, **counts,
            'artifactSha256': args.sha256,
            'windowsShortenedPaths': renamed,
            'platform': 'API 30 x86_64 KVM; 1920x1200 density240; not physical Fire'}
(destination / 'EVIDENCE.json').write_text(json.dumps(evidence, indent=2), encoding='utf8')
print(json.dumps(evidence))
