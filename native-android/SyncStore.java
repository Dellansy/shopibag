package de.shopibag.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Only validated shopping-list fields ever enter this store or the wire. */
final class SyncStore {
    static final int MAX=1024*1024;
    static final String PROTOCOL="shopibag-auto-v1";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("shopibag-auto-sync-v1",Context.MODE_PRIVATE);}
    static final class Config {
        final boolean enabled; final String address,role,token; final JSONObject list;
        Config(SharedPreferences p) throws JSONException {enabled=p.getBoolean("enabled",false);address=p.getString("address","");role=p.getString("role","");token=p.getString("token","");String s=p.getString("list","");list=s.isEmpty()?null:validate(new JSONObject(s));}
    }
    static synchronized Config get(Context c) throws JSONException {return new Config(prefs(c));}
    static synchronized void configure(Context c,String address,String role,JSONObject list) throws JSONException {
        if(!"host".equals(role)&&!"join".equals(role))throw new JSONException("Ungültige Rolle");
        Config old=get(c); JSONObject clean=list==null?null:validate(list);
        if("host".equals(role)&&clean==null)throw new JSONException("Bitte Liste auswählen");
        // Resume a previous pairing without losing pending background changes.
        if(old.address.equals(address)&&old.role.equals(role)&&old.list!=null){
            if(clean==null&&"join".equals(role))clean=old.list;
            else if(clean!=null&&id(clean).equals(id(old.list)))clean=merge(old.list,clean,"host".equals(role)?clean.getString("name"):old.list.getString("name"));
        }
        if(clean!=null&&clean.toString().getBytes(StandardCharsets.UTF_8).length>MAX-128)throw new JSONException("Einkaufsliste zu groß");
        save(prefs(c).edit().putBoolean("enabled",true).putString("address",address).putString("role",role).putString("token",UUID.randomUUID().toString()).putString("list",clean==null?"":clean.toString()));
    }
    static synchronized void stop(Context c,boolean discard) throws JSONException {
        SharedPreferences.Editor e=prefs(c).edit().putBoolean("enabled",false).putString("token",UUID.randomUUID().toString());if(discard)e.remove("list").remove("address").remove("role");save(e);
    }
    private static void save(SharedPreferences.Editor e) throws JSONException {if(!e.commit())throw new JSONException("Synchronisationsspeicher konnte nicht gespeichert werden");}
    static synchronized JSONObject mergeLocal(Context c,String token,JSONObject local) throws JSONException {
        Config cfg=get(c); if(!cfg.token.equals(token)||cfg.list==null)return cfg.list;
        JSONObject l=validate(local);if(!id(l).equals(id(cfg.list)))throw new JSONException("Falsche Listen-ID");
        JSONObject result=merge(cfg.list,l,"host".equals(cfg.role)?l.getString("name"):cfg.list.getString("name"));persist(c,cfg,result);return result;
    }
    static synchronized JSONObject mergeRemote(Context c,String token,JSONObject remote) throws JSONException {
        Config cfg=get(c);if(!cfg.enabled||!cfg.token.equals(token))throw new JSONException("Verbindung geändert");
        if(remote==null){if(!"host".equals(cfg.role))throw new JSONException("Keine freigegebene Liste");return cfg.list;}
        JSONObject r=validate(remote);
        JSONObject result;
        if(cfg.list==null){if(!"join".equals(cfg.role))throw new JSONException("Keine lokale Liste");result=r;}
        else {if(!id(cfg.list).equals(id(r)))throw new JSONException("Andere Liste. Verbindung neu einrichten.");result=merge(cfg.list,r,"host".equals(cfg.role)?cfg.list.getString("name"):r.getString("name"));}
        persist(c,cfg,result);return result;
    }
    private static void persist(Context c,Config cfg,JSONObject list) throws JSONException {
        if(list.toString().getBytes(StandardCharsets.UTF_8).length>MAX-128)throw new JSONException("Einkaufsliste zu groß");
        if(cfg.list==null||!cfg.list.toString().equals(list.toString()))save(prefs(c).edit().putString("list",list.toString()));
    }
    static String id(JSONObject o) throws JSONException {return o.getString("id");}
    private static boolean validId(String s){return s.matches("[A-Za-z0-9_-]{1,100}");}
    private static String text(JSONObject o,String key,int max){Object v=o.opt(key);if(!(v instanceof String))return "";String s=((String)v).replaceAll("^[\\s\\p{Z}\\uFEFF]+|[\\s\\p{Z}\\uFEFF]+$","");return s.substring(0,Math.min(max,s.length()));}
    private static String raw(JSONObject o,String key){Object v=o.opt(key);return v instanceof String?(String)v:"";}
    private static JSONObject row(JSONObject o) throws JSONException {
        String id=raw(o,"id"),name=text(o,"name",120),category=text(o,"category",60),icon=raw(o,"icon"),actor=raw(o,"actor");
        if(!validId(id)||name.isEmpty())throw new JSONException("Ungültiges Produkt");
        Object n=o.opt("updated");long updated=0;if(n instanceof Number){double d=((Number)n).doubleValue();if(d>=0&&d<=9007199254740991d&&d==Math.floor(d))updated=(long)d;}
        JSONObject r=new JSONObject();r.put("id",id);r.put("name",name);if(!category.isEmpty())r.put("category",category);r.put("quantity",text(o,"quantity",60));r.put("note",text(o,"note",250));r.put("icon",icon.matches("[0-9a-f]{1,8}")?icon:"1f6d2");r.put("completed",Boolean.TRUE.equals(o.opt("completed")));r.put("deleted",Boolean.TRUE.equals(o.opt("deleted")));r.put("updated",updated);r.put("actor",validId(actor)?actor:"local");return r;
    }
    static JSONObject validate(JSONObject o) throws JSONException {
        if(o==null||!"shopibag-list-v1".equals(o.optString("format")))throw new JSONException("Ungültiges Listenformat");
        String id=raw(o,"id"),name=text(o,"name",120);JSONArray rows=o.optJSONArray("items");if(!validId(id)||name.isEmpty()||rows==null||rows.length()>10000)throw new JSONException("Ungültige Liste");
        TreeMap<String,JSONObject> sorted=new TreeMap<>();for(int i=0;i<rows.length();i++){JSONObject r=row(rows.getJSONObject(i));if(sorted.put(r.getString("id"),r)!=null)throw new JSONException("Doppeltes Produkt");}
        return list(id,name,sorted.values());
    }
    private static JSONObject list(String id,String name,Collection<JSONObject> items) throws JSONException {JSONObject o=new JSONObject();o.put("format","shopibag-list-v1");o.put("id",id);o.put("name",name);JSONArray a=new JSONArray();for(JSONObject r:items)a.put(r);o.put("items",a);return o;}
    // Same timestamp/actor rule as the JS model. Exact timestamp+actor collisions
    // use a deterministic field-wise ordering, independent of JSON escaping.
    private static int compare(JSONObject a,JSONObject b) throws JSONException {
        int n=Long.compare(a.getLong("updated"),b.getLong("updated"));if(n!=0)return n;n=a.getString("actor").compareTo(b.getString("actor"));if(n!=0)return n;
        for(String k:new String[]{"name","category","quantity","note","icon","completed","deleted"}){n=a.optString(k,"").compareTo(b.optString(k,""));if(n!=0)return n;}return 0;
    }
    static JSONObject merge(JSONObject a,JSONObject b,String name) throws JSONException {
        a=validate(a);b=validate(b);if(!id(a).equals(id(b)))throw new JSONException("Falsche Listen-ID");TreeMap<String,JSONObject> rows=new TreeMap<>();
        for(JSONObject l:new JSONObject[]{a,b}){JSONArray ar=l.getJSONArray("items");for(int i=0;i<ar.length();i++){JSONObject r=ar.getJSONObject(i),old=rows.get(r.getString("id"));if(old==null||compare(r,old)>0)rows.put(r.getString("id"),r);}}
        if(rows.size()>10000)throw new JSONException("Zu viele Produkte");return list(id(a),name,rows.values());
    }
    static String encode(JSONObject l) throws JSONException {JSONObject o=new JSONObject();o.put("protocol",PROTOCOL);o.put("list",l==null?JSONObject.NULL:validate(l));String s=o.toString();if(s.getBytes(StandardCharsets.UTF_8).length>MAX)throw new JSONException("Liste zu groß");return s;}
    static JSONObject decode(String s) throws JSONException {JSONObject o=new JSONObject(s);if(!PROTOCOL.equals(o.optString("protocol"))||!o.has("list"))throw new JSONException("Unbekanntes Bluetooth-Protokoll");return o.isNull("list")?null:validate(o.getJSONObject("list"));}
}
