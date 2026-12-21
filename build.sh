#!/bin/bash
# Compila Puro senza Android Studio, su Ubuntu/Debian:
#   sudo apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java default-jdk-headless
set -euo pipefail
cd "$(dirname "$0")"
VERSIONE=1.2.0; CODICE=3
V=${1:-base}   # base (predefinita) oppure player
S=app/src/main; O=out; J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf $O; mkdir -p $O/gen $O/classi
sed 's|<manifest |<manifest package="it.iv3hga.puro" |' $S/AndroidManifest.xml > $O/AndroidManifest.xml
if [ "$V" = player ]; then
  sed -n '/<service/,/<\/service>/p' app/src/player/AndroidManifest.xml > $O/servizio.xml
  python3 - $O/AndroidManifest.xml $O/servizio.xml <<'PY'
import sys
m, s = (open(f).read() for f in sys.argv[1:])
m = m.replace("</application>", s + "</application>")
open(sys.argv[1], "w").write(m)
PY
fi
aapt package -f -m -0 arsc -M $O/AndroidManifest.xml -S $S/res -I $J -J $O/gen -F $O/base.apk \
  --min-sdk-version 26 --target-sdk-version 34 --version-code $CODICE --version-name $VERSIONE
javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8 -bootclasspath $J -d $O/classi \
  $(find $S/java $O/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=$O/classes.dex $O/classi
(cd $O && aapt add base.apk classes.dex >/dev/null)
zipalign -f 4 $O/base.apk $O/allineato.apk
[ -f firma.keystore ] || keytool -genkeypair -keystore firma.keystore -storepass puro-iv3hga -alias puro \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Elia Parussini" 
apksigner sign --ks firma.keystore --ks-pass pass:puro-iv3hga --out Puro-$V.apk $O/allineato.apk
rm -f Puro-$V.apk.idsig
apksigner verify Puro-$V.apk && echo "OK: Puro-$V.apk"
