#!/bin/bash
# Сборка APK без Gradle: aapt2 -> javac -> d8 -> zip -> zipalign -> apksigner.
# Только JDK 17: с 25-й d8 падает, а javac 25 даёт байткод, который d8 не читает.
set -euo pipefail
cd "$(dirname "$0")"
export ANDROID_HOME=${ANDROID_HOME:-/home/dusky/.agent-work/tmp/sdk}
JDK=${JDK:-/usr/lib/jvm/java-17-openjdk-amd64}
export JAVA_HOME=$JDK
export PATH=$JDK/bin:$PATH
BT=$ANDROID_HOME/build-tools/34.0.0
JAR=$ANDROID_HOME/platforms/android-34/android.jar
NAME=${1:-schedule}

rm -rf out/gen out/classes out/dex out/base.apk
mkdir -p out/gen out/classes out/dex

"$BT/aapt2" compile --dir app/src/main/res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$JAR" \
  --manifest app/src/main/AndroidManifest.xml -R out/res.zip \
  --java out/gen --auto-add-overlay \
  --min-sdk-version 23 --target-sdk-version 34 \
  --version-code 10 --version-name 2.8

javac -source 17 -target 17 -Xlint:-options -cp "$JAR" -d out/classes \
  $(find out/gen app/src/main/java -name "*.java") 2>&1 | grep -v '^Note' || true

"$BT/d8" --lib "$JAR" --min-api 23 --output out/dex $(find out/classes -name '*.class')

cp out/base.apk out/unsigned.apk
python3 - <<'PY'
import zipfile
z = zipfile.ZipFile('out/unsigned.apk', 'a', zipfile.ZIP_DEFLATED)
z.write('out/dex/classes.dex', 'classes.dex')
z.close()
PY
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk
[ -f out/test.keystore ] || keytool -genkeypair -keystore out/test.keystore \
  -storepass android -keypass android -alias test -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Schedule Test"
"$BT/apksigner" sign --ks out/test.keystore --ks-pass pass:android --key-pass pass:android \
  --out "out/$NAME.apk" out/aligned.apk
"$BT/apksigner" verify "out/$NAME.apk"
echo "OK: out/$NAME.apk"
