package com.todotecno.commuting.ui.theme

import androidx.compose.ui.graphics.Color

/** Paleta del diseno BondiMap BA (Figma). */

// Neutros
val BondiInk = Color(0xFF191B22)          // texto principal
val BondiInkMuted = Color(0xFF434653)     // texto secundario
val BondiInkSoft = Color(0xFF737784)      // texto terciario / iconos apagados
val BondiSurface = Color(0xFFFFFFFF)
val BondiSurfaceTint = Color(0xFFF8FAFD)
val BondiSurfaceMuted = Color(0xFFF1F4F9)
val BondiSurfacePale = Color(0xFFEEF2F7)
val BondiOutline = Color(0xFFE2E8F0)
val BondiOutlineStrong = Color(0xFFC3C6D5) // borde del bottom sheet

// Marca
val BondiBrand = Color(0xFF003C90)        // azul CABA
val BondiBrandStrong = Color(0xFF003C8F)
val BondiBrandSoft = Color(0xFFD1E0FF)
val BondiBrandChip = Color(0xFFC0D2FF)

// Modos de transporte
val BondiColectivo = Color(0xFFBA0035)    // lineas de colectivo
val BondiColectivoAmarillo = Color(0xFFFEC700)
val BondiSubte = Color(0xFF00695C)
val BondiTren = Color(0xFFB45309)
val BondiPremetro = Color(0xFF5B21B6)

// Estados
val BondiLive = Color(0xFF22813A)         // "en vivo" / ETA
val BondiLiveBg = Color(0xFFDCFCDE)
val BondiGps = Color(0xFF0EA5E9)          // punto del usuario
val BondiDanger = Color(0xFF93000A)       // sin conexion
val BondiDangerBg = Color(0xFFFFDAD4)
val BondiDangerSoft = Color(0xFFFFDAD6)   // fondo pill / icono offline (Figma Search)
val BondiDisabled = Color(0xFFE1E2EB)     // boton deshabilitado (Figma Search offline)
val BondiEta = Color(0xFF0D6E52)          // ETA verde en vivo (Figma Search)
val BondiWarnInk = Color(0xFF763700)
val BondiWarnBg = Color(0xFFFFDDB8)

// Gradientes de fondo (Figma: page bg - horizontal 0deg gradient)
// Online: linear-gradient(0deg, #FAF8FF, #FAF8FF), linear-gradient(0deg, #FAF8FF, #FAF8FF), #FFFFFF
// Offline: linear-gradient(0deg, #FAF8FF, #FAF8FF), linear-gradient(0deg, #FAF8FF, #FAF8FF), #FFFFFF
val BondiBgGradientStart = Color(0xFFFAF8FF)   // #FAF8FF (primary gradient start - horizontal)
val BondiBgGradientMid = Color(0xFFFAF8FF)     // #FAF8FF (primary gradient mid - horizontal)
val BondiBgGradientEnd = Color(0xFFFFFFFF)     // #FFFFFF (final fallback color)

// Sombras (elevation tokens from Figma)
val BondiShadowBottomSheet = Color(0x1A000000) // #0000001A for bottom sheet shadow
val BondiShadowCard = Color(0x1A000000)        // #0000001A for card shadow
val BondiShadowFloating = Color(0x1F191B22)    // #1F191B22 for floating pills
