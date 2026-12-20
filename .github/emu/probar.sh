#!/usr/bin/env bash
# Prueba en emulador: reglas de migración, instalación encima de la versión HTML, juego y pantallas.
# Deja capturas y un informe en capturas/apiNN/. Sale con error si algo importante falla.
set -u
API="$1"
OUT="capturas/api$API"
mkdir -p "$OUT"
PKG=com.donpinol.lecomathgame
INF="$OUT/informe.txt"
FALLO=0
log() { echo "$*" | tee -a "$INF"; }
cap() { adb exec-out screencap -p > "$OUT/$1.png"; }
abrir() { adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; }
volcar() { adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1; adb pull /sdcard/v.xml v.xml >/dev/null 2>&1; }
# centro del primer nodo cuyo texto o descripción contiene $1 (sin importar mayúsculas)
buscar() {
  volcar
  python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
q = sys.argv[1].lower()
try:
    root = ET.parse('v.xml').getroot()
except Exception:
    sys.exit(1)
for n in root.iter('node'):
    t = (n.get('text') or '') + ' ' + (n.get('content-desc') or '')
    if q in t.lower():
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2, x1, y1, x2, y2)
        sys.exit(0)
sys.exit(1)
PY
}
tocar() { local p; p=$(buscar "$1") || return 1; set -- $p; adb shell input tap "$1" "$2"; }
hay() { buscar "$1" >/dev/null; }
# El emulador a veces muestra «Pixel Launcher isn't responding» (falla del emulador, no del juego): se cierra con «Wait».
dialogos() { if grep -qi "isn.t responding\|no responde" v.xml 2>/dev/null; then tocar "Wait" || tocar "Esperar" || adb shell input keyevent KEYCODE_BACK; sleep 1; fi; }
esperar() { for i in $(seq 1 "${2:-20}"); do hay "$1" && return 0; dialogos; sleep 1; done; return 1; }

adb wait-for-device
adb shell settings put global window_animation_scale 0 || true
log "== API $API =="

# 1) Prueba de la migración (instrumentada)
adb install -r pruebas/app-debug.apk >/dev/null && adb install -r pruebas/app-debug-androidTest.apk >/dev/null
adb shell am instrument -w $PKG.test/androidx.test.runner.AndroidJUnitRunner > "$OUT/instrumentacion.txt" 2>&1
if grep -q "^OK (" "$OUT/instrumentacion.txt"; then log "OK  migración: $(grep '^OK (' "$OUT/instrumentacion.txt")"; else log "MAL migración (ver instrumentacion.txt)"; FALLO=1; fi
adb uninstall $PKG.test >/dev/null 2>&1; adb uninstall $PKG >/dev/null 2>&1

# 2) Firmar con una llave de prueba (la firma DonPinol se hace aparte, en DonPinol-Firma)
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
keytool -genkeypair -keystore prueba.jks -storepass prueba123 -keypass prueba123 -alias prueba -keyalg RSA -keysize 2048 -dname CN=Prueba -validity 30 >/dev/null 2>&1
firmar() { "$BT/zipalign" -f -p 4 "$1" "$2.alineada" && "$BT/apksigner" sign --ks prueba.jks --ks-pass pass:prueba123 --out "$2" "$2.alineada"; }
firmar out/LecoMathGame-unsigned.apk nueva.apk || { log "MAL no se pudo firmar la APK nueva"; exit 1; }

# 3) Instalación limpia
adb install -r nueva.apk >/dev/null || { log "MAL no se instaló"; exit 1; }
adb logcat -c
abrir
if esperar "Iniciar jornada 1" 25; then log "OK  instalación limpia: menú con «Iniciar jornada 1»"; else log "MAL instalación limpia: no apareció el menú"; FALLO=1; fi
cap 01-inicio-limpio
adb uninstall $PKG >/dev/null

# 4) Versión HTML 1.0.1 → apagar el sonido → actualizar a la nueva
VIEJA_OK=0
if curl -fsSL -o vieja-sin.apk https://github.com/skylan2684/LecoMatch/releases/download/v1.0.1/LecoMathGame-unsigned.apk && firmar vieja-sin.apk vieja.apk && adb install -r vieja.apk >/dev/null; then
  abrir
  sleep 10
  cap 02-version-html
  volcar; dialogos; volcar; dialogos
  if esperar "Sonido: sí" 10 && tocar "Sonido: sí"; then
    VIEJA_OK=1; log "OK  versión HTML: botón de sonido tocado (encontrado por texto)"
  else
    # El WebView viejo no siempre muestra sus botones a uiautomator: se toca donde está el botón
    # en la pantalla de 1080x2400 (medido en la captura de la versión HTML).
    read -r W H < <(adb shell wm size | sed -n 's/.*: \([0-9]*\)x\([0-9]*\).*/\1 \2/p' | tail -1)
    adb shell input tap $((W * 930 / 1080)) $((H * 300 / 2400)); VIEJA_OK=2
    log "AVISO versión HTML: botón de sonido tocado por posición"
  fi
  sleep 2; cap 03-version-html-sin-sonido
  sleep 8; adb shell input keyevent KEYCODE_HOME; sleep 6
  adb shell am force-stop $PKG
