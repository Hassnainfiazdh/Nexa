# Re-applies Nexa's Appearance-settings edits to LastWave's SettingsScreen.kt
# and SettingsSearchIndex.kt (both CUSTOM files re-taken fresh on merge):
#  - Clear Glass Player toggle (PlayerTheme.NEUMORPHIC vs CLEAR_GLASS)
#  - settings-search entry for it
#  - fix for duplicate when-branch indices in the Appearance group
#    (6/7/8 repeated, 10/11/12 missing) that made Dynamic Now Playing,
#    App Font and Bold Font unreachable.
import re,os
D='app/src/main/java/com/lastwave/app/ui/settings/'

def rd(n): return open(D+n,'rb').read().decode('utf-8')
def wr(n,s): open(D+n,'wb').write(s.encode('utf-8'))

def branch_before(s,title_res):
    idx=s.find('R.string.'+title_res)
    if idx==-1: return None
    m=None
    for cand in re.finditer(r'(\d+) -> SettingsToggleCard\(',s[:idx]):
        m=cand
    return m

s=rd('SettingsScreen.kt'); o=s
nl='\r\n' if '\r\n' in s else '\n'
if 'import com.lastwave.app.data.local.PlayerTheme' not in s:
    a='import com.lastwave.app.data.local.SeekbarStyle'
    assert s.count(a)==1,'SettingsScreen: SeekbarStyle import not found'
    s=s.replace(a,'import com.lastwave.app.data.local.PlayerTheme'+nl+a)
# Duplicate-branch fix (no-op once upstream/this hook has fixed it).
for old,new,title in [(6,9,'settings_dynamic_now_playing'),(7,10,'settings_app_font'),
                      (8,11,'settings_bold_font'),(9,12,'settings_ui_haptics')]:
    m=branch_before(s,title)
    if m and int(m.group(1))==old:
        s=s[:m.start(1)]+str(new)+s[m.end(1):]
        print('appearance branch fixed:',title,old,'->',new)
if '"Player Theme"' not in s:
    # Appearance group is the SettingsGroup whose first row is the theme-mode selector.
    m=re.search(r'SettingsGroup\(rowCount = (\d+)\) \{ index, position ->(?=\s*when \(index\) \{\s*0 -> ThemeModeSelectorCard\()',s)
    assert m,'SettingsScreen: Appearance SettingsGroup not found'
    count=int(m.group(1))
    s=s[:m.start(1)]+str(count+1)+s[m.end(1):]
    row=nl.join([
        '                            %d -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {'%count,
        '                                Text("Player Theme", style = MaterialTheme.typography.titleSmall)',
        '                                Text(',
        '                                    "Neumorphic, Clear Glass, All Glass, or Minty Mint floating card",',
        '                                    style = MaterialTheme.typography.bodySmall,',
        '                                    color = MaterialTheme.colorScheme.onSurfaceVariant,',
        '                                )',
        '                                Spacer(Modifier.height(8.dp))',
        '                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {',
        '                                    FilterChip(',
        '                                        selected = theme?.playerTheme == PlayerTheme.NEUMORPHIC,',
        '                                        onClick = { viewModel.setPlayerTheme(PlayerTheme.NEUMORPHIC) },',
        '                                        label = { Text("Neumorphic", maxLines = 1) },',
        '                                    )',
        '                                    FilterChip(',
        '                                        selected = theme?.playerTheme == PlayerTheme.CLEAR_GLASS,',
        '                                        onClick = { viewModel.setPlayerTheme(PlayerTheme.CLEAR_GLASS) },',
        '                                        label = { Text("Clear Glass", maxLines = 1) },',
        '                                    )',
        '                                    FilterChip(',
        '                                        selected = theme?.playerTheme == PlayerTheme.TOTAL_GLASS,',
        '                                        onClick = { viewModel.setPlayerTheme(PlayerTheme.TOTAL_GLASS) },',
        '                                        label = { Text("All Glass", maxLines = 1) },',
        '                                    )',
        '                                }',
        '                            }',
        '',
    ])
    m2=branch_before(s,'settings_collapsing_nav_bar')
    assert m2,'SettingsScreen: collapsing nav row not found'
    # Insert at line start of that branch.
    start=s.rfind(nl,0,m2.start())+len(nl)
    s=s[:start]+row+s[start:]
    print('clear glass player row added at index',count)
if s!=o: wr('SettingsScreen.kt',s)

s=rd('SettingsSearchIndex.kt'); o=s
nl='\r\n' if '\r\n' in s else '\n'
if 'appearance.player_theme' not in s:
    anchor=nl.join([
        '            add(',
        '                SettingsEntry(',
        '                    id = "appearance.md3_nav_bar",',
    ])
    assert s.count(anchor)==1,'SettingsSearchIndex: md3_nav_bar entry not found'
    entry=nl.join([
        '            add(',
        '                SettingsEntry(',
        '                    id = "appearance.player_theme",',
        '                    title = "Player Theme",',
        '                    subtitle = "Neumorphic, Clear Glass, All Glass, or Minty Mint floating card",',
        '                    keywords = listOf(',
        '                        "clear glass", "total glass", "glass player", "ios 27", "ios glass", "player theme",',
        '                        "neumorphic", "frosted player", "translucent player"',
        '                    ),',
        '                    icon = Icons.Filled.BubbleChart,',
        '                    iconContainer = { MaterialTheme.colorScheme.primaryContainer },',
        '                    iconTint = { MaterialTheme.colorScheme.onPrimaryContainer },',
        '                    parentTab = SettingsTab.APPEARANCE,',
        '                    section = "Appearance",',
        '                    type = EntryType.TOGGLE,',
        '                )',
        '            )',
        '',
    ])
    s=s.replace(anchor,entry+anchor)
    print('clear glass player search entry added')
if s!=o: wr('SettingsSearchIndex.kt',s)
