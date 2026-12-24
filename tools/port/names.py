"""Show a 6.1.4 class with its 6.1.7 (Windows) names, from Patchbay's own map pack.
usage: names.py CLASS [regex]   -> kind, 6.1.4 name+descriptor => 6.1.7 name+descriptor"""
import gzip,os,sys,re,collections
P=(os.environ.get('PATCHBAY') or os.environ['LOCALAPPDATA']+'/PatchbayLauncher/installs/BML-0.36.0-dev.17-windows')+'/maps/windows-6.1.7-map1/remap/windows-6.1.4__windows-6.1.7.tsv.gz'
def load():
    C={};M=collections.defaultdict(list);H=collections.defaultdict(list)
    for l in gzip.open(P,'rt',encoding='utf-8'):
        f=l.rstrip('\n').split('\t')
        if f[0]=='C': C[f[1]]=f[2]
        elif f[0] in 'MF': M[f[1]].append((f[0],f[2],f[3],f[4],f[5],f[6]))
        else: H[f[0]].append(f[1:])
    return C,M,H
if __name__=='__main__':
    C,M,H=load()
    for a in sys.argv[1:]:
        c,_,rx=a.partition(':')
        print('=====',c,'=>',C.get(c,'(same name / unmapped)'))
        for k,n,d,o,n2,d2 in M.get(c,[]):
            if not rx or re.search(rx,n+d): print(k,n,d,'=>',n2,d2,'' if o==C.get(c,c) else '@'+o)
