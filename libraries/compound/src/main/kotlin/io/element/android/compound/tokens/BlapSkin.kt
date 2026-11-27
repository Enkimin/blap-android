/*
 * Copyright (c) 2026 Blap
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.compound.tokens

import android.content.Context
import androidx.compose.ui.graphics.Color
import io.element.android.compound.tokens.generated.SemanticColors
import io.element.android.compound.tokens.generated.compoundColorsDark
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Blap skins: named sets of colours (and, for two of them, a monospace typeface)
 * chosen on the Themes screen. The same five presets as the desktop client.
 *
 * @param id stored in preferences; matches the desktop client's `data-blap-skin` value.
 * @param monospace true when the skin sets the whole app in monospace type.
 * @param light true for a light skin: it is drawn with the light theme, on Compound's light colour table.
 */
enum class BlapSkin(
    val id: String,
    val title: String,
    val description: String,
    val monospace: Boolean,
    val palette: BlapPalette,
    val light: Boolean = false,
) {
    Blap(
        id = "blap",
        title = "Blap",
        description = "The default. Deep purple-grey with a violet accent.",
        monospace = false,
        palette = BlapPalette(
            main = Color(0xff201e29),
            roomList = Color(0xff1a1922),
            composer = Color(0xff2a2735),
            textPrimary = Color(0xffebeef2),
            accent = Color(0xff7c66e0),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xff9d8bec),
        ),
    ),
    Terminal(
        id = "terminal",
        title = "Terminal",
        description = "Pure black and light grey in monospace type. Red is kept only for warnings and mentions.",
        monospace = true,
        palette = BlapPalette(
            main = Color(0xff000000),
            roomList = Color(0xff000000),
            composer = Color(0xff101010),
            textPrimary = Color(0xffe8e8e8),
            accent = Color(0xffd6d6d6),
            onAccent = Color(0xff000000),
            accent2 = Color(0xff9a9a9a),
        ),
    ),
    Solarized(
        id = "solarized",
        title = "Solarized",
        description = "The classic blue-green dark palette with a teal accent.",
        monospace = false,
        palette = BlapPalette(
            main = Color(0xff002b36),
            roomList = Color(0xff00212b),
            composer = Color(0xff073642),
            textPrimary = Color(0xffeee8d5),
            accent = Color(0xff2aa198),
            onAccent = Color(0xff00212b),
            accent2 = Color(0xff268bd2),
            danger = Color(0xffe5564f),
        ),
    ),
    Vampire(
        id = "vampire",
        title = "Vampire",
        description = "Near-black wine tones with a blood-red accent.",
        monospace = false,
        palette = BlapPalette(
            main = Color(0xff170a0f),
            roomList = Color(0xff11070b),
            composer = Color(0xff241118),
            textPrimary = Color(0xfff3e6e8),
            accent = Color(0xffc2183a),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xff7a1f5c),
            danger = Color(0xffffb347),
        ),
    ),
    Cyberpunk(
        id = "cyberpunk",
        title = "Cyberpunk",
        description = "Black and neon green, set in monospace type throughout.",
        monospace = true,
        palette = BlapPalette(
            main = Color(0xff040805),
            roomList = Color(0xff020503),
            composer = Color(0xff0b150e),
            textPrimary = Color(0xffc9fbd5),
            accent = Color(0xff00ff66),
            onAccent = Color(0xff001a08),
            accent2 = Color(0xff00c2ff),
            danger = Color(0xffff4d7a),
        ),
    ),
    Midnight(
        id = "midnight",
        title = "Midnight",
        description = "Deep navy blues with a bright blue accent.",
        monospace = false,
        palette = BlapPalette(
            main = Color(0xff111a2c),
            roomList = Color(0xff0c1322),
            composer = Color(0xff1a2540),
            textPrimary = Color(0xffe6edf7),
            accent = Color(0xff4c8dff),
            onAccent = Color(0xff04101f),
            accent2 = Color(0xff38c7e8),
            danger = Color(0xfff0697a),
        ),
    ),
    BlapLight(
        id = "blap-light",
        title = "Blap Light",
        description = "The Blap look on a light ground: soft lavender-white with the violet accent.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfffbfaff),
            roomList = Color(0xfff0edf7),
            composer = Color(0xffffffff),
            textPrimary = Color(0xff1d1a29),
            accent = Color(0xff6750d6),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xffa04fd6),
            danger = Color(0xffcc3550),
        ),
    ),
    SolarizedLight(
        id = "solarized-light",
        title = "Solarized Light",
        description = "The light half of Solarized: warm cream with a teal accent.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfffdf6e3),
            roomList = Color(0xffeee8d5),
            composer = Color(0xfffffbef),
            textPrimary = Color(0xff073642),
            accent = Color(0xff1a827a),
            onAccent = Color(0xfffdf6e3),
            accent2 = Color(0xff268bd2),
            danger = Color(0xffdc322f),
        ),
    ),
    GraphiteLight(
        id = "graphite-light",
        title = "Graphite",
        description = "Neutral greys with a dark graphite accent. No colour, just contrast.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfff6f6f7),
            roomList = Color(0xffececee),
            composer = Color(0xffffffff),
            textPrimary = Color(0xff1c1c1f),
            accent = Color(0xff3f3f46),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xff71717a),
            danger = Color(0xffc7362f),
        ),
    ),
    Rose(
        id = "rose",
        title = "Rose",
        description = "Warm blush pinks with a deep rose accent.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfffff7f8),
            roomList = Color(0xfffbeaee),
            composer = Color(0xffffffff),
            textPrimary = Color(0xff2b1820),
            accent = Color(0xffc2336a),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xffe0708f),
            danger = Color(0xffb3261e),
        ),
    ),
    Lavender(
        id = "lavender",
        title = "Lavender",
        description = "Soft purple all the way through, stronger than Blap Light.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfff6f2ff),
            roomList = Color(0xffebe4fb),
            composer = Color(0xfffdfbff),
            textPrimary = Color(0xff231a3a),
            accent = Color(0xff7548cc),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xffb07be6),
            danger = Color(0xffcc3550),
        ),
    ),
    Sky(
        id = "sky",
        title = "Sky",
        description = "Pale blue with a clear sky-blue accent.",
        monospace = false,
        light = true,
        palette = BlapPalette(
            main = Color(0xfff3f9ff),
            roomList = Color(0xffe3f0fc),
            composer = Color(0xffffffff),
            textPrimary = Color(0xff10243a),
            accent = Color(0xff1a70c7),
            onAccent = Color(0xffffffff),
            accent2 = Color(0xff35b0d6),
            danger = Color(0xffc7362f),
        ),
    );


    /** The colour table for this skin. The default skin is Blap's stock dark table, untouched. */
    val colors: SemanticColors by lazy {
        if (this == Blap) compoundColorsDark else blapSkinColors(palette, light)
    }

    companion object {
        fun fromId(id: String?): BlapSkin = entries.firstOrNull { it.id == id } ?: Blap
    }
}

/**
 * The chosen skin, for the whole process.
 *
 * A plain object rather than an injected store because the typeface has to be known
 * before the first text style is built (see [BlapFonts]), which is before DI is up.
 * [init] is called first thing in `Application.onCreate`.
 *
 * Colours follow [current] straight away. The typeface is fixed when the process starts:
 * text styles are built once, so switching between a monospace skin and a regular one
 * takes effect after Blap restarts ([needsRestart]).
 */
object BlapSkins {
    private const val PREFS = "blap_skin"
    private const val KEY = "skin"

    private val state = MutableStateFlow(BlapSkin.Blap)
    val current: StateFlow<BlapSkin> = state.asStateFlow()

    /** Whether this process built its text styles in monospace. */
    var startedMonospace: Boolean = false
        private set

    fun init(context: Context) {
        val skin = BlapSkin.fromId(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
        state.value = skin
        startedMonospace = skin.monospace
    }

    fun select(context: Context, skin: BlapSkin) {
        // commit, not apply: a restart may follow immediately
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, skin.id).commit()
        state.value = skin
    }

    /** True when [skin]'s typeface differs from the one this process is drawing with. */
    fun needsRestart(skin: BlapSkin): Boolean = skin.monospace != startedMonospace
}
