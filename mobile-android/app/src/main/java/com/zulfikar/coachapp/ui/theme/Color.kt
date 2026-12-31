package com.zulfikar.coachapp.ui.theme

import androidx.compose.ui.graphics.Color

// Dark Athletic Core Palette
val AthleticBackground = Color(0xFF0E0C0F)
val AthleticSurface = Color(0xFF1A1A1A)
val AthleticSurfaceElevated = Color(0xFF252427)
val AthleticOutline = Color(0xFF2E2D30)

val AthleticLime = Color(0xFFA4EB3F)
val AthleticOnLime = Color(0xFF0E0C0F)
val AthleticLimeContainer = Color(0xFF233014)
val AthleticOnLimeContainer = Color(0xFFC8F77A)

val AthleticTextPrimary = Color(0xFFFFFFFF)
val AthleticTextSecondary = Color(0xFF8D8B8E)

// Semantic Status Colors
val StatusOptimal = Color(0xFFA4EB3F)
val StatusCaution = Color(0xFFF59E0B)
val StatusHighRisk = Color(0xFFEF4444)

val StatusCautionContainer = Color(0xFF2E2311)
val StatusHighRiskContainer = Color(0xFF2E1414)
val StatusBlueContainer = Color(0xFF162233)
val StatusOnBlue = Color(0xFF60A5FA)
val StatusNeutralContainer = Color(0xFF252427)

// Compatibility aliases mapped to Dark Athletic tokens so existing screens stay cohesive
val CoachGreenPrimary = AthleticLime
val CoachGreenLight = AthleticLime
val CoachGreenContainer = AthleticLimeContainer
val CoachOnGreenContainer = AthleticOnLimeContainer

val CoachSlateSecondary = AthleticTextSecondary
val CoachSlateLight = AthleticTextSecondary

val CoachAmber = StatusCaution
val CoachAmberContainer = StatusCautionContainer
val CoachOnAmberContainer = StatusCaution

val CoachRed = StatusHighRisk
val CoachRedContainer = StatusHighRiskContainer
val CoachOnRedContainer = StatusHighRisk

val CoachBlueContainer = StatusBlueContainer
val CoachOnBlueContainer = StatusOnBlue

val CoachIndigoContainer = AthleticSurfaceElevated
val CoachOnIndigoContainer = AthleticTextPrimary

val SurfaceLight = AthleticBackground
val CardLight = AthleticSurface
val OutlineLight = AthleticOutline

val SurfaceDark = AthleticBackground
val CardDark = AthleticSurface
val OutlineDark = AthleticOutline
