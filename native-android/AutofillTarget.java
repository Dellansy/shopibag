package de.shopibag.app;

import android.app.assist.AssistStructure;
import android.content.Context;
import android.content.pm.*;
import android.os.Build;
import android.text.InputType;
import android.util.Pair;
import android.view.View;
import android.view.ViewStructure;
import android.view.autofill.AutofillId;
import java.security.MessageDigest;
import java.util.*;

/** Conservative parser: trusted browser, explicit HTTPS host, unambiguous fields. */
final class AutofillTarget {
    // Release signing certificate SHA-256 values, Google published list:
    // https://www.gstatic.com/gpm-passkeys-privileged-apps/apps.json (2026-12-17).
    private static final Map<String,String> PINS=new HashMap<>();
    static {
        PINS.put("com.android.chrome","F0FD6C5B410F25CB25C3B53346C8972FAE30F8EE7411DF910480AD6B2D60DB83");
        PINS.put("org.mozilla.firefox","A78B62A5165B4494B2FEAD9E76A280D22D937FEE6251AECE599446B2EA319B04");
        PINS.put("com.brave.browser","9C2DB70513515FDBFBBC585B3EDF3D7123D4DC67C94FFD306361C1D79BBF18AC");
        PINS.put("com.microsoft.emmx","01E1999710A82C2749B4D50C445DC85D670B6136089D0A766A73827C82A1EAC9");
        PINS.put("com.sec.android.app.sbrowser","34DF0E7A9F1CF1892E45C056B4973CD81CCF148A4050D11AEA4AC5A65F900A42");
    }
    final String pkg,host;final AutofillId username,password,trigger;
    AutofillTarget(String pkg,String host,AutofillId username,AutofillId password,AutofillId trigger){this.pkg=pkg;this.host=host;this.username=username;this.password=password;this.trigger=trigger;}
    private static boolean trusted(Context c,String pkg){
        String pin=PINS.get(pkg);if(pin==null||Build.VERSION.SDK_INT<28)return false;
        try {
            PackageInfo p=c.getPackageManager().getPackageInfo(pkg,PackageManager.GET_SIGNING_CERTIFICATES);
            if(p.signingInfo==null||p.signingInfo.hasMultipleSigners())return false;
            Signature[] signatures=p.signingInfo.getApkContentsSigners();if(signatures==null||signatures.length!=1)return false;
            byte[] digest=MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray());StringBuilder hex=new StringBuilder();for(byte b:digest)hex.append(String.format(Locale.ROOT,"%02X",b&255));return pin.equals(hex.toString());
        }catch(Exception e){return false;}
    }
    private static final class Field {AutofillId id;String host;boolean focused;int kind,group;Field(AutofillId id,String host,boolean focused,int kind,int group){this.id=id;this.host=host;this.focused=focused;this.kind=kind;this.group=group;}}
    private static final class Scan {List<Field> fields=new ArrayList<>();int nodes,groups;boolean unsafe;}
    private static String lower(String s){return s==null?"":s.toLowerCase(Locale.ROOT);}
    private static int kind(AssistStructure.ViewNode n){
        StringBuilder hints=new StringBuilder();String[] a=n.getAutofillHints();if(a!=null)for(String h:a)hints.append(' ').append(lower(h));
        String ac="",type="",name="";ViewStructure.HtmlInfo html=n.getHtmlInfo();
        if(html!=null){if(!"input".equals(lower(html.getTag())))return 0;List<Pair<String,String>> at=html.getAttributes();if(at!=null)for(Pair<String,String> p:at){String k=lower(p.first),v=lower(p.second);if(k.equals("autocomplete"))ac=v;if(k.equals("type"))type=v;if(k.equals("name")||k.equals("id"))name+=" "+v;}}
        name=name.replace('_',' ').replace('-',' ').replace('.',' ');
        String h=hints.toString()+" "+ac;String all=h+" "+name;
        if(all.contains("new-password")||all.contains("newpassword")||all.contains("new password")||all.contains("confirm")||all.contains("repeat")||all.contains("one-time-code")||all.contains("otp")||h.contains("creditcard"))return 3;
        int input=n.getInputType(),variation=input&InputType.TYPE_MASK_VARIATION;
        boolean text=(input&InputType.TYPE_MASK_CLASS)==InputType.TYPE_CLASS_TEXT;
        if(type.equals("password")||h.contains("password")||(text&&(variation==InputType.TYPE_TEXT_VARIATION_PASSWORD||variation==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)))return 2;
        if(h.contains("username")||name.matches(".*\\b(user(name)?|login|email|identifier)\\b.*"))return 1;
        if(h.contains("email")||type.equals("email")||(text&&(variation==InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||variation==InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)))return 1;
        return 0;
    }
    private static void walk(AssistStructure.ViewNode n,String inheritedHost,String inheritedScheme,Scan s,int depth,int group){
        if(n==null)return;if(++s.nodes>20000||depth>100){s.unsafe=true;return;}
        String raw=n.getWebDomain(),scheme=n.getWebScheme(),host=inheritedHost;
        if(raw!=null&&!raw.isEmpty()){
            host=AutofillCore.host(raw);
            // Do not infer HTTPS when a new origin gives no scheme.
            inheritedScheme=scheme;
        }else if(scheme!=null&&!scheme.isEmpty())inheritedScheme=scheme;
        if(!"https".equalsIgnoreCase(inheritedScheme))host=null;
        ViewStructure.HtmlInfo html=n.getHtmlInfo();if(html!=null&&"form".equals(lower(html.getTag())))group=++s.groups;
        if(n.getAutofillType()==View.AUTOFILL_TYPE_TEXT&&n.isEnabled()&&n.getVisibility()==View.VISIBLE&&n.getAutofillId()!=null){int k=kind(n);if(k!=0)s.fields.add(new Field(n.getAutofillId(),host,n.isFocused(),k,group));}
        for(int i=0;i<n.getChildCount()&&!s.unsafe;i++)walk(n.getChildAt(i),host,inheritedScheme,s,depth+1,group);
    }
    private static AutofillTarget rejected(java.util.function.Consumer<String> reason,String message){reason.accept(message);return null;}
    static AutofillTarget parse(Context c,AssistStructure st,AutofillId trigger,java.util.function.Consumer<String> reason){
        if(st==null||Build.VERSION.SDK_INT<28||st.getActivityComponent()==null)return rejected(reason,"Browser hat keine auswertbare Formularstruktur übermittelt.");
        String pkg=st.getActivityComponent().getPackageName();if(!trusted(c,pkg))return rejected(reason,"Browser oder Signatur nicht in der geprüften Liste.");
        Scan s=new Scan();for(int i=0;i<st.getWindowNodeCount()&&!s.unsafe;i++)walk(st.getWindowNodeAt(i).getRootViewNode(),null,null,s,0,++s.groups);
        if(s.unsafe)return rejected(reason,"Formularstruktur zu groß oder verschachtelt.");
        // Chrome virtual input nodes need not carry ViewNode.isFocused(). Android
        // 10+ supplies the actual field that triggered the fill request.
        Field focus=AutofillCore.selectFocus(s.fields,trigger,f->f.id,f->f.focused);
        if(focus==null)return rejected(reason,trigger==null?"Kein aktives, eindeutig erkennbares Anmeldefeld.":"Android meldet ein Feld, das nicht eindeutig als Anmeldefeld erkannt wurde.");
        if(focus.host==null)return rejected(reason,"Browser hat keine überprüfbare HTTPS-Domain für das Feld geliefert.");
        if(focus.kind==3)return rejected(reason,"Registrierungs-, Bestätigungs- oder Einmalcodefeld.");
        AutofillId user=null,pass=null;
        for(Field f:s.fields){if(f.group!=focus.group||!focus.host.equals(f.host))continue;if(f.kind==3)return rejected(reason,"Anmelde- und Registrierungsfelder nicht eindeutig getrennt.");if(f.kind==1){if(user!=null&&!user.equals(f.id))return rejected(reason,"Mehrere mögliche Benutzernamenfelder.");user=f.id;}if(f.kind==2){if(pass!=null&&!pass.equals(f.id))return rejected(reason,"Mehrere mögliche Passwortfelder.");pass=f.id;}}
        return user==null&&pass==null?rejected(reason,"Keine passenden Anmeldefelder."):new AutofillTarget(pkg,focus.host,user,pass,focus.id);
    }
    boolean same(AutofillTarget t){return t!=null&&pkg.equals(t.pkg)&&host.equals(t.host)&&Objects.equals(username,t.username)&&Objects.equals(password,t.password)&&Objects.equals(trigger,t.trigger);}
    AutofillId[] ids(){return username==null?new AutofillId[]{password}:password==null?new AutofillId[]{username}:new AutofillId[]{username,password};}
}
