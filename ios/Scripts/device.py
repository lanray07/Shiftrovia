import json,subprocess,sys,re
family=sys.argv[1]
devices=json.loads(subprocess.check_output(['xcrun','simctl','list','devices','available','-j']))['devices']
def priority(item):
    runtime,d=item
    version=tuple(map(int,re.findall(r'\d+',runtime)))
    return (version,'Pro Max' in d['name'] or '13-inch' in d['name'],'Pro' in d['name'],d['name'])
runtime,device=max(((r,d) for r,ds in devices.items() if '.iOS-' in r for d in ds if d['name'].startswith(family)),key=priority)
print(runtime,device['name'],file=sys.stderr)
print(device['udid'])
