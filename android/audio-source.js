// Use the same mixed PCM for monitoring and export. Muting only stops the monitor.
let monitorCtx=null,monitorNode=null,monitorBuffer=null,muted=false,refreshTimer=0,startedAt=0
const muteButton=el('mutePreview')
function wakeAudio(){
 try{
  if(!monitorCtx)monitorCtx=new AudioContext({sampleRate:48000})
  if(monitorCtx.state==='suspended')monitorCtx.resume().catch(()=>{})
 }catch{}
}
function stopMonitor(){
 clearTimeout(refreshTimer)
 if(monitorNode){monitorNode.onended=null;monitorNode.stop();monitorNode.disconnect();monitorNode=null}
 el('listen').textContent='Probar sticker con sonido'
}
function updateMute(){
 muteButton.hidden=!track||!soundOn.checked
 muteButton.textContent=muted?'🔇':'🔊'
 muteButton.setAttribute('aria-label',muted?'Activar sonido de vista previa':'Silenciar vista previa')
 muteButton.setAttribute('aria-pressed',String(muted))
}
function position(){
 if(!playing)return 0
 if(isVideo())return Math.max(0,media.currentTime-Number(time.value))
 return ((performance.now()-gifTick)/1000)%clipSeconds
}
function monitor(at=0){
 stopMonitor()
 if(muted||!soundOn.checked||!track||exporting||groupMode||document.hidden)return
 wakeAudio()
 if(!monitorCtx)return
 if(!monitorBuffer){
  const samples=mixSamples()
  monitorBuffer=monitorCtx.createBuffer(1,samples.length,48000)
  monitorBuffer.copyToChannel(samples,0)
 }
 if(at>=monitorBuffer.duration)return
 const node=monitorCtx.createBufferSource()
 node.buffer=monitorBuffer;node.connect(monitorCtx.destination)
 monitorNode=node;startedAt=monitorCtx.currentTime-at
 node.onended=()=>{node.disconnect();if(node===monitorNode){monitorNode=null;el('listen').textContent='Probar sticker con sonido'}}
 node.start(0,at);el('listen').textContent='Detener sonido'
}
function updateMonitor(){
 const at=monitorNode?monitorCtx.currentTime-startedAt:position()
 const active=playing||!!monitorNode
 stopMonitor();monitorBuffer=null
 if(active&&!groupMode)refreshTimer=setTimeout(()=>monitor(playing?position():at),55)
}
function syncLoop(){
 if(!playing||muted||!soundOn.checked||!track||groupMode||exporting)return
 if(monitorNode&&monitorBuffer.duration>clipSeconds+.025)return
 monitor(0)
}
muteButton.onclick=()=>{
 muted=!muted;updateMute()
 if(muted)stopMonitor()
 else{wakeAudio();monitor(position())}
}
document.addEventListener('visibilitychange',()=>{if(document.hidden){stopMonitor();if(!groupMode&&!exporting&&playing)stopLoop()}})
document.addEventListener('pointerdown',()=>{if(monitorCtx?.state==='suspended')wakeAudio()},{passive:true})
el('listen').onclick=()=>{
 if(monitorNode){stopMonitor();if(playing)stopLoop();return}
 muted=false;updateMute();wakeAudio()
 if(duration)startLoop()
 else monitor(0)
}
function chooseSource(){
 const box=el('audioOptions')
 box.hidden=!box.hidden
 el('pickSound').setAttribute('aria-expanded',String(!box.hidden))
}
el('pickSound').onclick=chooseSource
el('chooseAudio').onclick=()=>soundPick.click()
el('chooseMovie').onclick=()=>el('audioVideo').click()
el('chooseX').onclick=()=>{
 el('audioX').hidden=!el('audioX').hidden
 if(!el('audioX').hidden)el('audioLink').focus()
}
function closeOptions(){
 el('audioOptions').hidden=true;el('audioX').hidden=true
 el('pickSound').setAttribute('aria-expanded','false')
 el('audioResults').replaceChildren()
}
async function takeAudio(blob,title){
 if(preparingAudio)await preparingAudio
 if(await selectSound(blob,false,false,title)){
  closeOptions()
  if(duration)startLoop()
  else monitor()
 }
}
for(const input of [soundPick,el('audioVideo')]){
 input.onchange=()=>{
  const b=input.files[0];input.value=''
  if(b)run(()=>takeAudio(b,input===soundPick?b.name:'Audio de '+b.name))
 }
}
el('useVideo').onclick=()=>run(async()=>{
 if(await selectSound(originalBlob,true)){closeOptions();startLoop()}
})
soundOn.onchange=()=>{
 if(soundOn.checked&&!track){
  soundOn.checked=false
  if(el('audioOptions').hidden)chooseSource()
 }
 refreshSound()
}
offset.oninput=()=>refreshSound(true)
seconds.oninput=()=>refreshSound()
offset.onchange=seconds.onchange=()=>{
 if(duration)startLoop()
 else monitor()
}
el('extractAudio').onclick=()=>run(async()=>{
 const box=el('audioResults');box.replaceChildren()
 info.textContent='Buscando videos de X…'
 const videos=(await readPost(el('audioLink').value)).filter(item=>item.video)
 if(!videos.length)throw Error('Este post no tiene videos disponibles.')
 async function use(item){
  info.textContent='Extrayendo el audio…'
  await takeAudio(await item.get(),'Audio de X · '+item.name)
 }
 if(videos.length===1)return use(videos[0])
 info.textContent='Elegí de qué video querés el audio.'
 for(const item of videos){
  const btn=document.createElement('button')
  if(item.thumb){const img=new Image();img.src=item.thumb;img.alt='';btn.append(img)}
  btn.append(document.createTextNode(item.name))
  btn.onclick=()=>run(()=>use(item))
  box.append(btn)
 }
})
