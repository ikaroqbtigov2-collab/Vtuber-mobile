mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
pg(){ adb forward tcp:9333 localabstract:webview_devtools_remote_$(adb shell pidof $P) >/dev/null; node .github/cdp.cjs "$1" $2; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell settings put global hide_error_dialogs 1; adb logcat -G 8M; adb logcat -c; adb shell wm size 360x800; adb shell wm density 140; sleep 10
U=https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/
adb shell am start -W -n $P/.MainActivity; sleep 45; pg 'localStorage.vtNome="Ikaro";location.reload();1'; sleep 15
voz='navigator.mediaDevices.getUserMedia=async()=>{const a=window.__a=new AudioContext(),o=a.createOscillator(),g=a.createGain(),l=a.createOscillator(),lg=a.createGain(),d=a.createMediaStreamDestination();window.__g=[o,g,l,lg,d];await a.resume();o.type="sawtooth";o.frequency.value=300;l.type="square";l.frequency.value=1;g.gain.value=.15;lg.gain.value=.15;l.connect(lg).connect(g.gain);o.connect(g).connect(d);o.start();l.start();return d.stream};1'
info='({f:document.body.dataset.f,g:document.body.className,msg:document.querySelector("#msg").textContent,boca:dbg.boca?.v.open})'
cinfo='({W:innerWidth,H:innerHeight,dpr:devicePixelRatio,fps:dbg.fps,pr:dbg.pr,vis:document.visibilityState})'
puxa(){ x=$(adb shell "ls -t /sdcard/Movies/VTuber\ Mobile/ | head -1" | tr -d '\r'); echo "  ARQ $x"; adb pull "/sdcard/Movies/VTuber Mobile/$x" fotos/$1.mp4 | tail -1; ls -la fotos/$1.mp4; }
cat > ui.py <<'P'
import subprocess,re,sys,time
def dump():
    subprocess.run('adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml u.xml >/dev/null 2>&1',shell=True)
    try: x=open('u.xml').read()
    except Exception: return []
    return [(a.group(1) or '',a.group(2) or '',tuple(map(int,a.groups()[2:]))) for a in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"',x)]
for _ in range(8):
    L=dump()
    w=[b for t,d,b in L if t=='Wait']
    if w: subprocess.run(['adb','shell','input','tap',str((w[0][0]+w[0][2])//2),str((w[0][1]+w[0][3])//2)]);print('  ARQ fechou aviso');time.sleep(3);L=dump()
    for q in sys.argv[1:]:
        for t,d,b in L:
            if q.lower() in (t.lower(),d.lower()):
                x,y=(b[0]+b[2])//2,(b[1]+b[3])//2;print('  ARQ toca',q,x,y);subprocess.run(['adb','shell','input','tap',str(x),str(y)]);sys.exit()
    time.sleep(1)
print('  ARQ nao achei',sys.argv[1:],[t or d for t,d,_ in L if t or d][:25])
P
cat > jan.py <<'P'
import subprocess,re,sys
d=subprocess.run(['adb','shell','dumpsys','window','windows'],capture_output=True,text=True).stdout
L=[]
for w in d.split('Window #')[1:]:
    if 'com.ikaro.vtubermobile}' in w.split('\n')[0] and 'ty=APPLICATION_OVERLAY' in w:
        m=re.search(r'\bframe=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]',w)
        if m: a=list(map(int,m.groups()));L.append((a[2]-a[0],a[3]-a[1],a))
print('  ARQ janelas',[x[2] for x in L])
q=sys.argv[1]; S=[x for x in L if (15<x[0]<70 if q=='borda' else x[0]>150)]
if not S: print('  ARQ sem janela',q);sys.exit()
a=S[0][2];fx,fy=(.5,.5) if q=='borda' else (float(sys.argv[2]),float(sys.argv[3]))
subprocess.run(['adb','shell','input','tap',str(int(a[0]+(a[2]-a[0])*fx)),str(int(a[1]+(a[3]-a[1])*fy))])
P
adb shell am force-stop com.google.android.apps.nexuslauncher; sleep 20; python3 ui.py zzz | cut -c1-60
espera(){ for i in 1 2 3 4 5 6 7 8; do sleep 3; adb shell dumpsys activity services $P | grep -q GravaService || break; done; echo "  ARQ parou em ate $((i*3))s"; }
adb shell am start -n t.l/.B >/dev/null; sleep 4; adb shell am start -n $P/.MainActivity >/dev/null; sleep 5
h "1: um app so"; pg "$voz"; pg '[...document.querySelectorAll(".bon")].find(b=>b.dataset.k=="bruma").click();document.querySelector("main .abrest").click();1'; sleep 6; f 1-editor; pg 'document.querySelector("#grava").click();1'; sleep 4; f 1-dica; python3 ui.py Entendi; sleep 4; f 1-consent; python3 ui.py Next Start "Start now" Continue "Share one app"; sleep 6; f 2-escolhe; python3 ui.py Jogo; sleep 12; f 3-gravando; python3 jan.py borda; sleep 4; f 4-painel; python3 jan.py painel .5 .61; sleep 5; f 5-cena2; pg "$info"
pg '(()=>{const a=dbg.boca.an.context,o=window.__am=a.createOscillator(),g=a.createGain();g.gain.value=.2;o.frequency.value=500;o.connect(g).connect(a.destination);o.start();return a.state})()'; sleep 9; pg '__am.stop();1'; f 5-aberto; python3 jan.py painel .5 .757; espera; f 6-fim; puxa a
h "2: tela inteira"; adb shell am start -n $P/.MainActivity >/dev/null; sleep 5; pg 'sala.cena(0);document.querySelector("main .abrest").click();1'; sleep 5; pg 'document.querySelector("#grava").click();1'; sleep 4; python3 ui.py Entendi; sleep 4; python3 ui.py "A single app" "Single app" "Share one app"; sleep 3; python3 ui.py "Entire screen" "Share entire screen"; sleep 3; f 7-inteira; python3 ui.py Start "Start now" Next "Share screen"; sleep 2; adb shell am start -n t.l/.B >/dev/null; sleep 12; f 8-gravando; python3 jan.py borda; sleep 4; python3 jan.py painel .5 .757; espera; f 9-fim; puxa b
h fim; adb logcat -d | grep -E "FATAL|E AndroidRuntime|GRAVA|MICRO|CONSOLE" | tail -40
