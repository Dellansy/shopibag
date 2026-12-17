package de.shopibag.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.io.OutputStream;
import java.io.File;
import java.io.FileOutputStream;
import android.content.ClipData;
import androidx.core.content.FileProvider;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** Save user-selected exports through Android's Storage Access Framework. */
@CapacitorPlugin(name="ShopiFiles")
public class ShopiFiles extends Plugin {
    private static final int MAX=20*1024*1024;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    @PluginMethod public void save(PluginCall call){
        String name=call.getString("name"),mime=call.getString("mime"),data=call.getString("data");
        if(name==null||name.length()>200||data==null||data.length()>((MAX+2)/3)*4){call.reject("Datei ungültig oder größer als 20 MB.");return;}
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime==null||mime.isEmpty()?"application/octet-stream":mime);i.putExtra(Intent.EXTRA_TITLE,name.replace('/','_').replace('\\','_'));
        try{startActivityForResult(call,i,"saved");}catch(Exception e){call.reject("Dateiauswahl konnte nicht geöffnet werden.");}
    }
    @ActivityCallback private void saved(PluginCall call,ActivityResult result){
        if(call==null)return;if(result.getResultCode()!=Activity.RESULT_OK||result.getData()==null){JSObject r=new JSObject();r.put("saved",false);call.resolve(r);return;}
        Uri uri=result.getData().getData();if(uri==null){call.reject("Kein Speicherort ausgewählt.");return;}
        io.execute(()->{try{byte[] bytes=Base64.decode(call.getString("data"),Base64.DEFAULT);if(bytes.length>MAX)throw new IllegalArgumentException("Datei zu groß.");try(OutputStream out=getContext().getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IllegalStateException("Datei konnte nicht geöffnet werden.");out.write(bytes);}JSObject r=new JSObject();r.put("saved",true);call.resolve(r);}catch(Exception e){call.reject("Datei konnte nicht gespeichert werden.");}});
    }
    public static class ShareProvider extends FileProvider {}
    @PluginMethod public void share(PluginCall call){
        String name=call.getString("name"),mime=call.getString("mime"),data=call.getString("data");
        if(name==null||!name.matches("ShopiBag-Einkaufslisten-[0-9]{4}-[0-9]{2}-[0-9]{2}\\.(pdf|json)")||data==null||data.length()>((MAX+2)/3)*4||!(name.endsWith(".pdf")?"application/pdf":"application/json").equals(mime)){call.reject("Datei ungültig oder größer als 20 MB.");return;}
        io.execute(()->{try{
            byte[] bytes=Base64.decode(data,Base64.DEFAULT);if(bytes.length>MAX)throw new IllegalArgumentException();
            File dir=new File(getContext().getCacheDir(),"shopping-exports");if(!dir.exists()&&!dir.mkdirs())throw new IllegalStateException();
            File[] old=dir.listFiles();if(old!=null)for(File f:old)if(f.lastModified()<System.currentTimeMillis()-86400000L&&f.isDirectory()){File[] contents=f.listFiles();if(contents!=null)for(File c:contents)c.delete();f.delete();}
            File batch=new File(dir,java.util.UUID.randomUUID().toString());if(!batch.mkdir())throw new IllegalStateException();
            File file=new File(batch,name);try(FileOutputStream out=new FileOutputStream(file)){out.write(bytes);}
            Uri uri=FileProvider.getUriForFile(getContext(),getContext().getPackageName()+".shoppingexports",file);
            Intent send=new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(name,uri));
            getActivity().runOnUiThread(()->{try{getActivity().startActivity(Intent.createChooser(send,"Einkaufslisten teilen"));call.resolve();}catch(Exception e){call.reject("Teilen nicht verfügbar. Bitte Datei speichern.");}});
        }catch(Exception e){call.reject("Datei konnte nicht zum Teilen vorbereitet werden.");}});
    }
    @Override protected void handleOnDestroy(){io.shutdownNow();super.handleOnDestroy();}
}
