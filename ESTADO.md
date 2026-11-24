# Estado del proyecto Viaje Rentable

Última actualización: 24/11/2026.

## Qué es

App de Android (Kotlin + Jetpack Compose) para conductores de apps de viaje. Lee ofertas desde notificaciones, servicio de accesibilidad y OCR en pantalla, calcula rentabilidad y muestra un globo superpuesto. Monetización: banners de AdMob (sin compra para quitar anuncios).

- Paquete: `com.cryozerg.viajerentable`
- Versión: `1.1.0` (versionCode 2)
- Raíz: `/home/cryozerg/Proyectos/ViajeRentable`
- Firma release ya configurada (`app/keystore/viajerentable-upload.jks` + `keystore.properties`).

## Cambios hechos en la última sesión

- Cuentas locales: `LoginScreen` permite registrar e ingresar con cualquier correo; `LocalAccounts` guarda contraseña como hash PBKDF2 con sal; `Prefs` separa vehículo, ajustes, diagnóstico e historial por cuenta (`active_email`). Firebase sigue siendo opcional.
- Historial y ganancias: `OfferProcessor` guarda cada oferta analizada como `OfferRecord` (máximo 200 por cuenta); nueva pestaña `Historial` permite marcar ofertas aceptadas y suma su `net` al total de ganancias. La app no detecta la aceptación automáticamente.
- Costo de energía real: `Vehicle.fuelPricePerLiter` y `Vehicle.costPerKwh` son editables y `FareAnalyzer` los usa; si valen cero cae al valor de referencia.
- Globo: `OfferProcessor` respeta `AppSettings.overlayEnabled`, `SettingsScreen` oculta el globo al desactivarlo y `OverlayController` lo oculta solo a los 20 segundos.
- Tests: 19 pruebas unitarias (antes 11), incluidas hash de contraseñas, serialización del historial y precios de energía configurados. `app/build.gradle.kts` agregó `org.json:json:20240303` solo para tests JVM.
- Monetización: se eliminó la compra «Quitar anuncios»/billing. Los ingresos serán solo por publicidad (AdMob).
- Legales publicados en Google Sites: páginas públicas de privacidad y términos, con el enlace a la política dentro de términos. URLs cargadas en `local.properties`.
- AdMob configurado: cuenta, app Android, bloque banner `banner_inicio` y mensaje UMP publicado con la URL de privacidad. IDs reales cargados en `local.properties` (release con `ADS_ENABLED=true`).
- Verificación: `clean assembleDebug lintDebug testDebugUnitTest bundleRelease` **BUILD SUCCESSFUL** (24/11/2026) con JDK 17; 19 tests unitarios al 100%. AAB firmado en `app/build/outputs/bundle/release/app-release.aab`. Compilador avisa de `getParcelableExtra` deprecado en `ScreenReaderService.kt:41` (no es un aviso de lint).
- `legal/admob-configuracion.md`: guía paso a paso para crear cuenta AdMob, app, bloque banner, mensaje UMP, cargar IDs y verificar con release; enlazada desde README y checklist.
- `app/build.gradle.kts`: el ID de prueba del banner pasó de adaptable (`.../9214589741`) a fijo (`.../6300978111`) para coincidir con `AdSize.BANNER` usado en `AdBanner.kt`.
- `README.md` nuevo, orientado a portafolio: describe el problema, el flujo de datos, arquitectura, stack, compilación, permisos, limitaciones reales y datos del autor (Jonathan Eduardo Gutiérrez Lefort).
- Se instaló Temurin 17 en `/home/cryozerg/.local/share/jdk17` (sin sudo; CachyOS no usa apt). Verificar con `export JAVA_HOME=/home/cryozerg/.local/share/jdk17 && export PATH="$JAVA_HOME/bin:$PATH"` antes de usar `./gradlew`.
- `assembleDebug`, `lintDebug`, `testDebugUnitTest` y `bundleRelease`: **BUILD SUCCESSFUL**. Lint: **0 avisos, 0 errores**. AAB firmado en `app/build/outputs/bundle/release/app-release.aab` (recompilado tras cargar las URLs y los IDs de AdMob).
- Correcciones de lint: `Prefs.kt` usa `SharedPreferences.edit {}`; `SettingsScreen.kt` usa `String.toUri()`, intent de parada en variable y `@Suppress("BatteryLife")`; `ScreenReaderService.kt` quitó un check de SDK < 26; `OverlayController.kt` suprime `StaticFieldLeak` (guarda `applicationContext`, no una Activity).
- Iconos: se eliminaron los PNG cuadrados, los XML adaptativos pasaron a `res/mipmap/` y se agregó `android:roundIcon` en el manifest.
- `app/build.gradle.kts`: `lint { disable += "GradleDependency" }`. Las últimas versiones sugeridas (AndroidX 1.19.1/2.11.1/1.13.0, Compose 2026.11.01) exigen AGP 9.1 + compileSdk 37; se difirió ese salto para no romper la compilación con AGP 8.9.1/compileSdk 36.
- La exclusión de optimizaciones de batería sigue activa: es necesaria para leer ofertas en segundo plano, pero hay que declararla en Play Console (checklist §5).
- `legal/privacidad.md`, `legal/terminos.md` y sus versiones `.html` listas para pegar en Google Sites: nombre (Jonathan Eduardo Gutiérrez Lefort), correo (artanix2013@gmail.com), fecha (24/11/2026) y jurisdicción (Quilpué, Chile). Sin marcadores pendientes. README incluye el correo de contacto.
- Sesión anterior: `app/build.gradle.kts:39` agregó `buildConfigField("String", "TERMS_URL", ...)`; `ui/screens/SettingsScreen.kt` agregó `openUrl(...)` y el botón "Términos y condiciones"; `local.properties` agregó `TERMS_URL=`.

