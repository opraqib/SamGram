package com.exteragram.messenger.player.skins

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import com.exteragram.messenger.player.PlayerColors

/**
 * SamGram: native Player Skins framework, first slice.
 *
 * Port direction of Raqib's (@op_raqib) Player Skins plugin: instead of the
 * plugin's Python widget stack, a skin here is a palette/geometry transform
 * applied over exteraGram's existing player components (MusicPlayerSheet,
 * PlayerCoverView, WavySeekBar, PlayerControlsView, LyricsView). Style 0 is
 * the stock look; further skins slot in as new style ids.
 *
 * "Glass" is a neutral-named skin in the direction Abd likes: always-dark
 * two-tone background tinted by the cover colours, white text, pastel accent
 * derived from the cover glow, frosted tonal surfaces. No brand names,
 * logos, fonts or assets from the plugin are used in this slice.
 */
object PlayerSkin {

    const val STYLE_OFF = 0
    const val STYLE_GLASS = 1

    // Cover corner radii (dp) for the Glass skin: tighter card than stock.
    const val GLASS_COVER_RADIUS_DP = 16
    const val GLASS_COMPACT_COVER_RADIUS_DP = 12

    private var cachedShader: LinearGradient? = null
    private var cachedTop = 0
    private var cachedBottom = 0
    private var cachedHeight = 0f

    @JvmStatic
    fun isGlass(style: Int): Boolean = style == STYLE_GLASS

    private fun seedOf(c: PlayerColors): Int =
        if (c.glow[0] != 0) c.glow[0] else c.accent

    /** Two-tone cover-tinted background: lighter tint on top, deep tint below. */
    @JvmStatic
    fun backgroundGradient(c: PlayerColors): IntArray {
        val seed = seedOf(c)
        val second = if (c.glow[2] != 0) c.glow[2] else seed
        val top = ColorUtils.blendARGB(0xFF0B0C0E.toInt(), seed, 0.38f)
        val bottom = ColorUtils.blendARGB(0xFF050607.toInt(), second, 0.22f)
        return intArrayOf(top, bottom)
    }

    /**
     * Derive the Glass palette from the player's current (possibly animated)
     * colours, so cover-colour transitions keep working under the skin.
     */
    @JvmStatic
    fun transformColors(base: PlayerColors): PlayerColors {
        val c = base.copy()
        val seed = seedOf(base)
        val gradient = backgroundGradient(base)
        val bottom = gradient[1]
        val accent = ColorUtils.blendARGB(seed, Color.WHITE, 0.45f)
        c.background = bottom
        c.surfaceContainer = ColorUtils.blendARGB(bottom, Color.WHITE, 0.10f)
        c.text = Color.WHITE
        c.textSecondary = ColorUtils.blendARGB(Color.WHITE, seed, 0.35f)
        c.icon = Color.WHITE
        c.accent = accent
        c.onAccent = bottom
        c.tonal = ColorUtils.blendARGB(bottom, Color.WHITE, 0.16f)
        c.onTonal = Color.WHITE
        c.wave = accent
        c.track = ColorUtils.setAlphaComponent(Color.WHITE, 0x40)
        c.buffer = ColorUtils.setAlphaComponent(Color.WHITE, 0x66)
        c.divider = ColorUtils.setAlphaComponent(Color.WHITE, 0x1F)
        c.dark = true
        return c
    }

    /**
     * Glass palette for the mini player, from its single cover/theme seed.
     * Same transform as the full player; the mini background uses the
     * gradient's lighter top tint so the small capsule reads as frosted
     * dark glass rather than near-black.
     */
    @JvmStatic
    fun miniColors(seed: Int): PlayerColors {
        val base = PlayerColors()
        base.accent = seed
        base.glow[0] = seed
        base.glow[2] = seed
        val c = transformColors(base)
        c.background = backgroundGradient(base)[0]
        return c
    }

    /** Cached vertical gradient shader for the sheet background. */
    @JvmStatic
    fun gradientShader(c: PlayerColors, rect: RectF): Shader {
        val gradient = backgroundGradient(c)
        val height = rect.height()
        val cached = cachedShader
        if (cached == null || cachedTop != gradient[0] || cachedBottom != gradient[1] || cachedHeight != height) {
            cachedShader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                gradient[0], gradient[1], Shader.TileMode.CLAMP
            )
            cachedTop = gradient[0]
            cachedBottom = gradient[1]
            cachedHeight = height
        }
        return cachedShader!!
    }
}
