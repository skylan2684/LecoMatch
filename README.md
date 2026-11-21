# Leco Math Game

Juego de combinar piezas con temática LECO (camioneta, máquina, cronómetro, nube de fumigación, bidón y zancudo). 100 jornadas, estrellas por jornada, sonidos sintetizados.

App Android (WebView) con el juego en `app/src/main/assets/index.html`.

## Compilar

GitHub Actions compila el APK en cada push a `main` y lo publica como release al subir una etiqueta `vX.Y.Z`.

El APK de lanzamiento sale **sin firmar** (`LecoMathGame-unsigned.apk`). La firma DonPinol la hace Work en el firmador central; no hay llaves en este repositorio.

applicationId definitivo: `com.donpinol.lecomathgame`.

Para una nueva versión, subir `versionCode` y `versionName` en `app/build.gradle.kts`.
