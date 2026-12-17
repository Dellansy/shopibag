package de.shopibag.app;

import android.Manifest;
import android.bluetooth.*;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;

/** User-initiated, authenticated/encrypted Bluetooth Classic RFCOMM transport. */
@CapacitorPlugin(name="ShopiBluetooth", permissions={
    @Permission(alias="nearby", strings={Manifest.permission.BLUETOOTH_CONNECT})
})
public class ShopiBluetooth extends Plugin {
    private static final UUID SERVICE = UUID.fromString("a6fdcc3c-3a93-43dd-9d26-681d5681a489");
    private static final int MAGIC=0x53424c31, MAX=1024*1024;
    private final ExecutorService io=Executors.newCachedThreadPool();
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
    private final Object lock=new Object();
    private Session active;
    private static final class Session {
        final String address; BluetoothSocket socket; BluetoothServerSocket server;
        ScheduledFuture<?> timeout; boolean waitingReply; boolean closed;
        Session(String address){this.address=address;}
        synchronized void attach(BluetoothSocket s) throws IOException {if(closed){s.close();throw new IOException("Abgebrochen");}socket=s;}
        synchronized void attach(BluetoothServerSocket s) throws IOException {if(closed){s.close();throw new IOException("Abgebrochen");}server=s;}
        synchronized void close(){closed=true;try{if(server!=null)server.close();}catch(IOException ignored){}try{if(socket!=null)socket.close();}catch(IOException ignored){}if(timeout!=null)timeout.cancel(false);}
    }
    private BluetoothAdapter adapter(){BluetoothManager m=(BluetoothManager)getContext().getSystemService(Context.BLUETOOTH_SERVICE);return m==null?null:m.getAdapter();}
    private boolean permitted(){return Build.VERSION.SDK_INT<31||getPermissionState("nearby")==PermissionState.GRANTED;}
    @PluginMethod public void authorize(PluginCall call){if(permitted())call.resolve();else requestPermissionForAlias("nearby",call,"authorized");}
    @PermissionCallback private void authorized(PluginCall call){if(permitted())call.resolve();else call.reject("Bitte Geräte in der Nähe erlauben.");}
    private BluetoothAdapter ready() throws IOException {if(!permitted())throw new IOException("Bluetooth-Berechtigung fehlt.");BluetoothAdapter a=adapter();if(a==null||!a.isEnabled())throw new IOException("Bitte Bluetooth in Android aktivieren.");return a;}
    @PluginMethod public void settings(PluginCall call){try{getActivity().startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));call.resolve();}catch(Exception e){call.reject("Bluetooth-Einstellungen nicht verfügbar.");}}
    @PluginMethod public void devices(PluginCall call){try{BluetoothAdapter a=ready();JSArray devices=new JSArray();for(BluetoothDevice d:a.getBondedDevices()){JSObject item=new JSObject();item.put("address",d.getAddress());item.put("name",d.getName()==null?"Gekoppeltes Gerät":d.getName());devices.put(item);}JSObject out=new JSObject();out.put("devices",devices);call.resolve(out);}catch(Exception e){call.reject(e.getMessage());}}
    private Session begin(String address) throws IOException {synchronized(lock){if(active!=null)throw new IOException("Ein Abgleich läuft bereits.");Session s=new Session(address);active=s;s.timeout=timer.schedule(()->finish(s),90,TimeUnit.SECONDS);return s;}}
    private void finish(Session s){s.close();synchronized(lock){if(active==s)active=null;}}
    private BluetoothDevice device(BluetoothAdapter a,String address) throws IOException {if(address==null)throw new IOException("Bitte ein Gerät auswählen.");for(BluetoothDevice d:a.getBondedDevices())if(address.equals(d.getAddress()))return d;throw new IOException("Bitte das Gerät zuerst in Android koppeln.");}
    private static void write(BluetoothSocket s,String payload) throws IOException {byte[] bytes=payload.getBytes(StandardCharsets.UTF_8);if(bytes.length==0||bytes.length>MAX)throw new IOException("Liste zu groß oder leer.");DataOutputStream out=new DataOutputStream(s.getOutputStream());out.writeInt(MAGIC);out.writeInt(bytes.length);out.write(bytes);out.flush();}
    private static String read(BluetoothSocket s) throws IOException {DataInputStream in=new DataInputStream(s.getInputStream());if(in.readInt()!=MAGIC)throw new IOException("Unbekanntes ShopiBag-Protokoll.");int len=in.readInt();if(len<=0||len>MAX)throw new IOException("Ungültige Nachrichtengröße.");byte[] bytes=new byte[len];in.readFully(bytes);return new String(bytes,StandardCharsets.UTF_8);}
    @PluginMethod public void send(PluginCall call){String address=call.getString("address"),payload=call.getString("payload");if(payload==null){call.reject("Keine Liste.");return;}io.execute(()->{Session s=null;try{BluetoothAdapter a=ready();BluetoothDevice d=device(a,address);s=begin(address);BluetoothSocket socket=d.createRfcommSocketToServiceRecord(SERVICE);s.attach(socket);socket.connect();write(socket,payload);String response=read(socket);JSObject out=new JSObject();out.put("payload",response);call.resolve(out);}catch(Exception e){call.reject("Bluetooth-Abgleich fehlgeschlagen: "+e.getMessage());}finally{if(s!=null)finish(s);}});}
    @PluginMethod public void receive(PluginCall call){String address=call.getString("address");io.execute(()->{Session s=null;boolean handoff=false;try{BluetoothAdapter a=ready();device(a,address);s=begin(address);BluetoothServerSocket server=a.listenUsingRfcommWithServiceRecord("ShopiBag",SERVICE);s.attach(server);BluetoothSocket socket=server.accept(85000);s.attach(socket);server.close();if(!address.equals(socket.getRemoteDevice().getAddress()))throw new IOException("Nicht ausgewähltes Gerät.");String payload=read(socket);synchronized(s){if(s.closed)throw new IOException("Abgleich abgelaufen.");s.waitingReply=true;}JSObject out=new JSObject();out.put("payload",payload);handoff=true;call.resolve(out);}catch(Exception e){call.reject("Empfang fehlgeschlagen: "+e.getMessage());}finally{if(s!=null&&!handoff)finish(s);}});}
    @PluginMethod public void reply(PluginCall call){String payload=call.getString("payload");Session s;synchronized(lock){s=active;}if(s==null||payload==null){call.reject("Keine aktive Verbindung.");return;}synchronized(s){if(!s.waitingReply||s.closed){call.reject("Keine wartende Verbindung.");return;}s.waitingReply=false;}io.execute(()->{try{write(s.socket,payload);call.resolve();}catch(Exception e){call.reject("Antwort fehlgeschlagen: "+e.getMessage());}finally{finish(s);}});}
    @PluginMethod public void cancel(PluginCall call){Session s;synchronized(lock){s=active;}if(s!=null)finish(s);call.resolve();}
    @Override protected void handleOnDestroy(){Session s;synchronized(lock){s=active;}if(s!=null)finish(s);io.shutdownNow();timer.shutdownNow();super.handleOnDestroy();}
}
