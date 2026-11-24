# Viaje Rentable

Asistente para Android que estima la rentabilidad de una oferta de viaje y la muestra en un globo superpuesto sobre la app de transporte. Toda la lectura y el análisis del texto ocurren en el dispositivo. Cada cuenta local guarda su vehículo, ajustes, historial de ofertas y ganancias registradas.

**Versión:** 1.1.0 · **Estado:** en desarrollo, sin publicar en Google Play.

## El problema

Un conductor recibe ofertas con tarifa, distancia y tiempo en formatos distintos según la app. Decidir rápido si conviene aceptarlas requiere hacer cuentas mentalmente mientras se está al volante. Viaje Rentable automatiza esa estimación: lee la oferta, la parsea, calcula un veredicto y lo muestra sin salir de la pantalla.

## Qué hace

- Lee ofertas de tres fuentes:
  - **Notificaciones** de Uber, DiDi, Cabify e InDrive mediante `NotificationListenerService`.
  - **Accesibilidad**, recolectando texto visible de otras ventanas sin capturar pantalla.
  - **OCR local** con ML Kit sobre una captura de pantalla iniciada por el usuario (`MediaProjection`).
- Parsea tarifa, distancia, duración y `$/km` reportado con expresiones regulares, incluyendo formatos `1.234,50` y `1,234.50`.
- Calcula el costo estimado con el **precio de combustible o kWh cargado por el usuario**; si el campo queda en cero usa un valor de referencia.
- Compara la tarifa bruta por km y por hora contra mínimos definidos por el usuario y emite `CONVIENE`, `JUSTO`, `NO CONVIENE` o `FALTAN DATOS`.
- Muestra un **globo arrastrable** con el veredicto, `$/km`, `$/h`, minutos, kilómetros y tarifa. Tocar el globo abre la app; el botón `✕` lo cierra. Se oculta solo después de 20 segundos y respeta el interruptor «Mostrar globo automáticamente».
- Cada **cuenta local** se crea con un correo elegido por el usuario; la contraseña se guarda como hash PBKDF2, nunca en texto plano. La cuenta conserva vehículo, ajustes, último texto leído y contadores en `SharedPreferences`. Opcionalmente sincroniza **vehículo y ajustes** con Firebase Firestore si se configuran credenciales.
- Guarda las últimas 200 ofertas por cuenta en la pestaña **Historial**. El usuario marca cuáles aceptó y la app suma su ganancia neta al total de la cuenta.
- Monetización: banners de AdMob con consentimiento UMP. La app no ofrece compra para quitar anuncios; los ingresos previstos provienen solo de publicidad.

> El veredicto es orientativo: usa la tarifa bruta reportada por la app de viaje versus tus mínimos. El costo de combustible se muestra en el desglose, pero no entra en la regla de color del veredicto. No modela comisiones, impuestos, peajes, mantenimiento ni depreciación.

## Arquitectura

```mermaid
flowchart LR
    N[Notificaciones] --> P[OfferProcessor]
    A[Accesibilidad] --> P
    O[OCR / ML Kit] --> P
    P --> T[TripParser]
    T --> F[FareAnalyzer]
    F --> R[AppRepository]
    R --> H[HomeScreen]
    R --> V[OverlayController]
```

`OfferProcessor` es el punto común de las tres fuentes: guarda una muestra del texto para diagnóstico, deduplica ofertas idénticas durante 2 segundos, llama al parser y al analizador y publica el resultado. Las tres fuentes convergen en el mismo modelo de datos; no se envía texto a servidores propios.

### Módulos principales

| Ruta (`app/src/main/java/com/cryozerg/viajerentable/`) | Responsabilidad |
| --- | --- |
| `MainActivity.kt` | Navegación Compose, aviso de accesibilidad y consentimiento de anuncios. |
| `analysis/OfferProcessor.kt` | Orquesta captura, deduplicación, análisis y globo. |
| `domain/TripParser.kt` | Extracción heurística de tarifa, distancia y tiempo. |
| `domain/FareAnalyzer.kt` | Costo de energía y cálculo del veredicto. |
| `data/` | `Vehicle`, `AppSettings`, `Verdict`, `OfferRecord`, `LocalAccount`. |
| `notification/UberNotificationListener.kt` | Lectura de notificaciones de apps de viaje. |
| `accessibility/RideAccessibilityService.kt` | Lectura del texto visible de otras ventanas. |
| `ocr/ScreenReaderService.kt` | Servicio en primer plano con `MediaProjection` y ML Kit. |
| `overlay/OverlayController.kt` | Vista `TYPE_APPLICATION_OVERLAY` arrastrable. |
| `repository/` | `AppRepository` (memoria/Firestore), `Prefs` (local por cuenta) y `LocalAccounts` (hash PBKDF2). |
| `ads/` | AdMob + UMP para consentimiento y banners. |
| `ui/` | Pantallas Inicio, Vehículo, Historial, Ajustes y Login con Material 3. |

## Stack técnico

