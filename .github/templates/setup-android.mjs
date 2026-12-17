import fs from 'node:fs';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
const root=process.cwd();
const call=(args)=>{const r=spawnSync(process.platform==='win32'?'npx.cmd':'npx',args,{stdio:'inherit',shell:process.platform==='win32'});if(r.status!==0)throw Error('Capacitor failed: '+args.join(' '));};
if(!fs.existsSync('android/app/src/main/AndroidManifest.xml'))call(['cap','add','android']);
const target='android/app/src/main/java/de/shopibag/app';fs.mkdirSync(target,{recursive:true});
for(const f of ['MainActivity.java','ShopiBluetooth.java','ShopiFiles.java'])fs.copyFileSync(path.join(root,'native-android',f),path.join(target,f));
const manifest='android/app/src/main/AndroidManifest.xml';let m=fs.readFileSync(manifest,'utf8');
for(const [permission,extra] of [['BLUETOOTH',' android:maxSdkVersion="30"'],['BLUETOOTH_CONNECT','']]){if(!m.includes('android.permission.'+permission+'"'))m=m.replace('</manifest>','    <uses-permission android:name="android.permission.'+permission+'"'+extra+' />\n</manifest>');}
if(!m.includes('android.hardware.bluetooth'))m=m.replace('</manifest>','    <uses-feature android:name="android.hardware.bluetooth" android:required="false" />\n</manifest>');
if(!m.includes('android.permission.CAMERA'))m=m.replace('</manifest>','    <uses-permission android:name="android.permission.CAMERA" />\n    <uses-feature android:name="android.hardware.camera" android:required="false" />\n</manifest>');
m=m.replace(/android:allowBackup="true"/,'android:allowBackup="false"');fs.writeFileSync(manifest,m);
const gradle='android/app/build.gradle';let g=fs.readFileSync(gradle,'utf8');g=g.replace(/\bversionCode\s+\d+/,'versionCode 60000').replace(/\bversionName\s+"[^"]*"/,'versionName "6.0.0"');fs.writeFileSync(gradle,g);
const res='android/app/src/main/res';for(const dir of fs.readdirSync(res).filter(n=>n.startsWith('mipmap-'))){const d=path.join(res,dir);for(const n of fs.readdirSync(d).filter(n=>/^ic_launcher(?:_round)?\.(?:png|webp|xml)$/.test(n)))fs.rmSync(path.join(d,n));}const iconDir=path.join(res,'mipmap-xxxhdpi');fs.mkdirSync(iconDir,{recursive:true});for(const name of ['ic_launcher.png','ic_launcher_round.png'])fs.copyFileSync('public/icon-192.png',path.join(iconDir,name));
call(['cap','sync','android']);
