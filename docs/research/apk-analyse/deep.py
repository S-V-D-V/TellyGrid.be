import sys, re, logging
logging.disable(logging.CRITICAL)
from loguru import logger; logger.remove()
from androguard.core.apk import APK
from androguard.core.dex import DEX
NS='{http://schemas.android.com/apk/res/android}'
path, pat = sys.argv[1], sys.argv[2]
a=APK(path); m=a.get_android_manifest_xml(); res=a.get_android_resources()
def resolve(v):
    if v and v.startswith('@'):
        try: return res.get_resolved_res_configs(int(v[1:],16))[0][1]
        except Exception as e: return v
    return v
for act in [e for t in ('activity','activity-alias') for e in m.iter(t)]:
    for f in act.iter('intent-filter'):
        if not any(x.get(NS+'name')=='android.intent.action.VIEW' for x in f.iter('action')): continue
        data=[{k.replace(NS,''):resolve(v) for k,v in d.attrib.items()} for d in f.iter('data')]
        print(act.get(NS+'name'), data)
rx=re.compile(pat)
seen=set()
for dex in a.get_all_dex():
    for s in DEX(dex).get_strings():
        s=str(s)
        if rx.search(s) and s not in seen and len(s)<200: seen.add(s)
print("STRINGS:"); [print("  ",s) for s in sorted(seen)[:80]]