- Kotlin 2.3.0, Jetpack Compose + Material 3, coroutines y flow.
- Android Gradle Plugin 8.9.1, Gradle 8.11.1, JDK 17.
- `minSdk 26`, `compileSdk`/`targetSdk 36`.
- Firebase Auth y Firestore (opcionales, inicialización programática).
- ML Kit Text Recognition (ejecución local).
- Google AdMob + User Messaging Platform.
- JUnit 4 para pruebas unitarias.

## Cómo compilar

Necesitás JDK 17 y Android SDK con platform 36 instalada. Creá un `local.properties` en la raíz (el archivo está ignorado por Git):

```properties
sdk.dir=/ruta/a/tu/Android/Sdk
ADMOB_APP_ID=
ADMOB_BANNER_AD_UNIT_ID=

PRIVACY_POLICY_URL=
TERMS_URL=
FIREBASE_API_KEY=
FIREBASE_APP_ID=
FIREBASE_PROJECT_ID=
FIREBASE_STORAGE_BUCKET=
FIREBASE_MESSAGING_SENDER_ID=
```

```bash
./gradlew assembleDebug          # APK de depuración
./gradlew testDebugUnitTest      # 19 pruebas unitarias
./gradlew lintDebug              # análisis estático
./gradlew bundleRelease          # AAB firmado
```

En debug se usan IDs de prueba de AdMob y los banners se muestran igual. En release, `ADS_ENABLED` es `true` solo si ambos IDs de AdMob están completos. La guía para crear la cuenta, el bloque banner, publicar el mensaje UMP y cargar los IDs está en `legal/admob-configuracion.md`. Sin claves `FIREBASE_*`, la app entra en **modo local** y no necesita cuenta. El AAB de release requiere además tu propio `keystore.properties` y `app/keystore/`; ambos están excluidos del repositorio.

## Pruebas

`FareAnalyzerTest.kt` cubre veredictos `GOOD`/`FAIR`/`BAD`, umbral por hora, costo del viaje, consumo eléctrico, precios de energía configurados, uso del `$/km` reportado por Uber, parseo de notificaciones en español, separadores de miles latinoamericanos, texto de pantalla y suma de tramos. `LocalAccountsTest.kt` verifica hash y contraseñas, y `OfferRecordTest.kt` la serialización del historial.

```bash
./gradlew testDebugUnitTest
```

No hay pruebas de integración de permisos, servicios, overlay, UI, ads ni Firebase.

## Permisos y privacidad

| Permiso | Uso |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Mostrar el globo sobre otras apps. |
| Notificaciones | Leer ofertas de apps de viaje. |
| Servicio de accesibilidad | Leer el texto visible de la oferta. |
| `MediaProjection` + servicio en primer plano | OCR bajo demanda; muestra notificación permanente mientras está activo. |
| `POST_NOTIFICATIONS` | Notificación del servicio OCR en Android 13+. |
| Ignorar optimizaciones de batería | Mantener la lectura activa en segundo plano. |
| `INTERNET` | Sincronización opcional y publicidad. |

No se solicitan ubicación, cámara, micrófono, contactos ni almacenamiento. Las ofertas, notificaciones y capturas se procesan en el dispositivo. En modo local, correo, hash de contraseña, vehículo, ajustes e historial quedan solo en el dispositivo y se agrupan por cuenta; Firebase solo recibe vehículo y ajustes cuando se configura. Las versiones listas para publicar de la política y los términos están en `legal/*.html` (con sus fuentes `.md`), junto con el checklist de publicación.

## Limitaciones conocidas

- Los IDs reales de AdMob y las URLs legales ya están configurados. Los ingresos de la app dependen solo de los anuncios.
- La app no detecta qué ofertas aceptaste: hay que marcarlas en el historial para sumarlas a las ganancias.
- El historial se limita a las últimas 200 ofertas por cuenta y se guarda solo en este dispositivo.
- Una cuenta local no se puede recuperar desde un servidor: si borras los datos de la app o la desinstalás, se pierde.
- El texto recogido por accesibilidad y OCR puede provenir de cualquier ventana ajena a la app cuando esos permisos están activos; el listener de notificaciones sí filtra por paquete.
- El parser depende del formato de texto de cada app: un cambio en las notificaciones puede requerir ajustar las regex.
- Lint está limpio; la actualización a las versiones más recientes de AndroidX/Compose quedó diferida porque exigen AGP 9.1 y `compileSdk 37`.

## Sobre el autor

**Jonathan Eduardo Gutiérrez Lefort**. Tengo 32 años, soy de Quilpué, Chile. Estudiaba ingeniería en ciberseguridad y tuve que dejar la universidad por razones económicas; desde entonces aprendo por mi cuenta y desarrollo proyectos como este para practicar, equivocarme y mejorar. Agradezco cualquier consejo, revisión de código o idea que ayude a hacer la app más útil y el código más sólido. Contacto: artanix2013@gmail.com.

## Notas para quien clone el proyecto

Los secretos (`local.properties`, `keystore.properties` y `app/keystore/`) están en `.gitignore` y no deben subirse nunca. Para probar la app en modo local no hace falta ninguna credencial externa: alcanza con compilar el flavor debug y crear una cuenta con el correo que quieras desde el primer pantallazo.
