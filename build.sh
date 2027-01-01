#!/bin/sh
# Gebruik: ./build.sh   (bewaar sleutel.p12 goed: alleen daarmee kun je de app later bijwerken)
set -e; cd "$(dirname "$0")"
[ -f sleutel.p12 ] && [ -f wachtwoord.txt ] || { echo "sleutel.p12 en wachtwoord.txt ontbreken: zet ze eerst in deze map (zie README)"; exit 1; }
 export JAVA_TOOL_OPTIONS_X="$JAVA_TOOL_OPTIONS"
gradle --no-daemon -q paths; . build/paths
rm -rf build/o build/r build/classes; mkdir -p build/o/dex build/r; unzip -qo "$AAPT" aapt2 -d build/o; chmod +x build/o/aapt2
build/o/aapt2 compile --dir app/src/main/res -o build/o/res.zip
build/o/aapt2 link -I "$ANDROID" --manifest app/src/main/AndroidManifest.xml -A app/src/main/assets -0 ttf -0 woff2 --java build/r -o build/o/a.apk build/o/res.zip --auto-add-overlay
gradle --no-daemon -q classes
java -cp "$TOOLS" com.android.tools.r8.D8 --release --min-api 26 --lib "$ANDROID" --output build/o/dex $(find build/classes/java/main -name '*.class')
python3 - <<'P'
import zipfile
i=zipfile.ZipFile('build/o/a.apk'); o=zipfile.ZipFile('build/o/b.apk','w')
E=[(x,i.read(x)) for x in i.infolist()]+[(zipfile.ZipInfo('classes.dex',(2020,1,1,0,0,0)),open('build/o/dex/classes.dex','rb').read())]
for x,b in E:  # onverpakte bestanden uitlijnen op 4 bytes, zoals Android vraagt
    z=zipfile.ZipInfo(x.filename,(2020,1,1,0,0,0)); z.compress_type=x.compress_type if x.filename!='classes.dex' else 8
    if z.compress_type==0: z.extra=b'\0'*((-(o.fp.tell()+30+len(z.filename.encode())))%4)
    o.writestr(z,b)
o.close()
P
javac -cp "$TOOLS" -d build/o Sign.java; java -cp "build/o:$TOOLS" Sign build/o/b.apk build/aya-scroll.apk sleutel.p12 "$(cat wachtwoord.txt)"
build/o/aapt2 dump badging build/aya-scroll.apk | grep -E "^package|sdk|launchable|label=|permission" ; ls -l build/aya-scroll.apk
