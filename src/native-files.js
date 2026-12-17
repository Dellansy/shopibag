(function(){'use strict';
 if(window.Capacitor?.getPlatform?.()!=='android')return;
 const native=()=>window.Capacitor.Plugins.ShopiFiles;
 async function send(blob,name,method){if(blob.size>20*1024*1024)throw Error('Export ist größer als 20 MB.');const data=await new Promise((resolve,reject)=>{const reader=new FileReader();reader.onerror=()=>reject(Error('Datei konnte nicht gelesen werden.'));reader.onload=()=>resolve(String(reader.result).split(',')[1]);reader.readAsDataURL(blob);});return native()[method]({name,mime:blob.type||'application/octet-stream',data});}
 const save=(blob,name)=>send(blob,name,'save');
 window.ShopiNativeSave=save;
 window.ShopiNativeShare=(blob,name)=>send(blob,name,'share');
 // Also support existing export helpers using an anchor and a Blob URL.
 const original=HTMLAnchorElement.prototype.click;
 HTMLAnchorElement.prototype.click=function(){if(this.download&&this.href.startsWith('blob:')){const name=this.download;fetch(this.href).then(r=>r.blob()).then(b=>save(b,name)).then(r=>{if(r.saved)window.alert('Datei gespeichert.');}).catch(e=>window.alert(e.message||'Speichern fehlgeschlagen.'));return;}return original.call(this);};
})();
