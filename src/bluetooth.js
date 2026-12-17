(function(){'use strict';
 const h=React.createElement,M=window.ShopiShoppingModel,MAX=1024*1024;
 function plugin(){const p=window.Capacitor?.Plugins?.ShopiBluetooth;if(!p)throw Error('Bluetooth ist nur in der Android-App verfügbar.');return p;}
 // The old pure protocol helpers remain for the existing validation regression tests.
 // No old manual Bluetooth transport is exposed by the Android plugin.
 function encode(list){const str=JSON.stringify({protocol:'shopibag-bluetooth-v1',list:M.validate(list)});if(new TextEncoder().encode(str).length>MAX)throw Error('Liste zu groß.');return str;}
 function decode(str){if(typeof str!=='string'||new TextEncoder().encode(str).length>MAX)throw Error('Ungültige Nachricht.');const data=JSON.parse(str);if(data?.protocol!=='shopibag-bluetooth-v1')throw Error('Unbekanntes Bluetooth-Format.');return M.validate(data.list);}
 function parse(payload){if(!payload)return null;if(typeof payload!=='string'||new TextEncoder().encode(payload).length>MAX)throw Error('Ungültige Liste.');return M.validate(JSON.parse(payload));}
 function serialize(list){const s=JSON.stringify(M.validate(list));if(new TextEncoder().encode(s).length>MAX-128)throw Error('Liste zu groß.');return s;}
 // Merge the native snapshot with the latest local state, not the state captured
 // when an async bridge request began. Native snapshot owns the shared list name.
 function reconcile(local,remote){remote=M.validate(remote);return local?M.merge(local,remote):remote;}
 let api=null, snapshot={enabled:false,running:false,status:'Pausiert',payload:'',address:'',role:'',lastSync:0},error='',current=null,again=false,exclusive=false,applying=false;
 const listeners=new Set();
 function publish(s){snapshot=s;for(const f of listeners)f({...s,error});}
 function apply(s,allowNew){const remote=parse(s.payload);if(!api||!remote)return;const local=api.find(remote.id);if(!local&&!allowNew)return;const merged=reconcile(local,remote);if(local&&JSON.stringify(M.validate(local))===JSON.stringify(M.validate(merged)))return;applying=true;try{api.apply(merged);}finally{applying=false;}}
 async function exchange(){const p=plugin();let s=await p.state();const remote=parse(s.payload);if(remote&&api){const local=api.find(remote.id);if(local&&s.enabled){s=await p.submit({token:s.token,payload:serialize(local)});}}
  apply(s,s.enabled);error='';publish(s);return s;
 }
 function refresh(){if(exclusive){again=true;return Promise.resolve(snapshot);}if(current){again=true;return current;}current=(async()=>{try{do{again=false;await exchange();}while(again&&!exclusive);}catch(e){error=e.message||'Abgleich fehlgeschlagen';publish(snapshot);}return snapshot;})().finally(()=>{current=null;});return current;}
 async function perform(fn){if(exclusive)throw Error('Bitte kurz erneut versuchen.');exclusive=true;try{if(current)await current;const result=await fn();error='';publish(result);return result;}catch(e){error=e.message||'Bluetooth-Fehler';publish(snapshot);throw e;}finally{exclusive=false;refresh();}}
 function attach(store){api=store;if(!window.Capacitor?.Plugins?.ShopiBluetooth)return;const resume=async()=>{if(document.hidden)return;try{await plugin().resumeSync();}catch(e){error=e.message;publish(snapshot);}await refresh();};
  // Runs regardless of the visible app tab. Native service handles all background
  // exchange and stores incoming lists while WebView timers are suspended.
  window.addEventListener('focus',resume);document.addEventListener('visibilitychange',()=>{if(!document.hidden)resume();});setInterval(()=>{if(!document.hidden)refresh();},2000);resume();
 }
 function changed(){if(applying||!api||!window.Capacitor?.Plugins?.ShopiBluetooth)return;if(snapshot.enabled){const remote=parse(snapshot.payload),local=remote&&api.find(remote.id);if(local){try{plugin().submit({token:snapshot.token,payload:serialize(local)}).then(()=>refresh()).catch(e=>{error=e.message;publish(snapshot);});}catch(e){error=e.message;publish(snapshot);}}}refresh();}
 // Pause preserves the list and the pairing; explicit removal clears only the joiner's copy.
 async function stopConnection(discard){return perform(async()=>{
  const p=plugin(),paused=await p.stopSync({discard:false});
  if(!discard){apply(paused,!!snapshot.enabled);return paused;}
  const remote=parse(paused.payload);
  if(paused.role!=='join')apply(paused,!!snapshot.enabled);
  // Invalidate the native token and remove its snapshot before removing the local copy.
  // A stale submit or a later refresh can then no longer recreate the removed list.
  const stopped=await p.stopSync({discard:true});
  if(paused.role==='join'&&remote&&api){applying=true;try{api.remove(remote.id);}finally{applying=false;}}
  return stopped;
 });}
 function isShared(id){try{return snapshot.enabled&&parse(snapshot.payload)?.id===id;}catch(_){return false;}}
 window.ShopiAutoSync={attach,changed,isShared};
 function Panel({activeList,mergeList}){
  const [s,setS]=React.useState({...snapshot,error}),[devices,setDevices]=React.useState([]),[address,setAddress]=React.useState(snapshot.address||''),[role,setRole]=React.useState(snapshot.role||'host'),[busy,setBusy]=React.useState(false),[message,setMessage]=React.useState('');
  React.useEffect(()=>{listeners.add(setS);setS({...snapshot,error});refresh();return()=>listeners.delete(setS);},[]);
  async function run(fn){if(busy)return;setBusy(true);setMessage('');try{await fn();}catch(e){setMessage(e.message||'Bluetooth-Fehler');}finally{setBusy(false);}}
  const button=(label,fn,disabled=false,cls='secondary full')=>h('button',{type:'button',className:cls,onClick:fn,disabled},label);
  function loadDevices(){return run(async()=>{const p=plugin();await p.authorize();const r=await p.devices();const d=r.devices||[];setDevices(d);setAddress(a=>d.some(x=>x.address===a)?a:d.some(x=>x.address===snapshot.address)?snapshot.address:'');if(!d.length)setMessage('Bitte zuerst die beiden Handys in Android koppeln.');});}
  function configure(){return run(async()=>{if(!address)throw Error('Bitte Gerät auswählen.');if(role==='host'&&!activeList)throw Error('Bitte gemeinsame Liste auswählen.');const p=plugin();await p.authorize();await p.authorizeNotifications();await perform(async()=>{const s=await p.configure({address,role,payload:role==='host'?serialize(activeList):''});apply(s,true);return s;});});}
  function stop(discard){if(discard&&!window.confirm(s.role==='join'?'Verbindung entfernen? Die empfangene Einkaufsliste wird nur auf diesem Handy entfernt. Nicht abgeglichene Änderungen daran gehen verloren. Die ursprüngliche Liste und dein Katalog bleiben erhalten.':'Verbindung entfernen? Deine ursprüngliche Einkaufsliste bleibt gespeichert.'))return;return run(async()=>{await stopConnection(discard);if(discard){setAddress('');setRole('host');}});}
  const shared=parse(s.payload);const device=devices.find(x=>x.address===s.address);
  return h('section',{className:'shopping-panel'},
    h('h2',null,'Automatische Synchronisation'),
    h('p',{className:'muted small'},'Die ausgewählte Einkaufsliste wird automatisch abgeglichen – auch bei minimierter App und gesperrtem Bildschirm, solange Android den Dienst laufen lässt. Keine Cloud. Karten, Tresor, Katalog und Vorlagen bleiben lokal.'),
    h('p',{role:'status',className:'notice'},s.enabled?(s.running?s.status:'Dienst wird gestartet oder ist beendet'):(s.address?'Pausiert':'Nicht verbunden')),
    shared&&h('p',null,'Gemeinsame Liste: '+shared.name),s.address&&h('p',{className:'muted small'},'Gerät: '+(device?.name||s.address.slice(-8))),s.lastSync>0&&h('p',{className:'muted small'},'Letzter Abgleich: '+new Date(s.lastSync).toLocaleString('de-DE')),
    s.enabled? h(React.Fragment,null,button('Automatische Synchronisation pausieren',()=>stop(false),busy),button('Verbindung entfernen',()=>stop(true),busy),h('p',{className:'muted small'},'Die Android-Benachrichtigung zeigt den laufenden Abgleich an. Der Hintergrunddienst kann mehr Akku benötigen.')):
    h(React.Fragment,null,button('Android-Bluetooth-Einstellungen',()=>run(()=>plugin().settings()),busy),button('Gekoppelte Geräte anzeigen',loadDevices,busy),
      h('label',null,'Vertrauenswürdiges Gerät',h('select',{value:address,disabled:busy,onChange:e=>setAddress(e.target.value)},h('option',{value:''},'Bitte auswählen'),...devices.map(d=>h('option',{key:d.address,value:d.address},d.name+' ('+d.address.slice(-5)+')')))),
      h('label',null,'Einmalige Einrichtung',h('select',{value:role,disabled:busy,onChange:e=>setRole(e.target.value)},h('option',{value:'host'},'Meine aktuelle Liste bereitstellen'),h('option',{value:'join'},'Mit gemeinsamer Liste verbinden'))),
      h('p',{className:'muted small'},role==='host'?'Gemeinsame Liste: '+(activeList?.name||'Keine'):'Am anderen Gerät muss einmal „Meine aktuelle Liste bereitstellen“ ausgewählt sein. Danach synchronisieren beide Geräte in beide Richtungen.'),
      button('Automatische Synchronisation aktivieren',configure,busy||!address||(role==='host'&&!activeList),'primary full'),s.address&&button('Verbindung entfernen',()=>stop(true),busy)),
    (message||s.error)&&h('p',{role:'alert',className:'error'},message||s.error));
 }
 window.ShopiBluetoothPanel=Panel;
 if(typeof module!=='undefined'&&module.exports)module.exports={encode,decode,serialize,parse,reconcile,stopConnection};
})();
