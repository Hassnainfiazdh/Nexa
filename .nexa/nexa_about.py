# Nexa: personalises Settings > About (removes LastWave's Telegram/Discord/"More from us"/desktop-app links,
# adds Hassnain Fiaz + Instagram, points Source Code at the Nexa repo, keeps a "based on LastWave" credit).
# Best-effort: if LastWave reshuffles that screen, the edit is skipped with a warning instead of blocking the update.
import re,os
D='app/src/main/java/com/lastwave/app/ui/'
def edit(name,steps):
    p=D+name
    if not os.path.exists(p): print('WARNING: %s not found'%name); return
    s=open(p,'rb').read().decode('utf-8'); o=s
    for label,fn in steps:
        try:
            n=fn(s)
            if n is None: print('WARNING: About edit skipped (anchor not found):',label)
            else: s=n
        except Exception as e: print('WARNING: About edit failed:',label,e)
    if s!=o: open(p,'wb').write(s.encode('utf-8')); print('about page updated in',name)
    else: print('about page: no changes in',name)
NL=r'\r?\n'
def rx(pattern,repl,flags=re.S):
    def f(s):
        r=re.compile(pattern,flags)
        if len(r.findall(s))!=1: return None
        return r.sub(lambda m:repl,s)
    return f
def nl_of(s): return '\r\n' if '\r\n' in s else '\n'
def first_group(s):
    if 'hassnain_fiaz' in s: return s
    nl=nl_of(s)
    r=re.compile(r'SettingsGroup\(rowCount = 4\) \{ index, position ->(?=\s*when \(index\) \{\s*0 -> SettingsActionCard\(\s*icon = Icons\.AutoMirrored\.Filled\.Send).*?(?=\r?\n\s*Spacer\(Modifier\.height\(4\.dp\)\))',re.S)
    if len(r.findall(s))!=1: return None
    new='''SettingsGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> SettingsActionCard(
                                icon = Icons.Filled.Group,
                                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                title = "Hassnain Fiaz",
                                subtitle = "Instagram @hassnain_fiaz",
                                onClick = {
                                    val igIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/hassnain_fiaz"))
                                    if (!startActivitySafely(context, igIntent)) {
                                        viewModel.showToast(context.getString(R.string.toast_no_browser_plain))
                                    }
                                },
                                position = position,
                                isHighlighted = (highlightedSettingId == "about.telegram_support"),
                            )
                            else -> SettingsActionCard(
                                icon = Icons.Filled.Code,
                                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                title = stringResource(R.string.settings_diagnostics),
                                subtitle = stringResource(R.string.settings_diagnostics_sub),
                                onClick = { viewModel.exportDiagnostics() },
                                position = position,
                                isHighlighted = (highlightedSettingId == "about.diagnostics"),
                            )
                        }
                    }'''.replace('\n',nl)
    return r.sub(lambda m:new,s)
def drop_desktop_row(s):
    if 'about.desktop_app"' not in s: return s
    r=re.compile(r'\s*else -> SettingsActionCard\(\s*icon = Icons\.Filled\.Download,.*?about\.desktop_app"\),\s*\)',re.S)
    if len(r.findall(s))!=1: return None
    return r.sub('',s)
def group3(s):
    r=re.compile(r'SettingsGroup\(rowCount = 3\) \{ index, position ->(\s*when \(index\) \{\s*0 -> SettingsActionCard\(\s*icon = Icons\.Filled\.CloudDownload)',re.S)
    if r.search(s) is None: return s if ('Hassnainfiazdh/Nexa' in s or 'rowCount = 3) { index, position ->' not in s) else None
    return r.sub(r'SettingsGroup(rowCount = 2) { index, position ->\1',s)
def source(s):
    return s.replace('github.com/Clash-Projects/LastWave-native','github.com/Hassnainfiazdh/Nexa').replace('https://github.com/Clash-Projects/LastWave-native"','https://github.com/Hassnainfiazdh/Nexa"')
def more_from_us(s):
    r=re.compile(r'\s*Spacer\(Modifier\.height\(14\.dp\)\)\s*SectionLabel\("More from us"\)\s*Spacer\(Modifier\.height\(8\.dp\)\)\s*MoreFromUsCard\(.*?\r?\n {20}\)',re.S)
    if r.search(s) is None: return s if 'MoreFromUsCard(' not in s else None
    return r.sub('',s)
edit('settings/SettingsScreen.kt',[('first group',first_group),('desktop row',drop_desktop_row),('update/source group',group3),('source code link',source),('more from us',more_from_us)])
def about_card(s):
    if 'Made by Hassnain Fiaz' in s and 'ic_flag_pakistan' not in s:
        r0=re.compile(r' {12}Text\(\s*"Made by Hassnain Fiaz",.*?textAlign = TextAlign\.Center,\s*\)',re.S)
        if len(r0.findall(s))==1:
            nl0=nl_of(s)
            rep='            Row(verticalAlignment = Alignment.CenterVertically) {'+nl0+'                Text("Made by Hassnain Fiaz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)'+nl0+'                Spacer(Modifier.width(6.dp))'+nl0+'                Image(painter = painterResource(R.drawable.ic_flag_pakistan), contentDescription = "Pakistan")'+nl0+'            }'
            return r0.sub(lambda m:rep,s)
        return None
    if 'ic_flag_pakistan' in s: return s
    nl=nl_of(s)
    r=re.compile(r'( {12})Row\(verticalAlignment = Alignment\.CenterVertically\) \{\s*Text\(\s*stringResource\(R\.string\.about_made_by\),.*?contentDescription = "India",\s*\)\s*\}',re.S)
    if len(r.findall(s))!=1: return None
    new='''            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Made by Hassnain Fiaz",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(6.dp))
                Image(
                    painter = painterResource(R.drawable.ic_flag_pakistan),
                    contentDescription = "Pakistan",
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Based on LastWave by Clash Projects (GPL-3.0)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )'''.replace('\n',nl)
    return r.sub(lambda m:new,s)
def about_pill(s):
    r=re.compile(r'\r?\n {12}Spacer\(Modifier\.height\(14\.dp\)\)\r?\n {12}Surface\(\r?\n {16}shape = ExpressivePillShape,\r?\n {16}color = MaterialTheme\.colorScheme\.secondaryContainer,\r?\n {16}onClick = \{.*?settings_desktop_app\),.*?\r?\n {12}\}(?=\r?\n)',re.S)
    if r.search(s) is None: return s if 'settings_desktop_app' not in s else None
    return r.sub('',s)
edit('settings/SettingsAboutSection.kt',[('made-by line',about_card),('desktop button',about_pill)])
def drop_search(s):
    r=re.compile(r' {12}add\(\r?\n {16}SettingsEntry\(\r?\n {20}id = "about\.(?:telegram_support|discord_support|more_apps|desktop_app)",.*?\r?\n {16}\)\r?\n {12}\)\r?\n',re.S)
    return r.sub('',s)
edit('settings/SettingsSearchIndex.kt',[('search entries',drop_search)])

def search_sub(s):
    return s.replace('github.com/Clash-Projects/LastWave-native','github.com/Hassnainfiazdh/Nexa')
edit('settings/SettingsSearchIndex.kt',[('search repo link',search_sub)])
def join_popup(s):
    if 'false && shouldShowJoinSupport' in s: return s
    a_='    if (shouldShowJoinSupport) {'
    if s.count(a_)!=1: return s if 'shouldShowJoinSupport' not in s else None
    return s.replace(a_,'    if (false && shouldShowJoinSupport) {')
edit('shell/MainShell.kt',[('Join Support popup',join_popup)])
