package de.shopibag.app;

import android.app.Activity;
import android.app.assist.AssistStructure;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.*;
import android.service.autofill.Dataset;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.view.autofill.AutofillManager;
import android.view.autofill.AutofillValue;
import android.widget.*;
import org.json.*;
import java.util.Arrays;
import java.util.concurrent.*;
import javax.crypto.Cipher;

/** Private, secure native authentication screen. Never sends secrets into the WebView. */
public class AutofillUnlockActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private AutofillTarget target;private AutofillVault.Blob blob;private boolean enroll,busy,completed;
    private LinearLayout layout;private TextView status;private EditText password;private Button master,biometric,remove;private CheckBox showMaster;
    private CancellationSignal biometricCancel;private byte[] enrollmentKey;
    private final Handler expiry=new Handler(Looper.getMainLooper());private final Runnable expire=()->finish();
    private void wipeEnrollment(){if(enrollmentKey!=null){Arrays.fill(enrollmentKey,(byte)0);enrollmentKey=null;}}
    @Override public void onCreate(Bundle saved){super.onCreate(saved);setResult(RESULT_CANCELED);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        if(Build.VERSION.SDK_INT<28||saved!=null){finish();return;}
        try {
            enroll="de.shopibag.app.ENROLL".equals(getIntent().getAction());
            String requestedId=enroll?getIntent().getStringExtra("vaultId"):null;
            if(!enroll){if(!"de.shopibag.app.FILL".equals(getIntent().getAction())){finish();return;}
                ShopiAutofillService.Request request=ShopiAutofillService.consume(getIntent().getStringExtra("request"));
                AutofillTarget expected=request==null?null:request.target;requestedId=request==null?null:request.vaultId;
                AssistStructure structure=getIntent().getParcelableExtra(AutofillManager.EXTRA_ASSIST_STRUCTURE);
                if(expected==null){ShopiAutofillService.diagnostic(this,"Autofill-Freigabe abgelaufen. Anmeldefeld erneut antippen.");finish();return;}
                // Re-parse the framework-provided AssistStructure using the original
                // trigger ID, then compare the origin, browser and all field IDs.
                target=AutofillTarget.parse(this,structure,expected.trigger,message->ShopiAutofillService.diagnostic(this,message));
                if(!expected.same(target)){if(target!=null)ShopiAutofillService.diagnostic(this,"Autofill-Ziel hat sich geändert. Anmeldefeld erneut antippen.");finish();return;}}
            blob=AutofillVault.read(this);if(blob==null||!blob.id.equals(requestedId)){finish();return;}screen();expiry.postDelayed(expire,120_000);
        }catch(Exception e){finish();}
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int sp){TextView v=new TextView(this);v.setText(value);v.setTextSize(sp);v.setPadding(0,dp(8),0,dp(8));return v;}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setFilterTouchesWhenObscured(true);b.setOnClickListener(v->action.run());layout.addView(b);return b;}
    private void base(String title){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setPadding(dp(24),dp(24),dp(24),dp(24));scroll.addView(layout);setContentView(scroll);layout.addView(text("🐝 ShopiBag",26));layout.addView(text(title,21));}
    private void screen(){base(enroll?"Fingerabdruck einrichten":"Zugangsdaten ausfüllen");
        layout.addView(text(enroll?"Bestätige dein Master-Passwort. Danach schützt Android den Tresorschlüssel mit deiner Biometrie.":"Ziel: https://"+target.host+"\nNur Zugangsdaten für diese exakte Domain werden angezeigt.",16));
        try{layout.addView(text("Tresor: "+AutofillVault.name(this,blob.id),16));}catch(Exception ignored){}
        password=new EditText(this);password.setSingleLine(true);password.setHint("Master-Passwort");password.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);password.setSaveEnabled(false);password.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);password.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);password.setFilterTouchesWhenObscured(true);layout.addView(password);
        showMaster=new CheckBox(this);showMaster.setText("Master-Passwort anzeigen");showMaster.setFilterTouchesWhenObscured(true);showMaster.setOnCheckedChangeListener((v,checked)->{int start=password.getSelectionStart(),end=password.getSelectionEnd();password.setTransformationMethod(checked?null:android.text.method.PasswordTransformationMethod.getInstance());if(start>=0&&end>=0)password.setSelection(start,end);});layout.addView(showMaster);
        master=button(enroll?"Master-Passwort prüfen":"Mit Master-Passwort entsperren",this::master);
        biometric=null;remove=null;
        if(!enroll&&AutofillBiometric.configured(this,blob))biometric=button("Mit Fingerabdruck / Biometrie entsperren",this::biometric);
        if(enroll&&AutofillBiometric.configured(this,blob))remove=button("Biometrie deaktivieren",()->{try{if(!AutofillVault.current(this,blob))throw new IllegalStateException();AutofillBiometric.remove(this,blob);finish();}catch(Exception e){message("Deaktivieren fehlgeschlagen.");}});
        status=text("",14);layout.addView(status);button("Abbrechen",this::finish);
    }
    private void message(String s){if(status!=null)status.setText(s);}
    private void busy(boolean b){busy=b;if(master!=null)master.setEnabled(!b);if(biometric!=null)biometric.setEnabled(!b);if(remove!=null)remove.setEnabled(!b);if(password!=null)password.setEnabled(!b);if(showMaster!=null){if(b)showMaster.setChecked(false);showMaster.setEnabled(!b);}}
    private boolean alive(){return !completed&&!isFinishing()&&!isDestroyed();}
    private void master(){if(busy)return;char[] chars=new char[password.length()];password.getText().getChars(0,chars.length,chars,0);password.getText().clear();if(chars.length==0)return;busy(true);message("Tresor wird geprüft …");
        worker.execute(()->{byte[] key=null;try{key=blob.key(chars);JSONArray rows=blob.open(key);if(!AutofillVault.current(this,blob))throw new IllegalStateException();
            if(enroll){byte[] transfer=key;key=null;runOnUiThread(()->{if(!alive()){Arrays.fill(transfer,(byte)0);return;}enrollBiometric(transfer);});}
            else runOnUiThread(()->{if(alive())choose(rows);});
        }catch(Exception e){runOnUiThread(()->{if(alive()){busy(false);message("Entsperren fehlgeschlagen. Master-Passwort prüfen.");}});}finally{Arrays.fill(chars,'\0');if(key!=null)Arrays.fill(key,(byte)0);}});
    }
    private interface Authenticated{void done(Cipher cipher);}
    private void prompt(Cipher cipher,String title,Authenticated action){
        biometricCancel=new CancellationSignal();BiometricPrompt.Builder b=new BiometricPrompt.Builder(this).setTitle(title).setSubtitle(enroll?"ShopiBag-Tresor":"https://"+target.host).setNegativeButton("Abbrechen",getMainExecutor(),(d,w)->{wipeEnrollment();if(alive()){busy(false);message("Biometrie abgebrochen.");}});
        if(Build.VERSION.SDK_INT>=30)b.setAllowedAuthenticators(android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG);
        b.build().authenticate(new BiometricPrompt.CryptoObject(cipher),biometricCancel,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){if(!alive()){wipeEnrollment();return;}Cipher c=result.getCryptoObject()==null?null:result.getCryptoObject().getCipher();if(c==null){wipeEnrollment();busy(false);message("Biometrie nicht verfügbar.");return;}action.done(c);}
            @Override public void onAuthenticationError(int code,CharSequence err){wipeEnrollment();if(alive()){busy(false);message("Biometrie nicht verfügbar oder abgebrochen. Master-Passwort verwenden.");}}
        });
    }
    private void enrollBiometric(byte[] key){enrollmentKey=key;try{
        if(!AutofillVault.current(this,blob))throw new IllegalStateException();Cipher c=AutofillBiometric.enrollmentCipher(this,blob);prompt(c,"Biometrie für ShopiBag aktivieren",authenticated->{try{if(!AutofillVault.current(this,blob)||enrollmentKey==null)throw new IllegalStateException();AutofillBiometric.save(this,blob,authenticated,enrollmentKey);wipeEnrollment();Toast.makeText(this,"Biometrie aktiviert",Toast.LENGTH_SHORT).show();finish();}catch(Exception e){wipeEnrollment();busy(false);message("Biometrie konnte nicht eingerichtet werden.");}});
    }catch(Exception e){wipeEnrollment();busy(false);message("Keine geeignete starke Biometrie eingerichtet.");}}
    private void biometric(){if(busy)return;busy(true);message("");try{prompt(AutofillBiometric.unlockCipher(this,blob),"ShopiBag entsperren",c->{byte[] key=null;try{key=AutofillBiometric.unlock(this,blob,c);JSONArray rows=blob.open(key);if(!AutofillVault.current(this,blob))throw new IllegalStateException();choose(rows);}catch(Exception e){busy(false);message("Biometrie nicht mehr gültig. Master-Passwort verwenden.");}finally{if(key!=null)Arrays.fill(key,(byte)0);}});}catch(Exception e){busy(false);message("Biometrie nicht verfügbar. Master-Passwort verwenden.");}}
    private void choose(JSONArray rows){if(!alive())return;password.getText().clear();
        java.util.ArrayList<JSONObject> matches=new java.util.ArrayList<>();
        for(int i=0;i<rows.length();i++){JSONObject r=rows.optJSONObject(i);if(r==null||!AutofillCore.matches(r.optString("url"),target.host))continue;String user=r.optString("username"),pass=r.optString("password");if((target.password!=null&&pass.isEmpty())||(target.username!=null&&user.isEmpty()))continue;matches.add(r);}
        // User has already selected the authenticated dataset and unlocked for this exact host.
        if(matches.size()==1){JSONObject only=matches.get(0);fill(only.optString("username"),only.optString("password"));return;}
        base("Zugang für https://"+target.host);layout.addView(text("Wähle den Zugang, der in das Formular eingefügt werden soll.",16));
        for(JSONObject r:matches){String user=r.optString("username"),pass=r.optString("password");button(r.optString("name")+"\n"+user,()->fill(user,pass));}
        if(matches.isEmpty()){ShopiAutofillService.diagnostic(this,"Tresor entsperrt, aber kein passender Zugang für die Anmeldedomain.");layout.addView(text("Keine passenden Zugangsdaten. Speichere im Tresor die genaue HTTPS-Anmeldedomain (einschließlich www oder login-Subdomain).",16));}status=text("",14);layout.addView(status);button("Abbrechen",this::finish);
    }
    private void fill(String user,String pass){if(!alive())return;try{
        if(!AutofillVault.current(this,blob))throw new IllegalStateException();
        Dataset.Builder d=new Dataset.Builder(ShopiAutofillService.label(getPackageName(),"ShopiBag"));
        if(target.username!=null&&!user.isEmpty())d.setValue(target.username,AutofillValue.forText(user));if(target.password!=null&&!pass.isEmpty())d.setValue(target.password,AutofillValue.forText(pass));
        Intent data=new Intent();data.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT,d.build());if(Build.VERSION.SDK_INT>=31)data.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT_EPHEMERAL_DATASET,true);ShopiAutofillService.diagnostic(this,"Zugangsdaten nach Entsperrung an Android übergeben.");completed=true;setResult(RESULT_OK,data);finish();
    }catch(Exception e){message("Tresor wurde geändert. Bitte Autofill erneut starten.");}}
    @Override protected void onStop(){super.onStop();if(!completed&&!isFinishing()){setResult(RESULT_CANCELED);finish();}}
    @Override protected void onDestroy(){if(biometricCancel!=null)biometricCancel.cancel();wipeEnrollment();if(password!=null)password.getText().clear();worker.shutdownNow();expiry.removeCallbacks(expire);super.onDestroy();}
}
