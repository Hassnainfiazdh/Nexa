import re
p='app/src/main/java/com/lastwave/app/data/update/AppUpdateManager.kt'
s=open(p,'rb').read().decode('utf-8')
o=s
s=re.sub(r'        // Nexa: never contact the original LastWave releases page\r?\n        val updatesOff.*?\r?\n            return\r?\n        }\r?\n','',s,flags=re.S)
s=s.replace('Clash-Projects/LastWave-native','Hassnainfiazdh/Nexa').replace('"LastWave-Android"','"Nexa-Android"')
if s!=o: open(p,'wb').write(s.encode('utf-8')); print('updater now points at the Nexa releases')
else: print('updater already set')
