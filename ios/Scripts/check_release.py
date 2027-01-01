from pathlib import Path
import plistlib,sys,json
from check_resources import ROOT, validate_resources

app = Path(sys.argv[1])
widget = app/'PlugIns/ShiftroviaWidgets.appex'
validate_resources(app)
sku = "shiftrovia_premium_lifetime"
store = json.loads((ROOT / "Configuration/Shiftrovia.storekit").read_text(encoding="utf8"))
product, = store["products"]
assert product["productID"] == sku and product["type"] == "NonConsumable"
assert product["displayPrice"] == "9.99" and store["settings"]["_storefront"] == "GBR"
assert not list(app.rglob('*.storekit')), 'Test store must stay out of Release'
for bundle, suffix in [(app,''),(widget,'.widgets')]:
    info = plistlib.loads((bundle/'Info.plist').read_bytes())
    assert info['CFBundleIdentifier'] == 'com.Shiftrovia.app'+suffix
    assert info['CFBundleShortVersionString'] == '1.0'
    assert info['DTPlatformName'] == 'iphoneos'
    assert set(info['UIDeviceFamily']) == {1,2}
    executable = (bundle/info['CFBundleExecutable']).read_bytes()
    assert b'-fictionalPayroll' not in executable
    privacy = plistlib.loads((bundle/'PrivacyInfo.xcprivacy').read_bytes())
    assert privacy['NSPrivacyTracking'] is False and not privacy['NSPrivacyCollectedDataTypes']
    assert any('1C8F.1' in api['NSPrivacyAccessedAPITypeReasons'] for api in privacy['NSPrivacyAccessedAPITypes'])
    print(info['CFBundleIdentifier'],info['CFBundleShortVersionString'],info['MinimumOSVersion'],len(executable))
    if not suffix:
        assert sku.encode() in executable, "Release app must reference the approved Premium ID"
        for key in ['FaceID','Camera','Microphone','SpeechRecognition','CalendarsFullAccess']:
            assert info['NS'+key+'UsageDescription'].strip()
        assert info['NSSupportsLiveActivities']
print('Unsigned iOS Release checks passed. No signing or upload.')