else
  log "AVISO no se pudo instalar la versión HTML 1.0.1"
fi
adb install -r nueva.apk >/dev/null || { log "MAL no se instaló encima de la versión HTML"; FALLO=1; }
adb logcat -c
abrir
if esperar "Iniciar jornada" 25; then log "OK  actualización encima de la versión HTML: abre el menú"; else log "MAL tras actualizar no apareció el menú"; FALLO=1; fi
cap 04-actualizada
if [ $VIEJA_OK != 0 ]; then
  if hay "Sonido: no"; then log "OK  pasó el ajuste de sonido de la versión HTML (Sonido: no)"
  elif [ $VIEJA_OK = 1 ]; then log "MAL no pasó el ajuste de sonido de la versión HTML"; FALLO=1
  else log "AVISO tras actualizar sigue «Sonido: sí» (ver captura 03: puede que el toque por posición no le diera al botón)"; fi
fi

# 5) Jugar: iniciar jornada y hacer deslizamientos al azar en el tablero
tocar "Iniciar jornada" || { log "MAL no se pudo tocar Iniciar"; FALLO=1; }
sleep 3
cap 05-jornada
T=$(buscar "Tablero") || T=""
if [ -n "$T" ]; then
  set -- $T; X1=$3; Y1=$4; X2=$5; Y2=$6
  C=$(( (X2 - X1) / 8 ))
  for i in $(seq 1 45); do
    r=$((RANDOM % 8)); c=$((RANDOM % 8)); d=$((RANDOM % 4))
    x=$((X1 + c * C + C / 2)); y=$((Y1 + r * C + C / 2))
    case $d in 0) dx=$C; dy=0;; 1) dx=-$C; dy=0;; 2) dx=0; dy=$C;; *) dx=0; dy=-$C;; esac
    adb shell input swipe $x $y $((x + dx)) $((y + dy)) 180
    sleep 1.3
    [ $i = 6 ] && cap 06-jugando
    [ $i = 20 ] && cap 07-jugando
    hay "Jornada completada" && { log "OK  se completó una jornada jugando al azar"; cap 08-fin; break; }
    hay "Jornada sin cerrar" && { log "OK  la jornada terminó sin cerrar (se acabaron los movimientos)"; cap 08-fin; break; }
  done
  volcar; grep -o 'text="[0-9]\{1,2\}"' v.xml | head -3 | tr '\n' ' ' >> "$INF"; echo >> "$INF"
  cap 09-despues-de-jugar
else
  log "MAL no se encontró el tablero"; FALLO=1
fi

# 6) Botón atrás y elegir jornada
adb shell input keyevent KEYCODE_BACK; sleep 2
hay "Elegir jornada" && log "OK  atrás vuelve al menú" || { log "AVISO atrás no mostró el menú"; }
cap 10-menu
if tocar "Elegir jornada"; then sleep 2; cap 11-jornadas; hay "Jornada 1" && log "OK  lista de jornadas"; fi
adb shell input keyevent KEYCODE_BACK; sleep 1

# 7) Errores
if adb shell pidof $PKG >/dev/null; then log "OK  la app sigue abierta"; else log "MAL la app se cerró"; FALLO=1; fi
adb logcat -d > "$OUT/logcat.txt" 2>/dev/null
if grep -q "FATAL EXCEPTION" "$OUT/logcat.txt"; then log "MAL hubo un cierre inesperado:"; grep -A 25 "FATAL EXCEPTION" "$OUT/logcat.txt" | head -40 | tee -a "$INF"; FALLO=1; else log "OK  sin cierres inesperados"; fi
grep -E "lecomathgame" "$OUT/logcat.txt" | tail -200 > "$OUT/logcat-app.txt" || true
rm -f "$OUT/logcat.txt"
log "RESULTADO: $([ $FALLO = 0 ] && echo BIEN || echo CON FALLOS)"
exit $FALLO
