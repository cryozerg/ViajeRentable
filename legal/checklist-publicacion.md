# Checklist de publicación en Google Play

Valores concretos del proyecto: paquete `com.cryozerg.viajerentable`, firma release ya configurada. Monetización solo por publicidad (AdMob); no hay IAP.

## 0. Compilación

```bash
export JAVA_HOME=/home/cryozerg/.local/share/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew bundleRelease
```

(En CachyOS/Arch no aplica `apt`; si se instala `jdk17-openjdk` con pacman, ajustar `JAVA_HOME`.)

El AAB sale en `app/build/outputs/bundle/release/app-release.aab`.

## 1. Cuenta de Play Console

1. `play.google.com/console` con cuenta de Google (18+).
2. Aceptar acuerdo, pagar cuota única de USD 25 con tarjeta a nombre del titular, verificar identidad (DNI + tarjeta).
3. Cuenta personal nueva: prueba cerrada con **12 testers durante 14 días consecutivos** antes de pedir acceso a producción.

## 2. Páginas legales

1. `sites.google.com` → crear sitio → abrir `legal/privacidad.html` en el navegador, copiar todo y pegar en una página → Publicar → copiar URL.
2. Repetir con `legal/terminos.html`. Después agregá el hipervínculo a la política en la frase «Política de privacidad» del punto 5.
3. Versiones `.md` y `.html` ya completas: nombre (Jonathan Eduardo Gutiérrez Lefort), correo (artanix2013@gmail.com), fecha (24/11/2026) y jurisdicción (Quilpué, Chile). Sin marcadores pendientes. **Actualización local:** los textos ya cubren cuenta local, historial y ganancias; falta republicar esas versiones en Google Sites.
4. URLs públicas HTTPS (no PDF ni Drive). Cargar en `local.properties`:
   ```
   PRIVACY_POLICY_URL=https://...
   TERMS_URL=https://...
   ```

## 3. AdMob

El detalle paso a paso (cuenta, app, bloque banner, mensaje UMP, carga de IDs y verificación) está en `legal/admob-configuracion.md`.

Resumen: crear cuenta con país definitivo y teléfono verificado → añadir app Android → crear bloque banner `banner_inicio` → publicar mensaje UMP en español con la URL de privacidad → cargar `ADMOB_APP_ID` y `ADMOB_BANNER_AD_UNIT_ID` en `local.properties` → verificar con el AAB release. Los bloques nuevos pueden tardar horas en servir anuncios reales.

## 4. Monetización

No hay compras dentro de la app. La monetización es solo por anuncios (AdMob). No crear productos IAP.

## 5. Configuración de la app en Play Console

1. Crear aplicación: nombre, español, Aplicación, Gratis, correo de contacto, declaraciones.
2. Contenido de la app:
   - Política de privacidad: URL del paso 2.
   - Anuncios: Sí.
   - Edad objetivo: adultos (18+).
   - Clasificación de contenido (PEGI).
   - Seguridad de los datos: correo y hash de contraseña en cuenta local (en dispositivo), historial/ganancias locales por cuenta, correo si se activa Firebase, identificadores publicitarios (AdMob), texto leído de notificaciones/accesibilidad/OCR (procesado en el dispositivo); sin compras; cifrado en tránsito = Sí; mecanismo de eliminación = correo de contacto y borrado de datos de la app.
   - API de accesibilidad: declarar "no es herramienta de accesibilidad", motivo (leer ofertas), datos accedidos y video mostrando el aviso de `MainActivity.kt:102-123` + botón "Entendido y acepto".
   - Acceso a la aplicación: indicar que Firebase no está configurado y hay que tocar "Continuar en modo local". Si se configura Firebase después: cuenta de prueba + enlace web para eliminar cuenta.
3. Ficha: descripción corta/larga, ícono 512×512, gráfico 1024×500, ≥ 2 capturas.

## 6. Subir y publicar

1. Subir AAB a Probar y publicar → Pruebas internas.
2. Probar banner, consentimiento UMP (simular región EEA), compra con cuenta de licencia y restauración tras reinstalar.
3. Prueba cerrada (12 testers / 14 días) → Solicitar acceso a producción → Producción.

## Verificación final

- [x] Los 4 valores de `local.properties` completos.
- [x] Sin marcadores `[...]` en `legal/*.md` y `legal/*.html`.
- [x] `./gradlew assembleDebug lintDebug testDebugUnitTest bundleRelease` pasa (24/11/2026, con JDK 17 local; lint: 0 avisos, 0 errores).
- [ ] Declaración de datos coherente con la política y con el código.
