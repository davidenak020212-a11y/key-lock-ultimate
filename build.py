"""Build for Fabric in the intermediary namespace, using JDK 21 and Tiny Remapper."""
import hashlib, json, os, subprocess, zipfile, shutil
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
os.chdir(Path(__file__).resolve().parent)
build=Path('build')
deps=build/'deps'
deps.mkdir(parents=True,exist_ok=True)
def run(*args):
    subprocess.run(args,check=True)
def fetch(entry):
    name,(url,digest)=entry
    file=deps/name
    if not file.exists() or hashlib.sha256(file.read_bytes()).hexdigest()!=digest:
        run('curl','-fsSL','--retry','3',url,'-o',file)
    if hashlib.sha256(file.read_bytes()).hexdigest()!=digest:
        raise ValueError('Checksum mismatch: '+name)
with ThreadPoolExecutor(5) as pool:
    list(pool.map(fetch,json.loads(Path('dependencies.json').read_text()).items()))
for m in ('inter','yarn'):
    with zipfile.ZipFile(deps/(m+'.jar')) as z:
        (build/m).write_bytes(z.read('mappings/mappings.tiny'))
def remap(src,dest,m,a,b,*cp):
    Path(dest).unlink(missing_ok=True)
    run('java','-Xmx2G','-jar',deps/'tr.jar',src,dest,build/m,a,b,*cp)
remap(deps/'mc.jar',build/'int.jar','inter','official','intermediary')
remap(build/'int.jar',build/'named.jar','yarn','intermediary','named')
import art
classes=build/'classes'
if classes.exists():shutil.rmtree(classes)
classes.mkdir()
run('javac','--release','21','-proc:none','-encoding','UTF-8','-cp','build/deps/*'+os.pathsep+'build/named.jar','-d',classes,*Path('src').rglob('*.java'))
run('jar','cf',build/'dev.jar','-C',classes,'.','-C','resources','.')
dest=build/'PrismLocks-1.0.0-fabric-1.21.11.jar'
remap(build/'dev.jar',dest,'yarn','named','intermediary',build/'named.jar')
with zipfile.ZipFile(dest) as jar:
    for name in jar.namelist():
        if name.endswith('.json'):json.loads(jar.read(name))
    for folder in ['assets/prism/items/','assets/prism/models/item/','data/prism/recipe/']:
        assert len([n for n in jar.namelist() if n.startswith(folder) and n.endswith('.json')])==22
print(dest,hashlib.sha256(dest.read_bytes()).hexdigest())
