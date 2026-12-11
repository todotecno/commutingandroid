# Commuting (BondiMap BA)

App Android de transporte público en tiempo real para CABA: colectivo, subte, tren y premetro.
Diseño: [Figma · BondiMap BA](https://www.figma.com/design/oXROpX5SnooJngCzU6m7cG/BondiMap-BA).

## Estado actual

| Pantalla (Figma) | Estado |
|---|---|
| Home (expandida y minimizada) | Implementada, sin pines ni ruta sobre el mapa |
| Home offline (expandida y minimizada) | Implementada |
| Buscar línea | Implementada, sin datos (ya no se cierra la app al abrirla) |
| Buscar línea offline | Implementada |    
| Seguir línea (colectivo) | Pendiente |
| Seguir subte y tren | Pendiente |

## Funciones
- Mapa MapLibre con tiles de OpenFreeMap.
- Verificación de conexión con la API y estado offline con reintento.
- Panel anclado "Transporte cercano": selector de línea, ETA en vivo y estación cercana.
- Filtro por modo de transporte (afecta el panel).
- Ubicación del usuario: punto azul sobre el mapa y botón "Centrar en mi ubicación" (pide permiso si hace falta).
- Pendiente: filtrar y buscar líneas, planificador de rutas, seguimiento de línea.

## Ubicación y pruebas
- Requiere permiso de ubicación (precisa o aproximada). Si se niega para siempre, el botón abre los ajustes de la app.
- En el emulador no hay ubicación por defecto: en Android Studio, abrir *Extended controls → Location* y enviar una coordenada (por ejemplo Plaza Italia: -34.5987, -58.3838) para ver el punto y probar el botón de centrar.
- Si no aparece el punto, la pantalla muestra arriba del botón de centrar el motivo (permiso, GPS desactivado, buscando o error). Si Google Play Services no devuelve ubicación (pasa en emuladores sin Google APIs y en algunos celulares), la app usa el LocationManager del sistema como respaldo. Para más detalle, filtrar Logcat por `CommutingLocation`.
- Estado sin verificar en dispositivo: el código se revisó leyéndolo, pero no se compiló ni se corrió en un emulador o celular en esta versión. Ver los issues abiertos.

## Datos
La clave de la API del GCBA todavía es un placeholder (`GcbaApi.API_KEY`), así que **la app siempre muestra la pantalla offline**, aunque haya internet.
Para ver la Home online con datos de ejemplo, en `HomeViewModel.cargar()` usar temporalmente:
`val feed = HomeEnLinea(DatosDemo.PINES, DatosDemo.LINEAS, DatosDemo.ESTACION)`

La estación cercana es siempre de ejemplo.

## Stack
Kotlin, Jetpack Compose (Material 3), ViewModel + StateFlow, OkHttp, kotlinx.serialization, MapLibre Native. minSdk 26 / targetSdk 35.

## Cómo correrlo
1. Abrir la carpeta en Android Studio (Ladybug o más nuevo) y sincronizar Gradle.
2. Correr la configuración `app` en un emulador o dispositivo.

Para usar `./gradlew` por consola, generar el wrapper una vez: `gradle wrapper --gradle-version 8.11.1`.

## Estructura
```
app/src/main/java/com/todotecno/commuting/
├── MainActivity.kt
├── data/
│   ├── GcbaApi.kt          # cliente HTTP y modelos de la API
│   ├── BondiRepository.kt  # mapea la API a modelos de la UI
│   ├── HomeModels.kt
│   └── DatosDemo.kt
└── ui/
    ├── CommutingApp.kt
    ├── home/
    │   ├── HomeScreen.kt       # layout de la Home
    │   ├── HomeSheet.kt        # panel anclado y tarjetas
    │   ├── BondiComponents.kt  # header, búsqueda, chips, botones
    │   └── HomeViewModel.kt
    ├── map/MapScreen.kt
    └── theme/                  # colores y tema
```

## Cambios recientes
- **Crash al abrir la búsqueda corregido.** Antes, al abrir la búsqueda el mapa se destruía pero el controlador seguía apuntando a él, y las actualizaciones de GPS lo tocaban después y la app caía. Ahora el mapa queda montado debajo de la búsqueda y el controlador se desconecta explícitamente cuando el mapa se destruye.
- **Punto de ubicación del usuario.** Se dibuja con Compose encima del mapa, usando la proyección de MapLibre para ubicarlo en pantalla. No usa capas GL, que no se renderizaban en algunos celulares. Se actualiza con cada movimiento de cámara y con cada fix del GPS.
- **Botón de centrar.** Si ya hay ubicación, anima la cámara al usuario. Si todavía no hay fix, pide el GPS y centra apenas llega la primera posición. Si el permiso se concede desde el botón, centra después de concederlo.
- Corregidos los 39 errores de `compileDebugKotlin`.
- El `ModalBottomSheet` (bloqueaba el mapa) se reemplazó por un panel anclado.
- Panel rediseñado según Figma; atribución y re-centrado ahora visibles.
- Chips con color por modo y scroll horizontal.
- El modo de cada línea viene de los datos, no del texto del título.
