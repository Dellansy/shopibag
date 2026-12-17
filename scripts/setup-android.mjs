import fs from 'node:fs';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
const root=process.cwd();
const call=(args)=>{const r=spawnSync(process.platform==='win32'?'npx.cmd':'npx',args,{stdio:'inherit',shell:process.platform==='win32'});if(r.status!==0)throw Error('Capacitor failed: '+args.join(' '));};
if(!fs.existsSync('android/app/src/main/AndroidManifest.xml'))call(['cap','add','android']);
const target='android/app/src/main/java/de/shopibag/app';fs.mkdirSync(target,{recursive:true});
for(const f of ['MainActivity.java','ShopiBluetooth.java','ShopiFiles.java','ShopiSyncService.java','SyncStore.java','AutofillCore.java','AutofillVault.java','ShopiAutofill.java','AutofillTarget.java','ShopiAutofillService.java','AutofillBiometric.java','AutofillUnlockActivity.java'])fs.copyFileSync(path.join(root,'native-android',f),path.join(target,f));
const manifest='android/app/src/main/AndroidManifest.xml';let m=fs.readFileSync(manifest,'utf8');
for(const [permission,extra] of [['BLUETOOTH',' android:maxSdkVersion="30"'],['BLUETOOTH_CONNECT',''],['FOREGROUND_SERVICE',''],['FOREGROUND_SERVICE_CONNECTED_DEVICE',''],['POST_NOTIFICATIONS',''],['WAKE_LOCK',''],['USE_BIOMETRIC',''],['USE_FINGERPRINT',' android:maxSdkVersion="28"']]){if(!m.includes('android.permission.'+permission+'"'))m=m.replace('</manifest>','    <uses-permission android:name="android.permission.'+permission+'"'+extra+' />\n</manifest>');}
if(!m.includes('android.hardware.bluetooth'))m=m.replace('</manifest>','    <uses-feature android:name="android.hardware.bluetooth" android:required="false" />\n</manifest>');
if(!m.includes('android.permission.CAMERA'))m=m.replace('</manifest>','    <uses-permission android:name="android.permission.CAMERA" />\n    <uses-feature android:name="android.hardware.camera" android:required="false" />\n</manifest>');
if(!m.includes('android:name=".ShopiSyncService"'))m=m.replace('</application>','    <service android:name=".ShopiSyncService" android:exported="false" android:foregroundServiceType="connectedDevice" android:stopWithTask="false" />\n</application>');
if(!m.includes('android:name=".ShopiAutofillService"'))m=m.replace('</application>',`    <service android:name=".ShopiAutofillService" android:label="ShopiBag" android:permission="android.permission.BIND_AUTOFILL_SERVICE" android:exported="true">
      <intent-filter><action android:name="android.service.autofill.AutofillService" /></intent-filter>
      <meta-data android:name="android.autofill" android:resource="@xml/shopibag_autofill" />
    </service>
    <activity android:name=".AutofillUnlockActivity" android:exported="false" android:excludeFromRecents="true" android:theme="@android:style/Theme.Material.Light.NoActionBar" android:windowSoftInputMode="adjustResize" />
</application>`);
if(!m.includes('com.android.chrome')){const browsers=`
      <package android:name="com.android.chrome" />
      <package android:name="org.mozilla.firefox" />
      <package android:name="com.brave.browser" />
      <package android:name="com.microsoft.emmx" />
      <package android:name="com.sec.android.app.sbrowser" />
`;m=m.includes('</queries>')?m.replace('</queries>',browsers+'</queries>'):m.replace('</manifest>','    <queries>'+browsers+'    </queries>\n</manifest>');}
if(!m.includes('.ShopiFiles$ShareProvider'))m=m.replace('</application>',`    <provider android:name=".ShopiFiles$ShareProvider" android:authorities="${'${applicationId}'}.shoppingexports" android:exported="false" android:grantUriPermissions="true">
      <meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/shopibag_shopping_exports" />
    </provider>
</application>`);
 m=m.replace(/android:allowBackup="true"/,'android:allowBackup="false"');
 if(!m.includes('android:enableOnBackInvokedCallback'))m=m.replace('<application','<application android:enableOnBackInvokedCallback="true"');fs.writeFileSync(manifest,m);
const gradle='android/app/build.gradle';let g=fs.readFileSync(gradle,'utf8');g=g.replace(/\bversionCode\s+\d+/,'versionCode 60304').replace(/\bversionName\s+"[^"]*"/,'versionName "6.3.4"');fs.writeFileSync(gradle,g);
const res='android/app/src/main/res';fs.mkdirSync(path.join(res,'xml'),{recursive:true});fs.writeFileSync(path.join(res,'xml','shopibag_autofill.xml'),'<?xml version="1.0" encoding="utf-8"?>\n<autofill-service xmlns:android="http://schemas.android.com/apk/res/android" />\n');for(const dir of fs.readdirSync(res).filter(n=>n.startsWith('mipmap-'))){const d=path.join(res,dir);for(const n of fs.readdirSync(d).filter(n=>/^ic_launcher(?:_round)?\.(?:png|webp|xml)$/.test(n)))fs.rmSync(path.join(d,n));}const iconDir=path.join(res,'mipmap-xxxhdpi');fs.mkdirSync(iconDir,{recursive:true});for(const name of ['ic_launcher.png','ic_launcher_round.png'])fs.copyFileSync('public/icon-192.png',path.join(iconDir,name));
fs.writeFileSync(path.join(res,'xml','shopibag_shopping_exports.xml'),'<paths xmlns:android="http://schemas.android.com/apk/res/android"><cache-path name="shopping-exports" path="shopping-exports/" /></paths>');
call(['cap','sync','android']);
