# Re-applies Nexa's theme hook to LastWave's Theme.kt.
# Colour precedence (Signature vs Dynamic/accent/AMOLED/legacy/now-playing)
# lives in ui/neumorphic/NeuStyle.kt applyNexaTheme(); this hook only routes
# Theme.kt through it and provides LocalPlayerTheme for the player chrome.
import re
p='app/src/main/java/com/lastwave/app/ui/theme/Theme.kt'
s=open(p,'rb').read().decode('utf-8')
nl='\r\n' if '\r\n' in s else '\n'
changed=False
if 'applyNexaTheme' in s:
    print('theme already patched')
else:
    assert 'val isDark' in s,'Theme.kt: isDark not found'
    # Older Nexa hook shape: replace its three lines wholesale.
    old=re.compile(
        r'    val neuAccent = [^\r\n]*\r?\n'
        r'    com\.lastwave\.app\.ui\.neumorphic\.NeuColors\.applyMode\(isDark, neuAccent\)\r?\n'
        r'    val activeColorScheme = com\.lastwave\.app\.ui\.neumorphic\.neuColorScheme\(isDark\)')
    NEW=nl.join([
        '    // Nexa: explicit colour precedence lives in applyNexaTheme (NeuStyle.kt).',
        '    val activeColorScheme = animateColorScheme(',
        '        com.lastwave.app.ui.neumorphic.applyNexaTheme(themeState, isDark),',
        '    )',
    ])
    a='    val activeColorScheme = when {'
    rx=re.compile(r'    val activeColorScheme = animateColorScheme\(.*?\r?\n    \)',re.S)
    if len(old.findall(s))==1:
        s=old.sub(lambda m:NEW,s)
    elif s.count(a)==1:
        s=s.replace(a,nl.join([NEW,'    @Suppress("UNUSED_VARIABLE") val unusedOriginalScheme = when {']))
    elif len(rx.findall(s))==1:
        s=rx.sub(lambda m:NEW,s)
    elif len(re.findall(r'    val activeColorScheme = if \(isDark\)[^\r\n]*',s))==1:
        s=re.sub(r'    val activeColorScheme = if \(isDark\)[^\r\n]*',lambda m:NEW,s)
    else:
        raise AssertionError('Theme.kt: could not find activeColorScheme')
    changed=True
    print('theme patched')
if 'LocalPlayerTheme provides' not in s:
    anchor='                LocalLiquidGlass provides themeState.liquidGlass,'
    assert s.count(anchor)==1,'Theme.kt: LocalLiquidGlass provider not found'
    s=s.replace(anchor,anchor+nl+'                com.lastwave.app.ui.neumorphic.LocalPlayerTheme provides themeState.playerTheme,')
    changed=True
    print('player theme provider patched')
if changed:
    open(p,'wb').write(s.encode('utf-8'))
