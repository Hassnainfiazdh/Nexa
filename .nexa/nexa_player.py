# Re-applies Nexa's edits to LastWave's player code: neumorphic full player (PlayerHost.kt) and mini player
# (MiniPlayer.kt in newer LastWave, PlayerHost.kt in older).
import os,re
D='app/src/main/java/com/lastwave/app/ui/player/'
def rd(n): return open(D+n,'rb').read().decode('utf-8') if os.path.exists(D+n) else None
def wr(n,s): open(D+n,'wb').write(s.encode('utf-8'))
host=rd('PlayerHost.kt')
assert host is not None,'PlayerHost.kt not found'
nl='\r\n' if '\r\n' in host else '\n'
if 'neumorphic.NeuNowPlaying(' not in host:
    old="    FullPlayer("+nl+"        state = state,"+nl+"        progressState = viewModel.progressState,"
    assert host.count(old)==1,'PlayerHost: could not find the FullPlayer call'
    new=nl.join(["    // Nexa: neumorphic/clear-glass player replaces the stock full player",
    "    com.lastwave.app.ui.neumorphic.NeuNowPlaying(","        lyricsState = lyricsState,","        onRetryLyrics = onRetryLyrics,","        state = state,","        progressState = viewModel.progressState,","        player = viewModel.player,","        isLiked = isLiked,","        onToggleLiked = { currentTrack?.let(viewModel::toggleLiked) },","        onCollapse = onCollapse,","        seekbarStyle = settings.seekbarStyle,","    )","    if (false) FullPlayer(","        state = state,","        progressState = viewModel.progressState,"])
    host=host.replace(old,new); wr('PlayerHost.kt',host); print('full player patched')
else: print('full player already patched')
# Nexa fix-ups that must survive merges even when the player swap is present:
# seekbar style wiring.
host=rd('PlayerHost.kt'); nl='\r\n' if '\r\n' in host else '\n'; changed=False
if 'seekbarStyle = settings.seekbarStyle,' not in host.split('if (false) FullPlayer(')[0]:
    a='        onCollapse = onCollapse,'+nl+'    )'+nl+'    if (false) FullPlayer('
    assert host.count(a)==1,'PlayerHost: NeuNowPlaying call not found for seekbarStyle'
    host=host.replace(a,'        onCollapse = onCollapse,'+nl+'        seekbarStyle = settings.seekbarStyle,'+nl+'    )'+nl+'    if (false) FullPlayer(')
    changed=True; print('seekbar style patched')
if changed: wr('PlayerHost.kt',host)
pat=re.compile(r'(?:private |internal )?fun MiniPlayer\(')
done=False
for n in ('MiniPlayer.kt','PlayerHost.kt'):
    s=rd(n)
    if s is None: continue
    m=pat.findall(s)
    if not m: continue
    assert len(m)==1,'%s: more than one MiniPlayer function'%n
    if 'neumorphic.NeuMiniPlayer(' in s: print('mini player already patched'); done=True; break
    nl2='\r\n' if '\r\n' in s else '\n'
    i=pat.search(s).start()
    k=s.index(") {"+nl2,i)+len(") {"+nl2)
    inj=nl2.join(["    // Nexa: neumorphic mini player replaces the stock one (same inputs, same position/animation modifier)",
    "    com.lastwave.app.ui.neumorphic.NeuMiniPlayer(",
    "        state = state, progressState = progressState, onExpand = onExpand, onToggle = onToggle, onNext = onNext,",
    "        bottomPadding = bottomPadding, modifier = modifier,",
    "    )",
    "    return",""])
    wr(n,s[:k]+inj+s[k:]); print('mini player patched in',n); done=True; break
assert done,'could not find the MiniPlayer function'
