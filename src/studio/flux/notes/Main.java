package studio.flux.notes;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.webkit.*;
import android.graphics.*;
import android.media.*;
import org.json.JSONArray;
import java.util.zip.*;
import android.view.HapticFeedbackConstants;
import java.io.*;
import org.json.JSONObject;

public final class Main extends Activity {
 WebView view;
 android.widget.FrameLayout frame;
 android.view.View statusFill;
 int topColor=0xff1c1c1e,bottomColor=0xff25272a;
 android.animation.ValueAnimator tint;
 void paintBars(int top,int bottom){
  topColor=top;bottomColor=bottom;
  if(Build.VERSION.SDK_INT>=30){
   frame.setBackgroundColor(bottom);statusFill.setBackgroundColor(top);
  }else{
   getWindow().setStatusBarColor(top);getWindow().setNavigationBarColor(bottom);
  }
 }
 void installFrame(){
  frame=new android.widget.FrameLayout(this);
  statusFill=new android.view.View(this);
  frame.addView(view,-1,-1);
  frame.addView(statusFill,-1,0);
  if(Build.VERSION.SDK_INT>=28)getWindow().setNavigationBarDividerColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=30){
   getWindow().setDecorFitsSystemWindows(false);
   getWindow().setStatusBarColor(Color.TRANSPARENT);
   getWindow().setStatusBarContrastEnforced(false);
   frame.setOnApplyWindowInsetsListener((v,insets)->{
    android.graphics.Insets safe=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
    android.widget.FrameLayout.LayoutParams lp=(android.widget.FrameLayout.LayoutParams)view.getLayoutParams();
    if(lp.topMargin!=safe.top||lp.bottomMargin!=safe.bottom||lp.leftMargin!=safe.left||lp.rightMargin!=safe.right){
     lp.setMargins(safe.left,safe.top,safe.right,safe.bottom);view.setLayoutParams(lp);
     statusFill.setLayoutParams(new android.widget.FrameLayout.LayoutParams(-1,safe.top));
    }
    return android.view.WindowInsets.CONSUMED;
   });
  }
  paintBars(topColor,bottomColor);setContentView(frame);
 }
 void transitionBars(int a,int b){
  if(tint!=null)tint.cancel();
  int fromTop=topColor,fromBottom=bottomColor;
  if(!android.animation.ValueAnimator.areAnimatorsEnabled()||(a==topColor&&b==bottomColor)){paintBars(a,b);return;}
  tint=android.animation.ValueAnimator.ofFloat(0,1);tint.setDuration(295);
  tint.setInterpolator(new android.view.animation.PathInterpolator(.2f,0f,0f,1f));
  android.animation.ArgbEvaluator blend=new android.animation.ArgbEvaluator();
  tint.addUpdateListener(v->{float t=(float)v.getAnimatedValue();paintBars((int)blend.evaluate(t,fromTop,a),(int)blend.evaluate(t,fromBottom,b));});
  tint.start();
 }
 SharedPreferences store;
 String incoming="";
 protected void onCreate(Bundle b){
  super.onCreate(b);
  store=getSharedPreferences("library",0);
  getWindow().setStatusBarColor(0xff1c1c1e);
  getWindow().setNavigationBarColor(Color.TRANSPARENT);
  if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);
  if(b==null && Intent.ACTION_SEND.equals(getIntent().getAction())){
   String text=getIntent().getStringExtra(Intent.EXTRA_TEXT);
   if(text!=null)incoming=text;
  }
  view=new WebView(this);
  view.setBackgroundColor(0xff1c1c1e);
  WebSettings s=view.getSettings();
  s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);
  if(Build.VERSION.SDK_INT>=33)s.setAlgorithmicDarkeningAllowed(false);
  view.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){return true;}
  });
  view.addJavascriptInterface(new Bridge(),"Phone");
  installFrame();view.requestFocus();view.loadUrl("file:///android_asset/index.html");
 }
 public void onBackPressed(){view.evaluateJavascript("window.backApp && backApp()",null);}
 void message(String msg){runOnUiThread(()->view.evaluateJavascript("toast("+JSONObject.quote(msg)+")",null));}
 MediaRecorder rec;
 MediaPlayer player;
 String playing="",waiting="",recording="",owner="";
 File clip(String s){return new File(getFilesDir(),s+".m4a");}
 boolean valid(String name){return name!=null&&name.matches("[a-f0-9]{32}");}
 void js(String s){runOnUiThread(()->{if(!isDestroyed())view.evaluateJavascript(s,null);});}
 public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code==81&&results.length>0&&results[0]==0)startRecording();else message("Allow microphone access to record a voice note");
 }
 void stopPlayer(){if(player!=null){player.release();player=null;playing="";js("playingNow('')");}}
 void startRecording(){
  if(rec!=null||waiting.isEmpty())return;
  stopPlayer();owner=waiting;waiting="";recording=java.util.UUID.randomUUID().toString().replace("-","");
  try{
   rec=new MediaRecorder();rec.setAudioSource(MediaRecorder.AudioSource.MIC);
   rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
   rec.setAudioEncodingBitRate(96000);rec.setAudioSamplingRate(44100);
   rec.setOutputFile(clip(recording).getAbsolutePath());
   rec.setOnErrorListener((r,a,b)->{if(r==rec)endRecording();});
   rec.prepare();rec.start();js("recordStarted("+JSONObject.quote(owner)+")");
  }catch(Exception e){if(rec!=null)rec.release();rec=null;clip(recording).delete();message("Could not start microphone");}
 }
 void endRecording(){
  if(rec==null)return;
  MediaRecorder r=rec;rec=null;
  try{r.stop();js("recordEnded("+JSONObject.quote(owner)+","+JSONObject.quote(recording)+")");}
  catch(Exception e){clip(recording).delete();js("recordEnded('','')");message("Recording too short or interrupted");}
  finally{r.release();}
 }
 protected void onPause(){endRecording();stopPlayer();super.onPause();}
 String readText(InputStream in,int limit)throws IOException{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();copy(in,bytes,limit);return bytes.toString("UTF-8");
 }
 int copy(InputStream in,OutputStream out,int limit)throws IOException{
  byte[] buf=new byte[32768];int n,total=0;
  while((n=in.read(buf))!=-1){if(n>limit-total)throw new IOException();out.write(buf,0,n);total+=n;}
  return total;
 }
 void picture(android.net.Uri uri)throws Exception{
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
  if(o.outWidth<=0||o.outHeight<=0)throw new IOException();
  o.inJustDecodeBounds=false;o.inSampleSize=1;
  while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1024)o.inSampleSize*=2;
  Bitmap b;
  try(InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,o);}
  if(b==null)throw new IOException();
  try(InputStream in=getContentResolver().openInputStream(uri)){
   int e=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
   Matrix mat=new Matrix();mat.postRotate(e==6?90:e==8?270:e==3?180:0);
   b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),mat,true);
  }catch(Exception ignored){}
  b=android.media.ThumbnailUtils.extractThumbnail(b,224,224);
  ByteArrayOutputStream buf=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,90,buf);
  store.edit().putString("photo",android.util.Base64.encodeToString(buf.toByteArray(),2)).apply();js("finish()");
 }
 void readKeep(InputStream stream)throws Exception{
  BufferedInputStream in=new BufferedInputStream(stream);in.mark(4);boolean zip=in.read()==80&&in.read()==75;in.reset();
  JSONArray notes=new JSONArray();int skipped=0;
  if(!zip)notes.put(new JSONObject(readText(in,8388608)));
  else try(ZipInputStream z=new ZipInputStream(in)){
   int left=16777216;ZipEntry e;
   while((e=z.getNextEntry())!=null){
    String name=e.getName().toLowerCase(java.util.Locale.ROOT);
    if(!name.endsWith(".json"))continue;
    String s=readText(z,left);left-=s.getBytes("UTF-8").length;
    try{JSONObject obj=new JSONObject(s);
     if(obj.has("createdTimestampUsec")||obj.has("textContent")||obj.has("listContent"))notes.put(obj);else skipped++;
    }catch(Exception ex){skipped++;}
   }
  }
  js("previewKeep("+JSONObject.quote(notes.toString())+","+skipped+")");
 }
 void exportAll(OutputStream out)throws Exception{
  String s=store.getString("notes","");JSONArray notes=new JSONObject(s).getJSONArray("notes");
  try(ZipOutputStream z=new ZipOutputStream(out)){
   z.putNextEntry(new ZipEntry("notes.json"));z.write(s.getBytes("UTF-8"));z.closeEntry();
   java.util.HashSet<String> seen=new java.util.HashSet<>();
   for(int i=0;i<notes.length();i++){
    JSONArray v=notes.getJSONObject(i).optJSONArray("clips");if(v==null)continue;
    for(int j=0;j<v.length();j++){
     String name=v.optString(j);if(!valid(name)||!seen.add(name)||!clip(name).isFile())continue;
     z.putNextEntry(new ZipEntry(name+".m4a"));
     try(InputStream f=new FileInputStream(clip(name))){copy(f,z,Integer.MAX_VALUE);}z.closeEntry();
    }
   }
  }
 }
 void readFlux(InputStream stream)throws Exception{
  BufferedInputStream in=new BufferedInputStream(stream);in.mark(4);boolean zip=in.read()==80&&in.read()==75;in.reset();
  String s;
  if(!zip)s=readText(in,33554432);
  else try(ZipInputStream z=new ZipInputStream(in)){
   ZipEntry e=z.getNextEntry();if(e==null||!"notes.json".equals(e.getName()))throw new IOException();
   s=readText(z,33554432);JSONArray notes=new JSONObject(s).getJSONArray("notes");
   java.util.HashSet<String> allowed=new java.util.HashSet<>();
   for(int i=0;i<notes.length();i++){JSONArray v=notes.getJSONObject(i).optJSONArray("clips");if(v!=null)for(int j=0;j<v.length();j++)allowed.add(v.optString(j));}
   int left=1073741824;
   while((e=z.getNextEntry())!=null){
    if(!e.getName().matches("[a-f0-9]{32}\\.m4a"))continue;
    String name=e.getName().substring(0,32);if(!allowed.contains(name)||clip(name).exists())continue;
    File tmp=File.createTempFile("clip",".tmp",getCacheDir());
    try{try(OutputStream o=new FileOutputStream(tmp)){left-=copy(z,o,left);}
     if(!tmp.renameTo(clip(name)))throw new IOException();
    }finally{tmp.delete();}
   }
  }
  js("restoreFile("+JSONObject.quote(s)+")");
 }
 public final class Bridge {
  @JavascriptInterface public void bars(String top,String bottom){runOnUiThread(()->{
   try{transitionBars(Color.parseColor(top),Color.parseColor(bottom));}catch(Exception ignored){}
  });}
  @JavascriptInterface public void pick(int code){runOnUiThread(()->{
   if(code!=3&&code!=4)return;
   try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(code==3?"image/*":"*/*"),code);}catch(Exception e){message("No file picker");}
  });}
  @JavascriptInterface public String photo(){return store.getString("photo","");}
  @JavascriptInterface public void clearPhoto(){store.edit().remove("photo").apply();}
  @JavascriptInterface public void record(String note){runOnUiThread(()->{
   if(rec!=null){endRecording();return;}
   if(!note.matches("[a-z0-9]+"))return;
   waiting=note;
   if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0)requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},81);
   else startRecording();
  });}
  @JavascriptInterface public void stopAudio(){runOnUiThread(()->{endRecording();stopPlayer();});}
  @JavascriptInterface public void play(String name){runOnUiThread(()->{
   if(!valid(name)||rec!=null)return;
   boolean same=name.equals(playing);
   stopPlayer();if(same)return;
   try{
    player=new MediaPlayer();player.setDataSource(clip(name).getAbsolutePath());
    player.setOnCompletionListener(p->stopPlayer());
    player.setOnErrorListener((p,a,b)->{stopPlayer();message("Audio unavailable");return true;});
    player.prepare();player.start();playing=name;js("playingNow("+JSONObject.quote(name)+")");
   }catch(Exception e){stopPlayer();message("Recording unavailable");}
  });}
  @JavascriptInterface public void discard(String name){if(valid(name))clip(name).delete();}

  @JavascriptInterface public String read(){return store.getString("notes","");}
  @JavascriptInterface public String incoming(){String s=incoming;incoming="";return s;}
  @JavascriptInterface public void save(String s){store.edit().putString("notes",s).apply();}
  @JavascriptInterface public String accent(){return Build.VERSION.SDK_INT>=31?String.format("#%06x",getColor(android.R.color.system_accent1_200)&0xffffff):"";}
  @JavascriptInterface public void tick(){runOnUiThread(()->view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK));}
  @JavascriptInterface public void exit(){runOnUiThread(()->finish());}
  @JavascriptInterface public void share(String text){runOnUiThread(()->{
   try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),null));}catch(Exception e){message("Unable to share");}
  });}
  @JavascriptInterface public void file(boolean write){runOnUiThread(()->{
   Intent i=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/zip":"*/*");
   if(write)i.putExtra(Intent.EXTRA_TITLE,"Flux Notes.zip");
   try{startActivityForResult(i,write?1:2);}catch(Exception e){message("File picker unavailable");}
  });}
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(!"content".equals(data.getData().getScheme()))return;
  new Thread(()->{
   try{
    if(code==1){
     try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){exportAll(out);}
     message("Backup saved");
    }else if(code==3)picture(data.getData());
    else try(InputStream in=getContentResolver().openInputStream(data.getData())){
     if(code==4)readKeep(in);else readFlux(in);
    }
   }catch(Exception e){message("Could not read or write file");}
  }).start();
 }
}
