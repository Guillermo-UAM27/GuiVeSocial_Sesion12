# Practica: Tarjeta de Perfil Real (Compose)

Implementacion de una app social en Android Jetpack Compose con splash de 3 segundos, perfil no estatico, carga de fotos reales desde galeria y chat funcional local.

## Donde esta el codigo

- `app/src/main/java/ni/edu/uam/practicalayouts/MainActivity.kt`

## Funcionalidades principales

- Entrada con pantalla de bienvenida durante 3 segundos.
- Diseno abstracto con logo al inicio.
- Perfil moderno construido con `Column`, `Row`, `Box`, `Spacer` y `padding`.
- Foto de perfil real: toca el avatar y selecciona una imagen de galeria.
- Feed dinamico: boton `Subir foto` para crear una publicacion con imagen real.
- Tarjetas de publicacion estilo red social con imagen principal y texto.
- Chat funcional local con entrada de texto, envio de mensajes y respuesta automatica.
- Cambio entre secciones `Perfil y fotos` / `Chat`.

## Tecnologias usadas

- Jetpack Compose (Material 3)
- Photo Picker (`ActivityResultContracts.PickVisualMedia`)
- Coil Compose (`AsyncImage`) para mostrar URIs de galeria

## Flujo rapido de uso

1. Abre la app y espera la bienvenida (3 segundos).
2. En `Perfil y fotos`, toca el avatar para cambiar foto de perfil.
3. Pulsa `Subir foto` para agregar una nueva foto al feed.
4. Cambia a `Chat`, escribe un mensaje y pulsa `Enviar`.

## Ejecutar

```powershell
Set-Location "C:\5 Semestre\POO2\Semana 6, 22 de abril"
.\gradlew.bat :app:assembleDebug
```

## Probar

```powershell
Set-Location "C:\5 Semestre\POO2\Semana 6, 22 de abril"
.\gradlew.bat :app:testDebugUnitTest
```

## Vista rapida

Usa el preview `AppPreview` en `MainActivity.kt` para revisar la interfaz sin ejecutar toda la app.
