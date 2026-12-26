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
    m=re.search(r'SettingsGroup\(rowCount = (\d+)\) \{ index, position ->(?=\s*when \(index\) \{\s*0 -> SettingsActionCard\(\s*icon = Icons\.AutoMirrored\.(?:Filled|Rounded)\.Send)',s)
    if not m: return None
    n=int(m.group(1)); start=m.start()
    end=s.index('Spacer(Modifier.height(4.dp))',start)
    blk=s[start:end]
    fm=re.search(r'Icons\.(Rounded|Filled)\.Group',blk)
    fam=fm.group(1) if fm else 'Filled'
    def cut(b,pat):
        r=re.compile(pat,re.S)
        if len(r.findall(b))!=1: raise ValueError('row not found: '+pat[:40])
        return r.sub('',b)
    blk=cut(blk,r'\r?\n *1 -> SettingsActionCard\(.*?about\.discord_support"\),\s*\)')
    blk=cut(blk,r'\r?\n *2 -> SettingsActionCard\(.*?about\.more_apps"\),\s*\)')
    insta='''0 -> SettingsActionCard(
                                icon = Icons.%s.Group,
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
                            )'''%fam
    r0=re.compile(r'0 -> SettingsActionCard\(\s*icon = Icons\.AutoMirrored\.(?:Filled|Rounded)\.Send,.*?about\.telegram_support"\),\s*\)',re.S)
    if len(r0.findall(blk))!=1: raise ValueError('row 0 not found')
    blk=r0.sub(lambda m_:insta.replace('\n',nl),blk)
    blk=re.sub(r'(\r?\n *)3 -> (Settings\w+Card\()',r'\g<1>1 -> \2',blk)
    blk=re.sub(r'(\r?\n *)4 -> (Settings\w+Card\()',r'\g<1>2 -> \2',blk)
    blk=blk.replace('SettingsGroup(rowCount = %d)'%n,'SettingsGroup(rowCount = %d)'%(n-2),1)
    return s[:start]+blk+s[end:]
def drop_desktop_row(s):
    if 'about.desktop_app"' not in s: return s
    r=re.compile(r'\s*else -> SettingsActionCard\(\s*icon = Icons\.(?:Filled|Rounded)\.Download,.*?about\.desktop_app"\),\s*\)',re.S)
    if len(r.findall(s))!=1: return None
    return r.sub('',s)
def group3(s):
    r=re.compile(r'SettingsGroup\(rowCount = 3\) \{ index, position ->(\s*when \(index\) \{\s*0 -> SettingsActionCard\(\s*icon = Icons\.(?:Filled|Rounded)\.CloudDownload)',re.S)
    if r.search(s) is None: return s if ('Hassnainfiazdh/Nexa' in s or 'rowCount = 3) { index, position ->' not in s) else None
    return r.sub(r'SettingsGroup(rowCount = 2) { index, position ->\1',s)
def source(s):
    return s.replace('github.com/Clash-Projects/LastWave-native','github.com/Hassnainfiazdh/Nexa').replace('https://github.com/Clash-Projects/LastWave-native"','https://github.com/Hassnainfiazdh/Nexa"')
def more_from_us(s):
    r=re.compile(r'\s*Spacer\(Modifier\.height\(14\.dp\)\)\s*SectionLabel\((?:"More from us"|textContext\.getString\(R\.string\.set_more_from_us\))\)\s*Spacer\(Modifier\.height\(8\.dp\)\)\s*MoreFromUsCard\(.*?\r?\n {20}\)',re.S)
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
    r=re.compile(r'( {12})Row\(verticalAlignment = Alignment\.CenterVertically\) \{\s*Text\(\s*stringResource\(R\.string\.about_made_by\),.*?contentDescription = [^\r\n]*,\s*\)\s*\}',re.S)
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
    if 'shouldShowJoinSupport = false' in s: return s
    a_='val shouldShowJoinSupport = currentSettings != null &&'
    if s.count(a_)!=1: return s if 'shouldShowJoinSupport' not in s else None
    return s.replace(a_,'val shouldShowJoinSupport = false && currentSettings != null &&')
edit('shell/MainShell.kt',[('Join Support popup',join_popup)])
