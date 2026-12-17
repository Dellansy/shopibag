package de.shopibag.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Optional per-operation biometric protection of the derived AES key, never the password. */
final class AutofillBiometric {
    private static final String ALIAS="shopibag-autofill-biometric-v1";
    private static String suffix(AutofillVault.Blob b){return "legacy".equals(b.id)?"":"-"+b.id;}
    private static SharedPreferences prefs(Context c,AutofillVault.Blob b){return c.getSharedPreferences("shopibag-autofill-bio-v1"+suffix(b),Context.MODE_PRIVATE);}
    private static String alias(AutofillVault.Blob b){return ALIAS+suffix(b);}
    private static KeyStore ks()throws Exception {KeyStore k=KeyStore.getInstance("AndroidKeyStore");k.load(null);return k;}
    static boolean configured(Context c,AutofillVault.Blob b){return b!=null&&b.saltText.equals(prefs(c,b).getString("salt",""))&&prefs(c,b).contains("wrapped")&&prefs(c,b).contains("iv");}
    static void remove(Context c,AutofillVault.Blob b)throws Exception {if(!prefs(c,b).edit().clear().commit())throw new IllegalStateException();ks().deleteEntry(alias(b));}
    static Cipher enrollmentCipher(Context c,AutofillVault.Blob b)throws Exception {
        remove(c,b);KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        KeyGenParameterSpec.Builder spec=new KeyGenParameterSpec.Builder(alias(b),KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256)
            .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true);
        if(Build.VERSION.SDK_INT>=30)spec.setUserAuthenticationParameters(0,KeyProperties.AUTH_BIOMETRIC_STRONG);else spec.setUserAuthenticationValidityDurationSeconds(-1);
        gen.init(spec.build());Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,gen.generateKey());return cipher;
    }
    static void save(Context c,AutofillVault.Blob b,Cipher cipher,byte[] key)throws Exception {
        cipher.updateAAD(b.salt);byte[] wrapped=cipher.doFinal(key);
        if(!prefs(c,b).edit().putString("salt",b.saltText).putString("wrapped",Base64.encodeToString(wrapped,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).commit())throw new IllegalStateException();
    }
    static Cipher unlockCipher(Context c,AutofillVault.Blob b)throws Exception {
        if(!configured(c,b))throw new IllegalStateException();SecretKey key=(SecretKey)ks().getKey(alias(b),null);if(key==null)throw new IllegalStateException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(prefs(c,b).getString("iv",""),Base64.DEFAULT)));return cipher;
    }
    static byte[] unlock(Context c,AutofillVault.Blob b,Cipher cipher)throws Exception {
        if(!configured(c,b))throw new IllegalStateException();cipher.updateAAD(b.salt);byte[] key=cipher.doFinal(Base64.decode(prefs(c,b).getString("wrapped",""),Base64.DEFAULT));if(key.length!=32)throw new IllegalStateException();return key;
    }
}