## Configuración actual (local.properties)

| Clave | Valor | Consecuencia |
| --- | --- | --- |
| `ADMOB_APP_ID` | configurado | `ADS_ENABLED=true` en release (`app/build.gradle.kts:20`): se inicializan UMP y banners |
| `ADMOB_BANNER_AD_UNIT_ID` | configurado | se usa el bloque real `banner_inicio` en release |
| `PRIVACY_POLICY_URL` | configurado | botón de privacidad visible en Ajustes |
| `TERMS_URL` | configurado | botón de términos visible en Ajustes |

| `FIREBASE_*` | no configuradas | la app usa cuentas locales por correo (sin login cloud ni sincronización) |

En debug ya se usan IDs de prueba de AdMob, así que los banners se ven igual.

## Puntos de código importantes

- `ads/AdBanner.kt`: banner AdMob (Home y Ajustes).
- `ads/ConsentManager.kt`: flujo UMP; `canRequestAds` gating en `MainActivity.kt:71`.

- `MainActivity.kt:102-123`: divulgación destacada del servicio de accesibilidad (requerida por Play).
- `repository/Prefs.kt`: datos por cuenta activa (vehículo, ajustes, diagnósticos e historial); `repository/LocalAccounts.kt`: hash PBKDF2.
- `ui/screens/HistoryScreen.kt`: historial de ofertas y ganancias; `data/OfferRecord.kt`: modelo serializable.
- `analysis/OfferProcessor.kt`: guarda cada oferta en el historial y solo muestra el globo si `settings.overlayEnabled`.

## Pendiente

1. Probar en dispositivo el flujo completo: crear cuenta, guardar vehículo/precio de energía, recibir oferta, marcar como aceptada y ver ganancias; comprobar toggle y auto-ocultado del globo.
2. Actualizar y volver a publicar `legal/privacidad.html` y `legal/terminos.html` en Google Sites: ahora describen cuentas locales con correo y hash de contraseña. La versión pública actual quedó desactualizada en ese punto.
3. **Pospuesto por decisión del usuario**: crear cuenta Play Console (requiere cuota de USD 25), completar Contenido de la app y hacer pruebas internas/cerradas. No hay IAP.

El detalle paso a paso está en `legal/checklist-publicacion.md`.

## Bloqueador técnico

Resuelto: no hay JDK del sistema ni sudo sin contraseña, pero hay un JDK 17 local en `/home/cryozerg/.local/share/jdk17`. Exportar `JAVA_HOME`/`PATH` como arriba antes de correr Gradle.

## Para retomar

Decir "continuá Viaje Rentable, leé `ESTADO.md`" con este archivo como contexto. Siguiente paso natural: prueba manual en dispositivo de cuentas, historial, ganancias, toggle y auto-ocultado; después actualizar los legales publicados. Play Console se retoma solo si el usuario decide pagar la cuota.
