import re,glob,os
R='app/src/main/res/'
J='app/src/main/java/'
# 1) strings.xml in every language: LastWave -> Nexa (skip URLs, folder paths and the "Made by" credit line)
n_xml=0
for p in glob.glob(R+'values*/strings.xml'):
    raw=open(p,'rb').read().decode('utf-8')
    out=[]
    for ln in raw.split('\n'):
        if 'LastWave' in ln and 'http' not in ln and '/LastWave' not in ln and 'name="about_made_by"' not in ln:
            ln=re.sub(r'(?<![A-Za-z/])LastWave(?![A-Za-z0-9:/_\-])','Nexa',ln); n_xml+=1
        out.append(ln)
    open(p,'wb').write('\n'.join(out).encode('utf-8'))
# 2) visible text inside Kotlin string literals
skip=('http','github','SUBDIR','DIRECTORY_PICTURES','WakeLock','WifiLock','MediaSessionCompat','TAG','import ','package ','sourceLabel = "LastWave Jam"','PROJECT_URL','vendor','DIR_NAME','DEFAULT_DOWNLOAD_FOLDER','USER_AGENT','source = ','LASTWAVE(')
lit=re.compile(r'"((?:[^"\\]|\\.)*)"')
pat=re.compile(r'(?<![A-Za-z/])LastWave(?![A-Za-z0-9:/_\-])')
n_kt=0
for root,_,fs in os.walk(J):
    for f in fs:
        if not f.endswith('.kt'): continue
        p=os.path.join(root,f)
        raw=open(p,'rb').read().decode('utf-8')
        if 'LastWave' not in raw and 'ic_launcher_logo' not in raw: continue
        out=[]; ch=False
        for ln in raw.split('\n'):
            if 'LastWave' in ln and not any(s in ln for s in skip) and not ln.strip().startswith(('//','*','/*')):
                new=lit.sub(lambda m:'"'+pat.sub('Nexa',m.group(1))+'"',ln)
                if new!=ln: ch=True; n_kt+=1; ln=new
            if f=='MusicPlaybackService.kt' and 'setSmallIcon(R.drawable.ic_launcher_logo)' in ln:
                ln=ln.replace('R.drawable.ic_launcher_logo','R.drawable.ic_nexa_notif'); ch=True
            out.append(ln)
        if ch: open(p,'wb').write('\n'.join(out).encode('utf-8'))
# 3) icon background = black (matches the logo art), all launcher variants
p=R+'values/colors.xml'
s=open(p,'rb').read().decode('utf-8')
s=re.sub(r'(<color name="ic_launcher_background(?:_desktop|_white|_black)?">)#[0-9A-Fa-f]{8}(</color>)',r'\1#FF000000\2',s)
open(p,'wb').write(s.encode('utf-8'))
# 4) adaptive icons use the new foreground + themed (monochrome) layer
for p in glob.glob(R+'mipmap-anydpi-v26/*.xml'):
    s=open(p,'rb').read().decode('utf-8')
    s2=re.sub(r'<monochrome android:drawable="[^"]*"','<monochrome android:drawable="@drawable/ic_nexa_mono"',s)
    s2=re.sub(r'<foreground android:drawable="[^"]*"','<foreground android:drawable="@drawable/ic_nexa_fg"',s2)
    if s2!=s: open(p,'wb').write(s2.encode('utf-8'))
# 5) old vector logos are replaced by same-named PNGs
for n in ('ic_launcher_logo','ic_launcher_logo_black','ic_launcher_logo_white','ic_launcher_logo_desktop','ic_lastwave_logo_mono','ic_widget_logo_mark'):
    q=R+'drawable/'+n+'.xml'
    if os.path.exists(q): os.remove(q)

# 6) leftovers that the generic pass skips (URLs / folder names on the same line)
def _edit(path,pairs):
    if not os.path.exists(path): return
    t=open(path,'rb').read().decode('utf-8'); o=t
    for a,b in pairs: t=t.replace(a,b)
    if t!=o: open(path,'wb').write(t.encode('utf-8'))
for p in glob.glob(R+'values*/strings.xml'):
    _edit(p,[('Pictures/LastWave','Pictures/Nexa')])
for root,_,fs in os.walk(J):
    for f in fs:
        p=os.path.join(root,f)
        if f=='FileExportHelper.kt': _edit(p,[('${Environment.DIRECTORY_PICTURES}/LastWave','${Environment.DIRECTORY_PICTURES}/Nexa')])
        elif f=='YouTubePlaylistImportScreen.kt': _edit(p,[('LastWave resolves','Nexa resolves')])
        elif f=='DiscordPresence.kt': _edit(p,[('https://github.com/Clash-Projects/LastWave-Native/blob','https://github.com/Hassnainfiazdh/Nexa/blob'),
            ('https://raw.githubusercontent.com/Clash-Projects/LastWave-Native/main/assets/lastwave_logo.png','https://raw.githubusercontent.com/Hassnainfiazdh/Nexa/main/assets/nexa_logo.png'),
            ('"https://github.com/Clash-Projects/LastWave-Native"','"https://github.com/Hassnainfiazdh/Nexa"')])
print('xml lines:',n_xml,'kotlin lines:',n_kt)
