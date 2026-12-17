// Run from the ShopiBag 5.4.0 repository root. Read-only preflight before writing.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {spawnSync} from 'node:child_process';
import os from 'node:os';
const base=path.join(path.dirname(fileURLToPath(import.meta.url)),'templates');
const changes=new Map(),deletes=new Set();
const read=p=>fs.readFileSync(p,'utf8'),template=p=>read(path.join(base,p));
function replace(s,a,b){if(s.split(a).length!==2)throw Error('Expected exactly one occurrence: '+a.slice(0,120));return s.replace(a,b);}
function block(s,a,b,newText){const i=s.indexOf(a),j=s.indexOf(b,i+a.length);if(i<0||j<0)throw Error('Expected block not found: '+a);return s.slice(0,i)+newText+'\n'+s.slice(j);}
const pkg=JSON.parse(read('package.json'));if(pkg.name!=='shopibag'||pkg.version!=='5.4.0')throw Error('Patch requires the previously inspected ShopiBag 5.4.0 source. No changes written.');
if(fs.existsSync('android')||fs.existsSync('capacitor.config.json'))throw Error('Android project already exists. No changes written.');
pkg.version='6.0.0';pkg.description='Digitale Einkaufstasche, Einkaufslisten und Passwort-Tresor als Android-App';pkg.dependencies={...pkg.dependencies,'@capacitor/core':'^7.0.0','@capacitor/android':'^7.0.0'};pkg.devDependencies={...pkg.devDependencies,'@capacitor/cli':'^7.0.0'};pkg.scripts['android:prepare']='npm run build && node scripts/setup-android.mjs';changes.set('package.json',JSON.stringify(pkg,null,2)+'\n');
changes.set('capacitor.config.json',JSON.stringify({appId:'de.shopibag.app',appName:'ShopiBag',webDir:'dist',server:{androidScheme:'https'},android:{allowMixedContent:false}},null,2)+'\n');
let s=read('src/shopping.js');s=replace(s,',D=window.ShopiDrive','');s=replace(s,'let syncing=false;','');
s=block(s,' function importDocument(', ' const action=',` function importBluetoothList(v){const l=M.validate(v);let merged;update(s=>{const old=s.lists.find(x=>x.id===l.id);merged=old?M.merge(old,l):l;return {...s,lists:[...s.lists.filter(x=>x.id!==l.id),merged],active:l.id};});return merged;}`);
s=replace(s,"state={...state,products:migrateProducts(state.products)};","state={...state,products:migrateProducts(state.products),lists:state.lists.map(l=>{const {fileId,resourceKey,...local}=l;return local;})};");
s=replace(s,"  React.useEffect(()=>{const t=setInterval(()=>{if(!document.hidden)sync().catch(e=>setMsg(e.message));},10000);return()=>clearInterval(t);},[]);",'');
s=block(s,'  async function linkTask(', '  function resetChecks()',`   function submitNewList(e){e?.preventDefault();if(working)return;const name=M.clean(dialog.name);if(!name)return;run(()=>{const a=M.make(name);update(x=>({...x,lists:[...x.lists,a],active:a.id}));clearFilters();changeView('list');});}
   function renderNewList(){const close=()=>setDialog(null);return h('div',{className:'overlay shopping-dialog',onClick:e=>{if(e.target===e.currentTarget)close();}},h('section',{className:'sheet shopping-dialog-sheet',role:'dialog','aria-modal':true,'aria-label':'Neue Einkaufsliste'},h('div',{className:'shopping-dialog-title'},h('h2',null,'Neue Einkaufsliste'),action('×',close,'icon-btn',{'aria-label':'Dialog schließen'})),h('form',{className:'shopping-edit-form',onSubmit:submitNewList},h('label',null,'Name der Einkaufsliste',h('input',{value:dialog.name,onChange:e=>dialogPatch({name:e.target.value}),maxLength:120,'aria-label':'Listenname'})),action('Liste erstellen',undefined,'primary full',{type:'submit',disabled:!M.clean(dialog.name)}),action('Abbrechen',close,'secondary full'))));}
`);
s=replace(s,"menuAction('Google Drive – Einkaufslisten',()=>changeView('cloud'))","menuAction('Bluetooth',()=>changeView('bluetooth'))");
s=block(s,"      h('hr'),l.fileId?menuAction(","      menuAction('Liste löschen'",`      h('hr'),menuAction('Liste abgleichen',()=>changeView('bluetooth')),`);
s=replace(s,"view==='cloud'?'Google Drive – Einkaufslisten'","view==='bluetooth'?'Bluetooth'");
s=replace(s,"view==='cloud'?h(Cloud,{showTitle:false})","view==='bluetooth'?h(window.ShopiBluetoothPanel,{activeList:l,mergeList:importBluetoothList})");
s=block(s,' function Cloud(', ' window.ShopiShopping=','');
s=replace(s,'window.ShopiCloud=Cloud;','');
s=s.replaceAll("+(x.fileId?' ☁':'')",'');
s=s.replace("mode:'local',link:'',ready:false,error:'',needsPicker:false,addNew:false",'');
if(/ShopiDrive|D\.(connected|prepare|readDocument|writeDocument|pick|invite)|Google Drive|view==='cloud'/.test(s))throw Error('Unresolved Drive code. No changes written.');changes.set('src/shopping.js',s);
s=read('src/app.js');const standalone=/const standalone\s*=\s*\(\)\s*=>[^;]+;/;if(!standalone.test(s))throw Error('Native app guard not found');s=s.replace(standalone,"const standalone=()=>window.Capacitor?.getPlatform?.()==='android';");
// No install prompt or PWA caching in the native build. Preserve the existing app views.
s=s.replace(/^.*navigator\.serviceWorker\.register\([^\n]*\n?/gm,'');
// Native save dialog for card exports; avoid misleading "saved" message before confirmation.
if(s.includes('downloadReady(){')){const i=s.indexOf('downloadReady(){'),j=s.indexOf('\n',i);if(j<0)throw Error('Download handler not found');const line=s.slice(i,j);if(line.includes('this.state.readyFile')&&line.includes('URL.createObjectURL'))s=s.slice(0,i)+`async downloadReady(){if(!standalone()||!this.state.readyFile)return;try{const f=this.state.readyFile;const r=await window.ShopiNativeSave(f,f.name);if(r.saved)this.setState({notice:'Datei gespeichert.',error:''});}catch(e){this.setState({error:e.message||'Speichern fehlgeschlagen.'});}}`+s.slice(j);}
s=s.replace("this.downloadReady();this.setState({error:'Direktes Teilen ist hier nicht verfügbar. Die Datei wurde zum Herunterladen angeboten.'});","await this.downloadReady();");changes.set('src/app.js',s);
s=read('public/index.html');s=replace(s,'<script src="./drive-config.js"></script><script src="./drive.js"></script>','<script src="./native-files.js"></script><script src="./bluetooth.js"></script>');s=s.replace(/<link rel="manifest"[^>]*>/g,'');changes.set('public/index.html',s);
s=read('scripts/build.mjs');s=replace(s,"'drive.js',","'native-files.js','bluetooth.js',");s=replace(s,"await cp('public','dist',{recursive:true});","await cp('public','dist',{recursive:true});");changes.set('scripts/build.mjs',s);
for(const p of ['public/sw.js','public/manifest.webmanifest','public/drive-config.js','src/drive.js'])if(fs.existsSync(p))deletes.add(p);
// Keep the existing JSON model helpers for historical format/test compatibility; no Drive network code remains.
s=read('public/datenschutz.html');s=block(s,'<h2>6a. Einkaufslisten und optionale Google-Drive-Anbindung</h2>','<h2>7. Speicherdauer und Löschung</h2>',`<h2>6a. Einkaufslisten und Bluetooth</h2><p>Produktkatalog, Vorlagen und Einkaufslisten werden lokal im App-Speicher gespeichert. Wenn du eine Einkaufsliste ausdrücklich per Bluetooth abgleichst, werden nur die ausgewählte Liste und ihre Produktdaten einschließlich Mengen, Notizen und Änderungsinformationen an das ausgewählte gekoppelte Android-Gerät übertragen. Der Empfänger muss den Empfang bestätigen. Die Verbindung nutzt authentifiziertes Bluetooth Classic (RFCOMM). Es gibt keinen Server und keine Cloud-Verbindung für Einkaufslisten. Karten, Tresordaten und Produktkatalog werden nicht per Bluetooth übertragen. Android fragt ab Version 12 die Berechtigung für Geräte in der Nähe ab. Du kannst diese jederzeit in den Android-Einstellungen widerrufen. Der lokale Abgleich ist freiwillig.</p>`);changes.set('public/datenschutz.html',s);
s=read('README.md');const a=s.indexOf('### Optionale Google-Drive-Anbindung');if(a<0)throw Error('README section not found');const m=s.slice(a+4).match(/\n#{1,3} /);if(!m)throw Error('README next heading not found');s=s.slice(0,a)+`### Bluetooth-Abgleich (Android)

Einkauf → Drei-Punkte-Menü → Bluetooth. Geräte zunächst in Android koppeln; auf beiden Geräten ShopiBag öffnen und das jeweilige andere Gerät auswählen. Am Empfänger „Liste empfangen“ und am Sender „Aktuelle Liste senden / abgleichen“ antippen. Der Empfänger bestätigt die Liste; beide Geräte führen Einträge gleicher Listen-ID zusammen. Keine Cloud, keine Konten. Nur bewusst ausgewählte Listen, keine Karten oder Tresordaten. Der erste Build unterstützt manuellen bidirektionalen Abgleich in Reichweite; kein automatischer Hintergrundabgleich.

`+s.slice(a+4+m.index);s=s.replace('für gemeinsame Einkaufslisten ist Google Drive optional.','gemeinsame Einkaufslisten werden optional direkt über Bluetooth abgeglichen.').replace('Google Drive im Einkaufslisten-Menü','Bluetooth im Einkaufslisten-Menü').replace('unabhängig von Drive nutzbar','lokal nutzbar').replace('Import, Google Drive und Löschen','Import, Bluetooth und Löschen');s+='\n\n## Android-Build ab 6.0\n\nSiehe `ANDROID-UMSTELLUNG.md`. GitHub Pages dient nur noch als APK-Downloadseite. Die frühere PWA wird nicht weiter ausgeliefert.\n';changes.set('README.md',s);
for(const f of ['MainActivity.java','ShopiBluetooth.java','ShopiFiles.java'])changes.set('native-android/'+f,template(f));
for(const f of ['bluetooth.js','native-files.js'])changes.set('src/'+f,template(f));
changes.set('tests/bluetooth.test.cjs',template('bluetooth.test.cjs'));changes.set('scripts/setup-android.mjs',template('setup-android.mjs'));changes.set('download/index.html',template('download.html'));changes.set('.github/workflows/shopibag-android.yml',template('android.yml'));
// Archive previous Pages workflows rather than allowing them to republish the PWA.
for(const f of fs.readdirSync('.github/workflows').filter(f=>/\.ya?ml$/.test(f))){const p='.github/workflows/'+f,c=read(p);if(/actions\/(deploy-pages|upload-pages-artifact)|peaceiris\/actions-gh-pages|JamesIves\/github-pages-deploy-action/i.test(c)){changes.set('legacy-workflows/'+f+'.disabled',c);deletes.add(p);}}
const ignore=fs.existsSync('.gitignore')?read('.gitignore'):'';changes.set('.gitignore',ignore+'\nandroid/\nsite/\n*.jks\n*.keystore\n');
// Historical tests of removed cloud code may refer to a removed source; archive only tests that directly load that file.
if(fs.existsSync('tests'))for(const f of fs.readdirSync('tests').filter(f=>f.endsWith('.test.cjs'))){const p='tests/'+f,c=read(p);if(/(?:src\/drive\.js|public\/drive-config\.js)/.test(c)){changes.set('legacy-tests/'+f+'.disabled',c);deletes.add(p);}}
changes.set('ANDROID-UMSTELLUNG.md',template('ANDROID-UMSTELLUNG.md'));
const tmp=fs.mkdtempSync(path.join(os.tmpdir(),'shopibag-android-'));try{for(const [p,c] of changes){if(!/\.(js|mjs)$/.test(p))continue;const f=path.join(tmp,path.basename(p));fs.writeFileSync(f,c);const r=spawnSync(process.execPath,['--check',f],{encoding:'utf8'});if(r.status!==0)throw Error(p+': '+r.stderr);}}finally{fs.rmSync(tmp,{recursive:true,force:true});}
console.log('Planned changes:\n'+[...changes.keys()].join('\n')+'\nRemove/archive:\n'+[...deletes].join('\n'));
if(process.argv.includes('--dry-run')){console.log('Preflight only. No files written.');process.exit(0);}
for(const [p,c] of changes){fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,c);}
for(const p of deletes)fs.rmSync(p);
console.log('Android source patch applied. Run npm install, npm test and npm run android:prepare; test on real devices before publishing.');
