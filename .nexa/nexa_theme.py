# Re-applies Nexa's theme hook (neumorphic colours, light + black/lime night mode) to LastWave's Theme.kt.
import re
p='app/src/main/java/com/lastwave/app/ui/theme/Theme.kt'
s=open(p,'rb').read().decode('utf-8')
if 'neuAccent' in s:
    print('theme already patched')
else:
    nl='\r\n' if '\r\n' in s else '\n'
    assert 'val isDark' in s,'Theme.kt: isDark not found'
    NEW=["    val neuAccent = if (isDark) com.lastwave.app.ui.neumorphic.NeuColors.Lime else themeState.lightColorScheme.primary",
         "    com.lastwave.app.ui.neumorphic.NeuColors.applyMode(isDark, neuAccent)",
         "    val activeColorScheme = com.lastwave.app.ui.neumorphic.neuColorScheme(isDark)"]
    a="    val activeColorScheme = when {"
    rx=re.compile(r"    val activeColorScheme = animateColorScheme\(.*?\r?\n    \)",re.S)
    if s.count(a)==1:
        assert 'val systemLight' in s,'Theme.kt: systemLight not found'
        NEW[0]="    val neuAccent = if (isDark) com.lastwave.app.ui.neumorphic.NeuColors.Lime else (systemLight ?: themeState.lightColorScheme).primary"
        s=s.replace(a,nl.join(NEW+["    @Suppress(\"UNUSED_VARIABLE\") val unusedOriginalScheme = when {"]))
    elif len(rx.findall(s))==1:
        s=rx.sub(lambda m:nl.join(NEW),s)
    else:
        raise AssertionError('Theme.kt: could not find activeColorScheme')
    open(p,'wb').write(s.encode('utf-8'))
    print('theme patched')
