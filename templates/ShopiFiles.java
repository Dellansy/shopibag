package de.shopibag.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.io.OutputStream;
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
    @Override protected void handleOnDestroy(){io.shutdownNow();super.handleOnDestroy();}
}
