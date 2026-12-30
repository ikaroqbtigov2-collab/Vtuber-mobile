mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
pg(){ adb forward tcp:9333 localabstract:webview_devtools_remote_$(adb shell pidof $P) >/dev/null; node .github/cdp.cjs "$1" $2; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb shell appops set $P PROJECT_MEDIA allow; adb shell settings put global hide_error_dialogs 1; adb logcat -G 8M; adb logcat -c; sleep 10
U=https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/
adb shell am start -W -n $P/.MainActivity; sleep 45; pg 'localStorage.vtNome="Ikaro";location.reload();1'; sleep 15
voz='navigator.mediaDevices.getUserMedia=async()=>{const a=new AudioContext(),o=a.createOscillator(),g=a.createGain(),l=a.createOscillator(),lg=a.createGain(),d=a.createMediaStreamDestination();await a.resume();o.type="sawtooth";o.frequency.value=300;l.type="square";l.frequency.value=1;g.gain.value=.15;lg.gain.value=.15;l.connect(lg).connect(g.gain);o.connect(g).connect(d);o.start();l.start();return d.stream};1'
info='({f:document.body.dataset.f,g:document.body.className,msg:document.querySelector("#msg").textContent,boca:dbg.boca?.v.open})'
cinfo='({W:innerWidth,H:innerHeight,dpr:devicePixelRatio,fps:dbg.fps,pr:dbg.pr,vis:document.visibilityState})'
puxa(){ x=$(adb shell "ls -t /sdcard/Movies/VTuber\ Mobile/ | head -1" | tr -d '\r'); echo "  ARQ $x"; adb exec-out cat "'/sdcard/Movies/VTuber Mobile/$x'" > fotos/$1.mp4; ls -la fotos/$1.mp4; }
h "1: sozinho, em pe 720"; pg "$voz"; pg 'document.querySelector("main .abrest").click();1'; sleep 12; f 1-editor; pg 'document.querySelector("#grava").click();1'; sleep 6; pg "$info"; f 2-comecou; adb shell am start -W -n t.l/.B >/dev/null; sleep 9; pg "$info"; pg "$cinfo" cena; f 3-jogo
pg 'sala.cena(1);1'; sleep 7; pg 'sala.cena(0);1'; adb shell settings put system accelerometer_rotation 0; adb shell settings put system user_rotation 1; sleep 8; adb shell settings put system user_rotation 0; sleep 4
adb shell input tap 1040 860; sleep 3; f 4-bolinha; adb shell dumpsys activity services $P | grep -E "ServiceRecord|types=" | head; pg 'Nativo.parar();1'; sleep 9; pg "$info"; f 5-fim; puxa a; adb shell am force-stop t.l
h "2: na sala com amigo, deitado 1080"; adb shell "am start -W -a android.intent.action.VIEW -n $P/.MainActivity -d '${U}#estudio77'" >/dev/null; sleep 25; pg "$voz"; pg 'document.querySelector(".fl[data-f=entrar] .pri").click();1'; sleep 22; pg '[dbg.in,Object.values(dbg.ppl).map(q=>q.name)]'; tail -1 prism.txt
pg 'document.querySelector("#bar .abrest").click();document.querySelector(".fo[data-k=dei]").click();document.querySelector("#ghd").click();sala.cena(1);1'; sleep 10; f 6-deitado; pg 'document.querySelector("#grava").click();1'; sleep 6; adb shell am start -W -n t.l/.B >/dev/null; sleep 14; pg "$cinfo" cena; pg 'Nativo.parar();1'; sleep 9; pg "$info"; pg '[dbg.in,Object.values(dbg.ppl).map(q=>q.name)]'; puxa b
h fim; adb logcat -d | grep -E "FATAL|E AndroidRuntime|GRAVA|CONSOLE" | tail -30
