import hashlib
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

import run_billing_sandbox as sandbox


class Device:
    def __init__(self):
        self.serial='original-fire';self.mode='debug';self.mapping=True
        self.installed={sandbox.PACKAGE,sandbox.PACKAGE+'.test','com.unrelated.app'}
        self.fixture=b'original fixture';self.calls=[];self.fail_push=False
    def __call__(self,*args,check=True):
        self.calls.append(args);out=''
        if args==('get-state',):out='device'
        elif args==('get-serialno',):out=self.serial
        elif args[:3]==('shell','pm','path'):
            if args[3]=='com.shiftrovia.app':out='package:/data/app/main/base.apk'
            elif args[3] in self.installed:out='package:/data/app/isolated/base.apk'
        elif args[:2]==('shell','sha256sum'):out='a'*64+'  '+args[2]
        elif args[0]=='uninstall':self.installed.discard(args[1])
        elif args==('reverse','--remove','tcp:8443'):self.mapping=False
        elif args==('reverse','--list'):out='tcp:8443 tcp:8443' if self.mapping else ''
        elif args[0]=='push':
            if self.fail_push:raise OSError('Device disconnected during fixture restoration')
            self.fixture=Path(args[1]).read_bytes()
        elif args[0]=='pull':Path(args[2]).write_bytes(self.fixture)
        elif args[:3]==('shell','setprop','debug.amazon.sandboxmode'):self.mode='' if args[3]=="''" else args[3]
        elif args==('shell','getprop','debug.amazon.sandboxmode'):out=self.mode
        else:raise AssertionError('Unexpected device operation '+str(args))
        return subprocess.CompletedProcess(args,0,out,'')


class SandboxRecoveryTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup)
        self.local=Path(self.temp.name);self.device=Device()
        original=self.local/'run-original-amazon.sdktester.json';original.write_bytes(b'original fixture')
        snapshot={'package':sandbox.PACKAGE,'serial':'original-fire','originalMode':'','fixtureExisted':True,
                  'fixtureSha256':hashlib.sha256(original.read_bytes()).hexdigest(),'mainSha256':'a'*64}
        (self.local/'active-run.json').write_text(json.dumps(snapshot))
        (self.local/'restoration.json').write_text(json.dumps({'restorationPending':True}))
    def recover(self):
        with patch.object(sandbox,'LOCAL',self.local),patch.object(sandbox,'adb',self.device):
            sandbox.restore_pending_sandbox()
    def test_wrong_device_refuses_mutation(self):
        self.device.serial='another-device'
        with self.assertRaisesRegex(AssertionError,'differs'):self.recover()
        self.assertEqual([('get-state',),('get-serialno',)],self.device.calls)
        self.assertTrue((self.local/'active-run.json').exists())
    def test_changed_backup_refuses_mutation(self):
        (self.local/'run-original-amazon.sdktester.json').write_bytes(b'changed fixture')
        with self.assertRaisesRegex(AssertionError,'backup changed'):self.recover()
        self.assertFalse(any(c[0] in ('uninstall','push','reverse') for c in self.device.calls))
        self.assertTrue((self.local/'active-run.json').exists())
    def test_success_restores_shared_state_and_keeps_unrelated_app(self):
        self.device.fixture=b'temporary merged fixture'
        self.recover()
        self.assertEqual({'com.unrelated.app'},self.device.installed)
        self.assertEqual(b'original fixture',self.device.fixture)
        self.assertEqual('',self.device.mode);self.assertFalse(self.device.mapping)
        self.assertFalse((self.local/'active-run.json').exists())
        self.assertTrue(json.loads((self.local/'restoration.json').read_text())['isolatedSandboxRemoved'])
    def test_disconnect_preserves_journal_and_pending_status(self):
        self.device.fail_push=True
        with self.assertRaisesRegex(OSError,'disconnected'):self.recover()
        self.assertTrue((self.local/'active-run.json').exists())
        self.assertEqual({'restorationPending':True},json.loads((self.local/'restoration.json').read_text()))
        self.assertIn('com.unrelated.app',self.device.installed)


if __name__=='__main__':unittest.main()
