"""Run only under codex-minecraft on the development host."""
import os, sys, tempfile, shutil, subprocess, time, signal, pathlib
from pathlib import Path
root = Path(__file__).resolve().parent.parent
mode = sys.argv[1]
assert mode in ('gametest', 'client')
evidence = root/'local'/('run-'+mode+'-'+str(time.time_ns()))
evidence.mkdir(parents=True)
lab = Path(tempfile.mkdtemp(prefix='bbmachines-')).resolve()
print('Laboratório', lab, 'Evidência', evidence, flush=True)
def interrupt(*_):
    raise KeyboardInterrupt()
def busy():
    for process in Path('/proc').glob('[0-9]*'):
        if process.name == str(os.getpid()):
            continue
        try:
            for link in (process/'cwd', *(process/'fd').iterdir()):
                try:
                    if Path(os.readlink(link)).is_relative_to(lab):
                        return True
                except OSError:
                    pass
        except OSError:
            pass
    return False
signal.signal(signal.SIGTERM, interrupt)
def prepare():
    import json, zipfile
    subprocess.run(['./gradlew','--offline','--no-daemon','-PqaDir='+str(lab),'remapJar'],cwd=root,check=True)
    mods=lab/'mods'
    mods.mkdir()
    pack=Path(os.environ['BBM_MODS'])
    for name in ['fabric-api-0.', 'fabric-language-kotlin-', 'Cobblemon-fabric-', 'ftb-teams-', 'ftb-chunks-', 'ftb-library-', 'architectury-']:
        target, = pack.glob(name+'*.jar')
        shutil.copy2(target,mods)
    jar, = lab.glob('*-qa.jar')
    shutil.copy2(jar,mods)
    cache=Path.home()/'.gradle/caches'
    api=cache/'modules-2/files-2.1/net.fabricmc.fabric-api/fabric-gametest-api-v1/2.0.6+6fc22b9919'
    shutil.copy2(next(api.glob('*/*9919.jar')),mods)
    install=Path(os.environ.get('BBM_INSTALL',Path.home()/'Documents/curseforge/minecraft/Install'))
    profile='fabric-loader-0.20.1-1.21.1'
    cp=[]
    for lib in json.loads((install/'versions'/profile/(profile+'.json')).read_text())['libraries']:
        group,artifact,version,*cl=lib['name'].split(':')
        cp.append(install/'libraries'/group.replace('.','/')/artifact/version/('-'.join([artifact,version,*cl])+'.jar'))
    args=['java','-Xmx5G','-XX:ActiveProcessorCount=4','-Duser.home='+str(lab)]
    if mode=='gametest':
        with zipfile.ZipFile(cache/'fabric-loom/1.21.1/minecraft-server.jar') as z:
            for path in z.namelist():
                if path.endswith('.jar') and path.startswith(('META-INF/versions/','META-INF/libraries/')):
                    cp.append(Path(z.extract(path,lab)))
        args += ['-Dfabric-api.gametest','-Dfabric-api.gametest.report-file='+str(lab/'report.xml'),
                 '-cp',os.pathsep.join(map(str,cp)),'net.fabricmc.loader.impl.launch.knot.KnotServer','nogui']
        return args
    profile=json.loads((install/'versions/1.21.1/1.21.1.json').read_text())
    for lib in profile['libraries']:
        if 'rules' in lib and 'linux' not in lib['name']:
            continue
        path=install/'libraries'/lib['downloads']['artifact']['path']
        if path.is_file():cp.append(path)
    cp.append(install/'versions/1.21.1/1.21.1.jar')
    (lab/'options.txt').write_text('version:3955\nlang:pt_br\nrenderDistance:5\nsimulationDistance:5\nmaxFps:40\nguiScale:3\nshowAutosaveIndicator:false\nrenderClouds:false\nattackIndicator:0\nenableVsync:false\ntutorialStep:none\nonboardAccessibility:false\nskipMultiplayerWarning:true\n')
    return ['xvfb-run','-a','-s','-screen 0 1600x1000x24',*args,'-Dbbm.qa=true','-cp',os.pathsep.join(map(str,cp)),'net.fabricmc.loader.impl.launch.knot.KnotClient',
        '--gameDir',str(lab),'--assetsDir',str(install/'assets'),'--assetIndex','17','--version','1.21.1',
        '--username','FabricaQA','--accessToken','0','--userType','legacy','--width','1440','--height','900']
try:
    cmd=prepare()
    for boot in range(2 if mode=="client" else 1):
        with subprocess.Popen(cmd,cwd=lab,start_new_session=True) as child:
            try:
                status=child.wait(timeout=320 if mode=="client" else 450)
            finally:
                if child.poll() is None:
                    os.killpg(child.pid, signal.SIGTERM)
                    child.wait(timeout=30)
        if status or mode=="client" and not (lab/"first.ok").is_file():break
    if mode=='gametest' and (lab/'report.xml').is_file():
        import xml.etree.ElementTree as ET
        tests=ET.parse(lab/'report.xml').findall('.//testcase')
        if not tests or any(t.find('failure') is not None or t.find('error') is not None for t in tests):
            status=status or 1
    if mode=='gametest' and not (lab/'report.xml').is_file():
        print('Relatório de GameTest ausente')
        status=status or 1
    if mode=="client" and not (lab/"qa.ok").is_file():
        status=status or 1
    sys.exit(status)
finally:
    for sub in ['logs','crash-reports','screenshots','report.xml','RECEITAS.md']:
        src = lab/sub
        if src.is_symlink():
            continue
        if src.is_dir():
            shutil.copytree(src,evidence/sub,symlinks=True)
        elif src.is_file():
            shutil.copy2(src,evidence/sub)
    if lab.name.startswith('bbmachines-') and not lab.is_symlink() and not busy() and not any(os.path.ismount(p) for p,_,_ in os.walk(lab)):
        shutil.rmtree(lab)
    else:
        print('Preservado para verificar ocupação:',lab)
