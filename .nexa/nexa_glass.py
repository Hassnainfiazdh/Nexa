# Re-applies Nexa's real liquid-glass style (update12) to LastWave files that
# a merge re-takes or patches over: the shared glass recipe
# (ui/theme/LiquidGlass.kt), the liquid navigation bar
# (ui/shell/LiquidNavigationBar.kt) and the fallback navigation in the
# CUSTOM ui/shell/MainShell.kt. The slab material itself lives in Nexa-owned
# ui/neumorphic/LiquidGlassSlab.kt and survives merges untouched; this hook
# only re-points upstream surfaces at it and re-tunes the upstream recipe
# from flat frost toward clear refraction (lower blur, stronger lens,
# clear white edge, zero dispersion). Idempotent: safe to run on an already-patched tree.
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def patch(rel, pairs, required=True):
    path = os.path.join(ROOT, rel)
    if not os.path.exists(path):
        assert not required, rel + ' not found'
        print('glass hook: skipping missing', rel)
        return
    s = open(path, 'rb').read().decode('utf-8')
    nl = '\r\n' if '\r\n' in s else '\n'
    changed = False
    for old, new in pairs:
        old = old.replace('\n', nl)
        new = new.replace('\n', nl)
        if new in s and (old not in s or old in new):
            continue
        assert s.count(old) == 1, '%s: anchor not unique/found: %r' % (rel, old[:80])
        s = s.replace(old, new)
        changed = True
    if changed:
        open(path, 'wb').write(s.encode('utf-8'))
        print('glass hook: patched', rel)
    else:
        print('glass hook: already patched', rel)


# 1) Shared recipe: less frost, clearer refraction, more saturation.
patch('app/src/main/java/com/lastwave/app/ui/theme/LiquidGlass.kt', [
    ('const val BLUR_BASE_DP = 12f', 'const val BLUR_BASE_DP = 4f // Nexa update9: clear slab, not flat frost'),
    ('const val BLUR_BRIGHT_DP = 20f', 'const val BLUR_BRIGHT_DP = 8f'),
    ('const val BLUR_DARK_DP = 6f', 'const val BLUR_DARK_DP = 2.5f'),
    ('const val SATURATION = 1.1f', 'const val SATURATION = 1.15f // Nexa update11: clear glass, no colour boost'),
    ('const val LENS_DIVISOR = 6f', 'const val LENS_DIVISOR = 4.5f // Nexa update8: stronger edge refraction'),
    ('const val BLUR_DP = 24f', 'const val BLUR_DP = 16f'),
    ('const val BRIGHTNESS = 0.05f', 'const val BRIGHTNESS = 0.10f'),
    ('const val SATURATION = 1.6f', 'const val SATURATION = 1.2f'),
    ('const val MIN_SCRIM = 0.18f', 'const val MIN_SCRIM = 0.04f // Nexa update9: see-through body, not opaque disc'),
    ('const val MAX_SCRIM = 0.56f', 'const val MAX_SCRIM = 0.22f'),
    ('const val LENS_HEIGHT_DP = 14f', 'const val LENS_HEIGHT_DP = 18f'),
    ('const val LENS_AMOUNT_DP = 28f', 'const val LENS_AMOUNT_DP = 36f'),
])

