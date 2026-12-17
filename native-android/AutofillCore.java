package de.shopibag.app;

import java.net.URI;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** No Android dependencies: tested with the same WebCrypto format as the web vault. */
final class AutofillCore {
    static String host(String raw) {
        if (raw == null || raw.isEmpty() || raw.endsWith(".") || raw.indexOf(':') >= 0 || raw.indexOf('/') >= 0 || raw.indexOf('@') >= 0) return null;
        try {
            if(!raw.matches("[A-Za-z0-9.-]+"))return null;
            String result = raw.toLowerCase(Locale.ROOT);
            for(String label:result.split("\\.",-1))if(!label.matches("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"))return null;
            if (result.length() > 253 || !result.contains(".") || result.matches("[0-9.]+")) return null;
            return result;
        } catch (IllegalArgumentException e) { return null; }
    }
    static String websiteHost(String url) {
        try {
            URI u = new URI(url);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getRawUserInfo() != null || (u.getPort()!=-1 && u.getPort()!=443)) return null;
            // JS URL normalizes international host names to ASCII when storing/opening.
            return host(u.getHost());
        } catch (Exception e) { return null; }
    }
    static boolean matches(String url, String target) {
        String a=websiteHost(url), b=host(target); return a!=null && a.equals(b);
    }
    static byte[] derive(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec=new PBEKeySpec(password,salt,600000,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    static byte[] decrypt(byte[] key, byte[] iv, byte[] data) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
        return c.doFinal(data);
    }
}
