from pathlib import Path
html=Path('index.html').read_text()
def change(before,after):
 global html
 assert html.count(before)==1,before
 html=html.replace(before,after)
html=html[:html.index("file.onchange=")]+"</script>"
change('Elegir archivo','Elegir fotos o videos')
change('id="file" type="file"','id="file" multiple type="file"')
change('O arrastralo acá · JPG, PNG, WebP, GIF o MP4','Podés seleccionar varios archivos a la vez')
change('Elegí un archivo o pegá un post público de X. Consultamos FxTwitter para obtener el primer video o GIF del post, o una foto si no hay video.', 'Seleccioná una o varias fotos, videos o GIFs. Si pegás un post público de X, consultamos FxTwitter y podés elegir qué archivos convertir.')
change('El archivo WebP se guarda en tu dispositivo. WhatsApp puede enviarlo como documento si lo compartís desde el navegador. Para las fotos también podés usar Crear en el panel de stickers de WhatsApp.', 'Para editar el sonido o el recorte, elegí un solo archivo. En grupo se separan los stickers fijos y animados. Confirmá cada paquete en WhatsApp y tocá el sticker para escucharlo en versiones compatibles.')
change('async function loadMedia(b){','async function loadMedia(b){\n originalBlob=b?.type.startsWith("video/")?b:null')
change('<img id="preview" alt="Vista previa del sticker">',Path('android/effects.html').read_text())
change('<a class="btn primary" id="save"', '<label id="clipControl">Duración del sticker · <span id="clipText"></span><input type="range" id="clipLength" min=".1" max="5" step=".1" value="5"></label><a class="btn primary" id="save"')
html=html[:html.index('function paint(')]+html[html.index('function eventOnce('):]
html=html[:html.index('async function render()')]+Path('android/editor.js').read_text()+html[html.index('async function loadMedia('):]
change(' await render()\n}', ' if(groupMode)return render()\n document.body.classList.add("editing")\n await openEditor(b)\n}')
change("media.muted=true;", "media.muted=true;media.playsInline=true;")
change("busy=true;info","busy=true;el('soundBox').inert=true;player.pause();info")
change("finally{busy=false;","finally{busy=false;el('soundBox').inert=false;")
Path('out/assets/index.html').write_text(html+Path('android/sound.html').read_text()+'<script>'+Path('android/audio-source.js').read_text()+'</script>\n'+Path('android/gallery.html').read_text())
