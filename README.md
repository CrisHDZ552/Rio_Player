# 🎵 Rio Player

<p align="center">
  <img src="app/src/main/res/mipmap-xxhdpi/ic_launcher.png" width="128" height="128" alt="Rio Player Icon" />
</p>

<p align="center">
  <b>Un reproductor de música local moderno, fluido y personalizable para Android.</b><br/>
  Construido con <b>Jetpack Compose</b>, <b>Jetpack Media3 (ExoPlayer)</b> y diseño <b>Material 3</b>.
</p>

<p align="center">
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" /></a>
  <a href="https://developer.android.com/guide/topics/media/media3"><img src="https://img.shields.io/badge/Media-Jetpack%20Media3-00C853.svg?style=for-the-badge&logo=android&logoColor=white" alt="Media3" /></a>
  <a href="https://github.com/CrisHDZ552/Rio_Player/releases"><img src="https://img.shields.io/badge/Version-0.2.9-FF6D00.svg?style=for-the-badge&logo=android" alt="Version 0.2.9" /></a>
</p>

---

## ✨ Características Principales

- 🎧 **Reproducción Local de Alto Rendimiento:** Soporte nativo para formatos audio populares (`MP3`, `FLAC`, `WAV`, `AAC`, `OGG`, `M4A`) e importación de paquetes exclusivos `.riosong` y perfiles de ecualizador `.rioeq`.
- 🎨 **Personalización Visual Avanzada:**
  - Temas exclusivos con estética neón, ciberpunk y anime (*Kris Dev*, *Mich Dev*, *Tito Dev*, *ANGX Deltarune*, *Moni Chrome*, etc.).
  - Vinilos de colección animados en tiempo real según la música.
  - Avatar personalizable con recortes de fotos estáticas o **GIFs animados en vivo**.
- 🎚️ **Ecualizador Integrado de 10 Bandas:**
  - Ajuste de frecuencias, refuerzo de graves (*Bass Boost*), espacializador virtual y perfiles de audio guardables.
- ☁️ **Respaldo Privado en Google Drive:**
  - **100% opcional y enfocado en la privacidad.** Guarda y restaura tu perfil, avatar, listas de reproducción, estadísticas de escucha, ecualizaciones y temas usando el almacenamiento privado de tu propia cuenta de Google (`appDataFolder`).
- 📻 **Visualizador de Audio en Tiempo Real:** Motor gráfico de ecualización en vivo optimizado para alto rendimiento con bajo impacto en la batería.
- 📱 **Widgets Interactivos:** Widgets adaptativos para la pantalla de inicio con controles de reproducción directos y lista de canciones.
- 🎄 **Efectos de Temporada:** Animaciones festivas y temas estacionales (Navidad, Nieve, etc.).
- 🔒 **Privacidad Primero:** Sin anuncios invasivos, sin rastreadores de terceros ni recopilación de datos personales.

---

## 🛠️ Tecnologías y Stack Técnico

- **Lenguaje:** [Kotlin](https://kotlinlang.org/)
- **UI:** [Jetpack Compose](https://developer.android.com/jetpack/compose) + Material 3
- **Audio Engine:** [Jetpack Media3 (ExoPlayer)](https://developer.android.com/guide/topics/media/media3) + `MediaSession`
- **Nube y Respaldo:** Google Drive REST API v3 (`drive.appdata`)
- **Concurrencia:** Kotlin Coroutines + `StateFlow` / `SharedFlow`
- **Persistencia Local:** `SharedPreferences` optimizado con serialización JSON
- **Widgets:** Android `AppWidgetProvider` + RemoteViews

---

## 🚀 Compilación e Instalación

### Requisitos Previos
- **Android Studio** Ladybug o superior (2024.2+)
- **JDK:** Java 11 o Java 17
- **SDK Mínimo:** Android 12 (API level 31)
- **SDK Objetivo:** Android 16 (API level 37)

### Pasos para compilar
1. Clona el repositorio:
   ```bash
   git clone https://github.com/CrisHDZ552/Rio_Player.git
   cd Rio_Player
   ```

2. Configura tus contraseñas locales creando o editando el archivo `local.properties` en la raíz del proyecto:
   ```properties
   sdk.dir=C\:\\Ruta\\A\\Tu\\Android\\Sdk
   ADMIN_PASSWORD=TuContraseñaAdmin
   MICH_THEME_PASSWORD=TuContraseñaMich
   TITO_THEME_PASSWORD=TuContraseñaTito
   JOEL_THEME_PASSWORD=TuContraseñaJoel
   ```

3. Compila el proyecto con Gradle:
   ```bash
   ./gradlew assembleDebug
   ```

---

## 🔒 Privacidad y Permisos

Rio Player respeta la privacidad del usuario:
- **`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`:** Usados exclusivamente para escanear y reproducir la música almacenada en tu dispositivo.
- **`POST_NOTIFICATIONS`:** Requerido para mostrar los controles de reproducción en la barra de notificaciones y la pantalla de bloqueo.
- **`INTERNET`:** Usado opcionalmente solo si activas el respaldo en tu Google Drive privado o el pronóstico del clima en la barra superior.

---

## 📄 Licencia

Desarrollado con ❤️ por **CrisHDZ552**. Todos los derechos reservados.
