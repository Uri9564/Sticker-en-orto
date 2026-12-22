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
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="ar.stickerito.personal" android:versionCode="3" android:versionName="1.2">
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
sed -e 's#</html>##' \
 -e 's#El archivo WebP.*panel de stickers de WhatsApp\.#Elegí el audio, probalo y confirmá el paquete en WhatsApp. El sonido se escucha al tocar el sticker en versiones compatibles.#' \
 -e '/^async function loadMedia(b){/a\ originalBlob=b?.type.startsWith("video/")?b:null' \
 -e '/^ el(.*meta.*textContent=/a\ clipSeconds=span;refreshSound(usingVideo)' \
 -e '/^ await render()$/a\ if(originalBlob)await selectSound(originalBlob,true)' \
 -e 's/busy=true;info/busy=true;el("soundBox").inert=true;player.pause();info/' \
 -e 's/finally{busy=false;/finally{busy=false;el("soundBox").inert=false;/' index.html >out/assets/index.html
cat android/sound.html >>out/assets/index.html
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
 const sound=await prepareSound()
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
 if(sound)a.push(await encoded(sound))
 StickerAndroid.addPack(JSON.stringify(a),!!duration,business)
 info.textContent=''
})}
</script></html>
HTML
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
