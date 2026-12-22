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
change(' if(save.href)URL.revokeObjectURL(save.href)',' clipSeconds=span\n if(groupMode)return out\n refreshSound(usingVideo)\n if(save.href)URL.revokeObjectURL(save.href)')
change(' await render()\n}', ' const result=await render()\n if(groupMode)return result\n if(originalBlob)await selectSound(originalBlob,true)\n}')
change("busy=true;info","busy=true;el('soundBox').inert=true;player.pause();info")
change("finally{busy=false;","finally{busy=false;el('soundBox').inert=false;")
Path('out/assets/index.html').write_text(html+Path('android/sound.html').read_text()+Path('android/gallery.html').read_text())
