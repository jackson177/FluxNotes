from pathlib import Path
import json, zipfile, subprocess
src=Path('src/studio/flux/notes/Main.java').read_text()
def section(a,b):
 return src[src.index(a):src.index(b,src.index(a))]
with zipfile.ZipFile('out/Keep.zip','w') as z:
 z.writestr('Takeout/Keep/Item.json',json.dumps(dict(title='Test',textContent='world')))
 z.writestr('Takeout/Keep/Other.html','ignored')
 z.writestr('Takeout/Keep/List.json',json.dumps(dict(title='List',listContent=[dict(text='one',isChecked=True)])))
 z.writestr('Takeout/Keep/broken.json','{')
Path('out/Check.java').write_text("""
import java.io.*;import org.json.*;import java.util.zip.*;
public class Check {
 String event;
 void js(String s){event=s;}
 File getFilesDir(){return new File("out");}
 File getCacheDir(){return getFilesDir();}
 Check store=this;
 String getString(String key,String d){return new JSONObject().put("notes",new JSONArray().put(new JSONObject().put("clips",new JSONArray().put("abcabcabcabcabcabcabcabcabcabcab")))).toString();}
""" +section(' File clip(', ' void js(')+section(' String readText(', ' void picture(')+section(' void readKeep(', ' public final class Bridge')+"""
 public static void main(String[] args)throws Exception{
 Check c=new Check();
 c.readKeep(new FileInputStream("out/Keep.zip"));
 if(!c.event.contains("world")||!c.event.contains("listContent")||!c.event.endsWith(",1)"))throw new Exception(c.event);
 File f=c.clip("abcabcabcabcabcabcabcabcabcabcab");
 java.nio.file.Files.write(f.toPath(),new byte[]{5,6,7});
 c.exportAll(new FileOutputStream("out/Audio.zip"));f.delete();
 c.readFlux(new FileInputStream("out/Audio.zip"));
 if(!c.event.contains("restoreFile")||f.length()!=3)throw new Exception();
 System.out.println("Keep ZIP parser and Flux ZIP roundtrip passed");
 }
}
""")
subprocess.run(['java','-jar','sdk/ecj.jar','-proc:none','-8','-cp','sdk/json.jar','-d','out','out/Check.java'],check=True)
subprocess.run(['java','-cp','sdk/json.jar:out','Check'],check=True)
