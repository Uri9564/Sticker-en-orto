#!/bin/bash
set -euo pipefail
mkdir -p out/{assets,classes,dex}
SDK="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
if [ ! -f "$SDK/platforms/android-35/android.jar" ] || [ ! -x "$SDK/build-tools/35.0.0/aapt2" ]; then
 sdkmanager "platforms;android-35" "build-tools;35.0.0"
fi
JAR="$SDK/platforms/android-35/android.jar"
export PATH="$SDK/build-tools/35.0.0:$PATH"
cat >out/AndroidManifest.xml <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="ar.stickerito.personal" android:versionCode="5" android:versionName="1.4">
 <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>
 <uses-permission android:name="android.permission.INTERNET"/>
 <queries><package android:name="com.whatsapp"/><package android:name="com.whatsapp.w4b"/></queries>
 <application android:icon="@mipmap/stickerito" android:roundIcon="@mipmap/stickerito" android:label="Stickerito" android:allowBackup="false" android:usesCleartextTraffic="false" android:theme="@android:style/Theme.Material.Light.NoActionBar">
  <activity android:name=".Main" android:exported="true" android:configChanges="orientation|screenSize|keyboardHidden">
   <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
  </activity>
  <provider android:name=".Main$Packs" android:authorities="ar.stickerito.personal.packs" android:exported="true" android:readPermission="com.whatsapp.sticker.READ"/>
 </application>
</manifest>
XML
python3 android/assemble.py
mkdir -p out/res/{drawable,mipmap-anydpi-v26,mipmap-anydpi-v33,values}
cat >out/res/values/colors.xml <<'XML'
<resources><color name="purple">#7142E8</color></resources>
XML
cat >out/res/drawable/smile.xml <<'XML'
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
 <group android:rotation="-12" android:pivotX="54" android:pivotY="54">
  <path android:fillColor="#4823AA" android:pathData="M83,56 A29,29 0,1 0,54,85 Q67,85 83,56Z"/>
  <path android:fillColor="#FFFFFF" android:pathData="M83,53 A29,29 0,1 0,54,82 Q67,82 83,53Z"/>
  <path android:fillColor="#DDD3FF" android:pathData="M83,53 Q57,47 54,82 Q68,81 83,53Z"/>
  <path android:fillColor="#B49AFF" android:pathData="M83,53 Q60,53 54,82 Q62,83 72,70 Q81,60 83,53Z"/>
  <path android:strokeColor="#32176B" android:strokeWidth="5.6" android:strokeLineCap="round" android:pathData="M43,43 L43,47 M59,43 L59,47"/>
  <path android:strokeColor="#32176B" android:strokeWidth="4.6" android:strokeLineCap="round" android:pathData="M40,55 Q49,68 60,55"/>
 </group>
</vector>
XML
cat >out/res/mipmap-anydpi-v26/stickerito.xml <<'XML'
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
 <background android:drawable="@color/purple"/>
 <foreground android:drawable="@drawable/smile"/>
</adaptive-icon>
XML
cat >out/res/drawable/themed.xml <<'XML'
<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
 <group android:rotation="-12" android:pivotX="54" android:pivotY="54">
  <path android:strokeColor="#FFFFFF" android:strokeWidth="4.5" android:strokeLineJoin="round" android:strokeLineCap="round" android:pathData="M81,54 A27,27 0,1 0,54,81 Q74,74 81,54Z M81,54 Q59,54 54,81 M43,43 L43,47 M59,43 L59,47 M40,55 Q49,67 58,55"/>
 </group>
</vector>
XML
sed 's|</adaptive-icon>| <monochrome android:drawable="@drawable/themed"/></adaptive-icon>|' out/res/mipmap-anydpi-v26/stickerito.xml >out/res/mipmap-anydpi-v33/stickerito.xml
aapt2 compile --dir out/res -o out/icons.zip
aapt2 link out/icons.zip -I "$JAR" --manifest out/AndroidManifest.xml -A out/assets -0 webp -o out/base.apk
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR" -d out/classes android/Main.java
d8 --lib "$JAR" --min-api 26 --output out/dex out/classes/ar/stickerito/personal/*.class
(cd out/dex && zip -q ../base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
keytool -genkeypair -keystore out/key.jks -alias stickerito -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname CN=Stickerito
apksigner sign --ks out/key.jks --ks-pass pass:android --out Stickerito.apk out/aligned.apk
apksigner verify --verbose Stickerito.apk
