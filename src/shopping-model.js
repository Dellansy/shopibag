(function(root){'use strict';
 const clean=(v,n=120)=>typeof v==='string'?v.trim().slice(0,n):'';
 const id=()=>crypto.randomUUID();
 const stamp=()=>Date.now();
 const validId=v=>typeof v==='string'&&/^[a-zA-Z0-9_-]{1,100}$/.test(v);
 function row(v){if(!v||!validId(v.id)||!clean(v.name))return null;return {id:v.id,name:clean(v.name),...(clean(v.category,60)?{category:clean(v.category,60)}:{}),quantity:clean(v.quantity,60),note:clean(v.note,250),icon:/^[0-9a-f]{1,8}$/.test(v.icon)?v.icon:'1f6d2',completed:v.completed===true,deleted:v.deleted===true,updated:Number.isSafeInteger(v.updated)&&v.updated>=0?v.updated:0,actor:validId(v.actor)?v.actor:'local'};}
 function validate(v){if(!v||v.format!=='shopibag-list-v1'||!validId(v.id)||!clean(v.name)||!Array.isArray(v.items)||v.items.length>10000)throw Error('Keine gültige ShopiBag-Einkaufsliste.');const items=v.items.map(row);if(items.some(x=>!x)||new Set(items.map(x=>x.id)).size!==items.length)throw Error('Ungültige Produkte in der Liste.');return {format:'shopibag-list-v1',id:v.id,name:clean(v.name),items:items.sort((a,b)=>a.id.localeCompare(b.id))};}
 function make(name){return {format:'shopibag-list-v1',id:id(),name:clean(name),items:[]};}
 function merge(a,b){a=validate(a);b=validate(b);if(a.id!==b.id)throw Error('Die Listen-ID stimmt nicht überein.');const m=new Map(a.items.map(x=>[x.id,x]));for(const x of b.items){const y=m.get(x.id);if(!y||x.updated>y.updated||x.updated===y.updated&&(x.actor>y.actor||x.actor===y.actor&&JSON.stringify(x)>JSON.stringify(y)))m.set(x.id,x);}return {...a,name:b.name,items:[...m.values()].sort((x,y)=>x.id.localeCompare(y.id))};}
 function change(list,itemId,patch,actor){const old=list.items.find(x=>x.id===itemId);if(!old)return list;return {...list,items:list.items.map(x=>x.id===itemId?{...x,...patch,id:x.id,updated:Math.max(stamp(),x.updated+1),actor}:x)};}
 function add(list,p,actor){return {...list,items:[...list.items,{id:id(),name:clean(p.name),...(clean(p.category,60)?{category:clean(p.category,60)}:{}),quantity:'',note:'',icon:p.icon||'1f6d2',completed:false,deleted:false,updated:stamp(),actor}]};}
 function text(list){return '🐝 '+list.name+'\n'+list.items.filter(x=>!x.deleted).map(x=>(x.completed?'☑ ':'☐ ')+x.name+(x.quantity?' – '+x.quantity:'')+(x.note?' ('+x.note+')':'')).join('\n');}
 const api={clean,make,validate,merge,change,add,text,id};if(typeof module!=='undefined'&&module.exports)module.exports=api;else root.ShopiShoppingModel=api;
})(typeof window==='undefined'?globalThis:window);
