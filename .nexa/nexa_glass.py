# Re-applies Nexa's liquid-glass slab style (update8) to LastWave files that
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

# 2) Liquid navigation bar: slab rim over the rail/pill, clearer rail glass,
#    clear edge present at rest; dispersion forced to zero.
patch('app/src/main/java/com/lastwave/app/ui/shell/LiquidNavigationBar.kt', [
    ('import com.lastwave.app.ui.theme.LocalIsDarkTheme',
     'import com.lastwave.app.ui.neumorphic.liquidGlassSlab\nimport com.lastwave.app.ui.theme.LocalIsDarkTheme'),
    ("""            Modifier.widthIn(max = railMaxWidth)
                .fillMaxWidth().height(railHeight)
                .testTag("liquid_navigation_bar")
                .railShadow(),""",
     """            Modifier.widthIn(max = railMaxWidth)
                .fillMaxWidth().height(railHeight)
                .testTag("liquid_navigation_bar")
                .railShadow()
                .liquidGlassSlab(CircleShape, strong = true, fill = false),"""),
    ('refraction = 0.08f + 0.37f * amount', 'refraction = 0.14f + 0.40f * amount'),
    ('curve = 0.04f + 0.16f * amount', 'curve = 0.08f + 0.16f * amount'),
    ('edge = 0.012f + 0.023f * amount', 'edge = 0.030f + 0.030f * amount'),
    ("""                            // Chromatic separation belongs to manipulation, not rest.
                            dispersion = 0.14f * amount""",
     """                            // Nexa update11: zero color dispersion, clear edge only.
                            dispersion = 0f"""),
    ("""        modifier.railShadow()
            .background(MaterialTheme.colorScheme.surface, CircleShape)""",
     """        modifier.railShadow()
            .liquidGlassSlab(CircleShape, strong = true, fill = false)
            .background(MaterialTheme.colorScheme.surface, CircleShape)"""),
    ('private fun Modifier.navigationRail(state: LiquidState, color: Color, blurRadius: Dp = 12.dp): Modifier = liquid(state) {',
     'private fun Modifier.navigationRail(state: LiquidState, color: Color, blurRadius: Dp = 7.dp): Modifier = liquid(state) {'),
    ('refraction = 0.07f', 'refraction = 0.14f'),
    ('curve = 0.12f', 'curve = 0.20f'),
    ('edge = 0.012f', 'edge = 0.030f'),
    ('saturation = 1.1f', 'saturation = 1.15f'),
    ('dispersion = 0.01f', 'dispersion = 0f'),  # update11: zero dispersion
])

# 3) Fallback navigation (CUSTOM MainShell.kt, re-taken fresh each merge):
#    slab rim on the MD3 bar, the floating dock, the collapsed pill and the
#    selected dock item, whenever Liquid Glass is on.
patch('app/src/main/java/com/lastwave/app/ui/shell/MainShell.kt', [
    ('import com.lastwave.app.ui.theme.liquidGlass\n',
     'import com.lastwave.app.ui.neumorphic.liquidGlassSlab\nimport com.lastwave.app.ui.theme.liquidGlass\n'),
    ("""                        Modifier.liquidGlassChrome(
                            RoundedCornerShape(0.dp),
                            liquidGlass,
                            LiquidGlassPreset.BottomNavigation,
                            backdrop,
                            interactionSource = dockInteraction,
                        )""",
     """                        Modifier.liquidGlassChrome(
                            RoundedCornerShape(0.dp),
                            liquidGlass,
                            LiquidGlassPreset.BottomNavigation,
                            backdrop,
                            interactionSource = dockInteraction,
                        ).liquidGlassSlab(RoundedCornerShape(0.dp), strong = true, fill = false)"""),
    ('modifier = Modifier.liquidGlassChrome(DockShape, liquidGlass, LiquidGlassPreset.BottomNavigation, backdrop, interactionSource = dockInteraction),',
     'modifier = Modifier.liquidGlassChrome(DockShape, liquidGlass, LiquidGlassPreset.BottomNavigation, backdrop, interactionSource = dockInteraction)\n                    .then(if (liquidGlass) Modifier.liquidGlassSlab(DockShape, strong = true, fill = false) else Modifier),'),
    ('modifier = modifier.liquidGlassChrome(CircleShape, liquidGlass, LiquidGlassPreset.BottomNavigation, backdrop),',
     'modifier = modifier.liquidGlassChrome(CircleShape, liquidGlass, LiquidGlassPreset.BottomNavigation, backdrop)\n            .then(if (liquidGlass) Modifier.liquidGlassSlab(CircleShape, strong = true, fill = false) else Modifier),'),
    ("""    Surface(
        onClick = onClick,
        shape = PillShape,
        color = backgroundColor,
        modifier = modifier.height(48.dp),
    ) {""",
     """    Surface(
        onClick = onClick,
        shape = PillShape,
        color = backgroundColor,
        modifier = modifier.height(48.dp)
            .then(
                if (selected && LocalLiquidGlass.current) {
                    Modifier.liquidGlassSlab(PillShape, fill = false)
                } else {
                    Modifier
                },
            ),
    ) {"""),
])
print('glass hook done')
