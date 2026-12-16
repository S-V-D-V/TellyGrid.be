import sys, logging
logging.disable(logging.CRITICAL)
from loguru import logger; logger.remove()
from androguard.core.apk import APK
NS='{http://schemas.android.com/apk/res/android}'
for path in sys.argv[1:]:
    a=APK(path); m=a.get_android_manifest_xml()
    print(f"\n=== {path}: {a.get_package()} {a.get_androidversion_name()}")
    perms=[p for p in a.get_permissions() if 'tv' in p.lower() or 'EPG' in p]
    print("TV perms:", perms)
    for act in [e for t in ('activity','activity-alias') for e in m.iter(t)]:
        name=act.get(NS+'name')
        for f in act.iter('intent-filter'):
            acts=[x.get(NS+'name') for x in f.iter('action')]
            cats=[x.get(NS+'name').split('.')[-1] for x in f.iter('category')]
            if 'android.intent.action.VIEW' not in acts and 'LEANBACK_LAUNCHER' not in cats: continue
            data=[{k.replace(NS,''):v for k,v in d.attrib.items()} for d in f.iter('data')]
            print(f" {name} auto={f.get(NS+'autoVerify')} cats={cats} data={data}")
