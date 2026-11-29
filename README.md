<div align="center">

# Reels Saver

### Guarda contenido multimedia desde tus plataformas favoritas, directamente en Android.

<p>
  <img src="https://img.shields.io/badge/Android-App-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Java-Development-ED8B00?logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/Interface-Native%20Android-3DDC84?logo=android&logoColor=white" alt="Native Android">
</p>

**Reels Saver** es una aplicación Android desarrollada en Java que permite procesar enlaces multimedia de distintas plataformas, consultar las opciones disponibles y guardar archivos en el dispositivo. También incorpora integración con el menú nativo de compartir de Android para iniciar el procesamiento de enlaces compatibles desde otras aplicaciones.

</div>

---

## Contenido

- [Descripción general](#-descripción-general)
- [Plataformas y funciones](#-plataformas-y-funciones)
- [Experiencia de uso](#-experiencia-de-uso)
- [Flujo de funcionamiento](#-flujo-de-funcionamiento)
- [Arquitectura y código](#-arquitectura-y-código)
- [Tecnologías](#-tecnologías)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Configuración y ejecución](#-configuración-y-ejecución)
- [Servicios externos](#-servicios-externos)
- [Seguridad y privacidad](#-seguridad-y-privacidad)
- [Limitaciones conocidas](#-limitaciones-conocidas)
- [Hoja de ruta](#-hoja-de-ruta)
- [Contribuir](#-contribuir)
- [Aviso legal](#-aviso-legal)

## 📌 Descripción general

Reels Saver centraliza en una sola interfaz el procesamiento de enlaces de contenido multimedia. El usuario selecciona una plataforma, introduce un enlace —o una búsqueda de Spotify— y la aplicación consulta el servicio correspondiente para obtener información y enlaces de medios disponibles.

Cuando la respuesta contiene opciones compatibles, estas se muestran en una lista. Al seleccionar una opción, Reels Saver utiliza el servicio de descargas de Android para guardar el archivo en el almacenamiento público del dispositivo.

La aplicación también declara un receptor para contenido de texto compartido (`ACTION_SEND`). Esto permite recibir enlaces desde otras aplicaciones y procesar automáticamente los enlaces reconocidos por el receptor.

## 🚀 Plataformas y funciones

| Plataforma | Función implementada en la pantalla principal |
|---|---|
| Facebook | Consulta de enlaces y presentación de opciones de medios devueltas por el servicio externo. |
| Instagram | Consulta de enlaces y presentación de elementos multimedia devueltos por el servicio externo. |
| TikTok | Obtención de variantes de vídeo disponibles y, cuando la respuesta lo incluye, audio MP3. |
| Pinterest | Resolución de enlaces cortos y consulta de contenido multimedia. |
| YouTube | Solicitud de información y resolución de un enlace de descarga mediante un flujo de progreso. |
| Spotify | Consulta de un enlace de canción y obtención de un enlace de audio. |
| Spotify Search | Búsqueda por nombre, presentación de hasta diez resultados y resolución del audio al seleccionar uno. |

> La disponibilidad real depende de los servicios y APIs de terceros, de la región, del tipo de enlace y de los cambios que realicen las plataformas. La tabla describe el flujo presente en el código fuente proporcionado, no garantiza que cada proveedor externo esté operativo en todo momento.

### Funciones adicionales

- Selector de plataforma con iconos y colores identificativos.
- Campo de entrada adaptado al tipo de consulta.
- Indicador visual durante el procesamiento.
- Listado de opciones disponibles.
- Descargas mediante `DownloadManager`.
- Organización de archivos bajo `Download/Reels Saver/`, con subcarpetas por plataforma.
- Notificaciones al finalizar las descargas.
- Recepción de enlaces compartidos desde otras aplicaciones.
- Detección automática de la plataforma a partir de ciertos dominios.

## 🧭 Experiencia de uso

1. Abre Reels Saver.
2. Selecciona una plataforma en el menú.
3. Pega el enlace del contenido. Para **Spotify Search**, escribe el nombre de la canción.
4. Pulsa **Obtener**.
5. Espera a que se consulten las opciones disponibles.
6. Selecciona un elemento de la lista para iniciar la descarga.
7. Busca el archivo en la carpeta `Download/Reels Saver/` de tu dispositivo.

### Compartir desde otra aplicación

En las plataformas reconocidas por el receptor, también puedes usar la opción **Compartir** de Android y seleccionar Reels Saver. El receptor extrae una URL del texto compartido, identifica el dominio e intenta iniciar el procesamiento automáticamente.

El receptor de uso compartido reconoce Facebook, Instagram, TikTok, Pinterest, YouTube y Spotify. Sin embargo, en el código actual la rama de descarga automática de YouTube está pendiente; por ello, detectar un enlace de YouTube al compartirlo no significa que esa descarga automática esté implementada.

## ⚙️ Flujo de funcionamiento

```text
Entrada del usuario
       │
       ├── Enlace de una plataforma
       │          o
       └── Búsqueda de Spotify
                  │
                  ▼
         Selección de plataforma
                  │
                  ▼
       Solicitud HTTP a un servicio
             externo/API
                  │
                  ▼
       Interpretación de la respuesta
             JSON / progreso
                  │
                  ▼
        Lista de medios disponibles
                  │
                  ▼
        Selección de un resultado
                  │
                  ▼
          Android DownloadManager
                  │
                  ▼
       Download/Reels Saver/<plataforma>
```

El trabajo de red se ejecuta mediante tareas asíncronas (`AsyncTask`) para evitar realizar las solicitudes directamente en el hilo de interfaz. Las respuestas JSON se interpretan con las clases `JSONObject` y `JSONArray`.

## 🧱 Arquitectura y código

El código fuente proporcionado tiene una estructura sencilla, organizada alrededor de dos actividades:

### `MainActivity.java`

Es el punto de entrada y el controlador principal de la aplicación. Sus responsabilidades incluyen:

- Inicializar los controles de la interfaz.
- Configurar el selector de plataformas y sus elementos visuales.
- Recibir el texto inicial compartido mediante el intent de entrada.
- Seleccionar el flujo de consulta correspondiente a la plataforma.
- Realizar solicitudes HTTP y procesar respuestas JSON.
- Mostrar las opciones multimedia en la lista.
- Resolver resultados de Spotify Search.
- Iniciar descargas mediante `DownloadManager`.
- Registrar y gestionar la notificación de finalización.

### `ShareReceiverActivity.java`

Actúa como receptor de texto compartido desde otras aplicaciones. Sus responsabilidades incluyen:

- Recibir intents `ACTION_SEND` con MIME type `text/plain`.
- Extraer una URL del texto recibido.
- Reconocer dominios de plataformas compatibles.
- Resolver enlaces cortos de Pinterest.
- Consultar los servicios externos configurados para la descarga automática.
- Iniciar una descarga y mostrar una notificación.

### Recursos XML

Los layouts y recursos definen la interfaz y sus elementos visuales: selector de plataformas, campo de enlace, botón de consulta, indicador de carga, lista de resultados, iconos, colores y estilos.

## 🛠️ Tecnologías

| Tecnología | Aplicación dentro del proyecto |
|---|---|
| Java | Lógica de la aplicación Android. |
| Android SDK | Actividades, intents, permisos, notificaciones y almacenamiento. |
| XML | Layouts, estilos, colores y recursos gráficos. |
| `HttpURLConnection` | Comunicación HTTP con servicios externos. |
| `org.json` | Lectura y procesamiento de respuestas JSON. |
| `AsyncTask` | Ejecución asíncrona de solicitudes de red. |
| `DownloadManager` | Gestión de descargas en Android. |
| RapidAPI y APIs de terceros | Resolución de enlaces y obtención de información multimedia. |

## 📁 Estructura del proyecto

La estructura del código fuente incluido en el archivo proporcionado es:

```text
ReelsSaver/
├── AndroidManifest.xml
├── java/
│   └── com/
│       └── reelssaver/
│           ├── MainActivity.java
│           └── ShareReceiverActivity.java
└── res/
    ├── drawable-hdpi/
    │   ├── app_icon.png
    │   ├── ic_launcher.png
    │   ├── facebook.png
    │   ├── instagram.png
    │   ├── pinterest.png
    │   ├── spotify.png
    │   ├── tiktok.png
    │   ├── youtube.png
    │   └── recursos de interfaz
    ├── drawable-mdpi/
    ├── drawable-xhdpi/
    ├── drawable-xxhdpi/
    ├── layout/
    │   ├── activity_main.xml
    │   ├── spinner_item_white.xml
    │   └── spinner_dropdown_white.xml
    ├── values/
    │   ├── colors.xml
    │   ├── strings.xml
    │   └── styles.xml
    └── values-v21/
        └── styles.xml
```

> El ZIP revisado contiene los archivos Java, el manifiesto y los recursos Android, pero no incluye los archivos de configuración de compilación (`build.gradle`, `settings.gradle` ni Gradle Wrapper). Por eso, no es posible documentar de forma fiable la versión exacta de Gradle, el `minSdk`, el `targetSdk` o un comando de compilación verificado a partir de este paquete.

## 📦 Configuración y ejecución

Para abrir y compilar el proyecto se necesita el proyecto Android completo, incluidos sus archivos de configuración Gradle.

1. Clona el repositorio:

   ```bash
   git clone <URL_DEL_REPOSITORIO>
   cd <DIRECTORIO_DEL_PROYECTO>
   ```

2. Abre la carpeta del proyecto en Android Studio.
3. Verifica que estén presentes `settings.gradle`, `build.gradle` y la configuración del módulo `app`.
4. Revisa las dependencias y versiones del Android SDK declaradas por el proyecto.
5. Configura las credenciales de los servicios externos de forma segura antes de ejecutar las funciones que las requieren.
6. Sincroniza Gradle y ejecuta la aplicación en un dispositivo Android compatible.

No se incluye un comando `gradlew assembleDebug` como instrucción verificada porque el ZIP fuente recibido no contiene Gradle Wrapper ni archivos Gradle.

## 🌐 Servicios externos

Reels Saver depende de APIs externas para resolver enlaces y consultar los medios disponibles. El código fuente incluye integraciones con servicios de Dorratz y RapidAPI, entre otros endpoints específicos.

Estos servicios no forman parte de la aplicación y pueden:

- Cambiar sus endpoints o formatos de respuesta.
- Aplicar límites de solicitudes o exigir una suscripción.
- Dejar de funcionar temporal o permanentemente.
- Modificar sus políticas de acceso.

Por ello, un fallo en la consulta puede deberse al proveedor externo y no necesariamente a la interfaz de Reels Saver.

## 🔐 Seguridad y privacidad

**Antes de publicar o distribuir el proyecto, es imprescindible revisar la gestión de credenciales.**

El código fuente recibido contiene una clave de RapidAPI incrustada directamente en las clases Java. Una clave incluida en una aplicación cliente o en un repositorio público debe considerarse expuesta.

Acciones recomendadas:

1. Revocar o regenerar la clave que aparece en el código publicado.
2. No guardar claves privadas en archivos Java, XML ni en commits.
3. Para una aplicación distribuida, trasladar las solicitudes que requieren secretos a un backend propio. Una clave empaquetada en una APK puede extraerse incluso si se guarda en un archivo de configuración local.
4. Aplicar límites de uso y restricciones desde el proveedor de API cuando estén disponibles.
5. Evitar registrar URLs privadas, tokens o respuestas que puedan contener datos sensibles.

La aplicación declara permisos relacionados con Internet, almacenamiento externo y notificaciones. El comportamiento exacto de almacenamiento y permisos puede variar según la versión de Android.

## ⚠️ Limitaciones conocidas

- **Dependencia de terceros:** las consultas necesitan que las APIs externas estén disponibles y acepten el enlace.
- **Cambios de plataforma:** las modificaciones en los sitios o sus mecanismos de acceso pueden afectar la extracción.
- **YouTube al compartir:** el receptor reconoce el dominio, pero la descarga automática desde `ShareReceiverActivity` está pendiente en el código revisado.
- **Permisos y almacenamiento:** el manifiesto utiliza permisos y opciones de almacenamiento heredados; conviene adaptar el manejo de archivos a las versiones actuales de Android.
- **Tecnología asíncrona heredada:** `AsyncTask` está obsoleto en Android moderno. Una evolución del proyecto debería migrar a una alternativa mantenida.
- **Configuración de compilación ausente en el ZIP:** se necesita el proyecto Gradle completo para verificar compatibilidad y reproducir la compilación.

## 🗺️ Hoja de ruta

Las siguientes propuestas son mejoras posibles; no se presentan como funcionalidades ya implementadas.

- [ ] Migrar las tareas de red desde `AsyncTask` a una solución moderna.
- [ ] Retirar las claves de API del código cliente y centralizar las solicitudes sensibles en un backend.
- [ ] Actualizar permisos y almacenamiento para las versiones actuales de Android.
- [ ] Añadir validación de enlaces antes de enviar solicitudes.
- [ ] Mejorar los mensajes de error para distinguir fallos de red, respuestas inválidas y límites de API.
- [ ] Añadir estados de descarga, reintentos controlados y gestión de cancelaciones.
- [ ] Completar y probar el flujo de YouTube desde el menú Compartir.
- [ ] Incorporar pruebas para la detección de plataformas y el análisis de respuestas JSON.
- [ ] Documentar las dependencias y los requisitos de cada proveedor externo.

## 🤝 Contribuir

Las mejoras, correcciones y sugerencias son bienvenidas.

1. Haz un fork del repositorio.
2. Crea una rama para tu cambio:

   ```bash
   git checkout -b feature/nueva-funcionalidad
   ```

3. Realiza los cambios procurando mantener el código claro y coherente.
4. Prueba el flujo afectado en un dispositivo o emulador.
5. Abre un Pull Request con una descripción del cambio y los pasos utilizados para probarlo.

Para informar un error, abre un Issue e incluye la plataforma afectada, el tipo de enlace utilizado y el mensaje de error, evitando compartir claves o datos privados.

## ⚖️ Aviso legal

Reels Saver es una herramienta de software para gestionar enlaces y descargas a través de servicios externos. El usuario es responsable de respetar los derechos de autor, las condiciones de uso de cada plataforma y la legislación aplicable.

Utiliza la aplicación únicamente con contenido que tengas derecho a descargar o cuyo uso esté autorizado. Reels Saver no está afiliado, patrocinado ni respaldado oficialmente por Facebook, Instagram, TikTok, Pinterest, YouTube o Spotify.

---

<div align="center">

**Reels Saver**  
*Tus enlaces multimedia, organizados en un solo lugar.*

</div>
