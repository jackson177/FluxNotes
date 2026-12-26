package studio.flux.notes;
import android.app.Activity;
import android.content.*;
import android.os.*;
import androidx.activity.ComponentActivity;
import android.graphics.*;
import android.media.*;
import org.json.JSONArray;
import java.util.zip.*;
import android.view.HapticFeedbackConstants;
import java.io.*;
import org.json.JSONObject;


public abstract class Device extends ComponentActivity {
 SharedPreferences store;
 abstract void audioChanged(String recordingOwner, String playingId);
 abstract void savedClip(String noteId, String clipId);
 abstract void photoChanged();
 abstract void imported(String data, boolean keep);
 void message(String msg){ runOnUiThread(()->android.widget.Toast.makeText(this,msg,android.widget.Toast.LENGTH_SHORT).show()); }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  store=getSharedPreferences("library",0);
 }
 MediaRecorder rec;
 MediaPlayer player;
 String playing="",waiting="",recording="",owner="";
 File clip(String s){return new File(getFilesDir(),s+".m4a");}
 boolean valid(String name){return name!=null&&name.matches("[a-f0-9]{32}");}
 public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code!=81)return;
  if(results.length>0&&results[0]==0)startRecording();else message("Allow microphone access to record a voice note");
 }
 void stopPlayer(){if(player!=null){player.release();player=null;playing="";audioChanged(owner, playing);}}
 void startRecording(){
  if(rec!=null||waiting.isEmpty())return;
  stopPlayer();owner=waiting;waiting="";recording=java.util.UUID.randomUUID().toString().replace("-","");
  try{
   rec=new MediaRecorder();rec.setAudioSource(MediaRecorder.AudioSource.MIC);
   rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
   rec.setAudioEncodingBitRate(96000);rec.setAudioSamplingRate(44100);
   rec.setOutputFile(clip(recording).getAbsolutePath());
   rec.setOnErrorListener((r,a,b)->{if(r==rec)endRecording();});
   rec.prepare();rec.start();audioChanged(owner, playing);
  }catch(Exception e){if(rec!=null)rec.release();rec=null;owner="";clip(recording).delete();message("Could not start microphone");}
 }
 void endRecording(){
  if(rec==null)return;
  MediaRecorder r=rec;rec=null;
  try{r.stop();savedClip(owner,recording);}
  catch(Exception e){clip(recording).delete();message("Recording too short or interrupted");}
  finally{r.release();owner="";audioChanged(owner,playing);}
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
  store.edit().putString("photo",android.util.Base64.encodeToString(buf.toByteArray(),2)).apply();runOnUiThread(this::photoChanged);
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
  imported(notes.toString(),true);
 }
 void exportAll(OutputStream out)throws Exception{
  String s=exportSnapshot;JSONArray notes=new JSONObject(s).getJSONArray("notes");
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
   s=readText(z,33554432); Library.Companion.decode(s);JSONArray notes=new JSONObject(s).getJSONArray("notes");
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
  imported(s,false);
 }
  public void pick(int code){runOnUiThread(()->{
   if(code!=3&&code!=4)return;
   try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(code==3?"image/*":"*/*"),code);}catch(Exception e){message("No file picker");}
  });}
  public void record(String note){runOnUiThread(()->{
   if(rec!=null){endRecording();return;}
   if(!note.matches("[a-z0-9]+"))return;
   waiting=note;
   if(checkSelfPermission("android.permission.RECORD_AUDIO")!=0)requestPermissions(new String[]{"android.permission.RECORD_AUDIO"},81);
   else startRecording();
  });}
  public void stopAudio(){runOnUiThread(()->{endRecording();stopPlayer();});}
  public void play(String name){runOnUiThread(()->{
   if(!valid(name)||rec!=null)return;
   boolean same=name.equals(playing);
   stopPlayer();if(same)return;
   try{
    player=new MediaPlayer();player.setDataSource(clip(name).getAbsolutePath());
    player.setOnCompletionListener(p->stopPlayer());
    player.setOnErrorListener((p,a,b)->{stopPlayer();message("Audio unavailable");return true;});
    player.prepare();player.start();playing=name;audioChanged(owner, playing);
   }catch(Exception e){stopPlayer();message("Recording unavailable");}
  });}
  public void discard(String name){if(valid(name))clip(name).delete();}

  public void share(String text){runOnUiThread(()->{
   try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),null));}catch(Exception e){message("Unable to share");}
  });}
  volatile String exportSnapshot;
 public void file(boolean write){runOnUiThread(()->{
   Intent i=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/zip":"*/*");
   if(write)i.putExtra(Intent.EXTRA_TITLE,"Flux Notes.zip");
   try{startActivityForResult(i,write?1:2);}catch(Exception e){message("File picker unavailable");}
  });} protected void onActivityResult(int code,int result,Intent data){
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
