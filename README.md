# Commuting (commutingandroid)

App Android de transporte público en tiempo real para CABA.

## Stack base
- Kotlin + Jetpack Compose (Material 3), single-activity
- MapLibre Native + tiles de OpenFreeMap
- minSdk 26 / targetSdk 35, Gradle Kotlin DSL con version catalog (`gradle/libs.versions.toml`)

## Cómo correrlo
1. Abrir la carpeta en Android Studio (Ladybug o más nuevo). Va a sincronizar Gradle y generar el wrapper solo.
2. Correr la configuración `app` en un emulador o dispositivo.

Si querés usar `./gradlew` por consola, generá el wrapper una vez con `gradle wrapper --gradle-version 8.11.1`.

## Estructura
```
app/src/main/java/com/todotecno/commuting/
├── MainActivity.kt        # entrada, edge-to-edge
└── ui/
    ├── CommutingApp.kt    # raíz de la UI / futura navegación
    ├── map/MapScreen.kt   # mapa base MapLibre
    └── theme/Theme.kt     # tema Material 3
```
