package de.shopibag.app;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Authoritative encrypted vault in app-private storage. No plaintext on disk. */
final class AutofillVault {
    private static final int MAX=16_000_000;
    private static final String LEGACY="legacy";
    private static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("shopibag-vault-index-v1",Context.MODE_PRIVATE);}
    private static String checkedId(String id)throws IOException {if(!LEGACY.equals(id)&&(id==null||!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")))throw new IOException("Ungültiger Tresor");return id;}
    private static AtomicFile file(Context c,String id)throws Exception{return new AtomicFile(new File(c.getNoBackupFilesDir(),LEGACY.equals(checkedId(id))?"shopibag-vault-v1.json":"shopibag-vault-"+id+".json"));}
    static synchronized String selected(Context c){return prefs(c).getString("selected","");}
    static synchronized JSONArray list(Context c)throws Exception{return new JSONArray(prefs(c).getString("list","[]"));}
    private static void index(Context c,JSONArray rows,String id)throws Exception{if(!prefs(c).edit().putString("list",rows.toString()).putString("selected",id).commit())throw new IOException("Tresorverwaltung konnte nicht gespeichert werden");}
    static synchronized String name(Context c,String id)throws Exception{JSONArray rows=list(c);for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);if(row.getString("id").equals(id))return row.getString("name");}return "Tresor";}
    static synchronized Blob select(Context c,String id)throws Exception{JSONArray rows=list(c);for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).getString("id").equals(id)){Blob b=readId(c,id);if(b==null)throw new IOException("Tresor fehlt");index(c,rows,id);return b;}throw new IOException("Tresor nicht gefunden");}
    static synchronized Blob create(Context c,String name,String raw)throws Exception{name=name==null?"":name.trim();if(name.isEmpty()||name.length()>80)throw new IOException("Ungültiger Name");JSONArray rows=list(c);for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).getString("name").equalsIgnoreCase(name))throw new IOException("Tresorname bereits vergeben");String id=java.util.UUID.randomUUID().toString();Blob b=new Blob(raw,id);write(c,b);rows.put(new JSONObject().put("id",id).put("name",name));index(c,rows,id);return b;}
    static final class Blob {
        final String raw,saltText,id; final byte[] salt,iv,data;
        Blob(String raw,String id) throws Exception {
            this.id=id;
            if(raw==null||raw.length()>MAX)throw new IOException("Tresordatei zu groß");
            JSONObject b=new JSONObject(raw);
            if(!"ShopiBagVault".equals(b.optString("app"))||b.optInt("version")!=1||b.optInt("iterations")!=600000)throw new IOException("Ungültiger Tresor");
            this.raw=raw; saltText=b.getString("salt"); salt=Base64.decode(saltText,Base64.DEFAULT);iv=Base64.decode(b.getString("iv"),Base64.DEFAULT);data=Base64.decode(b.getString("data"),Base64.DEFAULT);
            if(salt.length!=16||iv.length!=12||data.length<16||b.getString("data").length()>=15_000_000)throw new IOException("Ungültiger Tresor");
        }
        byte[] key(char[] p)throws Exception{return AutofillCore.derive(p,salt);}
        JSONArray open(byte[] key)throws Exception {
            byte[] plain=AutofillCore.decrypt(key,iv,data);
            try {
                // Legacy backups hold an array; schema 2 also encrypts category metadata.
                Object payload=new JSONTokener(new String(plain,StandardCharsets.UTF_8)).nextValue();
                JSONArray rows;
                if(payload instanceof JSONArray)rows=(JSONArray)payload;
                else if(payload instanceof JSONObject&&((JSONObject)payload).optInt("schema")==2){
                    JSONObject root=(JSONObject)payload;root.getJSONArray("categories");rows=root.getJSONArray("entries");
                }else throw new JSONException("Ungültiges Tresorformat");
                for(int i=0;i<rows.length();i++){JSONObject r=rows.getJSONObject(i);for(String k:new String[]{"id","name","url","username","password"})if(!(r.opt(k) instanceof String))throw new JSONException("Ungültiger Eintrag");}
                return rows;
            } finally {Arrays.fill(plain,(byte)0);}
        }
    }
    private static Blob readId(Context c,String id)throws Exception {
        if(id.isEmpty())return null;
        try {byte[] bytes=file(c,id).readFully();if(bytes.length>MAX)throw new IOException("Tresordatei zu groß");return new Blob(new String(bytes,StandardCharsets.UTF_8),id);}
        catch(FileNotFoundException e){return null;}
    }
    static synchronized Blob read(Context c)throws Exception {return readId(c,selected(c));}
    static synchronized Blob initialize(Context c,String legacy)throws Exception {
        if(prefs(c).contains("list"))return read(c);
        Blob b=readId(c,LEGACY);if(b==null&&legacy!=null&&!legacy.isEmpty()){b=new Blob(legacy,LEGACY);write(c,b);}
        JSONArray rows=new JSONArray();if(b!=null)rows.put(new JSONObject().put("id",LEGACY).put("name","Privat"));index(c,rows,b==null?"":LEGACY);return b;
    }
    static synchronized Blob replace(Context c,String id,String expected,String raw)throws Exception {
        Blob old=read(c);if(old==null||!old.id.equals(id)||!old.raw.equals(expected))throw new IOException("Tresor wurde zwischenzeitlich geändert");
        Blob next=new Blob(raw,id);write(c,next);return next;
    }
    private static void write(Context c,Blob b)throws Exception {
        AtomicFile f=file(c,b.id);FileOutputStream stream=f.startWrite();try {stream.write(b.raw.getBytes(StandardCharsets.UTF_8));f.finishWrite(stream);}catch(Exception e){f.failWrite(stream);throw e;}
    }
    static synchronized boolean current(Context c,Blob b)throws Exception {Blob now=read(c);return now!=null&&now.id.equals(b.id)&&now.raw.equals(b.raw);}
}