# 2) Liquid navigation bar: clearer rail glass, zero dispersion.
#    Update12: NO painted slab rim anywhere — navigation already uses the
#    real fletchmckee liquid material, and player/mini-player now use the
#    same material via Nexa-owned ui/neumorphic/ClearGlass.kt.
patch('app/src/main/java/com/lastwave/app/ui/shell/LiquidNavigationBar.kt', [
    ('refraction = 0.08f + 0.37f * amount', 'refraction = 0.14f + 0.40f * amount'),
    ('curve = 0.04f + 0.16f * amount', 'curve = 0.08f + 0.16f * amount'),
    ('edge = 0.012f + 0.023f * amount', 'edge = 0.030f + 0.030f * amount'),
    ("""                            // Chromatic separation belongs to manipulation, not rest.
                            dispersion = 0.14f * amount""",
     """                            // Nexa update11: zero color dispersion, clear edge only.
                            dispersion = 0f"""),
    ('private fun Modifier.navigationRail(state: LiquidState, color: Color, blurRadius: Dp = 12.dp): Modifier = liquid(state) {',
     'private fun Modifier.navigationRail(state: LiquidState, color: Color, blurRadius: Dp = 7.dp): Modifier = liquid(state) {'),
    ('refraction = 0.07f', 'refraction = 0.14f'),
    ('curve = 0.12f', 'curve = 0.20f'),
    ('edge = 0.012f', 'edge = 0.030f'),
    ('saturation = 1.1f', 'saturation = 1.15f'),
    ('dispersion = 0.01f', 'dispersion = 0f'),
])

# 3) PlayerHost (CUSTOM, re-taken fresh each merge): real liquid-glass
#    source for the mini-player + LocalRealGlassState provider.
patch('app/src/main/java/com/lastwave/app/ui/player/PlayerHost.kt', [
    ('import com.lastwave.app.ui.theme.rememberLayerBackdrop',
     'import com.lastwave.app.ui.theme.rememberLayerBackdrop\nimport io.github.fletchmckee.liquid.liquefiable\nimport io.github.fletchmckee.liquid.rememberLiquidState'),
    ('    val miniGlass = LocalLiquidGlass.current && isLiquidGlassBackdropSupported() && !webContentScreen',
     """    val miniGlass = LocalLiquidGlass.current && isLiquidGlassBackdropSupported() && !webContentScreen
    // Nexa update12: real liquid glass for the mini-player, same
    // fletchmckee material as navigation. Content below is the liquefiable
    // source; the mini-player sibling samples it. Clear Glass player theme
    // also gets glass even if the Liquid Glass toggle is off.
    val miniRealGlass = (LocalLiquidGlass.current ||
        com.lastwave.app.ui.neumorphic.LocalPlayerTheme.current ==
        com.lastwave.app.data.local.PlayerTheme.CLEAR_GLASS) &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        !webContentScreen
    val miniLiquidState = if (miniRealGlass) rememberLiquidState() else null"""),
    ('        LocalLiquidGlassBackdrop provides (if (miniGlass) miniBackdrop else null),',
     """        LocalLiquidGlassBackdrop provides (if (miniGlass) miniBackdrop else null),
        com.lastwave.app.ui.neumorphic.LocalRealGlassState provides miniLiquidState,"""),
    ('Box(Modifier.fillMaxSize().liquidGlassSource(if (miniGlass) miniBackdrop else null)) {',
     """Box(
                    Modifier.fillMaxSize()
                        .liquidGlassSource(if (miniGlass) miniBackdrop else null)
                        .then(
                            if (miniLiquidState != null) Modifier.liquefiable(miniLiquidState)
                            else Modifier,
                        ),
                ) {"""),
])

# 4) Accent hex must stay visible with Signature on (update12), so the
#    picked accent applies in the player instead of forced lime.
patch('app/src/main/java/com/lastwave/app/data/repository/ThemeRepository.kt', [
    ('            accentColorHex = if (isLastWave) "#C9FB00" else prefs.accentColor,',
     """            // Nexa update12: keep the user's picked accent hex visible even
            // with Signature on, so applyNexaTheme can apply it and Settings
            // checkmarks match what the player actually uses.
            accentColorHex = prefs.accentColor,"""),
    # Dynamic Now Playing must work with Signature on (update16): the
    # !isLastWave gate made the toggle do nothing (on/off identical).
    ('        val nowPlayingActive = misc.dynamicNowPlayingEnabled && nowPlaying != null && !isLastWave',
     """        // Nexa update16: Dynamic Now Playing must work with Signature on too —
        // the !isLastWave gate made the toggle do nothing (on/off identical).
        val nowPlayingActive = misc.dynamicNowPlayingEnabled && nowPlaying != null"""),
], required=False)
print('glass hook done')
