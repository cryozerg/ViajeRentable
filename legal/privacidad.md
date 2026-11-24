# Política de privacidad de Viaje Rentable

**Vigencia:** 24 de noviembre de 2026

Viaje Rentable es una aplicación para Android que ayuda a conductores de aplicaciones de viaje a estimar si una oferta cubre sus costos y deja ganancia. Esta política explica qué datos trata la app, con qué finalidad y qué opciones tenés.

## 1. Responsable del tratamiento

El responsable de los datos es **Jonathan Eduardo Gutiérrez Lefort**, desarrollador independiente de Viaje Rentable.
Podés contactarnos en **artanix2013@gmail.com** para cualquier consulta, corrección o eliminación de datos.

## 2. Datos que tratamos y para qué

| Categoría | Datos | Finalidad |
| --- | --- | --- |
| Cuenta | Correo electrónico y contraseña. En modo local se guarda solo el correo y un hash PBKDF2 con sal (nunca la contraseña en texto plano); con Firebase los gestiona Firebase Authentication | Identificarte, separar tus datos y, si corresponde, sincronizar preferencias entre dispositivos |
| Datos del vehículo y preferencias | Marca, modelo, año, tipo de motor, octanaje, consumo (km/L, km/kWh), precio de combustible o costo por kWh, mínimos de rentabilidad y opciones del globo | Calcular el costo y la rentabilidad de cada viaje |
| Historial y ganancias | Últimas 200 ofertas analizadas por cuenta, con tarifa, distancia, tiempo, veredicto, texto leído y si las marcaste como aceptadas | Mostrar tu historial y sumar la ganancia neta de los viajes que aceptaste |
| Texto de ofertas de viaje | Texto de notificaciones de apps de viaje (Uber, DiDi, Cabify, InDrive), texto leído mediante el servicio de accesibilidad y texto reconocido por OCR en pantalla | Extraer tarifa, distancia y duración para mostrar el resultado en el globo |
| Información publicitaria | Identificadores de publicidad de Google, datos técnicos del dispositivo e interacciones con anuncios, según tu consentimiento | Mostrar anuncios y medir su rendimiento |

### Datos que NO recopilamos

La app no solicita contactos, fotos, cámara, micrófono ni ubicación precisa. No ofrece compras dentro de la app ni solicita datos de pago.

### Sobre el texto de las ofertas

El análisis del texto de notificaciones, accesibilidad y OCR se realiza **en tu dispositivo**. La app no envía ese texto a nuestros servidores ni a terceros para su procesamiento. El reconocimiento de texto (ML Kit de Google) se ejecuta localmente.

Con fines de diagnóstico, la app conserva en tu dispositivo el último texto leído, el último paquete de origen y contadores de lecturas. Las ofertas que se guarden en el historial permanecen asociadas a tu cuenta local hasta que las borres o borres los datos de la app desde Ajustes del sistema de Android. La app no detecta automáticamente qué ofertas aceptaste: solo cuenta como ganancia las que marcás vos.

### Sincronización en la nube

Si Firebase está configurado e iniciás sesión, los datos del vehículo y las preferencias se guardan también en Firebase Firestore, asociados al identificador único de tu cuenta. En modo local, la cuenta, el vehículo, las preferencias, el historial y las ganancias permanecen solo en tu dispositivo, separados por correo. El historial no se sincroniza con Firebase.

## 3. Permisos que solicita la app

- **Acceso a notificaciones:** leer ofertas de apps de viaje.
- **Servicio de accesibilidad:** leer el texto visible de esas apps sin capturar pantalla. Podés desactivarlo cuando quieras en Ajustes del sistema.
- **Captura de pantalla (Media Projection) y servicio en primer plano:** reconocer texto en pantalla mediante OCR cuando activás esa función. Se muestra una notificación permanente mientras está activa.
- **Superposición sobre otras apps:** mostrar el globo con el resultado.
- **Ignorar optimizaciones de batería:** mantener el análisis activo mientras conduzco.
- **Internet y estado de la red:** sincronización con Firebase y publicidad.

Ninguno de estos permisos se usa para grabar audio, tomar capturas con fines distintos del OCR ni realizar acciones automáticas en tu nombre.

## 4. Servicios de terceros

- **Google Firebase (Authentication y Firestore):** cuenta de usuario y sincronización de preferencias. Sus prácticas se rigen por la política de privacidad de Google.
- **Google AdMob y User Messaging Platform (UMP):** muestra de anuncios y gestión del consentimiento publicitario. Pueden recopilar identificadores de publicidad, información del dispositivo e interacciones con anuncios.
- **ML Kit Text Recognition:** reconocimiento de texto en el dispositivo.

## 5. Publicidad y tus opciones

Cuando la publicidad está habilitada, la app muestra anuncios de AdMob. Antes de solicitar anuncios te presentamos el formulario de consentimiento de Google (UMP), donde podés aceptar o rechazar la personalización según corresponda a tu región. Podés volver a abrir ese formulario en **Ajustes → Opciones de privacidad**.

La app no ofrece una opción de pago para quitar anuncios; sus ingresos provienen de la publicidad mostrada.

## 6. Conservación de los datos

- Los datos de cada cuenta local, incluido el historial, se conservan hasta que desinstalás la app o borrás sus datos desde Android. Podés borrar el historial desde la pestaña Historial sin afectar al resto de la cuenta.
- Los datos sincronizados en Firebase se conservan mientras tengas tu cuenta. Podés pedir su eliminación escribiéndonos a **artanix2013@gmail.com**.


## 7. Seguridad

La comunicación con Firebase y Google Play se realiza mediante conexiones cifradas (TLS). Los datos locales se guardan en el almacenamiento privado de la app y las contraseñas de cuentas locales se derivan con PBKDF2 + sal. Ningún sistema es absolutamente seguro, por lo que te recomendamos mantener tu dispositivo actualizado y protegido.

## 8. Tus derechos

Podés:

- Acceder, corregir o eliminar tus datos escribiéndonos a **artanix2013@gmail.com**.
- Revocar en cualquier momento los permisos de notificaciones, accesibilidad, superposición o captura de pantalla desde los Ajustes del sistema.
- Cambiar o retirar tu consentimiento publicitario desde **Ajustes → Opciones de privacidad**.
- Cerrar sesión desde **Ajustes → Cerrar sesión**.
- Borrar tu cuenta local y sus datos borrando los datos de la app desde Android (no existe recuperación desde un servidor).
- Solicitar la eliminación de tu cuenta y de los datos asociados en Firebase.

## 9. Menores

Viaje Rentable está destinada a conductores adultos. No está dirigida a menores de 13 años (o de la edad mínima exigida en tu país) y no recopilamos conscientemente datos de menores. Si considerás que un menor nos proporcionó datos, contactanos para eliminarlos.

## 10. Cambios en esta política

Podemos actualizar esta política para reflejar cambios en la app o en los servicios de terceros. La versión vigente será siempre la que se muestra desde el enlace "Política de privacidad" dentro de la app, con su fecha de actualización.

## 11. Contacto

Para consultas, correcciones o eliminación de datos:

**Jonathan Eduardo Gutiérrez Lefort**
Correo: **artanix2013@gmail.com**
