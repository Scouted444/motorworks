import zipfile,json,os,re,collections
meta=json.load(open('meta.json'));out={}
def scan(z,o):
    for n in z.namelist():
        m=re.match(r'assets/([^/]+)/blockstates/(.+)\.json$',n)
        if m: o['blocks'].append(m[1]+':'+m[2]); continue
        m=re.match(r'data/([^/]+)/tags/(blocks?|items?|fluids?|entity_types?)/(.+)\.json$',n)
        if m:
            k=m[2].rstrip('s')+' '+m[1]+':'+m[3]
            try: 
                v=json.loads(z.read(n).decode('utf8','ignore'),strict=False).get('values',[])
                o['tags'].setdefault(k,[]).extend([x if isinstance(x,str) else x.get('id','') for x in v])
            except Exception: pass
for slug,m in meta.items():
    p='jars/'+slug+'.jar'
    if not os.path.exists(p): continue
    o=dict(blocks=[],tags={},ids=[],entry=[],jij=[],bes=0)
    try:
        z=zipfile.ZipFile(p)
        f=json.loads(z.read('fabric.mod.json').decode('utf8','ignore'),strict=False)
        o['ids'].append(f['id']); o['ids']+=f.get('provides',[]); o['entry']=list(f.get('entrypoints',{}).keys()); o['jij']=[j['file'].split('/')[-1] for j in f.get('jars',[])]
        o['deps']=list(f.get('depends',{}).keys()); o['env']=f.get('environment','*'); o['name']=f.get('name'); o['breaks']=f.get('breaks',{})
        scan(z,o)
        for n in z.namelist():
            if n.startswith('assets/') and n.endswith('lang/en_us.json'):
                try: L=json.loads(z.read(n).decode('utf8','ignore'),strict=False)
                except Exception: continue
                o.setdefault('lang',{}).update({k:v for k,v in L.items() if isinstance(v,str) and re.match(r'(block|fluid|item)\.',k)})
    except Exception as e: o['err']=str(e)[:80]
    out[slug]=o
json.dump(out,open('scan.json','w'))
print(len(out),sum(len(o['blocks']) for o in out.values()),'blocks',sum(1 for o in out.values() if o['blocks']),'mods with blocks', [ (s,o['err']) for s,o in out.items() if 'err' in o][:10])
