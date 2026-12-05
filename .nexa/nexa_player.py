# Re-applies Nexa's edits to LastWave's PlayerHost.kt (new neumorphic player + mini player).
p='app/src/main/java/com/lastwave/app/ui/player/PlayerHost.kt'
s=open(p,'rb').read().decode('utf-8')
if 'NeuNowPlaying(' in s and 'neumorphic.NeuMiniPlayer(' in s:
    print('player already patched')
else:
    nl='\r\n' if '\r\n' in s else '\n'
    old="    FullPlayer("+nl+"        state = state,"+nl+"        progressState = viewModel.progressState,"
    assert s.count(old)==1,'PlayerHost: could not find the FullPlayer call'
    new=nl.join(["    // Nexa: neumorphic player replaces the stock full player",
    "    com.lastwave.app.ui.neumorphic.NeuNowPlaying(","        lyricsState = lyricsState,","        onRetryLyrics = onRetryLyrics,","        state = state,","        progressState = viewModel.progressState,","        player = viewModel.player,","        isLiked = isLiked,","        onToggleLiked = { currentTrack?.let(viewModel::toggleLiked) },","        onCollapse = onCollapse,","    )","    if (false) FullPlayer(","        state = state,","        progressState = viewModel.progressState,"])
    s=s.replace(old,new)
    a="private fun MiniPlayer("
    assert s.count(a)==1,'PlayerHost: could not find MiniPlayer'
    i=s.index(a)
    k=s.index(") {"+nl,i)+len(") {"+nl)
    inj=nl.join(["    // Nexa: neumorphic mini player replaces the stock one (same inputs, same position/animation modifier)",
    "    com.lastwave.app.ui.neumorphic.NeuMiniPlayer(",
    "        state = state, progressState = progressState, onExpand = onExpand, onToggle = onToggle, onNext = onNext,",
    "        bottomPadding = bottomPadding, modifier = modifier,",
    "    )",
    "    return",""])
    s=s[:k]+inj+s[k:]
    open(p,'wb').write(s.encode('utf-8'))
    print('player patched')
