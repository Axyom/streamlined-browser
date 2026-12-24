"""mod.json + hooks.json -> finished mod.json, by the rules in Patchbay's docs/sdk/building.md."""
import json,re,sys
src,hooks,out=sys.argv[1:]
m=json.load(open(src,encoding='utf-8')); h=json.load(open(hooks,encoding='utf-8'))
T={}
def tid(o):
    for k,v in T.items():
        if v==o: return k
    base=o['class'] if o['kind']=='class' else o['owner']+'.'+o['name']
    base=re.sub(r'[^A-Za-z0-9_.-]','',base.replace('/','.').replace('$','_')); n=base; i=2
    while n in T: n=f'{base}-{i}'; i+=1
    T[n]=o; return n
H=[]
for k in h['hooks']:
    e={'id':k['id'],'target':tid(k['target']),'transform':k['transform']}
    if 'returns' in k: e['returns']=k['returns']
    if 'method_from' in k: e['method']={'from_target':tid(k['method_from'])}; e['body']={'template':k['body']}
    if 'match' in k:
        a=k['match']; e['match']={'opcode':a['opcode']}
        if 'target' in a: e['match']['target']=tid(a['target'])
        else: e['match'].update({x:a[x] for x in('owner','name','descriptor')})
        e['match']['occurrence']=a['occurrence']
    e['bridge']=k['bridge']; H.append(e)
opens=sorted(tid(a) for a in h.get('access',[]))
assert not h.get('fields')
r={'manifest_version':m['manifest_version'],'mod':m['mod'],'built_against':m['built_against']}
if h['hook_classes']: r['helper']={'jar':'helper.jar','class':h['hook_classes'][0]}
r['targets']=T; r['hooks']=H
if opens: r['opens']=opens
for k,v in m.items(): r.setdefault(k,v)
json.dump(r,open(out,'w',encoding='utf-8',newline='\n'),indent=2,ensure_ascii=False)
