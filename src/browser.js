(function(){'use strict';
 const KEY='shopibag-browser-v1';
 const choices=Object.freeze({system:'Android-Standardbrowser',chrome:'Google Chrome',samsung:'Samsung Internet',ask:'Jedes Mal nachfragen'});
 const valid=value=>typeof value==='string'&&Object.hasOwn(choices,value);
 function preferred(){try{const value=localStorage.getItem(KEY);return valid(value)?value:'system';}catch(_){return 'system';}}
 function setPreferred(value){if(!valid(value))throw Error('Ungültiger Browser.');localStorage.setItem(KEY,value);return value;}
 function android(){return window.Capacitor?.getPlatform?.()==='android';}
 function safeURL(value){try{const u=new URL(value);return ['http:','https:'].includes(u.protocol)&&u.hostname&&!u.username&&!u.password?u.href:'';}catch(_){return '';}}
 async function open(event,value,onError){
  // Outside Android, ordinary links retain their usual browser behavior.
  if(!android())return false;
  event?.preventDefault();
  try{const url=safeURL(value);if(!url)throw Error('Ungültige Webseite.');const plugin=window.Capacitor?.Plugins?.ShopiAutofill;if(!plugin?.openWebsite)throw Error('Android-Browserauswahl nicht verfügbar.');await plugin.openWebsite({url,browser:preferred()});return true;}
  catch(e){const message=e?.message||'Webseite konnte nicht geöffnet werden.';if(onError)onError(message);else window.alert(message);return false;}
 }
 function Settings(){const h=React.createElement,[value,setValue]=React.useState(preferred),[error,setError]=React.useState('');return h('section',{className:'browser-settings'},h('h2',null,'Bevorzugter Browser'),h('label',{className:'field'},'Webseiten aus ShopiBag öffnen mit',h('select',{value,onChange:e=>{try{setValue(setPreferred(e.target.value));setError('');}catch(_){setError('Browser-Einstellung konnte nicht gespeichert werden.');}},'aria-label':'Bevorzugter Browser'},Object.entries(choices).map(([key,label])=>h('option',{key,value:key},label)))),h('p',{className:'muted small'},'Gilt für Webseiten im Tresor und bei Kundenkarten. Dein Android-Standardbrowser bleibt unverändert.'),error&&h('p',{role:'alert',className:'error'},error));}
 window.ShopiBrowser={preferred,setPreferred,safeURL,open,Settings};
})();
