mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; t(){ adb shell input tap $1 $2; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
mic(){ adb shell dumpsys audio | grep -E "session:.*pack:(t.l|$P)" | sed -E 's/.*client=([A-Z_]+).*pack:([a-z.]+).*silenced:([a-z]+).*/  mic \2 \1 silenciado=\3/' | sort -u; }
nivel(){ for x in LADRAO RESERVA; do echo "  $x $(adb logcat -d | grep " $x *:" | tail -8 | sed 's/.*pico/pico/' | sort | uniq -c | tr '\n' ';')"; done; adb logcat -c; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb logcat -c; (setsid nohup python3 .github/som.py > som.txt 2>&1 < /dev/null &); sleep 6; cat som.txt
adb shell settings put global hide_error_dialogs 1; sleep 20
pg(){ adb forward tcp:9333 localabstract:webview_devtools_remote_$(adb shell pidof $P) >/dev/null; node .github/cdp.cjs "$1"; }
ve='(async()=>{let m=0,z=0;const b=new Float32Array(2048);for(let i=0;i<40;i++){dbg.boca.an.getFloatTimeDomainData(b);const p=Math.max(...b.map(Math.abs));m=Math.max(m,p);z+=p==0;await new Promise(r=>setTimeout(r,50))}return{pico:m,zeros:z+"/40",semMic:!!dbg.semMic,modo:dbg.modo,vp:document.querySelector("#vp").checked}})()'
a11y(){ adb shell settings put secure enabled_accessibility_services "$1"; adb shell settings put secure accessibility_enabled 1; sleep 3; }
adb shell "am start -W -a android.intent.action.VIEW -n $P/.MainActivity -d 'https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/#roubo77'"; sleep 60
t 539 2036; sleep 3; adb shell input text Ikaro; sleep 3; adb shell input keyevent 66; sleep 10; t 539 2212; sleep 22; f 1-sala
pg 'dbg.modo="prism";1'; h "na sala"; mic; pg "$ve"; tail -2 prism.txt
abre(){ adb shell am start -W -n t.l/.A --ei f $1 >/dev/null; sleep 12; adb logcat -c; sleep 12; mic; nivel; pg "$ve"; tail -1 prism.txt; f $2; adb shell am force-stop t.l; sleep 4; }
h "A: PRISM sem acessibilidade, opcao desligada"; a11y '""'; abre 5 A
h "B: PRISM com acessibilidade, opcao ligada"; a11y t.l/t.l.S; pg '{const e=document.querySelector("#vp");e.checked=true;e.onchange({target:e});1}'; abre 5 B
h "C: igual, PRISM com fonte MIC comum"; a11y t.l/t.l.S; abre 1 C
sleep 45; h "D: igual, PRISM com VOICE_COMMUNICATION"; a11y t.l/t.l.S; abre 7 D
h "fim: sozinho de novo"; pg "$ve"
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE" | tail
