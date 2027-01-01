package com.oddrelay.altitude.data.model

import androidx.compose.ui.graphics.Color

enum class SummitFlagType(
    val code: String,
    val title: String,
    val subtitle: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val emoji: String
) {
    GOLD(
        code = "GOLD",
        title = "Drapeau d'Or 🪙",
        subtitle = "Drapeau en or classique des conquérants d'altitude.",
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFFFA000),
        emoji = "🪙"
    ),
    PRAYER(
        code = "PRAYER",
        title = "Himalayen 🏔️",
        subtitle = "Drapeaux de prières népalais bénis par le vent.",
        primaryColor = Color(0xFFFF5252),
        secondaryColor = Color(0xFF448AFF),
        emoji = "🏔️"
    ),
    NEON(
        code = "NEON",
        title = "Néon Cyber ⚡",
        subtitle = "Lueur cyberpunk brillante cyan et magenta au sommet.",
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFFFF007F),
        emoji = "⚡"
    ),
    ALPINIST(
        code = "ALPINIST",
        title = "Expédition 🚩",
        subtitle = "Drapeau rouge et blanc traditionnel des grands alpinistes.",
        primaryColor = Color(0xFFE53935),
        secondaryColor = Color(0xFFFFFFFF),
        emoji = "🚩"
    ),
    AURORA(
        code = "AURORA",
        title = "Aurore 🌌",
        subtitle = "Lueurs violettes et vert émeraude des ciels polaires.",
        primaryColor = Color(0xFF7C4DFF),
        secondaryColor = Color(0xFF00E676),
        emoji = "🌌"
    );

    companion object {
        fun fromCode(code: String?): SummitFlagType {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GOLD
        }
    }
}

