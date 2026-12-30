mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
pg(){ adb forward tcp:9333 localabstract:webview_devtools_remote_$(adb shell pidof $P) >/dev/null; node .github/cdp.cjs "$1" $2; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell appops set $P PROJECT_MEDIA allow; adb shell settings put global hide_error_dialogs 1; adb logcat -G 8M; adb logcat -c; adb shell wm size 360x800; adb shell wm density 140; sleep 10
U=https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/
adb shell am start -W -n $P/.MainActivity; sleep 45; pg 'localStorage.vtNome="Ikaro";location.reload();1'; sleep 15
voz='navigator.mediaDevices.getUserMedia=async()=>{const a=window.__a=new AudioContext(),o=a.createOscillator(),g=a.createGain(),l=a.createOscillator(),lg=a.createGain(),d=a.createMediaStreamDestination();window.__g=[o,g,l,lg,d];await a.resume();o.type="sawtooth";o.frequency.value=300;l.type="square";l.frequency.value=1;g.gain.value=.15;lg.gain.value=.15;l.connect(lg).connect(g.gain);o.connect(g).connect(d);o.start();l.start();return d.stream};1'
info='({f:document.body.dataset.f,g:document.body.className,msg:document.querySelector("#msg").textContent,boca:dbg.boca?.v.open})'
cinfo='({W:innerWidth,H:innerHeight,dpr:devicePixelRatio,fps:dbg.fps,pr:dbg.pr,vis:document.visibilityState})'
puxa(){ x=$(adb shell "ls -t /sdcard/Movies/VTuber\ Mobile/ | head -1" | tr -d '\r'); echo "  ARQ $x"; adb pull "/sdcard/Movies/VTuber Mobile/$x" fotos/$1.mp4 | tail -1; ls -la fotos/$1.mp4; }
est='(async()=>{const c=dbg.boca?.cru,b=new Float32Array(1024);let m=0,z=0;for(let i=0;i<30&&c;i++){c.getFloatTimeDomainData(b);const p=Math.max(...b.map(Math.abs));m=Math.max(m,p);z+=p==0;await new Promise(r=>setTimeout(r,50))}return{tem:!!c,pico:m,zeros:z,ruido:dbg.ruido,semMic:!!dbg.semMic,mia:document.querySelector("#mia").textContent,err:document.querySelector("section[data-f=mic] .err").textContent,lista:Nativo.mics()}})()'
mic(){ adb shell dumpsys audio | grep -E "session:.*pack:(t.l|$P)" | sed -E 's/.*client=([A-Z_]+).*pack:([a-z.]+).*silenced:([a-z]+).*/  ARQ mic \2 \1 silenciado=\3/' | sort -u; }
h "1: automatico"; pg 'document.querySelector("main .abmic").click();1'; sleep 5; pg "$est"; mic; f 1-auto
h "2: celular"; pg '[...document.querySelectorAll("#mics button")][1].click();1'; sleep 5; pg "$est"; mic; f 2-cel
h "3: fecha"; pg 'document.querySelector("#micf").click();1'; sleep 3; mic; echo "  ARQ fechado"
h "4: grava com o mic do celular"; pg 'document.querySelector("main .abrest").click();document.querySelector("#grava").click();1'; sleep 8; adb shell am start -W -n t.l/.B >/dev/null; sleep 10; pg "$est"; mic; pg 'Nativo.parar();1'; sleep 12; puxa a; cp fotos/a.mp4 fotos/b.mp4
h "5: volta pro automatico"; adb shell am start -n $P/.MainActivity; sleep 4; pg 'document.querySelector("main .abmic").click();[...document.querySelectorAll("#mics button")][0].click();1'; sleep 5; pg "$est"; mic
h fim; adb logcat -d | grep -E "FATAL|E AndroidRuntime|GRAVA|MICRO|CONSOLE" | tail -30
