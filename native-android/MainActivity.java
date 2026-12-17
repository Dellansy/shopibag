package de.shopibag.app;
import android.os.Bundle;
import android.webkit.WebView;
import androidx.activity.OnBackPressedCallback;
import com.getcapacitor.BridgeActivity;
public class MainActivity extends BridgeActivity {
    @Override public void onCreate(Bundle savedInstanceState){
        registerPlugin(ShopiBluetooth.class);
        registerPlugin(ShopiFiles.class);
        registerPlugin(ShopiAutofill.class);
        super.onCreate(savedInstanceState);
        if (android.os.Build.VERSION.SDK_INT >= 26 && getBridge()!=null && getBridge().getWebView()!=null)
            getBridge().getWebView().setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            private boolean dispatching;
            @Override public void handleOnBackPressed() {
                if (dispatching || isFinishing() || isDestroyed()) return;
                if (getBridge() == null || getBridge().getWebView() == null) return;
                WebView web = getBridge().getWebView();
                dispatching = true;
                web.evaluateJavascript("(function(){try{return typeof window.ShopiAndroidBack==='function'?window.ShopiAndroidBack():null;}catch(e){console.error(e);return true;}})()", result -> {
                    dispatching = false;
                    if (isFinishing() || isDestroyed()) return;
                    if ("false".equals(result)) {
                        // Root screen: keep the foreground Bluetooth service alive.
                        moveTaskToBack(true);
                    } else if ("null".equals(result) && web.canGoBack()) {
                        // Static legal pages have no React navigation handler.
                        web.goBack();
                    }
                });
            }
        });
    }
}
