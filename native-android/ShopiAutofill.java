package de.shopibag.app;

import android.content.Intent;
import android.app.Activity;
import android.view.autofill.AutofillManager;
import androidx.activity.result.ActivityResult;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Capacitor bridge: only encrypted vault snapshots cross this interface. */
@CapacitorPlugin(name="ShopiAutofill")
public class ShopiAutofill extends Plugin {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private interface Task {void run() throws Exception;}
    private void local(PluginCall call,Task task,boolean background){
        getActivity().runOnUiThread(()->{
            try {
                String url=getBridge().getWebView().getUrl();
                Uri u=Uri.parse(url==null?"":url);
                if(!"https".equals(u.getScheme())||!"localhost".equals(u.getHost())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443)||!(u.getPath()==null||u.getPath().isEmpty()||"/".equals(u.getPath())||"/index.html".equals(u.getPath()))) {call.reject("Nur in ShopiBag verfügbar.");return;}
                Runnable action=()->{try{task.run();}catch(Exception e){call.reject("Tresor oder Android-Einstellung nicht verfügbar. Bitte erneut versuchen.");}};
                if(background)io.execute(action);else action.run();
            }catch(Exception e){call.reject("ShopiBag ist nicht bereit.");}
        });
    }
    private void result(PluginCall call,AutofillVault.Blob b){JSObject r=new JSObject();r.put("blob",b==null?"":b.raw);call.resolve(r);}
    @PluginMethod public void initialize(PluginCall call){local(call,()->result(call,AutofillVault.initialize(getContext(),call.getString("legacy",""))),true);}
    @PluginMethod public void replace(PluginCall call){local(call,()->result(call,AutofillVault.replace(getContext(),call.getString("expected",""),call.getString("blob"))),true);}
    @PluginMethod public void settings(PluginCall call){local(call,()->{
        if(Build.VERSION.SDK_INT<28){call.reject("Automatisches Ausfüllen benötigt Android 9 oder neuer.");return;}
        AutofillManager manager=getContext().getSystemService(AutofillManager.class);if(manager==null||!manager.isAutofillSupported()){call.reject("Android-Autofill wird auf diesem Gerät nicht unterstützt.");return;}if(manager.hasEnabledAutofillServices()){JSObject r=new JSObject();r.put("enabled",true);call.resolve(r);return;}
        Intent i=new Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,Uri.parse("package:"+getContext().getPackageName()));startActivityForResult(call,i,"selected");
    },false);}
    @ActivityCallback private void selected(PluginCall call,ActivityResult result){if(call==null)return;JSObject r=new JSObject();r.put("enabled",result.getResultCode()==Activity.RESULT_OK);call.resolve(r);}
    @PluginMethod public void biometrics(PluginCall call){local(call,()->{
        if(Build.VERSION.SDK_INT<28){call.reject("Biometrie benötigt Android 9 oder neuer.");return;}
        getActivity().startActivity(new Intent(getContext(),AutofillUnlockActivity.class).setAction("de.shopibag.app.ENROLL"));call.resolve();
    },false);}
    @PluginMethod public void openWebsite(PluginCall call){local(call,()->{
        Uri u=Uri.parse(call.getString("url",""));if(!("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))||u.getHost()==null||u.getUserInfo()!=null){call.reject("Ungültige Webseite.");return;}
        Intent i=new Intent(Intent.ACTION_VIEW,u).addCategory(Intent.CATEGORY_BROWSABLE);getActivity().startActivity(i);call.resolve();
    },false);}
    @Override protected void handleOnDestroy(){io.shutdown();super.handleOnDestroy();}
}
