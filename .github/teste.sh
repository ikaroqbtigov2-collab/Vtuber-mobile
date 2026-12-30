mkdir -p fotos; P=com.ikaro.vtubermobile
f(){ adb exec-out screencap -p > fotos/$1.png; }; t(){ adb shell input tap $1 $2; }; h(){ echo "== $(date -u +%H:%M:%S) $1"; }
mic(){ adb shell dumpsys audio | grep -E "session:.*pack:(t.l|$P)" | sed -E 's/.*client=([A-Z_]+).*pack:([a-z.]+).*silenced:([a-z]+).*/  mic \2 \1 silenciado=\3/' | sort -u; }
nivel(){ for x in LADRAO ESCUTA; do echo "  $x $(adb logcat -d | grep " $x *:" | tail -8 | sed 's/.*pico/pico/' | sort | uniq -c | tr '\n' ';')"; done; adb logcat -c; }
adb install -g app.apk; adb install -g ladrao.apk; adb shell appops set $P SYSTEM_ALERT_WINDOW allow; adb logcat -c; (setsid nohup python3 .github/som.py > som.txt 2>&1 < /dev/null &); sleep 6; cat som.txt
adb shell settings put global hide_error_dialogs 1; sleep 20; h "ladrao sozinho"; adb shell am start -W -n t.l/.A; sleep 8; nivel; adb shell am force-stop t.l; sleep 2
adb shell settings put secure enabled_accessibility_services $P/$P.EscutaService; adb shell settings put secure accessibility_enabled 1; sleep 2
adb shell setprop log.tag.ESCUTA DEBUG
adb shell "am start -W -a android.intent.action.VIEW -n $P/.MainActivity -d 'https://ikaroqbtigov2-collab.github.io/Vtuber-mobile/#roubo77'"; sleep 60; f 0-abre
t 539 2036; sleep 3; adb shell input text Ikaro; sleep 3; adb shell input keyevent 66; sleep 10; f 0-nome; t 539 2212; sleep 22; f 1-sala; h "na sala"; mic; tail -2 prism.txt; adb shell dumpsys accessibility | grep -i -m2 "escuta"
nivel
for c in "48000 1" "44100 2" "48000 2"; do set -- $c; h "juntos, app da live em $1 Hz x$2"; adb shell am start -W -n t.l/.A --ei t $1 --ei c $2 >/dev/null; sleep 5; adb logcat -c; sleep 14; mic; nivel; tail -1 prism.txt; adb shell am force-stop t.l; sleep 3; done
f 2-fim; h "sem acessibilidade"; adb shell settings put secure enabled_accessibility_services '""'; sleep 6; adb shell am start -W -n t.l/.A >/dev/null; sleep 5; adb logcat -c; sleep 10; mic; nivel; f 4-sem
adb logcat -d | grep -E "FATAL|E AndroidRuntime|CONSOLE" | tail
