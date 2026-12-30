mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; t(){ adb shell input tap $1 $2; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
mic(){ adb shell dumpsys audio | grep -E "session:.*pack:(t.l|$P)" | sed -E 's/.*client=([A-Z_]+).*pack:([a-z.]+).*silenced:([a-z]+).*/  mic \2 \1 silenciado=\3/' | sort -u; }
nivel(){ adb logcat -d | grep LADRAO | tail -6 | sed 's/.*pico/  ladrao pico/' | tr '\n' ' '; echo; adb logcat -c; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb logcat -c; (setsid nohup python3 .github/som.py > som.txt 2>&1 < /dev/null &); sleep 6; cat som.txt
h "ladrao sozinho"; adb shell am start -W -n t.l/.A; sleep 8; nivel; adb shell am force-stop t.l; sleep 2
adb shell settings put secure enabled_accessibility_services $P/$P.EscutaService; adb shell settings put secure accessibility_enabled 1; sleep 2
adb shell "am start -W -a android.intent.action.VIEW -n $P/.MainActivity -d 'https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/#roubo77'"; sleep 35; f 0-abre
t 539 2036; sleep 3; adb shell input text Ikaro; sleep 3; adb shell input keyevent 66; sleep 10; f 0-nome; t 539 2212; sleep 22; f 1-sala; h "na sala"; mic; tail -2 prism.txt; adb shell dumpsys accessibility | grep -i -m2 "escuta"
h "abre o ladrao"; adb shell am start -W -n t.l/.A; sleep 20; f 2-dividido; h "20s juntos"; mic; nivel; tail -3 prism.txt
t 1004 876; sleep 3; f 3-painel; t 540 1900; sleep 1; sleep 40; h "1min juntos"; mic; nivel; tail -3 prism.txt
adb shell input keyevent HOME; sleep 3; adb shell am force-stop t.l; sleep 8; h "ladrao fechou"; mic; tail -1 prism.txt
h "sem acessibilidade"; adb shell settings put secure enabled_accessibility_services '""'; sleep 6; adb shell am start -W -n t.l/.A; sleep 15; mic; nivel; tail -2 prism.txt; f 4-sem
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE" | tail
