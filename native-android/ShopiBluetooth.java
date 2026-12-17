package de.shopibag.app;

import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import org.json.JSONObject;

@CapacitorPlugin(name="ShopiBluetooth",permissions={
    @Permission(alias="nearby",strings={Manifest.permission.BLUETOOTH_CONNECT}),
    @Permission(alias="notifications",strings={Manifest.permission.POST_NOTIFICATIONS})
})
public class ShopiBluetooth extends Plugin {
    private BluetoothAdapter adapter(){BluetoothManager m=(BluetoothManager)getContext().getSystemService(Context.BLUETOOTH_SERVICE);return m==null?null:m.getAdapter();}
    private boolean permitted(){return ShopiSyncService.permitted(getContext());}
    private BluetoothAdapter ready()throws Exception{if(!permitted())throw new Exception("Bitte Geräte in der Nähe erlauben.");BluetoothAdapter a=adapter();if(a==null||!a.isEnabled())throw new Exception("Bitte Bluetooth aktivieren.");return a;}
    @PluginMethod public void authorize(PluginCall call){if(permitted())call.resolve();else requestPermissionForAlias("nearby",call,"authorized");}
    @PermissionCallback private void authorized(PluginCall call){if(permitted())call.resolve();else call.reject("Bitte Geräte in der Nähe erlauben.");}
    @PluginMethod public void authorizeNotifications(PluginCall call){if(ShopiSyncService.notifications(getContext()))call.resolve();else if(Build.VERSION.SDK_INT>=33&&getPermissionState("notifications")!=PermissionState.GRANTED)requestPermissionForAlias("notifications",call,"notified");else call.reject("Bitte ShopiBag-Benachrichtigungen in Android aktivieren.");}
    @PermissionCallback private void notified(PluginCall call){if(ShopiSyncService.notifications(getContext()))call.resolve();else call.reject("Bitte Benachrichtigungen erlauben, damit der Hintergrundabgleich sichtbar bleibt.");}
    @PluginMethod public void settings(PluginCall call){try{getActivity().startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));call.resolve();}catch(Exception e){call.reject("Bluetooth-Einstellungen nicht verfügbar.");}}
    @PluginMethod public void devices(PluginCall call){try{JSArray devices=new JSArray();for(BluetoothDevice d:ready().getBondedDevices()){JSObject item=new JSObject();item.put("address",d.getAddress());item.put("name",d.getName()==null?"Gekoppeltes Gerät":d.getName());devices.put(item);}JSObject out=new JSObject();out.put("devices",devices);call.resolve(out);}catch(Exception e){call.reject(e.getMessage());}}
    private JSObject snapshot()throws Exception{SyncStore.Config c=SyncStore.get(getContext());JSObject r=new JSObject();r.put("enabled",c.enabled);r.put("address",c.address);r.put("role",c.role);r.put("token",c.token);r.put("payload",c.list==null?"":c.list.toString());r.put("running",ShopiSyncService.running);r.put("status",ShopiSyncService.status);r.put("lastSync",ShopiSyncService.lastSync);return r;}
    private void start()throws Exception{if(!permitted()||!ShopiSyncService.notifications(getContext()))throw new Exception("Bluetooth- und Benachrichtigungsfreigabe erforderlich.");Intent i=new Intent(getContext(),ShopiSyncService.class);if(Build.VERSION.SDK_INT>=26)getContext().startForegroundService(i);else getContext().startService(i);}
    @PluginMethod public void configure(PluginCall call){try{String address=call.getString("address"),role=call.getString("role"),payload=call.getString("payload","");if(!ShopiSyncService.notifications(getContext()))throw new Exception("Bitte Benachrichtigungen erlauben.");boolean paired=false;for(BluetoothDevice d:ready().getBondedDevices())if(d.getAddress().equals(address))paired=true;if(!paired)throw new Exception("Bitte Gerät zuerst in Android koppeln.");SyncStore.configure(getContext(),address,role,payload.isEmpty()?null:new JSONObject(payload));try{start();}catch(Exception e){SyncStore.stop(getContext(),false);throw e;}call.resolve(snapshot());}catch(Exception e){call.reject(e.getMessage());}}
    @PluginMethod public void state(PluginCall call){try{call.resolve(snapshot());}catch(Exception e){call.reject(e.getMessage());}}
    @PluginMethod public void submit(PluginCall call){try{SyncStore.mergeLocal(getContext(),call.getString("token",""),new JSONObject(call.getString("payload","")));call.resolve(snapshot());}catch(Exception e){call.reject(e.getMessage());}}
    @PluginMethod public void resumeSync(PluginCall call){try{if(SyncStore.get(getContext()).enabled&&!ShopiSyncService.running)start();call.resolve(snapshot());}catch(Exception e){call.reject(e.getMessage());}}
    @PluginMethod public void stopSync(PluginCall call){try{SyncStore.stop(getContext(),Boolean.TRUE.equals(call.getBoolean("discard",false)));getContext().stopService(new Intent(getContext(),ShopiSyncService.class));call.resolve(snapshot());}catch(Exception e){call.reject(e.getMessage());}}
}
