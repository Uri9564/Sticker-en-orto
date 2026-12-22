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
  web.getSettings().setAllowFileAccess(false);
  web.getSettings().setAllowContentAccess(true);
  web.addJavascriptInterface(this,"StickerAndroid");
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb, FileChooserParams p){
    if(pending!=null)pending.onReceiveValue(null);
    pending=cb;
    Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
    pick.putExtra(Intent.EXTRA_MIME_TYPES,Arrays.asList(p.getAcceptTypes()).contains("audio/*")?new String[]{"audio/*","application/ogg"}:new String[]{"image/*","video/*"});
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
      JSONArray list=m.optJSONArray("videos");
      if(list==null||list.length()==0)list=m.getJSONArray("photos");
      String url=list.getJSONObject(0).getString("url");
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
   pending.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);pending=null;
  }
  if(request==2&&result!=RESULT_OK)toast("No se agregó el paquete. Podés volver a intentarlo.");
 }
 void toast(String msg){runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
 @JavascriptInterface public void addPack(String payload,boolean animated,boolean business){
  try{
   JSONArray a=new JSONArray(payload);
   String id=(animated?"a":"f")+System.currentTimeMillis();
   File dir=new File(getFilesDir(),id);
   if(!dir.mkdir())throw new IOException();
   if(a.length()==5){
    byte[] sound=android.util.Base64.decode(a.getString(4),0);
    if(sound.length<48||sound.length>256000||sound[0]!='O'||sound[1]!='g'||sound[2]!='g'||sound[3]!='S')throw new IOException();
    try(FileOutputStream out=new FileOutputStream(new File(dir,"sound.opus"))){out.write(sound);}
   }
   for(int i=0;i<4;i++){
    byte[] bytes=android.util.Base64.decode(a.getString(i),0);
    try(FileOutputStream out=new FileOutputStream(new File(dir,i==3?"tray.png":i+".webp"))){out.write(bytes);}
   }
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
    boolean audio=path.size()==2&&path.get(1).matches("[af][0-9]+")&&new File(new File(getContext().getFilesDir(),path.get(1)),"sound.opus").isFile();
    for(int i=0;i<3;i++)rows.addRow(new Object[]{i+".webp","😊","Sticker "+(i+1),i==0&&audio?"sound.opus":null});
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
   if(p.size()!=3||!p.get(0).equals("stickers_asset")||!p.get(1).matches("[af][0-9]+")||!Arrays.asList("0.webp","1.webp","2.webp","tray.png","sound.opus").contains(p.get(2)))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(new File(new File(getContext().getFilesDir(),p.get(1)),p.get(2)),ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public String getType(Uri u){
   if(u.getPath().endsWith("/sound.opus"))return "audio/ogg";
   if(u.getPath().startsWith("/stickers_asset/"))return u.getPath().endsWith(".png")?"image/png":"image/webp";
   return "vnd.android.cursor."+(u.getPath().startsWith("/metadata/")?"item":"dir")+"/vnd."+AUTH+"."+u.getPathSegments().get(0);
  }
  public int delete(Uri u,String s,String[] a){return 0;}
  public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
  public Uri insert(Uri u,ContentValues v){return null;}
 }
}
