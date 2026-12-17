package de.shopibag.app;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
public class MainActivity extends BridgeActivity {
    @Override public void onCreate(Bundle savedInstanceState){
        registerPlugin(ShopiBluetooth.class);
        registerPlugin(ShopiFiles.class);
        super.onCreate(savedInstanceState);
    }
}
