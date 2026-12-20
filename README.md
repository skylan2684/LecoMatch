# Leco Math Game

Juego de combinar piezas con temática LECO (camioneta, máquina, cronómetro, nube de fumigación, bidón y zancudo).
100 jornadas con meta y movimientos, estrellas, piezas especiales al juntar 4 o más, sonidos. Sin internet; el avance queda en el teléfono.

Desde la **2.0.0** es una app Android nativa en **Kotlin + Jetpack Compose** (antes, hasta la 1.0.1, era un juego HTML/JavaScript dentro de un WebView).

## Estructura
- `app/src/main/java/com/donpinol/lecomathgame/juego/Reglas.kt`: reglas puras (tablero 8×8, líneas, especiales, explosión 3×3, caída, configuración de las 100 jornadas, estrellas). Sin Android: se prueban en la computadora.
- `juego/Progreso.kt`: avance (jornada máxima, estrellas, récords) con el mismo JSON que usaba la versión HTML.
- `Juego.kt`: la partida en marcha (estado, animaciones, jugadas, fin de jornada).
- `Dibujo.kt`: los íconos de las piezas (mismos trazos que la versión HTML).
- `Sonido.kt`: los sonidos se sintetizan al abrir el juego (mismos tonos que la versión HTML), se guardan como WAV en la caché y suenan con SoundPool.
- `ui/Pantallas.kt`: pantallas (encabezado, marcador, meta, tablero, menú, jornadas, fin).
- `Migracion.kt` + `assets/migrar.html`: pasa el avance y el ajuste de sonido de la versión HTML (estaban en el localStorage del WebView) a la versión nueva, una sola vez.

## Reglas (iguales a la 1.0.1)
- Jornada n: movimientos = 22 + n/10; meta = máx(8, redondeo(mov × (0,45 + 0,9·(n−1)/99) × mult)). Desde la 6, cada 3 jornadas la meta es juntar otra pieza (mult 0,85); si no, zancudos. Hasta la 15 no salen bidones.
- 10 puntos por pieza, +20 por explosión, multiplicado por el combo. Al terminar, +20 por movimiento sobrante.
- Estrellas: ≥30 % de movimientos sobrantes = 3, ≥10 % = 2, si no 1. Cada 5 jornadas, mensaje de viernes (mantenimiento).
- Mejoras: el botón atrás vuelve al menú (antes cerraba el juego); la lista de jornadas abre cerca de la última desbloqueada.

## Compilar y probar
GitHub Actions (`.github/workflows/build.yml`). **El repositorio es público, así que estas corridas no gastan los minutos de la cuenta.**
1. `compilar`: pruebas de las reglas (`testReleaseUnitTest`) y APK de lanzamiento **sin firmar** (`LecoMathGame-unsigned.apk`).
2. `emulador` (Android 10 y 15): prueba de la migración, instalación limpia, instalación encima de la versión HTML 1.0.1 (con el sonido apagado en ella), jugar al azar, botón atrás, lista de jornadas, sin cierres. Capturas e informe en la rama `capturas`, carpeta = commit-rNúmeroDeCorrida.
3. `publicar` (solo con etiqueta `vX.Y.Z`): crea el Release con la APK sin firmar que pasó las pruebas.

## Firma y tienda
- Mismo `applicationId` (`com.donpinol.lecomathgame`) y misma firma DonPinol que la 1.0.1, para que se instale encima sin desinstalar y sin perder el avance.
- La firma la hace el repo central `DonPinol-Firma` (se aprueba el SHA-256 exacto de la APK en `apks-aprobadas.txt` y se corre «Firmar APK DonPinol»).
- Luego la APK firmada va a `DonPinol-Store/apks/` y se actualiza `catalog.json` (solo la última versión en la tienda).
- Para una nueva versión: subir `versionCode` y `versionName` en `app/build.gradle.kts`. Ojo: `tools/publicar.py` de la tienda saca el versionCode del último número de la etiqueta; para esta app hay que poner el versionCode a mano en el catálogo.

## Bitácora
- **20 dic 2026 (Iris/Claude) — 2.0.0, rehecha en Kotlin** a pedido de Pinol. Ver abajo «Estado».

## Estado (20 dic 2026)
- Hecho: juego en Kotlin, 12 pruebas de reglas (las 100 jornadas dan igual que la versión HTML), emulador Android 10 y 15 en verde (corrida del 20 dic 13:44 UTC, commit f1ff2de).
- Problema visto: en la corrida de `main` (14:00 UTC) falló en Android 10 la prueba instrumentada de migración, en el paso que *prepara* datos viejos (el WebView de la prueba quedaba sin referencia y no terminaba de cargar). Se corrigió la prueba (referencia fuerte, 60 s). El código del juego no cambió.
- En Android 10 del emulador, la versión HTML vieja no dibuja sus botones (WebView viejo del emulador), así que el paso del sonido desde la HTML solo se comprueba en Android 15 (ahí pasó: «Sonido: no» tras actualizar).
- Pendiente: Release v2.0.0. Desde la sesión de Iris no se pueden empujar etiquetas; falta el sí de Pinol para que el CI cree el Release al empujar a `main`. Después: aprobar el SHA-256 en DonPinol-Firma, firmar y subir a la tienda (versionCode 3 a mano en catalog.json).
