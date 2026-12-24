"""Port Simple Browser's source from Bitwig 6.1.10 (macOS) names to 6.1.7 (Windows) names.
Classes: each import's "(6.1.4: X)" comment, then Patchbay's own 6.1.4 -> 6.1.7 map.
Members: one table (each checked against the 6.1.7 jar by type and position; javac checks them again).
usage: port.py ORIGINAL_CHECKOUT NEW_FOLDER"""
import re,sys,shutil,pathlib,json
sys.path.insert(0,str(pathlib.Path(__file__).parent)); import names
C,M,H=names.load()
src,out=map(pathlib.Path,sys.argv[1:3])   # the original's checkout, and a NEW folder for the result
if out.exists(): sys.exit(f'{out} already exists')
shutil.copytree(src,out,ignore=shutil.ignore_patterns('.git'))
members=dict(sxw='beI',PDZ='Gef',oUy='sCA',upb='MgQ',FUU='BBg',cyM='unz',gs='IvP',oWP='neH',t3='Anf',vKZ='sSO',
 GKD='Bqd',sPF='Ml2',Skw='SQL',DDn='BZt',vN='rtK',COd='cBV',Gcw='OCx',OD1='Lna',LCC='fxI',gLb='mWG',Dmn='ZRB',Jib='jTs',
 Ac='gNZ',byo='ymo',Nr='scr',KvU='Bqk',dKC='wLf',hHo='Heb',xIQ='fpX',tUk='cCV',cGX='yAy',Qm2='Q1',
 H_='I_',mL_='mM_',nj_='nk_',jl_='jm_',kI_='kJ_',ju_='jv_',jC_='jD_',ke_='kf_',ja_='jb_',jb_='jc_',ji_='jj_',
 gou='LYs',cAX='PJ3',o1j='BCC',VWV='byf',Cwy='unz_ICON',idn='kwH')
# keys, by name in eqt's static initialiser
keys=dict(kyO='zFd',ANt='zjL',kl='TaR',sxy='yX3',cyM='unz',MsL='Ktd',XUJ='zVC',CKY='vYz',bli='EQo',ibR='qzt',Kha='ERa',rWO='jOe',
 vK='u2C',zYy='Hsd',idn='kwH',nQn='Hqm',G3A='y3f',KoX='JTf',KBl='nhI',i3E='XUO',QOQ='fmw',gs='IvP',oWP='neH')
files=[out/'src/com/softsystems/simplebrowser'/f for f in('BrowserWidget.java','BrowserView.java','SearchHooks.java','Tick.java')]
classes={'BVh':'NVD','rp2':'lIU'}; pk={}
for f in files:
    for m in re.finditer(r'^import ((?:bitwig\.obf|com\.bitwig[\w.]*))\.(\w+);.*?6\.1\.4: (\w+)\)',f.read_text('utf-8'),re.M):
        pkg,new,old=m.groups()
        full=old if pkg=='bitwig.obf' else pkg.replace('.','/')+'/'+old
        classes[new]=C[full].split('/')[-1]; pk[new]=pkg
del classes['s2o']   # two different classes are called iiG in 6.1.7: the theme is written in full
ident=re.compile(r'\b[A-Za-z_]\w*\b')
for f in files:
    s=f.read_text('utf-8')
    s=re.sub(r'\beqI\.(\w+)',lambda m:'\x01'+keys[m[1]],s)
    s=re.sub(r'^import com\.bitwig\.flt\.widget\.theme\.s2o;.*\n','',s,flags=re.M)
    s=s.replace('theme.sxy().VWV()','theme.yX3().byf()').replace('event.i().sxw()','event.iFu().beI()').replace('dialog.ibR','\x02')
    s=s.replace('dvk.ibR()','dvk.qzt()')
    s=s.replace('instanceof s2o theme','instanceof com.bitwig.flt.widget.theme.iiG theme')
    s=re.sub(r'\(6\.1\.4: [^)]*\)+',lambda m:m[0] if False else '\x03'+m[0]+'\x04',s)
    parts=re.split(r'(\x03.*?\x04|"(?:\\.|[^"\\\n])*")',s)
    def sub(m):
        w=m[0]
        before=m.string[max(0,m.start()-1):m.start()]
        if before=='.' or m.string[m.end():m.end()+1]=='(' :
            if w in members: return members[w]
        return classes.get(w,members.get(w,w) if w in members and len(w)>2 and w not in classes else w)
    for i,p in enumerate(parts):
        if p and p[0] not in '\x03"': parts[i]=ident.sub(sub,p)
        elif p.startswith('"') and p in('"cGX"','"ji_"'): parts[i]={'"cGX"':'"yAy"','"ji_"':'"jj_"'}[p]
    s=''.join(parts).replace('\x03','').replace('\x04','').replace('\x01',C['eoU']+'.')
    s=re.sub(r'\bimport bitwig\.obf\.eqI;',f"import bitwig.obf.{C['eoU']};",s)
    s=s.replace('unz_ICON','wGt')
    s=s.replace('Show in Finder','Show in Explorer').replace("macOS 6.1.10's","Windows 6.1.7's").replace('6.1.10 {@code','6.1.7 {@code')
    f.write_text(s,'utf-8')
