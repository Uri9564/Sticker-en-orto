package ar.stickerito.personal;
import android.app.*;
import android.content.*;
import android.content.res.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

public class Main extends Activity {
 static final String AUTH="ar.stickerito.personal.packs";
 WebView web;
 ValueCallback<Uri[]> pending;
 public void onCreate(Bundle b){
  super.onCreate(b);
  web=new WebView(this); setContentView(web);
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setMediaPlaybackRequiresUserGesture(false);
  web.getSettings().setAllowFileAccess(false);
  web.getSettings().setAllowContentAccess(true);
  web.addJavascriptInterface(this,"StickerAndroid");
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb, FileChooserParams p){
    if(pending!=null)pending.onReceiveValue(null);
    pending=cb;
    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,p.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE);
    List<String> types=Arrays.asList(p.getAcceptTypes());
    if(types.contains("audio/*"))pick.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"audio/*","application/ogg"});
    else if(types.contains("video/*")&&!types.contains("image/*"))pick.setType("video/*");
    else pick.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});
    startActivityForResult(pick,1);return true;
   }
  });
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    Uri u=r.getUrl();
    try{
     if(u.toString().equals("https://stickerito.invalid/"))return new WebResourceResponse("text/html","UTF-8",getAssets().open("index.html"));
     if("stickerito.invalid".equals(u.getHost())&&"/media".equals(u.getPath())){
      String id=u.getQueryParameter("id");
      if(!id.matches("[0-9]{1,22}"))throw new IOException();
      JSONObject m;
      try(Scanner s=new Scanner(connect("https://api.fxtwitter.com/i/status/"+id).getInputStream(),"UTF-8")){
       m=new JSONObject(s.useDelimiter("\\A").next()).getJSONObject("tweet").getJSONObject("media");
      }
      JSONArray list=m.optJSONArray("all");
      if(list==null||list.length()==0){
       list=new JSONArray();
       for(String group:new String[]{"videos","photos"}){
        JSONArray items=m.optJSONArray(group);
        if(items!=null)for(int i=0;i<items.length();i++)list.put(items.get(i));
       }
      }
      return new WebResourceResponse("application/json","UTF-8",new ByteArrayInputStream(list.toString().getBytes("UTF-8")));
     }
     if("stickerito.invalid".equals(u.getHost())&&"/asset".equals(u.getPath())){
      String url=u.getQueryParameter("url");
      if(!url.startsWith("https://video.twimg.com/")&&!url.startsWith("https://pbs.twimg.com/"))throw new IOException();
      HttpURLConnection h=connect(url);
      String mime=h.getContentType();
      if(!Arrays.asList("video/mp4","image/png","image/webp","image/jpeg","image/gif").contains(mime)||h.getContentLengthLong()>60000000)throw new IOException();
      return new WebResourceResponse(mime,null,h.getInputStream());
     }
    }catch(Exception ignored){}
    return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
   }
  });
  web.loadUrl("https://stickerito.invalid/");
 }
 static HttpURLConnection connect(String url)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
  h.setConnectTimeout(9000);h.setReadTimeout(18000);h.setInstanceFollowRedirects(false);
  h.setRequestProperty("User-Agent","Stickerito/1.0");
  if(h.getResponseCode()!=200)throw new IOException();return h;
 }
 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==1&&pending!=null){
   ArrayList<Uri> picked=new ArrayList<>();
   if(result==RESULT_OK&&data!=null){
    ClipData clips=data.getClipData();
    if(clips!=null){
     for(int i=0;i<clips.getItemCount();i++)picked.add(clips.getItemAt(i).getUri());
    }else if(data.getData()!=null)picked.add(data.getData());
   }
   picked.removeIf(item->item==null||!"content".equals(item.getScheme()));
   pending.onReceiveValue(picked.isEmpty()?null:picked.toArray(new Uri[0]));pending=null;
  }
  if(request==2&&result!=RESULT_OK)toast("No se agregó el paquete. Podés volver a intentarlo.");
 }
 void toast(String msg){runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
 @JavascriptInterface public void addPack(String payload,boolean animated,boolean business){
  try{
   JSONObject pack=new JSONObject(payload);
   JSONArray a=pack.getJSONArray("stickers");
   if(a.length()<3||a.length()>30)throw new IOException();
   String id=(animated?"a":"f")+System.currentTimeMillis();
   File dir=new File(getFilesDir(),id);
   if(!dir.mkdir())throw new IOException();
   for(int i=0;i<a.length();i++){
    JSONObject entry=a.getJSONObject(i);
    if(entry.has("sound")){
     byte[] sound=android.util.Base64.decode(entry.getString("sound"),0);
     if(sound.length<48||sound.length>256000||sound[0]!='O'||sound[1]!='g'||sound[2]!='g'||sound[3]!='S')throw new IOException();
     try(FileOutputStream out=new FileOutputStream(new File(dir,i+".opus"))){out.write(sound);}
    }
    byte[] bytes=android.util.Base64.decode(entry.getString("image"),0);
    if(bytes.length>(animated?500000:100000))throw new IOException();
    try(FileOutputStream out=new FileOutputStream(new File(dir,i+".webp"))){out.write(bytes);}
   }
   try(FileOutputStream out=new FileOutputStream(new File(dir,"tray.png"))){out.write(android.util.Base64.decode(pack.getString("tray"),0));}
   runOnUiThread(()->{
    Intent it=new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").setPackage(business?"com.whatsapp.w4b":"com.whatsapp");
    it.putExtra("sticker_pack_id",id).putExtra("sticker_pack_authority",AUTH).putExtra("sticker_pack_name","Stickerito");
    try{startActivityForResult(it,2);}catch(Exception e){toast("Revisá si tenés instalada la versión de WhatsApp elegida.");}
   });
  }catch(Exception e){toast("No pudimos guardar el paquete.");}
 }
 public static class Packs extends ContentProvider{
  public boolean onCreate(){return true;}
  public Cursor query(Uri u,String[] p,String s,String[] a,String order){
   List<String> path=u.getPathSegments();
   if(path.isEmpty())return null;
   String key=path.get(0);
   if(key.equals("stickers")){
    MatrixCursor rows=new MatrixCursor(new String[]{"sticker_file_name","sticker_emoji","sticker_accessibility_text","sticker_sound_file_name"});
    if(path.size()!=2||!path.get(1).matches("[af][0-9]+"))return rows;
    File dir=new File(getContext().getFilesDir(),path.get(1));
    for(int i=0;i<30&&new File(dir,i+".webp").isFile();i++){
     String audio=new File(dir,i+".opus").isFile()?i+".opus":null;
     rows.addRow(new Object[]{i+".webp","😊","Sticker "+(i+1),audio});
    }
    return rows;
   }
   if(!key.equals("metadata"))return null;
   MatrixCursor rows=new MatrixCursor("sticker_pack_identifier sticker_pack_name sticker_pack_publisher sticker_pack_icon android_play_store_link ios_app_download_link sticker_pack_publisher_email sticker_pack_publisher_website sticker_pack_privacy_policy_website sticker_pack_license_agreement_website image_data_version whatsapp_will_not_cache_stickers animated_sticker_pack".split(" "));
   File[] dirs=getContext().getFilesDir().listFiles();if(dirs!=null)for(File f:dirs){
    String id=f.getName();
    if(id.matches("[af][0-9]+")&&(path.size()==1||path.get(1).equals(id))&&new File(f,"tray.png").exists())
     rows.addRow(new Object[]{id,"Stickerito","Stickerito","tray.png","","","","","","","1",0,id.startsWith("a")?1:0});
   }
   return rows;
  }
  public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
   List<String> p=u.getPathSegments();
   if(p.size()!=3||!p.get(0).equals("stickers_asset")||!p.get(1).matches("[af][0-9]+")||!p.get(2).matches("tray[.]png|([0-9]|[12][0-9])[.](webp|opus)"))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(new File(new File(getContext().getFilesDir(),p.get(1)),p.get(2)),ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public String getType(Uri u){
   if(u.getPath().endsWith(".opus"))return "audio/ogg";
   if(u.getPath().startsWith("/stickers_asset/"))return u.getPath().endsWith(".png")?"image/png":"image/webp";
   return "vnd.android.cursor."+(u.getPath().startsWith("/metadata/")?"item":"dir")+"/vnd."+AUTH+"."+u.getPathSegments().get(0);
  }
  public int delete(Uri u,String s,String[] a){return 0;}
  public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
  public Uri insert(Uri u,ContentValues v){return null;}
 }
}
