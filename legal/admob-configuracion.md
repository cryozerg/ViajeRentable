# Configuración de AdMob para Viaje Rentable

Guía operativa para pasar de la compilación de prueba a la compilación con publicidad real. Última revisión: 24/11/2026.

## Estado actual del proyecto

| Entorno | `ADMOB_APP_ID` / banner | Resultado |
| --- | --- | --- |
| Debug | IDs de prueba fijos de Google (`.../6300978111` para banner de 320×50) | Los banners se ven siempre; no sirven para probar tu mensaje UMP ni tus IDs reales. |
| Release | Sin valores en `local.properties` | `ADS_ENABLED=false`: no se piden anuncios. |
| Release | Ambos valores cargados | `ADS_ENABLED=true`: se inicializa UMP y, si `canRequestAds()`, se cargan los banners. |

El código ya tiene `AdMob` y UMP integrados. Lo que falta es configuración externa: cuenta, bloque de anuncios, mensaje de consentimiento publicado y los valores de AdMob en `local.properties`.

## Antes de empezar

- [ ] Publicar `legal/privacidad.html` en una URL HTTPS pública. UMP te va a pedir esa URL al crear el mensaje. El texto ya está completo, sin marcadores.
- [ ] Tener una cuenta de Google de titular 18+.
- [ ] Definir el país de la cuenta AdMob de forma definitiva: después no se cambia fácilmente. Para este proyecto, Chile.
- [ ] Teléfono verificado y datos de pago completos en AdMob.

### Cómo publicar la política con Google Sites

1. Entrá a `https://sites.google.com` con la misma cuenta de Google de Play/AdMob → **Crear** → sitio en blanco.
2. Nombre del sitio: `Viaje Rentable — Política de privacidad`.
3. Abrí `legal/privacidad.html` y `legal/terminos.html` en el navegador, copiá todo el contenido y pegalo en páginas separadas de Google Sites. Ya vienen sin sintaxis Markdown y con nombre, correo, fecha y jurisdicción cargados.
4. En la página de términos, convertí la frase «Política de privacidad» del punto 5 en un enlace a la URL publicada en el paso 3. No quedan marcadores `[...]` en los archivos.
5. Clic en **Publicar** (guardar no alcanza). Copiá la URL HTTPS de cada página.
6. Esas mismas URLs van en `PRIVACY_POLICY_URL` y `TERMS_URL` de `local.properties`, en el mensaje UMP de AdMob y en el campo de política de privacidad de Play Console.
7. Verificá ambas URLs en modo incógnito antes de seguir.

## 1. Crear la cuenta de AdMob

1. Entrá a `https://admob.google.com` y aceptá las condiciones.
2. Completá el perfil: país, moneda, teléfono y datos fiscales/de pago.
3. Verificá el teléfono cuando lo pida.

No hace falta que la app esté publicada para crear la cuenta ni para añadir la app.

## 2. Añadir la aplicación

1. En el menú lateral, **Aplicaciones** → **Añadir aplicación**.
2. Plataforma: **Android**.
3. Nombre: `Viaje Rentable`.
4. Cuando pregunte si la app está publicada en Google Play, respondé **No** (todavía no lo está).
5. Copiá el **ID de aplicación**, con formato `ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy`.

Cuando la app exista en Play Console, aceptá el aviso de vinculación de AdMob para asociar la app de AdMob con el paquete `com.cryozerg.viajerentable`.

## 3. Crear el bloque de anuncios banner

1. Entrá en la app recién creada → **Bloques de anuncios** → **Añadir un bloque de anuncios**.
2. Formato: **Banner**.
3. Nombre sugerido: `banner_inicio` (el proyecto muestra el banner en Inicio y Ajustes con el mismo bloque).
4. Dejá la actualización automática en **Optimizada por Google**.
5. Creá el bloque y copiá su **ID de bloque**, con formato `ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz`.

