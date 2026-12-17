package de.shopibag.app;

import android.app.PendingIntent;
import android.app.assist.AssistStructure;
import android.content.Intent;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.service.autofill.*;
import android.widget.RemoteViews;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** No plaintext access until the user chooses the authenticated dataset. */
public class ShopiAutofillService extends AutofillService {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static final AtomicInteger next=new AtomicInteger();
    private static final LinkedHashMap<String,Request> requests=new LinkedHashMap<>();
    private static final class Request {final AutofillTarget target;final long expires;Request(AutofillTarget t){target=t;expires=SystemClock.elapsedRealtime()+120_000;}}
    private static synchronized String issue(AutofillTarget t){requests.values().removeIf(r->r.expires<SystemClock.elapsedRealtime());while(requests.size()>=32)requests.remove(requests.keySet().iterator().next());String token=UUID.randomUUID().toString();requests.put(token,new Request(t));return token;}
    static synchronized AutofillTarget consume(String token){Request r=requests.remove(token);return r==null||r.expires<SystemClock.elapsedRealtime()?null:r.target;}
    static RemoteViews label(String pkg,String title){RemoteViews r=new RemoteViews(pkg,android.R.layout.simple_list_item_1);r.setTextViewText(android.R.id.text1,title);return r;}
    // Only fixed diagnostic messages and a timestamp, never a URL, form value or credential.
    static void diagnostic(android.content.Context c,String message){c.getSharedPreferences("shopibag-autofill-diagnostic",MODE_PRIVATE).edit().putString("message",message).putLong("time",System.currentTimeMillis()).apply();}
    @Override public void onFillRequest(FillRequest request,CancellationSignal cancel,FillCallback callback){
        diagnostic(this,"Android hat eine Autofill-Anfrage übermittelt.");
        worker.execute(()->{
        FillResponse response=null;
        try {
            if(Build.VERSION.SDK_INT<28){diagnostic(this,"Android-Version wird nicht unterstützt.");}
            else if(cancel.isCanceled()){diagnostic(this,"Android hat die Anfrage abgebrochen.");}
            else if(AutofillVault.read(this)==null){diagnostic(this,"Noch kein nativer Tresor. ShopiBag-Tresor öffnen und Zugang speichern.");}
            else {
                List<FillContext> contexts=request.getFillContexts();AssistStructure st=contexts.isEmpty()?null:contexts.get(contexts.size()-1).getStructure();
                AutofillTarget t=AutofillTarget.parse(this,st,message->diagnostic(this,message));
                if(t!=null){
                    String token=issue(t);Intent i=new Intent(this,AutofillUnlockActivity.class).setAction("de.shopibag.app.FILL").putExtra("request",token);
                    int flags=PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_CANCEL_CURRENT;if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
                    PendingIntent pi=PendingIntent.getActivity(this,next.incrementAndGet(),i,flags);
                    RemoteViews title=label(getPackageName(),"🐝 ShopiBag – Zugang auswählen");
                    Dataset.Builder d=new Dataset.Builder(title);for(android.view.autofill.AutofillId id:t.ids())d.setValue(id,null);
                    d.setAuthentication(pi.getIntentSender());response=new FillResponse.Builder().addDataset(d.build()).build();diagnostic(this,"ShopiBag hat Android einen Entsperr-Vorschlag angeboten.");
                }
            }
        }catch(Exception e){response=null;diagnostic(this,"Autofill-Anfrage konnte intern nicht verarbeitet werden.");}
        if(!cancel.isCanceled())callback.onSuccess(response);
        });
    }
    @Override public void onDestroy(){worker.shutdownNow();super.onDestroy();}
    @Override public void onSaveRequest(SaveRequest request,SaveCallback callback){callback.onFailure("Zugangsdaten bitte direkt im ShopiBag-Tresor speichern.");}
}
