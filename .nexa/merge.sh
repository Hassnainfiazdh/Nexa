#!/usr/bin/env bash
# Brings a new LastWave release into Nexa: diff(LastWave old -> new), both rebranded the same way, applied to this repo.
set -euo pipefail
LATEST_TAG="$1"
ROOT="$(pwd)"
URL="${UPSTREAM_URL:-https://github.com/Clash-Projects/LastWave-native.git}"
BASE="$(cat .nexa/base_sha)"
git remote get-url upstream >/dev/null 2>&1 || git remote add upstream "$URL"
git fetch -q --no-tags upstream main "+refs/tags/${LATEST_TAG}:refs/nexa/up-tag"
NEW="$(git rev-parse 'refs/nexa/up-tag^{commit}')"
rm -rf /tmp/nb /tmp/nn; mkdir -p /tmp/nb /tmp/nn
git archive "$BASE" | tar -x -C /tmp/nb
git archive "$NEW" | tar -x -C /tmp/nn
for d in /tmp/nb /tmp/nn; do
  (cd "$d" && python3 "$ROOT/.nexa/nexa_patch.py" >/dev/null && python3 "$ROOT/.nexa/nexa_updater.py" >/dev/null)
done
cd /tmp
diff -ruN --exclude=.github --exclude=Screenshot --exclude='*.md' --exclude='*.png' --exclude='*.webp' --exclude='*.jpg' \
  --exclude='*.ttf' --exclude='*.otf' --exclude='*.jar' --exclude='*.so' --exclude='*.ogg' --exclude='*.mp3' nb nn > /tmp/up.patch || true
cd "$ROOT"
patch -p1 -N --fuzz=3 --no-backup-if-mismatch < /tmp/up.patch
if find . -name '*.rej' | grep -q .; then echo "MERGE CONFLICTS:"; find . -name '*.rej'; exit 1; fi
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
python3 .nexa/nexa_updater.py
echo -n "$NEW" > .nexa/base_sha
echo -n "$LATEST_TAG" > .nexa/last_tag
echo "Merged LastWave $LATEST_TAG"
