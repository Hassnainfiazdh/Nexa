import re
p='app/src/main/java/com/lastwave/app/data/update/AppUpdateManager.kt'
s=open(p,'rb').read().decode('utf-8')
o=s
s=re.sub(r'        // Nexa: never contact the original LastWave releases page\r?\n        val updatesOff.*?\r?\n            return\r?\n        }\r?\n','',s,flags=re.S)
s=s.replace('Clash-Projects/LastWave-native','Hassnainfiazdh/Nexa').replace('"LastWave-Android"','"Nexa-Android"')
if s!=o: open(p,'wb').write(s.encode('utf-8')); print('updater now points at the Nexa releases')
else: print('updater already set')

# Nexa: update-dialog buttons must not share one row. GitHub + Remind me later
# + Cancel/Update in a single Row squeezed the primary button into the leftover
# width, stacking "Cancel 10%" letter-by-letter (seen 2026-12-30). Primary
# action goes full-width on its own row, secondary actions below it.
p='app/src/main/java/com/lastwave/app/ui/update/AppUpdateDialog.kt'
try:
    s=open(p,'rb').read().decode('utf-8')
except FileNotFoundError:
    s=None
if s is not None and 'primary action full-width' not in s:
    old='''                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onOpenGitHub) { Text("GitHub") }
                    TextButton(onClick = { onClose(skipThisVersion) }) { Text("Remind me later") }
                    val downloading = info.downloadProgress != null
                    Button(
                        onClick = if (downloading) onCancelDownload else onUpdate,
                        enabled = !info.isInstalling,
                    ) {
                        Text(
                            when {
                                downloading -> "Cancel ${info.downloadProgress}%"
                                info.isInstalling -> "Installing…"
                                info.readyToInstall -> "Install"
                                else -> "Update now"
                            },
                        )
                    }
                }'''
    new='''                // Nexa: primary action full-width on its own row. Sharing one row
                // with GitHub / Remind me later squeezed Cancel into the leftover
                // width, stacking its label letter-by-letter.
                val downloading = info.downloadProgress != null
                Button(
                    onClick = if (downloading) onCancelDownload else onUpdate,
                    enabled = !info.isInstalling,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            downloading -> "Cancel ${info.downloadProgress}%"
                            info.isInstalling -> "Installing…"
                            info.readyToInstall -> "Install"
                            else -> "Update now"
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onOpenGitHub) { Text("GitHub", maxLines = 1, softWrap = false) }
                    TextButton(onClick = { onClose(skipThisVersion) }) {
                        Text("Remind me later", maxLines = 1, softWrap = false)
                    }
                }'''
    if old in s:
        s=s.replace(old,new)
        s=s.replace(
            'Text("Don\'t show again for this version", style = MaterialTheme.typography.bodyMedium)',
            'Text(\n                        "Don\'t show again for this version",\n                        style = MaterialTheme.typography.bodyMedium,\n                        modifier = Modifier.weight(1f),\n                    )')
        open(p,'wb').write(s.encode('utf-8')); print('update dialog button layout fixed')
    else:
        print('WARNING: update dialog layout not recognised; check AppUpdateDialog.kt')

# Nexa: delete the downloaded update APK as soon as the install resolves
# (success/aborted/failed), not only via the init-time cache/updates wipe
# on next app start (added update20, 2026-12-31).
p='app/src/main/java/com/lastwave/app/data/update/AppUpdateManager.kt'
s=open(p,'rb').read().decode('utf-8')
if 'delete the downloaded update APK as soon as' not in s:
    nl='\r\n' if '\r\n' in s else '\n'
    old=nl.join([
        '    internal fun onInstallResult(status: Int, message: String?) {',
        '        _updateInfo.update {',
        '            when (status) {',
        '                PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> it.copy(isInstalling = false)',
        '                else -> it.copy(isInstalling = false, installError = "Install failed" + (message?.let { m -> ": $m" } ?: ""))',
        '            }',
        '        }',
        '    }'])
    new=nl.join([
        '    internal fun onInstallResult(status: Int, message: String?) {',
        '        // Nexa: delete the downloaded update APK as soon as the install',
        '        // resolves (success, aborted or failed) instead of leaving the',
        '        // ~145 MB file in cache until the next app start. The init-time',
        '        // cache/updates wipe remains as a backstop.',
        '        downloadedApk = null',
        '        scope.launch { File(context.cacheDir, "updates").deleteRecursively() }',
        '        _updateInfo.update {',
        '            when (status) {',
        '                PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED ->',
        '                    it.copy(isInstalling = false, readyToInstall = false)',
        '                else -> it.copy(',
        '                    isInstalling = false,',
        '                    readyToInstall = false,',
        '                    installError = "Install failed" + (message?.let { m -> ": $m" } ?: ""),',
        '                )',
        '            }',
        '        }',
        '    }'])
    if old in s:
        open(p,'wb').write(s.replace(old,new).encode('utf-8')); print('update APK cleanup on install result added')
    else:
        print('WARNING: onInstallResult not recognised; check AppUpdateManager.kt')