Referencia oficial: [crear un bloque de anuncios de banner](https://support.google.com/admob/answer/7311346?hl=es) y [buscar los IDs](https://support.google.com/admob/answer/7356431?hl=es).

> No pongas el ID real en el código fuente ni lo uses en desarrollo: el flavor debug siempre usa los IDs de prueba de Google. Usá el ID real recién en la compilación release. Para hacer clic en anuncios reales sin generar tráfico inválido, registrá tu dispositivo como **dispositivo de prueba** en AdMob o probá con el AAB subido a pruebas internas.

## 4. Publicar el mensaje de consentimiento (UMP)

El SDK solo muestra mensajes que existen en la cuenta asociada al `ADMOB_APP_ID` del manifest. Un borrador nunca se muestra.

1. En AdMob, **Privacidad y mensajería** → reglamentos europeos → **Crear mensaje**.
2. Seleccioná la app `Viaje Rentable`.
3. Idioma principal: español. Agregá los idiomas en los que se publicará la app.
4. En opciones del usuario, habilitá el botón **No consentir** en la primera pantalla.
5. En segmentación, elegí países sujetos al RGPD (EEE, Reino Unido y Suiza) o «En todas partes».
6. Pegá la URL pública de la política de privacidad del paso 0.
7. Nombre interno sugerido: `consentimiento-rgpd-es`.
8. Revisá la vista previa y **Publicá** el mensaje.

Si después publicás en Estados Unidos, creá también un mensaje de leyes estatales. Guía oficial: [privacidad y mensajería en Android](https://developers.google.com/admob/android/privacy).

> En debug el manifest usa el ID de prueba de AdMob, así que **no vas a ver tu mensaje UMP aunque esté publicado**. Para probarlo, instalá la compilación release con tus IDs reales. Los emuladores son dispositivos de prueba por defecto; en un dispositivo físico, el logcat muestra el hash a agregar como dispositivo de prueba. Forzar la región EEA (`DEBUG_GEOGRAPHY_EEA`) requiere un hook de debug que hoy no está expuesto; se puede agregar cuando lo necesites.

## 5. Cargar los valores en `local.properties`

Editá `/home/cryozerg/Proyectos/ViajeRentable/local.properties` (está en `.gitignore`, no se sube a GitHub):

```properties
ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
ADMOB_BANNER_AD_UNIT_ID=ca-app-pub-xxxxxxxxxxxxxxxx/zzzzzzzzzz

PRIVACY_POLICY_URL=https://tu-url-publica/privacidad
TERMS_URL=https://tu-url-publica/terminos
```

Reglas:

- Los dos IDs de AdMob deben estar completos. Si falta uno, `ADS_ENABLED` sigue en `false`.
- El ID de aplicación lleva `~`; el de bloque lleva `/`. No los mezcles.
- Las URLs legales son independientes de AdMob, pero conviene cargarlas antes de publicar para que los botones aparezcan en Ajustes.
- Después de cambiar el archivo, hay que recompilar para regenerar `BuildConfig`.

## 6. Verificar

```bash
export JAVA_HOME=/home/cryozerg/.local/share/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew clean bundleRelease
```

Instalá el AAB firmado (`app/build/outputs/bundle/release/app-release.aab`) en un dispositivo de prueba y revisá:

- [ ] Aparece el banner en Inicio y Ajustes después de aceptar el consentimiento.
- [ ] En Ajustes aparece «Opciones de privacidad» cuando UMP lo requiere.
- [ ] En Ajustes aparece la sección de Publicidad y legal sin opción de compra.
- [ ] Al rechazar el consentimiento en EEA, no se cargan anuncios (`canRequestAds() == false`).
- [ ] Los clics se hacen solo desde dispositivos de prueba.

Si los bloques son nuevos, pueden tardar horas en servir anuncios reales: eso es normal.

## Problemas comunes

| Síntoma | Causa probable |
| --- | --- |
| No aparece ningún banner | Falta alguno de los dos IDs, o `canRequestAds()` es `false` por consentimiento pendiente. |
| No aparece el formulario de consentimiento | El mensaje está en borrador, el ID de app es incorrecto o estás probando en debug con ID de prueba. |
| `Missing application ID` / error de inicialización | `ADMOB_APP_ID` vacío o con formato inválido. |
| Tráfico inválido en el panel de AdMob | Hiciste clic en anuncios reales desde un dispositivo no registrado como prueba. |

