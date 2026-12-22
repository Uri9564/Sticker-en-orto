// The preview reads the source directly. Only export builds a WebP.
const live=el('live'),view=live.getContext('2d'),playBtn=el('playClip'),lengthInput=el('clipLength')
const scratch=document.createElement('canvas'),fxPanel=el('fxPanel'),pixel=el('pixels'),drive=el('drive')
let lastTick=-100
let look='none',mirror=false,rotation=0,robot=false,playing=false,loopFrame=0,gifTick=0,gifDrawing=false
let exported=null,captured=null,progressTimer=0,preparingAudio=null,exporting=false
const filters={none:'none',gray:'grayscale(1)',pop:'saturate(2.4) contrast(1.13)',invert:'invert(1)',sepia:'sepia(1)'}
function draw(target,source,w,h){
 const side=target.canvas.width
 const crop=fit.checked
 const shrink=+pixel.value
 const edge=shrink?Math.max(12,Math.round(160/(1+shrink*.7))):side
 const scale=edge/(crop?Math.min(w,h):Math.max(w,h))
 if(shrink){
  if(scratch.width!==edge)scratch.width=scratch.height=edge
  const tiny=scratch.getContext('2d')
  tiny.clearRect(0,0,edge,edge)
  tiny.drawImage(source,(edge-w*scale)/2,(edge-h*scale)/2,w*scale,h*scale)
 }
 target.clearRect(0,0,side,side)
 target.save()
 target.translate(side/2,side/2);target.rotate(rotation*Math.PI/2);target.scale(mirror?-1:1,1)
 target.filter=filters[look]
 if(shrink){
  target.imageSmoothingEnabled=false
  target.drawImage(scratch,-side/2,-side/2,side,side)
 }else target.drawImage(source,-w*scale/2,-h*scale/2,w*scale,h*scale)
 target.restore()
}
const isVideo=()=>media?.tagName==='VIDEO'
function rangeUpdate(){
 const remaining=Math.max(.01,duration-Number(time.value))
 clipSeconds=duration?Math.min(remaining,Number(lengthInput.value)):0
 $('#trim span').textContent=Number(time.value).toFixed(1)+' s'
 el('clipText').textContent=clipSeconds.toFixed(1)+' s'
 el('meta').textContent=duration?'Del segundo '+Number(time.value).toFixed(1)+' al '+(Number(time.value)+clipSeconds).toFixed(1):'Vista previa · 512 × 512'
 if(usingVideo)refreshSound(true)
}
function stopLoop(){
 stopMonitor()
 playing=false;cancelAnimationFrame(loopFrame);playBtn.textContent='▶ Reproducir'
 if(isVideo())media.pause()
}
async function showFrame(t=Number(time.value)){
 if(exporting||groupMode)return
 if(decoder){
  if(gifDrawing)return
  gifDrawing=true
  try{
   const ix=frames.findIndex(end=>end>t)
   const {image}=await decoder.decode({frameIndex:ix<0?frames.length-1:ix})
   if(!exporting)draw(view,image,image.displayWidth,image.displayHeight)
   image.close()
  }finally{gifDrawing=false}
 }else if(isVideo()){
  if(media.readyState>=2)draw(view,media,media.videoWidth,media.videoHeight)
 }else if(media)draw(view,media,media.width,media.height)
}
function tick(now){
 if(!playing||exporting)return
 if(now-lastTick<38){loopFrame=requestAnimationFrame(tick);return}
 lastTick=now
 const start=Number(time.value)
 if(isVideo()){
  if(!media.seeking&&(media.ended||media.currentTime>=start+clipSeconds)){
   media.currentTime=start
   if(media.paused)media.play().catch(stopLoop)
  }
  if(!media.seeking)showFrame()
 }else{
  const phase=Math.max(0,(now-gifTick)/1000)
  if(phase>=clipSeconds){gifTick=now;syncLoop()}
  showFrame(start+phase%clipSeconds)
 }
 loopFrame=requestAnimationFrame(tick)
}
function startLoop(){
 if(!duration||exporting)return
 stopLoop();playing=true;playBtn.textContent='Ⅱ Pausar'
 gifTick=performance.now()
 if(isVideo()){
  media.playbackRate=1
  if(Math.abs(media.currentTime-Number(time.value))>.025)media.currentTime=Number(time.value)
  media.play().then(()=>{if(playing&&!media.seeking)syncLoop()}).catch(stopLoop)
 }else syncLoop()
 loopFrame=requestAnimationFrame(tick)
}
playBtn.onclick=()=>{player.pause();if(playing)stopLoop();else startLoop()}
function scrub(){
 if(exporting)return
 stopLoop();player.pause();rangeUpdate()
 if(isVideo()){
  clearTimeout(progressTimer)
  progressTimer=setTimeout(()=>{if(!exporting&&!playing)media.currentTime=Number(time.value)},55)
 }else showFrame()
}
time.oninput=lengthInput.oninput=scrub
time.onchange=lengthInput.onchange=()=>{clearTimeout(progressTimer);startLoop()}
function refreshEffects(){
 el('pixelsText').textContent=pixel.value==='0'?'Sin pixelar':pixel.value+' / 10'
 el('driveText').textContent=drive.value==='0'?'Normal':drive.value+' / 10'
 el('mirror').setAttribute('aria-pressed',String(mirror))
 el('rotate').textContent='Girar · '+rotation*90+'°'
 el('robot').setAttribute('aria-pressed',String(robot))
 for(const btn of fxPanel.querySelectorAll('[data-look]'))btn.setAttribute('aria-pressed',String(btn.dataset.look===look))
 el('fxOpen').classList.toggle('active',!!(mirror||rotation||look!=='none'||+pixel.value||+drive.value||robot))
 if(!playing)showFrame()
}
el('fxOpen').onclick=()=>{
 fxPanel.hidden=!fxPanel.hidden
 el('fxOpen').setAttribute('aria-expanded',String(!fxPanel.hidden))
 if(!fxPanel.hidden){refreshEffects();fxPanel.scrollIntoView({block:'nearest',behavior:'smooth'})}
}
el('fxClose').onclick=()=>el('fxOpen').click()
for(const btn of fxPanel.querySelectorAll('[data-look]'))btn.onclick=()=>{look=btn.dataset.look;refreshEffects()}
el('mirror').onclick=()=>{mirror=!mirror;refreshEffects()}
el('rotate').onclick=()=>{rotation=(rotation+1)%4;refreshEffects()}
pixel.oninput=fit.onchange=refreshEffects
drive.oninput=()=>{invalidateSound();refreshEffects()}
el('robot').onclick=()=>{robot=!robot;invalidateSound();refreshEffects()}
el('resetFx').onclick=()=>{
 mirror=robot=false;rotation=0;look='none';pixel.value=drive.value=0
 invalidateSound();refreshEffects()
}
async function openEditor(b){
 lengthInput.max=Math.max(.1,Math.min(5,duration));lengthInput.value=lengthInput.max
 el('clipControl').hidden=playBtn.hidden=!duration
 el('trim').hidden=duration<=.2
 el('start').hidden=true;el('edit').hidden=false;el('send').hidden=false
 if(isVideo())media.addEventListener('seeked',()=>{if(!playing&&!exporting)showFrame();else if(playing&&!exporting)syncLoop()})
 rangeUpdate();await showFrame();startLoop();info.textContent=''
 if(originalBlob){
  wakeAudio()
  el('soundName').textContent='Preparando audio del video…'
  preparingAudio=selectSound(b,true,true).finally(()=>{preparingAudio=null})
 }
}
function seekVideo(t){
 if(!media.seeking&&Math.abs(media.currentTime-t)<.002&&media.readyState>=2)return Promise.resolve()
 const done=eventOnce(media,'seeked');media.currentTime=t;return done
}
// Capture in a single forward playback pass. No repeated seeks to distant keyframes.
async function videoFrames(start,span,n){
 const v=media,shots=[],times=[]
 await seekVideo(start)
 const work=document.createElement('canvas')
 work.width=work.height=512
 const context=work.getContext('2d',{willReadFrequently:true})
 function take(){
  draw(context,v,v.videoWidth,v.videoHeight)
  times.push(v.currentTime)
  shots.push(context.getImageData(0,0,512,512))
  info.textContent='Leyendo video · '+Math.round(shots.length*100/n)+' %'
 }
 take()
 try{
  v.playbackRate=1.5
  await new Promise((resolve,reject)=>{
   let done=false,handle=0
   const finish=error=>{
    if(done)return
    done=true;clearTimeout(timeout);clearTimeout(handle);v.removeEventListener('ended',ended)
    if(error)reject(error);else resolve()
   }
   const ended=()=>finish()
   const timeout=setTimeout(()=>finish(Error('No se pudo leer el tramo. Probá otro inicio.')),15000)
   v.addEventListener('ended',ended)
   function next(){
    if(done)return
    try{
     if(v.readyState>=2&&v.currentTime>=start+shots.length*span/n-.015)take()
     if(shots.length>=n||v.ended||v.currentTime>=start+span)return finish()
     handle=setTimeout(next,18)
    }catch(e){finish(e)}
   }
   v.play().then(next,finish)
  })
  v.pause()
  // If playback was throttled, fill only missing sample positions.
  if(shots.length<n*.8){
   const timeline=Array.from({length:n},(_,i)=>start+i*span/n)
   const restored=[]
   for(const t of timeline){
    const j=times.findIndex(s=>Math.abs(s-t)<span/n*.55)
    if(j>=0)restored.push(shots[j])
    else{
     await seekVideo(t)
     draw(context,v,v.videoWidth,v.videoHeight)
     restored.push(context.getImageData(0,0,512,512))
    }
   }
   return restored
  }
  return shots
 }finally{v.pause();v.playbackRate=1;work.width=1}
}
async function collectFrames(span,key){
 if(!groupMode&&captured?.key===key)return captured.shots
 captured=null
 const n=duration?Math.max(2,Math.ceil(span*9)):1,start=Number(time.value)
 let shots=[]
 if(isVideo())shots=await videoFrames(start,span,n)
 else for(let i=0;i<n;i++){
  if(decoder){
   const ix=frames.findIndex(end=>end>start+i*span/n)
   const {image}=await decoder.decode({frameIndex:ix<0?frames.length-1:ix})
   draw(ctx,image,image.displayWidth,image.displayHeight);image.close()
  }else draw(ctx,media,media.width,media.height)
  shots.push(ctx.getImageData(0,0,512,512))
 }
 if(!groupMode)captured={key,shots}
 return shots
}
async function encodeFrames(shots,span){
 const limit=span?499000:99900
 const count=shots.length
 const small=document.createElement('canvas')
 const down=small.getContext('2d')
 const plans=span?[[.66,1,512],[.44,1,420],[.32,.78,340],[.22,.62,280],[.15,.45,208],[.1,.3,144]]:[[.9,1,512],[.64,1,512],[.4,1,448],[.18,1,360]]
 for(const [quality,fraction,res] of plans){
  const total=span?Math.max(2,Math.round(count*fraction)):1
  const list=[]
  let weight=0
  small.width=small.height=res
  for(let i=0;i<total;i++){
   const shot=shots[Math.floor(i*count/total)]
   ctx.putImageData(shot,0,0)
   if(res<512){
    down.clearRect(0,0,res,res);down.drawImage(canvas,0,0,res,res)
    ctx.clearRect(0,0,512,512);ctx.drawImage(small,0,0,512,512)
   }
   const blob=await new Promise(ok=>canvas.toBlob(ok,'image/webp',quality))
   if(blob?.type!=='image/webp')throw Error('Actualizá Android System WebView para guardar WebP.')
   weight+=blob.size+24
   if(weight>limit||(i===2&&weight*total/3>limit*1.35))break
   list.push([blob,Math.max(16,Math.round((i+1)*span*1000/total)-Math.round(i*span*1000/total))])
   info.textContent='Comprimiendo · '+Math.round((i+1)*100/total)+' %'
  }
  if(list.length!==total)continue
  const out=span?await mux(list):list[0][0]
  if(out.size<=limit)return out
 }
 throw Error('El sticker pesa demasiado. Acortá un poco el tramo.')
}
async function render(){
 const span=groupMode?Math.min(5,duration):clipSeconds
 const key=JSON.stringify([time.value,span,fit.checked,pixel.value,look,rotation,mirror])
 if(!groupMode&&exported?.key===key)return exported.out
 clearTimeout(progressTimer);stopLoop();exporting=true;el('edit').inert=true
 try{
  clipSeconds=span
  const shots=await collectFrames(span,key)
  const out=await encodeFrames(shots,span)
  if(!groupMode){
   exported={key,out};captured=null
   el('meta').textContent='512 × 512 · '+Math.ceil(out.size/1024)+' KB'+(span?' · '+span.toFixed(1)+' s':'')
  }
  return out
 }finally{
  exporting=false;el('edit').inert=false
  if(!groupMode&&isVideo())media.currentTime=Number(time.value)
 }
}
