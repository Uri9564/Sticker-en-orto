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
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="ar.stickerito.personal" android:versionCode="1" android:versionName="1.0">
 <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>
 <uses-permission android:name="android.permission.INTERNET"/>
 <queries><package android:name="com.whatsapp"/><package android:name="com.whatsapp.w4b"/></queries>
 <application android:label="Stickerito" android:allowBackup="false" android:usesCleartextTraffic="false" android:theme="@android:style/Theme.Material.Light.NoActionBar">
  <activity android:name=".Main" android:exported="true" android:configChanges="orientation|screenSize|keyboardHidden">
   <intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
  </activity>
  <provider android:name=".Main$Packs" android:authorities="ar.stickerito.personal.packs" android:exported="true" android:readPermission="com.whatsapp.sticker.READ"/>
 </application>
</manifest>
XML
sed -e 's#</html>##' -e 's#Descargá el WebP.*desde el navegador\.#Elegí WhatsApp o Business y confirmá el paquete. Incluye tu sticker y dos extras para completar el mínimo de tres.#' index.html >out/assets/index.html
cat >>out/assets/index.html <<'HTML'
<style>header{padding-top:36px}footer{padding-bottom:35px}#save,#source{display:none!important}#send{margin-bottom:18px}</style>
<script>
save.insertAdjacentHTML('afterend','<div id="send"><button class="primary" onclick="sendPack(false)">Agregar a WhatsApp</button><button style="margin:auto" onclick="sendPack(true)">Agregar a WhatsApp Business</button><small style="margin-top:12px">Tu sticker + dos extras para completar el paquete</small></div>')
const toggle=()=>el('send').hidden=save.hidden
new MutationObserver(toggle).observe(save,{attributes:true})
async function encoded(blob){
 return new Promise(resolve=>{const f=new FileReader();f.onload=()=>resolve(f.result.split(',')[1]);f.readAsDataURL(blob)})
}
function sendPack(business){run(async()=>{
 info.textContent='Preparando paquete…'
 const a=[await encoded(await (await fetch(save.href)).blob())]
 const c=document.createElement('canvas'),g=c.getContext('2d')
 for(const icon of ['💜','😂']){
  c.width=c.height=512
  const parts=[]
  for(let i=0;i<4;i++){
   g.clearRect(0,0,512,512);g.font='360px sans-serif';g.textAlign='center';g.textBaseline='middle'
   g.fillText(icon,256,[248,220,248,272][i],490)
   parts.push([await new Promise(ok=>c.toBlob(ok,'image/webp',.8)),150])
  }
  a.push(await encoded(duration?await mux(parts):parts[0][0]))
 }
 c.width=c.height=96;g.drawImage(preview,0,0,96,96)
 a.push(c.toDataURL().split(',')[1])
 StickerAndroid.addPack(JSON.stringify(a),!!duration,business)
 info.textContent=''
})}
</script></html>
HTML
aapt2 link -I "$JAR" --manifest out/AndroidManifest.xml -A out/assets -0 webp -o out/base.apk
javac -encoding UTF-8 -source 8 -target 8 -classpath "$JAR" -d out/classes android/Main.java
d8 --lib "$JAR" --min-api 26 --output out/dex out/classes/ar/stickerito/personal/*.class
(cd out/dex && zip -q ../base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
keytool -genkeypair -keystore out/key.jks -alias stickerito -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname CN=Stickerito
apksigner sign --ks out/key.jks --ks-pass pass:android --out Stickerito.apk out/aligned.apk
apksigner verify --verbose Stickerito.apk