w=files[0]; s=w.read_text('utf-8')   # fix: Bitwig's browser icons are opaque tiles, so tinting them draws plain squares
def once(a,b):
    global s
    assert s.count(a)==1,a
    s=s.replace(a,b)
once('if (path != null) icon(g, path, x, top, size, colour != null ? colour : selected ? k.selectedText : k.dim);',
     'if (path != null) icon(g, path, x, top, size, colour != null || path.startsWith("browser/") ? colour : k.dim); // no chosen colour: a browser icon\'s own')
once('g.sCA(colour); // Bitwig\'s icons draw in the surface\'s colour\n        image.beI(g, x + (size - image.unz()) / 2, y + (size - image.BBg()) / 2); // unz(), BBg(): its width and height',
     'double left = x + (size - image.unz()) / 2, top = y + (size - image.BBg()) / 2; // unz(), BBg(): its width and height\n        if (colour == null) {\n            image.Gef(g, left, top); // the icon as Bitwig drew it\n            return;\n        }\n        g.sCA(colour); // a silhouette in the surface\'s colour\n        image.beI(g, left, top);')
w.write_text(s,'utf-8')
fo=out/'src/com/softsystems/simplebrowser/model/Folders.java'
s=fo.read_text('utf-8').replace('f.isDirectory() && !f.getName().startsWith(".")','f.isDirectory() && !f.isHidden() && !f.getName().startsWith(".")')
fo.write_text(s,'utf-8')
j=json.loads((out/'mod.json').read_text('utf-8'))
j['mod']['version']='0.1.0-dev.10-win.1'
j['built_against']={'bitwig_version':'6.1.7','platform':'windows','architecture':'x64'}
(out/'mod.json').write_text(json.dumps(j,indent=2)+'\n','utf-8')
print({k:v for k,v in classes.items()})
r=out/'README.md'; s=r.read_text('utf-8')
for a,b in [('Show in Finder','Show in Explorer'),('dragged from Finder','dragged from Explorer'),('Cmd+','Ctrl+'),
 ('**Status: stage 1, step 3d (0.1.0-dev.10).**','**Unofficial Windows port of 0.1.0-dev.10 (0.1.0-dev.10-win.1).** Original by [drowld](https://github.com/drowld/simple-browser).'),
 ('Built against Bitwig 6.1.10 (macOS). It runs on that version only, for now.','Built against Bitwig 6.1.7 (Windows, x64).')]:
    assert a in s,a; s=s.replace(a,b)
i=s.index('## Install and update'); j=s.index('## Licence')
s=s[:i]+'''## Install

In Patchbay, open **Mods › Add Mod…** and pick the ZIP. Restart Bitwig from Patchbay, then choose **Settings › Mods › Browser › Browser view: Simple Browser**.

## Changes from the original

- Bitwig's internal names translated from 6.1.10 (macOS) to 6.1.7 (Windows).
- Browser icons draw in Bitwig's own colours; tinted, they came out as plain squares.
- Hidden Windows folders are left out of Places. "Finder" is "Explorer", Cmd is Ctrl.

'''+s[j:]
r.write_text(s,'utf-8')
for f in files: f.write_text(f.read_text('utf-8').replace('Cmd','Ctrl'),'utf-8')
c=out/'src/com/softsystems/simplebrowser/LibraryCache.java'; s=c.read_text('utf-8')
a='if (category.shows.test(hit)) shown.add(hit);'; assert a in s   # the library adds every device and plug-in to each listing
c.write_text(s.replace(a,'if (category.kinds.contains(hit.kind()) && category.shows.test(hit)) shown.add(hit);'),'utf-8')
r.write_text(r.read_text('utf-8').replace("- Hidden Windows folders","- Plug-ins, Presets, Samples and Clips leave out the devices and plug-ins the library adds to every listing.\n- Hidden Windows folders"),'utf-8')
