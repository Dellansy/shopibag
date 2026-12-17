/* Local shopping-list PDF/JSON transfer, including list identity and merge metadata. */
(function(root){'use strict';
const M=()=>root.ShopiShoppingModel, LIMIT=5_000_000, MAX_PDF=20*1024*1024;
function wrap(ctx,text,width){const lines=[];let line='';for(const ch of String(text).replace(/\s+/g,' ').trim()){if(ch==='\n'){lines.push(line);line='';continue;}if(line&&ctx.measureText(line+ch).width>width){const split=line.lastIndexOf(' ');if(split>0){lines.push(line.slice(0,split));line=line.slice(split+1);}else{lines.push(line);line='';}}line+=ch;}if(line||!lines.length)lines.push(line);return lines;}
async function make(lists,format){const data=M().exportDocument(lists),selected=M().documentLists(data),day=new Date().toISOString().slice(0,10),name='ShopiBag-Einkaufslisten-'+day+'.'+format;
if(format==='json'){const blob=new Blob([JSON.stringify(data,null,2)],{type:'application/json'});if(blob.size>LIMIT)throw Error('JSON ist zu groß. Bitte weniger Listen auswählen.');return new File([blob],name,{type:blob.type});}
if(format!=='pdf')throw Error('Unbekanntes Exportformat.');
// The PDF carries the same validated snapshot as JSON, including deletion markers.
const payloadBytes=new TextEncoder().encode(JSON.stringify(data)).length;if(payloadBytes>LIMIT)throw Error('Listendaten zu groß. Bitte weniger Listen auswählen.');
const pages=[];let canvas,ctx,y,page=0,totalBytes=0;
async function finish(){ctx.fillStyle='#52687c';ctx.font='25px sans-serif';ctx.fillText('ShopiBag  ·  Seite '+page,72,1705);ctx.textAlign='right';ctx.fillText('In ShopiBag importierbar',1168,1705);ctx.textAlign='left';const blob=await new Promise((resolve,reject)=>canvas.toBlob(b=>b?resolve(b):reject(Error('PDF konnte nicht erstellt werden.')),'image/jpeg',.9));totalBytes+=blob.size;if(totalBytes>MAX_PDF-payloadBytes-65536||pages.length>=100)throw Error('PDF zu groß. Bitte weniger Listen auswählen.');pages.push({width:canvas.width,height:canvas.height,jpeg:new Uint8Array(await blob.arrayBuffer())});canvas.width=canvas.height=1;}
function start(list,continued){canvas=document.createElement('canvas');canvas.width=1240;canvas.height=1754;ctx=canvas.getContext('2d',{alpha:false});ctx.fillStyle='#fff';ctx.fillRect(0,0,1240,1754);ctx.fillStyle='#245b9e';ctx.fillRect(0,0,1240,200);ctx.fillStyle='#fff';ctx.font='bold 62px sans-serif';ctx.fillText('ShopiBag',72,88);ctx.font='32px sans-serif';ctx.fillText('Einkaufslisten  ·  '+new Date().toLocaleDateString('de-DE'),72,151);ctx.fillStyle='#193450';ctx.font='bold 42px sans-serif';y=270;for(const line of wrap(ctx,list.name+(continued?' (Fortsetzung)':''),1096)){ctx.fillText(line,72,y);y+=52;}const items=list.items.filter(i=>!i.deleted);ctx.font='28px sans-serif';ctx.fillStyle='#52687c';ctx.fillText(items.length+' Produkte · '+items.filter(i=>i.completed).length+' erledigt',72,y+8);y+=58;page++;}
for(const list of selected){start(list,false);const items=list.items.filter(i=>!i.deleted).sort((a,b)=>Number(a.completed)-Number(b.completed)||a.name.localeCompare(b.name,'de'));if(!items.length){ctx.font='30px sans-serif';ctx.fillText('Keine Produkte.',72,y+35);}
for(const i of items){ctx.font='bold 34px sans-serif';const titles=wrap(ctx,i.name+(i.quantity?' – '+i.quantity:''),1020);ctx.font='28px sans-serif';const details=[...(i.category?wrap(ctx,i.category,1020):[]),...(i.note?wrap(ctx,'Notiz: '+i.note,1020):[])];const height=titles.length*43+details.length*35+36;if(y+height>1640){await finish();start(list,true);}ctx.strokeStyle='#245b9e';ctx.lineWidth=3;ctx.strokeRect(74,y+7,27,27);if(i.completed){ctx.beginPath();ctx.moveTo(79,y+20);ctx.lineTo(86,y+28);ctx.lineTo(97,y+12);ctx.stroke();}ctx.fillStyle=i.completed?'#52687c':'#193450';ctx.font='bold 34px sans-serif';let pos=y+32;for(const line of titles){ctx.fillText(line,128,pos);pos+=43;}ctx.font='28px sans-serif';ctx.fillStyle='#52687c';for(const line of details){ctx.fillText(line,128,pos);pos+=35;}y+=height;ctx.strokeStyle='#dbe4ed';ctx.lineWidth=1;ctx.beginPath();ctx.moveTo(72,y-10);ctx.lineTo(1168,y-10);ctx.stroke();}await finish();}
const blob=root.ShopiTransfer.pdf(pages,data,'shopibag-einkaufslisten.json');if(blob.size>MAX_PDF)throw Error('PDF zu groß. Bitte weniger Listen auswählen.');return new File([blob],name,{type:blob.type});}
async function read(file){
 if(!file||file.size>MAX_PDF)throw Error('Datei zu groß (maximal 20 MB).');
 const header=new TextDecoder().decode(await file.slice(0,5).arrayBuffer());let value;
 if(header==='%PDF-'){
   try{value=root.ShopiTransfer.extract(await file.arrayBuffer(),LIMIT);}catch(e){throw Error('Diese PDF enthält keine lesbaren ShopiBag-Listendaten. Bitte eine unveränderte Einkaufslisten-PDF ab Version 6.3.3 oder eine JSON-Sicherung verwenden.');}
 }else{
   if(file.size>LIMIT)throw Error('JSON-Datei zu groß (maximal 5 MB).');
   try{value=JSON.parse(await file.text());}catch(e){throw Error('Keine gültige ShopiBag-PDF oder JSON-Sicherung.');}
 }
 try{const lists=M().documentLists(value);if(!lists.length)throw Error();return M().exportDocument(lists);}catch(e){throw Error('Die Datei enthält keine gültigen ShopiBag-Einkaufslisten.');}
}
root.ShopiListTransfer={make,read,wrap};
})(typeof window==='undefined'?globalThis:window);
