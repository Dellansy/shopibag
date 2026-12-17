package de.shopibag.app;
import java.util.Base64;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;

public class AutofillCoreTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception {
        check(AutofillCore.matches("https://www.example.org/login","WWW.EXAMPLE.ORG"));
        check(AutofillCore.matches("https://www.example.org:443/login","www.example.org"));
        for(String url:new String[]{"http://www.example.org","https://example.org","https://www.example.org.evil.net","https://evil.net/www.example.org","https://www.example.org@evil.net","https://evil.net@www.example.org","https://www.example.org:444","https://www.example.org.","https://www.example.org\\@evil.net"})check(!AutofillCore.matches(url,"www.example.org"));
        check(!AutofillCore.matches("https://fass.de","faß.de"));check(!AutofillCore.matches("https://127.0.0.1","127.0.0.1"));
        // Chrome virtual fields may both report focused=false. Trust the exact
        // ID from FillContext, never another field's focus flag.
        record Field(String id,boolean focused) {}
        Field user=new Field("user",false),pass=new Field("pass",false),other=new Field("other",true);
        var fields=java.util.List.of(user,pass,other);
        check(AutofillCore.selectFocus(fields,"pass",Field::id,Field::focused)==pass);
        check(AutofillCore.selectFocus(fields,"unknown",Field::id,Field::focused)==null);
        check(AutofillCore.selectFocus(fields,null,Field::id,Field::focused)==other);
        check(AutofillCore.selectFocus(java.util.List.of(user,pass),null,Field::id,Field::focused)==null);
        check(AutofillCore.selectFocus(java.util.List.of(pass,pass),"pass",Field::id,Field::focused)==null);
        check(AutofillCore.selectFocus(java.util.List.of(other,new Field("another",true)),null,Field::id,Field::focused)==null);
        Base64.Decoder b64=Base64.getDecoder();byte[] salt=b64.decode(args[0]),iv=b64.decode(args[1]),data=b64.decode(args[2]),plain=b64.decode(args[3]);
        byte[] key=AutofillCore.derive("Test-ä-🔐-password".toCharArray(),salt);
        check(Arrays.equals(plain,AutofillCore.decrypt(key,iv,data)));
        byte[] wrong=AutofillCore.derive("wrong".toCharArray(),salt);boolean rejected=false;try{AutofillCore.decrypt(wrong,iv,data);}catch(Exception e){rejected=true;}check(rejected);
        data[0]^=1;rejected=false;try{AutofillCore.decrypt(key,iv,data);}catch(Exception e){rejected=true;}check(rejected);Arrays.fill(key,(byte)0);Arrays.fill(wrong,(byte)0);
        System.out.println("PASS: native exact-host policy, WebCrypto format incl. Unicode master password, wrong password and tamper rejection");
    }
}
