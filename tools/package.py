"""Package release artifacts without caches, dependencies, saves or personal configuration."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from hashlib import sha256
import shutil, json, struct
root=Path(__file__).resolve().parents[1]
dist=root/'dist'
dist.mkdir(exist_ok=True)
name='cisternworks-neoforge-1.21.1-1.0.0'
jar=root/'build/libs'/(name+'.jar')
with ZipFile(jar) as z:
    assert z.testzip() is None
    entries=set(z.namelist())
    assert 'META-INF/neoforge.mods.toml' in entries and 'TheMostGotedMCPlayer' in z.read('META-INF/neoforge.mods.toml').decode()
    assert 'dev/cisternworks/mixin/VillagerPose.class' in entries
    assert not any(n.endswith('Lab.class') or 'Showroom' in n or 'Natural.class' in n or n.endswith('.jar') or 'cisternworks_tests' in n or '/dimension/' in n for n in entries)
    assets='assets/cisternworks/'
    assert struct.unpack('>II',z.read('logo.png')[16:24])==(512,512)
    blocks=0
    for f in entries:
        if not f.endswith('.json'):continue
        obj=json.loads(z.read(f))
        if f.startswith(assets+'models/'):
            for tex in obj.get('textures',{}).values():
                if tex.startswith('cisternworks:'):assert assets+'textures/'+tex[13:]+'.png' in entries,(f,tex)
            par=obj.get('parent','')
            if par.startswith('cisternworks:'):assert assets+'models/'+par[13:]+'.json' in entries,(f,par)
        if f.startswith(assets+'blockstates/'):
            blocks+=1
            for val in obj['variants'].values():assert assets+'models/'+val['model'][13:]+'.json' in entries,(f,val)
            key=Path(f).stem
            if key!='sewage':
                assert assets+'models/item/'+key+'.json' in entries,key
                assert 'data/cisternworks/loot_table/blocks/'+key+'.json' in entries,key
    print('JAR integrity and resource references OK',blocks,'blockstates')
shutil.copy2(jar,dist/jar.name)
docs=['README.md','ASSETS.md','CURSEFORGE.md','CHANGELOG.md','DEPENDENCIES.md','LICENSE','VERIFICATION.md']
for doc in docs:shutil.copy2(root/doc,dist/doc)
shutil.copy2(root/'src/main/resources/logo.png',dist/'logo.png')
source=dist/(name+'-source.zip')
with ZipFile(source,'w',compression=ZIP_DEFLATED,compresslevel=9) as z:
    for doc in docs+['build.gradle','settings.gradle','gradle.properties','gradlew','gradlew.bat','.gitignore']:z.write(root/doc,'cisternworks/'+doc)
    for directory in ['src','gradle','tools']:
        for p in sorted((root/directory).rglob('*')):
            if not p.is_file() or '__pycache__' in p.parts:continue
            z.write(p,'cisternworks/'+p.relative_to(root).as_posix())
with ZipFile(source) as z:
    assert z.testzip() is None
    assert 'cisternworks/gradle/wrapper/gradle-wrapper.jar' in z.namelist()
    print(len(z.namelist()),'source entries')
items=[dist/jar.name,source,dist/'logo.png']
(dist/'SHA256SUMS.txt').write_text(''.join(sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n' for p in items))
with ZipFile(dist/(name+'-release.zip'),'w',compression=ZIP_DEFLATED,compresslevel=9) as z:
    for p in items+[dist/'SHA256SUMS.txt']+[dist/doc for doc in docs]:z.write(p,p.name)
    for p in sorted((dist/'screenshots').glob('*.png')):
        if p.name.startswith('sitting-'):continue
        z.write(p,'screenshots/'+p.name)
for p in sorted(dist.iterdir()):print(p.name,p.stat().st_size)
