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
    private static AtomicFile file(Context c){return new AtomicFile(new File(c.getNoBackupFilesDir(),"shopibag-vault-v1.json"));}
    static final class Blob {
        final String raw,saltText; final byte[] salt,iv,data;
        Blob(String raw) throws Exception {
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
                JSONArray rows=new JSONArray(new String(plain,StandardCharsets.UTF_8));
                for(int i=0;i<rows.length();i++){JSONObject r=rows.getJSONObject(i);for(String k:new String[]{"id","name","url","username","password"})if(!(r.opt(k) instanceof String))throw new JSONException("Ungültiger Eintrag");}
                return rows;
            } finally {Arrays.fill(plain,(byte)0);}
        }
    }
    static synchronized Blob read(Context c)throws Exception {
        try {byte[] bytes=file(c).readFully();if(bytes.length>MAX)throw new IOException("Tresordatei zu groß");return new Blob(new String(bytes,StandardCharsets.UTF_8));}
        catch(FileNotFoundException e){return null;}
    }
    static synchronized Blob initialize(Context c,String legacy)throws Exception {
        Blob b=read(c);if(b!=null)return b;if(legacy==null||legacy.isEmpty())return null;
        b=new Blob(legacy);write(c,b);return b;
    }
    static synchronized Blob replace(Context c,String expected,String raw)throws Exception {
        Blob old=read(c);if(!(old==null?"":old.raw).equals(expected))throw new IOException("Tresor wurde zwischenzeitlich geändert");
        Blob next=new Blob(raw);write(c,next);return next;
    }
    private static void write(Context c,Blob b)throws Exception {
        AtomicFile f=file(c);FileOutputStream stream=f.startWrite();try {stream.write(b.raw.getBytes(StandardCharsets.UTF_8));f.finishWrite(stream);}catch(Exception e){f.failWrite(stream);throw e;}
    }
    static synchronized boolean current(Context c,Blob b)throws Exception {Blob now=read(c);return now!=null&&now.raw.equals(b.raw);}
}
