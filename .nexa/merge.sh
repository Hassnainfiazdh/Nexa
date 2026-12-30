#!/usr/bin/env bash
# Brings a new LastWave release into Nexa: diff(LastWave old -> new), both rebranded the same way, applied to this repo.
# Three files Nexa customises heavily (Theme.kt, PlayerHost.kt, AppUpdateManager.kt) are taken fresh from LastWave and Nexa's edits re-applied.
set -uo pipefail
LATEST_TAG="$1"
ROOT="$(pwd)"
URL="${UPSTREAM_URL:-https://github.com/Clash-Projects/LastWave-native.git}"
BASE="$(cat .nexa/base_sha)"
CUSTOM="app/src/main/java/com/lastwave/app/ui/theme/Theme.kt app/src/main/java/com/lastwave/app/ui/player/PlayerHost.kt app/src/main/java/com/lastwave/app/ui/player/MiniPlayer.kt app/src/main/java/com/lastwave/app/data/update/AppUpdateManager.kt app/src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt app/src/main/java/com/lastwave/app/ui/settings/SettingsAboutSection.kt app/src/main/java/com/lastwave/app/ui/settings/SettingsSearchIndex.kt app/src/main/java/com/lastwave/app/ui/shell/MainShell.kt"
git remote get-url upstream >/dev/null 2>&1 || git remote add upstream "$URL"
git fetch -q --no-tags upstream main "+refs/tags/${LATEST_TAG}:refs/nexa/up-tag" || { echo "MERGE FAILED: could not fetch LastWave"; exit 1; }
NEW="$(git rev-parse 'refs/nexa/up-tag^{commit}')"
# the version Nexa is currently based on may live on a release branch, not on main: fetch it by tag, then by commit id
LAST_TAG="$(cat .nexa/last_tag 2>/dev/null || true)"
if ! git cat-file -e "${BASE}^{commit}" 2>/dev/null; then
  [ -n "$LAST_TAG" ] && git fetch -q --no-tags upstream "+refs/tags/${LAST_TAG}:refs/nexa/base-tag" 2>/dev/null || true
fi
if ! git cat-file -e "${BASE}^{commit}" 2>/dev/null; then
  git fetch -q --no-tags upstream "$BASE" 2>/dev/null || true
fi
if ! git cat-file -e "${BASE}^{commit}" 2>/dev/null; then
  BASE="$(git rev-parse 'refs/nexa/base-tag^{commit}' 2>/dev/null || true)"
fi
[ -n "$BASE" ] || { echo "MERGE FAILED: could not find the LastWave version Nexa is based on"; exit 1; }
rm -rf /tmp/nb /tmp/nn /tmp/ncust; mkdir -p /tmp/nb /tmp/nn /tmp/ncust
git archive "$BASE" | tar -x -C /tmp/nb || { echo "MERGE FAILED: base commit missing"; exit 1; }
git archive "$NEW" | tar -x -C /tmp/nn
for d in /tmp/nb /tmp/nn; do
  (cd "$d" && python3 "$ROOT/.nexa/nexa_patch.py" >/dev/null && python3 "$ROOT/.nexa/nexa_updater.py" >/dev/null)
done
for f in $CUSTOM; do if [ -f "/tmp/nn/$f" ]; then mkdir -p "/tmp/ncust/$(dirname $f)"; cp "/tmp/nn/$f" "/tmp/ncust/$f"; fi; rm -f "/tmp/nb/$f" "/tmp/nn/$f"; done
cd /tmp
diff -ruN --exclude=.github --exclude=Screenshot --exclude='*.md' --exclude='*.png' --exclude='*.webp' --exclude='*.jpg' \
  --exclude='*.ttf' --exclude='*.otf' --exclude='*.jar' --exclude='*.so' --exclude='*.ogg' --exclude='*.mp3' nb nn > /tmp/up.patch
cd "$ROOT"
patch -p1 -N --fuzz=3 --no-backup-if-mismatch < /tmp/up.patch > /tmp/patch.log 2>&1
echo "patch finished (exit $?)"
if find . -name '*.rej' | grep -q .; then
  echo "MERGE CONFLICTS in these files:"
  for r in $(find . -name '*.rej'); do echo "--- $r"; head -30 "$r"; done
  grep -E "FAILED|can't find file" /tmp/patch.log | head -20
  exit 1
fi
for f in $CUSTOM; do if [ -f "/tmp/ncust/$f" ]; then mkdir -p "$(dirname $f)"; cp "/tmp/ncust/$f" "$f"; fi; done
python3 .nexa/nexa_player.py || { echo "MERGE FAILED: Nexa player hook no longer fits LastWave's code"; exit 1; }
python3 .nexa/nexa_theme.py  || { echo "MERGE FAILED: Nexa theme hook no longer fits LastWave's code"; exit 1; }
python3 .nexa/nexa_updater.py
python3 .nexa/nexa_about.py
python3 .nexa/nexa_settings.py
python3 .nexa/nexa_glass.py || { echo "MERGE FAILED: Nexa liquid-glass hook no longer fits LastWave's code"; exit 1; }
python3 - <<'PY'
import os,re,shutil
exts=('.png','.webp','.jpg','.ttf','.otf','.ogg','.mp3')
owned=re.compile(r'mipmap-[^/]*/ic_launcher|ic_launcher_logo|ic_lastwave_logo_mono|ic_widget_logo_mark|ic_nexa_')
n=0
for r,_,fs in os.walk('/tmp/nn'):
    for f in fs:
        if not f.lower().endswith(exts): continue
        src=os.path.join(r,f); rel=os.path.relpath(src,'/tmp/nn')
        if rel.startswith(('Screenshot','.github')) or owned.search(rel): continue
        old=os.path.join('/tmp/nb',rel)
        if os.path.exists(old) and open(old,'rb').read()==open(src,'rb').read(): continue
        os.makedirs(os.path.dirname(rel) or '.',exist_ok=True); shutil.copy(src,rel); n+=1
print('binary assets copied:',n)
PY
python3 .nexa/nexa_patch.py
echo -n "$NEW" > .nexa/base_sha
echo -n "$LATEST_TAG" > .nexa/last_tag
echo "Merged LastWave $LATEST_TAG"
