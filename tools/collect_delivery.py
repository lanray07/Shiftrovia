"""Collect only real build artifacts and test evidence. Run after verification finishes."""
import csv, hashlib, json, shutil, subprocess, re, datetime, xml.etree.ElementTree as ET
from pathlib import Path

root = Path(__file__).resolve().parents[1]
out = root / "deliverables"
version=re.search(r'versionName\s*=\s*"([^"]+)"',(root/'app/build.gradle.kts').read_text(encoding='utf8')).group(1)
for variant in ('debug','release'):
    metadata=json.loads((root/f'app/build/outputs/apk/{variant}/output-metadata.json').read_text(encoding='utf8'))
    assert all(element['versionName']==version for element in metadata['elements']),f'Rebuild package version: {variant}'
# Refuse to relabel old packages as a fresh delivery after source edits.
main_inputs=list((root/'app/src/main').rglob('*'))+list((root/'core/src/main').rglob('*'))+[root/'app/build.gradle.kts',root/'core/build.gradle.kts']
main_time=max(path.stat().st_mtime for path in main_inputs if path.is_file())
for package in ['app/build/outputs/apk/debug/app-debug.apk','app/build/outputs/apk/release/app-release-unsigned.apk']:
    assert (root/package).stat().st_mtime>=main_time,f'Rebuild stale package: {package}'
test_time=max(path.stat().st_mtime for path in (root/'app/src/androidTest').rglob('*') if path.is_file())
assert (root/'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk').stat().st_mtime>=max(main_time,test_time),'Rebuild stale instrumentation APK'
def copy(source, destination):
    source = root / source; destination = out / destination
    if not source.exists(): return False
    destination.parent.mkdir(parents=True, exist_ok=True)
    if source.is_dir(): shutil.copytree(source, destination, dirs_exist_ok=True)
    else: shutil.copy2(source, destination)
    return True

copy("app/build/outputs/apk/debug/app-debug.apk", f"android/debug/Shiftrovia-{version}-debug.apk")
copy("app/build/outputs/apk/release/app-release-unsigned.apk", f"android/release/Shiftrovia-{version}-release-unsigned.apk")
copy("app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk", f"android/tests/Shiftrovia-{version}-androidTest.apk")
for name in ["screenreader-final-validation.log", "screenreader-render-screenshots.log", "screenreader-regressions.log", "screenreader-backend-tests.log", "accessibility-build.log", "accessibility-test-package.log", "accessibility-regressions.log", "accessibility-backend-tests.log", "localization-polish-build.log", "localization-polish-test-package.log", "localization-polish-regressions.log", "localization-polish-backend-tests.log", "localization-fix-build.log", "localization-test-package.log", "localization-regressions.log", "localization-backend-tests.log", "allowance-final-build.log", "allowance-backend-tests.log", "allowance-initial-build.log", "allowance-localization.log", "workload-native-package.log", "workload-backend-tests.log", "workload-final-build.log", "workload-core.log", "workload-compile.log", "workload-localization.log", "verification-build.log", "final-build.log", "final-package.log", "salary-final-build.log", "salary-build.log", "localization-salary.log", "core-tests-verified.log", "backend-tests.log", "localization-final.log", "emulator-final-attempt.log", "emulator.log"]:
    copy(name, "android/build-logs/" + name)
copy("app/build/reports/lint-results-debug.html", "reports/lint-results-debug.html")
copy("app/build/reports/lint-results-debug.xml", "reports/lint-results-debug.xml")
copy("core/build/reports/tests/test", "payroll-validation/core-test-report")
copy("app/build/reports/tests/testDebugUnitTest", "payroll-validation/snapshot-test-report")

suites = []
for pattern in ["core/build/test-results/test/TEST-*.xml", "app/build/test-results/testDebugUnitTest/TEST-*.xml"]:
    for path in sorted(root.glob(pattern)):
        suite = ET.parse(path).getroot()
        suites.append({"name": suite.attrib["name"], "tests": int(suite.attrib["tests"]), "failures": int(suite.attrib["failures"]),
                       "errors": int(suite.attrib["errors"]), "skipped": int(suite.attrib["skipped"]), "timestamp": suite.attrib["timestamp"],
                       "cases": [{"name": case.attrib["name"], "status": "FAIL" if case.find("failure") is not None or case.find("error") is not None else "NOT TESTED" if case.find("skipped") is not None else "PASS"} for case in suite.findall("testcase")]})
        copy(path.relative_to(root), "payroll-validation/junit/" + path.name)
validation = out / "payroll-validation"; validation.mkdir(parents=True, exist_ok=True)
(validation / "test-results.json").write_text(json.dumps(suites, indent=2), encoding="utf-8")
report = ["# Calculation and snapshot test evidence", "", "Only executed JVM JUnit results are listed here. Executed native instrumentation and screenshots are recorded separately under native-validation and the release-readiness report.", ""]
for suite in suites:
    report += [f'## {suite["name"]}', "", f'Tests: {suite["tests"]}; failures: {suite["failures"]}; errors: {suite["errors"]}; skipped: {suite["skipped"]}.', "", "| Test | Status |", "|---|---|"]
    report += [f'| {case["name"]} | {case["status"]} |' for case in suite["cases"]]
    report += [""]
(validation / "CALCULATION_TESTS.md").write_text("\n".join(report), encoding="utf-8")
commit=subprocess.check_output(['git','-c',f'safe.directory={root.as_posix()}','log','-1','--format=%H','--','app','core','backend','.github','gradle','gradlew','gradlew.bat','*.gradle.kts','gradle.properties'],cwd=root,text=True).strip()
provenance={'appVersion':version,'sourceCommit':commit,'collectedAtUtc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'jvmTests':sum(s['tests'] for s in suites),'jvmFailures':sum(s['failures']+s['errors'] for s in suites),'releaseSigning':'unsigned; no publisher signing or submission','nativeEvidence':'See native-validation and store screenshot manifest for separately executed run/source provenance.'}
native=out/'native-validation'/commit[:7]/'EVIDENCE.json'
if native.exists():
    executed=json.loads(native.read_text(encoding='utf8'))
    assert executed['sourceCommit']==commit
    provenance.update(nativeTests=executed['tests'],nativeFailures=executed['failures'],nativeSkipped=executed.get('skipped',0),nativePassed=executed['tests']-executed['failures']-executed.get('errors',0)-executed.get('skipped',0),nativeRun=executed['workflowRun'])
    provenance.update(nativeExecutionId=executed.get('executionId',executed['workflowRun']),nativeExecutionKind=executed.get('executionKind','GitHub Actions'))
(out/'android/BUILD_PROVENANCE.json').write_text(json.dumps(provenance,indent=2),encoding='utf8')

paths = sorted(p for p in out.rglob("*") if p.is_file() and p.name != "DELIVERABLES_MANIFEST.csv")
with (out / "DELIVERABLES_MANIFEST.csv").open("w", encoding="utf-8", newline="") as stream:
    writer = csv.writer(stream); writer.writerow(["path", "bytes", "sha256"])
    for path in paths:
        writer.writerow([path.relative_to(out).as_posix(), path.stat().st_size, hashlib.sha256(path.read_bytes()).hexdigest()])
print(json.dumps({"tests": sum(s["tests"] for s in suites), "failures": sum(s["failures"]+s["errors"] for s in suites), "manifest_files": len(paths)}))
