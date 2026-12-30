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
h "1: giro, cenas e painel"; pg "$voz"; pg '[...document.querySelectorAll(".bon")].find(b=>b.dataset.k=="bruma").click();document.querySelector("main .abrest").click();1'; sleep 6; pg 'document.querySelector("#ctxt").click();document.querySelector("#its").value="GAMEPLAY";document.querySelector("#its").oninput({target:{value:"GAMEPLAY"}});document.querySelector("#ipronto").click();document.querySelector("#grava").click();1'; sleep 5; adb shell am start -W -n t.l/.B >/dev/null; sleep 10; pg "$info"; pg "$cinfo" cena
f 2-invisivel; adb shell input tap 352 312; sleep 4; f 3-painel; adb shell dumpsys window | grep -c "TYPE_APPLICATION_OVERLAY\|ty=APPLICATION_OVERLAY"
adb shell input tap 100 700; sleep 5; f 4-fechou; adb shell input tap 352 312; sleep 3; adb shell input tap 165 453; sleep 4; f 5-cena2
adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 8; f 6-deitado; adb shell settings put system user_rotation 0; sleep 7; adb shell input tap 352 312; sleep 3; f 7-parar; adb shell input tap 165 497; for i in 1 2 3 4 5 6 7 8; do sleep 3; adb shell dumpsys activity services $P | grep -q GravaService || break; done; echo "  ARQ parou em ate $((i*3))s"; sleep 1; f 8-fim; puxa a; cp fotos/a.mp4 fotos/b.mp4
h fim; adb logcat -d | grep -E "FATAL|E AndroidRuntime|GRAVA|CONSOLE" | tail -30
