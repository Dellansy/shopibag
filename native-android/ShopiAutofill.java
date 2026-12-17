package de.shopibag.app;

import android.content.Intent;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import java.util.ArrayList;
import android.view.autofill.AutofillManager;
import androidx.activity.result.ActivityResult;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.hardware.biometrics.BiometricPrompt;
import android.util.Base64;
import java.util.Arrays;
import javax.crypto.Cipher;
import android.provider.Settings;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Local-only bridge; a per-use authenticated AES key is returned only to the trusted app WebView. */
@CapacitorPlugin(name="ShopiAutofill")
public class ShopiAutofill extends Plugin {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private PluginCall unlockCall;
    private CancellationSignal unlockCancel;
    private boolean stopped;
    private AlertDialog browserDialog;
    private boolean trustedPage(){
        String url=getBridge().getWebView().getUrl();
        Uri u=Uri.parse(url==null?"":url);
        return "https".equals(u.getScheme())&&"localhost".equals(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&(u.getPath()==null||u.getPath().isEmpty()||"/".equals(u.getPath())||"/index.html".equals(u.getPath()));
    }
    private interface Task {void run() throws Exception;}
    private void local(PluginCall call,Task task,boolean background){
        getActivity().runOnUiThread(()->{
            try {
                if(!trustedPage()) {call.reject("Nur in ShopiBag verfügbar.");return;}
                Runnable action=()->{try{task.run();}catch(Exception e){call.reject("Tresor oder Android-Einstellung nicht verfügbar. Bitte erneut versuchen.");}};
                if(background)io.execute(action);else action.run();
            }catch(Exception e){call.reject("ShopiBag ist nicht bereit.");}
        });
    }
    private void result(PluginCall call,AutofillVault.Blob b)throws Exception{JSObject r=new JSObject();r.put("blob",b==null?"":b.raw);r.put("selected",b==null?"":b.id);r.put("vaults",AutofillVault.list(getContext()));call.resolve(r);}
    @PluginMethod public void initialize(PluginCall call){local(call,()->result(call,AutofillVault.initialize(getContext(),call.getString("legacy",""))),true);}
    @PluginMethod public void replace(PluginCall call){local(call,()->result(call,AutofillVault.replace(getContext(),call.getString("id",""),call.getString("expected",""),call.getString("blob"))),true);}
    @PluginMethod public void selectVault(PluginCall call){local(call,()->result(call,AutofillVault.select(getContext(),call.getString("id",""))),true);}
    @PluginMethod public void createVault(PluginCall call){local(call,()->result(call,AutofillVault.create(getContext(),call.getString("name",""),call.getString("blob"))),true);}
    private boolean autofillEnabled(){AutofillManager m=getContext().getSystemService(AutofillManager.class);return Build.VERSION.SDK_INT>=28&&m!=null&&m.isAutofillSupported()&&m.hasEnabledAutofillServices();}
    @PluginMethod public void status(PluginCall call){local(call,()->{
        JSObject r=new JSObject();r.put("selected",AutofillVault.selected(getContext()));r.put("enabled",autofillEnabled());r.put("biometric",Build.VERSION.SDK_INT>=28&&AutofillBiometric.configured(getContext(),AutofillVault.read(getContext())));call.resolve(r);
    },true);}
    private void clearUnlock(){unlockCall=null;unlockCancel=null;}
    private void cancelUnlock(){PluginCall pending=unlockCall;CancellationSignal c=unlockCancel;clearUnlock();if(c!=null)c.cancel();if(pending!=null)pending.reject("Fingerabdruck-Entsperrung abgebrochen.");}
    @PluginMethod public void unlockVault(PluginCall call){local(call,()->{
        if(Build.VERSION.SDK_INT<28||stopped||unlockCall!=null){call.reject("Fingerabdruck gerade nicht verfügbar.");return;}
        AutofillVault.Blob b=AutofillVault.read(getContext());
        if(b==null||!AutofillBiometric.configured(getContext(),b)){call.reject("Bitte zuerst den Fingerabdruck einrichten.");return;}
        Cipher cipher=AutofillBiometric.unlockCipher(getContext(),b);
        BiometricPrompt.Builder builder=new BiometricPrompt.Builder(getActivity()).setTitle("ShopiBag-Tresor entsperren").setSubtitle("Mit deinem Fingerabdruck bestätigen").setNegativeButton("Abbrechen",getActivity().getMainExecutor(),(d,w)->{if(unlockCall==call)cancelUnlock();});
        if(Build.VERSION.SDK_INT>=30)builder.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG);
        unlockCall=call;unlockCancel=new CancellationSignal();
        try{builder.build().authenticate(new BiometricPrompt.CryptoObject(cipher),unlockCancel,getActivity().getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                if(unlockCall!=call)return;byte[] key=null;
                try{
                    Cipher authenticated=result.getCryptoObject()==null?null:result.getCryptoObject().getCipher();
                    if(stopped||!trustedPage()||authenticated==null||!AutofillVault.current(getContext(),b))throw new IllegalStateException();
                    key=AutofillBiometric.unlock(getContext(),b,authenticated);
                    // Validate the actual ciphertext with this key before returning it to the app.
                    b.open(key);if(!AutofillVault.current(getContext(),b))throw new IllegalStateException();
                    JSObject response=new JSObject();response.put("key",Base64.encodeToString(key,Base64.NO_WRAP));response.put("salt",b.saltText);response.put("id",b.id);clearUnlock();call.resolve(response);
                }catch(Exception e){clearUnlock();call.reject("Fingerabdruck nicht mehr gültig. Master-Passwort verwenden.");}
                finally{if(key!=null)Arrays.fill(key,(byte)0);}
            }
            @Override public void onAuthenticationError(int code,CharSequence error){if(unlockCall==call){clearUnlock();call.reject("Fingerabdruck nicht verfügbar oder abgebrochen. Master-Passwort verwenden.");}}
        });}catch(Exception e){clearUnlock();throw e;}
    },false);}
    @PluginMethod public void settings(PluginCall call){local(call,()->{
        if(Build.VERSION.SDK_INT<28){call.reject("Automatisches Ausfüllen benötigt Android 9 oder neuer.");return;}
        AutofillManager manager=getContext().getSystemService(AutofillManager.class);if(manager==null||!manager.isAutofillSupported()){call.reject("Android-Autofill wird auf diesem Gerät nicht unterstützt.");return;}if(manager.hasEnabledAutofillServices()){JSObject r=new JSObject();r.put("enabled",true);call.resolve(r);return;}
        Intent i=new Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE,Uri.parse("package:"+getContext().getPackageName()));startActivityForResult(call,i,"selected");
    },false);}
    @ActivityCallback private void selected(PluginCall call,ActivityResult result){if(call==null)return;JSObject r=new JSObject();r.put("enabled",autofillEnabled());call.resolve(r);}
    @PluginMethod public void diagnostics(PluginCall call){local(call,()->{
        AutofillManager manager=getContext().getSystemService(AutofillManager.class);
        android.content.SharedPreferences p=getContext().getSharedPreferences("shopibag-autofill-diagnostic",android.content.Context.MODE_PRIVATE);
        if(Boolean.TRUE.equals(call.getBoolean("reset",false)))p.edit().clear().commit();
        JSObject r=new JSObject();r.put("enabled",manager!=null&&manager.hasEnabledAutofillServices());r.put("message",p.getString("message","Seit dem Start der Diagnose ist keine Autofill-Anfrage angekommen."));r.put("time",p.getLong("time",0));call.resolve(r);
    },false);}
    @PluginMethod public void biometrics(PluginCall call){local(call,()->{
        if(Build.VERSION.SDK_INT<28){call.reject("Biometrie benötigt Android 9 oder neuer.");return;}
        getActivity().startActivity(new Intent(getContext(),AutofillUnlockActivity.class).setAction("de.shopibag.app.ENROLL").putExtra("vaultId",AutofillVault.selected(getContext())));call.resolve();
    },false);}
    private static Intent websiteIntent(Uri url,String browser){
        Intent i=new Intent(Intent.ACTION_VIEW,url).addCategory(Intent.CATEGORY_BROWSABLE);
        switch(browser){
            case "chrome": i.setPackage("com.android.chrome");break;
            case "samsung": i.setPackage("com.sec.android.app.sbrowser");break;
            case "system": break;
            default: throw new IllegalArgumentException("Unbekannter Browser");
        }
        return i;
    }
    private void launchWebsite(PluginCall call,Uri url,String browser){
        try{getActivity().startActivity(websiteIntent(url,browser));call.resolve();}
        catch(ActivityNotFoundException e){call.reject("Der ausgewählte Browser ist nicht verfügbar. Bitte in den ShopiBag-Einstellungen einen anderen Browser wählen.");}
        catch(Exception e){call.reject("Webseite konnte nicht geöffnet werden.");}
    }
    private void chooseBrowser(PluginCall call,Uri url){
        if(browserDialog!=null){call.reject("Die Browserauswahl ist bereits geöffnet.");return;}
        ArrayList<String> labels=new ArrayList<>(),keys=new ArrayList<>();
        // These packages are declared in the manifest's queries section.
        PackageManager pm=getContext().getPackageManager();
        for(String key:new String[]{"chrome","samsung"}){
            if(pm.resolveActivity(websiteIntent(url,key),PackageManager.MATCH_DEFAULT_ONLY)!=null){
                keys.add(key);labels.add("chrome".equals(key)?"Google Chrome":"Samsung Internet");
            }
        }
        keys.add("system");labels.add("Android-Standardbrowser");
        browserDialog=new AlertDialog.Builder(getActivity()).setTitle("Webseite öffnen mit")
            .setItems(labels.toArray(new String[0]),(dialog,index)->launchWebsite(call,url,keys.get(index)))
            .setNegativeButton("Abbrechen",(dialog,which)->call.resolve()).create();
        browserDialog.setOnCancelListener(dialog->call.resolve());
        browserDialog.setOnDismissListener(dialog->browserDialog=null);
        browserDialog.show();
    }
    @PluginMethod public void openWebsite(PluginCall call){local(call,()->{
        Uri u=Uri.parse(call.getString("url",""));if(!("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))||u.getHost()==null||u.getUserInfo()!=null){call.reject("Ungültige Webseite.");return;}
        String browser=call.getString("browser","system");
        if("ask".equals(browser))chooseBrowser(call,u);else launchWebsite(call,u,browser);
    },false);}
    @Override protected void handleOnResume(){super.handleOnResume();stopped=false;}
    @Override protected void handleOnStop(){stopped=true;cancelUnlock();super.handleOnStop();}
    @Override protected void handleOnDestroy(){stopped=true;cancelUnlock();if(browserDialog!=null)browserDialog.cancel();io.shutdown();super.handleOnDestroy();}
}
