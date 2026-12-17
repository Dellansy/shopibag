package de.shopibag.app;

import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.*;
import org.json.JSONObject;

/** A user-enabled connectedDevice foreground service. No WebView is needed for transport. */
public class ShopiSyncService extends Service {
    static final String STOP="de.shopibag.app.STOP_SYNC";
    private static final UUID SERVICE=UUID.fromString("a6fdcc3c-3a93-43dd-9d26-681d5681a490");
    private static final int MAGIC=0x53424c32, NOTIFICATION=6100;
    private static final String CHANNEL="shopibag_sync";
    static volatile boolean running=false;
    static volatile String status="Pausiert";
    static volatile long lastSync=0;
    private Worker worker;
    private PowerManager.WakeLock wake;
    private final ScheduledExecutorService deadlines=Executors.newSingleThreadScheduledExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    @Override public IBinder onBind(Intent intent){return null;}
    static boolean permitted(Context c){return Build.VERSION.SDK_INT<31||c.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    static boolean notifications(Context c){
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        NotificationManager nm=(NotificationManager)c.getSystemService(NOTIFICATION_SERVICE);
        if(nm==null||(Build.VERSION.SDK_INT>=24&&!nm.areNotificationsEnabled()))return false;
        if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=nm.getNotificationChannel(CHANNEL);if(channel!=null&&channel.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;}
        return true;
    }
    private Notification notification(String message){
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(Build.VERSION.SDK_INT>=26){NotificationChannel ch=new NotificationChannel(CHANNEL,"ShopiBag Bluetooth",NotificationManager.IMPORTANCE_LOW);ch.setDescription("Automatischer Einkaufslisten-Abgleich");nm.createNotificationChannel(ch);}
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,ShopiSyncService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_menu_share).setContentTitle("ShopiBag · Bluetooth-Abgleich").setContentText(message).setOngoing(true).setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).addAction(android.R.drawable.ic_media_pause,"Pausieren",stop).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&STOP.equals(intent.getAction())){try{SyncStore.stop(this,false);}catch(Exception ignored){}shutdown();stopSelf();return START_NOT_STICKY;}
        try{
            SyncStore.Config cfg=SyncStore.get(this);
            if(!cfg.enabled||!permitted(this)||!notifications(this)){shutdown();stopSelf();return START_NOT_STICKY;}
            if(worker!=null&&worker.token.equals(cfg.token)&&worker.isAlive())return START_STICKY;
            if(worker!=null)worker.cancel();
            status="Suche verbundenes Gerät …";lastSync=0;
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification(status),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);else startForeground(NOTIFICATION,notification(status));
            running=true;
            // A partial wake lock keeps the native exchange alive with the screen off.
            // It is released immediately on pause/service destruction; no screen lock.
            if(wake==null){PowerManager pm=getSystemService(PowerManager.class);wake=pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"ShopiBag:BluetoothSync");wake.setReferenceCounted(false);wake.acquire();}
            worker=new Worker(cfg);worker.start();return START_STICKY;
        }catch(Exception e){shutdown();status="Synchronisation konnte nicht gestartet werden";stopSelf();return START_NOT_STICKY;}
    }
    private void update(Worker w,String message,boolean synced){main.post(()->{if(worker!=w||!running)return;if(synced)lastSync=System.currentTimeMillis();if(!status.equals(message)){status=message;try{getSystemService(NotificationManager.class).notify(NOTIFICATION,notification(message));}catch(Exception ignored){}}});}
    private void shutdown(){running=false;if(worker!=null){worker.cancel();worker=null;}if(wake!=null){if(wake.isHeld())wake.release();wake=null;}status="Pausiert";if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE);else stopForeground(true);}
    @Override public void onDestroy(){shutdown();deadlines.shutdownNow();super.onDestroy();}
    private static void write(BluetoothSocket s,String payload)throws IOException{byte[] bytes=payload.getBytes(StandardCharsets.UTF_8);if(bytes.length==0||bytes.length>SyncStore.MAX)throw new IOException("Ungültige Größe");DataOutputStream out=new DataOutputStream(s.getOutputStream());out.writeInt(MAGIC);out.writeInt(bytes.length);out.write(bytes);out.flush();}
    private static String read(BluetoothSocket s)throws IOException{DataInputStream in=new DataInputStream(s.getInputStream());if(in.readInt()!=MAGIC)throw new IOException("Unbekanntes Protokoll");int n=in.readInt();if(n<=0||n>SyncStore.MAX)throw new IOException("Ungültige Größe");byte[] b=new byte[n];in.readFully(b);return new String(b,StandardCharsets.UTF_8);}
    private class Worker extends Thread {
        final String address,role,token;volatile boolean done=false;
        private BluetoothSocket socket;private BluetoothServerSocket server;
        Worker(SyncStore.Config cfg){super("ShopiBagSync");address=cfg.address;role=cfg.role;token=cfg.token;}
        synchronized void attach(BluetoothSocket s)throws IOException{if(done){s.close();throw new IOException("Pausiert");}socket=s;}
        synchronized void attach(BluetoothServerSocket s)throws IOException{if(done){s.close();throw new IOException("Pausiert");}server=s;}
        synchronized void closeSocket(){if(socket!=null){try{socket.close();}catch(IOException ignored){}socket=null;}if(server!=null){try{server.close();}catch(IOException ignored){}server=null;}}
        void cancel(){done=true;interrupt();closeSocket();}
        BluetoothAdapter adapter()throws IOException{BluetoothManager m=getSystemService(BluetoothManager.class);BluetoothAdapter a=m==null?null:m.getAdapter();if(!permitted(ShopiSyncService.this)||a==null||!a.isEnabled())throw new IOException("Bluetooth deaktiviert");return a;}
        BluetoothDevice peer(BluetoothAdapter a)throws IOException{for(BluetoothDevice d:a.getBondedDevices())if(address.equals(d.getAddress()))return d;throw new IOException("Gerät nicht mehr gekoppelt");}
        SyncStore.Config current()throws Exception{SyncStore.Config cfg=SyncStore.get(ShopiSyncService.this);if(done||!cfg.enabled||!token.equals(cfg.token))throw new IOException("Pausiert");if(!permitted(ShopiSyncService.this)||!notifications(ShopiSyncService.this)){done=true;main.post(()->{if(worker==this)stopSelf();});throw new IOException("Berechtigung fehlt");}return cfg;}
        ScheduledFuture<?> timeout(BluetoothSocket s,int seconds){return deadlines.schedule(()->{try{s.close();}catch(IOException ignored){}},seconds,TimeUnit.SECONDS);}
        void exchange(BluetoothSocket s)throws Exception{
            while(!done){current();ScheduledFuture<?> t=timeout(s,25);try{
                if("host".equals(role)){JSONObject incoming=SyncStore.decode(read(s));JSONObject merged=SyncStore.mergeRemote(ShopiSyncService.this,token,incoming);write(s,SyncStore.encode(merged));}
                else {write(s,SyncStore.encode(current().list));JSONObject incoming=SyncStore.decode(read(s));if(incoming==null)throw new IOException("Keine gemeinsame Liste");SyncStore.mergeRemote(ShopiSyncService.this,token,incoming);}
                update(this,"Verbunden · Abgleich aktiv",true);
            }finally{t.cancel(false);}if(!"host".equals(role))Thread.sleep(3000);}
        }
        @Override public void run(){int retry=3;
            while(!done){try{current();BluetoothAdapter a=adapter();BluetoothDevice d=peer(a);BluetoothSocket s;
                if("host".equals(role)){BluetoothServerSocket ss=a.listenUsingRfcommWithServiceRecord("ShopiBag Sync",SERVICE);attach(ss);s=ss.accept(15000);attach(s);ss.close();if(!address.equals(s.getRemoteDevice().getAddress()))throw new IOException("Nicht ausgewähltes Gerät");}
                else{s=d.createRfcommSocketToServiceRecord(SERVICE);attach(s);ScheduledFuture<?> t=timeout(s,15);try{s.connect();}finally{t.cancel(false);}}
                retry=3;exchange(s);
            }catch(Exception e){if(done)break;update(this,"Warte auf ausgewähltes Gerät …",false);}finally{closeSocket();}
                if(!done)try{Thread.sleep(retry*1000L);retry=Math.min(30,retry*2);}catch(InterruptedException ignored){}
            }
        }
    }
}
