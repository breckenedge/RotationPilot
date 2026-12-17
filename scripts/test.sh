#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:?Android SDK required}"
: "${JAVA_HOME:?JDK required}"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
"$JAVA_HOME/bin/javac" --release 17 -cp "$ANDROID_HOME/platforms/android-36/android.jar" -d "$tmp" app/src/main/java/io/github/bockets/rotationpilot/Mode.java tests/ModeTest.java app/src/main/java/io/github/bockets/rotationpilot/RotationCommands.java tests/RotationCommandsTest.java
"$JAVA_HOME/bin/java" -cp "$tmp" io.github.bockets.rotationpilot.ModeTest
"$JAVA_HOME/bin/java" -cp "$tmp" io.github.bockets.rotationpilot.RotationCommandsTest
python3 - <<'PY'
import xml.etree.ElementTree as E
a='{http://schemas.android.com/apk/res/android}'
m=E.parse('app/src/main/AndroidManifest.xml').getroot()
p={e.attrib[a+'name'] for e in m.findall('uses-permission')}
assert p == {'android.permission.SYSTEM_ALERT_WINDOW','android.permission.FOREGROUND_SERVICE','android.permission.FOREGROUND_SERVICE_SPECIAL_USE','android.permission.POST_NOTIFICATIONS','android.permission.RECEIVE_BOOT_COMPLETED','moe.shizuku.manager.permission.API_V23'}, p
app=m.find('application')
assert app.find('provider').attrib[a+'permission']=='android.permission.INTERACT_ACROSS_USERS_FULL'
assert app.attrib[a+'allowBackup']=='false'
for s in app.findall('service'):
    if s.attrib[a+'exported']=='true':
        assert s.attrib[a+'permission'] in ['android.permission.BIND_ACCESSIBILITY_SERVICE','android.permission.BIND_QUICK_SETTINGS_TILE']
c=E.parse('app/src/main/res/xml/accessibility_config.xml').getroot()
for key in ['canRetrieveWindowContent','canPerformGestures','canRequestFilterKeyEvents','canTakeScreenshot']:
    assert c.attrib[a+key]=='false'
print('Manifest permission and service boundary tests passed')
PY
