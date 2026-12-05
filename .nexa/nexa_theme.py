# Re-applies Nexa's theme hook (neumorphic colours, light + black/lime night mode) to LastWave's Theme.kt.
p='app/src/main/java/com/lastwave/app/ui/theme/Theme.kt'
s=open(p,'rb').read().decode('utf-8')
if 'neuAccent' in s:
    print('theme already patched')
else:
    nl='\r\n' if '\r\n' in s else '\n'
    a="    val activeColorScheme = when {"
    assert s.count(a)==1,'Theme.kt: could not find activeColorScheme'
    assert 'val systemLight' in s and 'val isDark' in s,'Theme.kt: systemLight/isDark not found'
    b=nl.join(["    val neuAccent = if (isDark) com.lastwave.app.ui.neumorphic.NeuColors.Lime else (systemLight ?: themeState.lightColorScheme).primary",
    "    com.lastwave.app.ui.neumorphic.NeuColors.applyMode(isDark, neuAccent)",
    "    val activeColorScheme = com.lastwave.app.ui.neumorphic.neuColorScheme(isDark)",
    "    @Suppress(\"UNUSED_VARIABLE\") val unusedOriginalScheme = when {"])
    s=s.replace(a,b)
    open(p,'wb').write(s.encode('utf-8'))
    print('theme patched')
