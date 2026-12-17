const {test}=require('node:test');const assert=require('node:assert/strict');const vm=require('node:vm');const fs=require('node:fs');
const M=require('../src/shopping-model.js');
function setup(role,{only=false,inactive=false,fail=false}={}){
 const shared=M.add(M.make('Gemeinsam'),{name:'Honig',category:'Hofladen',icon:'1f36f'},'phone1');
 const personal=M.add(M.make('Privat'),{name:'Butter'},'phone2');
 const products=[{id:'p1',name:'Honig',category:'Hofladen',icon:'1f36f'}];
 const initial={actor:'phone2',lists:only?[shared]:[personal,shared],active:inactive?personal.id:shared.id,products,templates:[]};
 const storage={'shopibag-shopping-v1':JSON.stringify(initial)};const calls=[];
 let cfg={enabled:true,running:true,address:'AA:BB:CC:DD:EE:FF',role,token:'a',payload:JSON.stringify(shared),lastSync:1};
 const plugin={state:async()=>({...cfg}),stopSync:async({discard})=>{calls.push(discard);if(discard&&fail)throw Error('native discard failed');cfg={...cfg,enabled:false,running:false,token:discard?'c':'b',...(discard?{role:'',address:'',payload:''}:{})};return {...cfg};}};
 const ctx=vm.createContext({React:{createElement(){}},window:{Capacitor:{Plugins:{ShopiBluetooth:plugin}},addEventListener(){}},document:{hidden:true,addEventListener(){}},localStorage:{getItem:k=>storage[k]||null,setItem:(k,v)=>storage[k]=v},TextEncoder,crypto:require('node:crypto').webcrypto,setInterval(){},console});
 for(const name of ['catalog','shopping-model'])vm.runInContext(fs.readFileSync('src/'+name+'.js','utf8'),ctx);
 ctx.module={exports:{}};vm.runInContext(fs.readFileSync('src/bluetooth.js','utf8'),ctx);const {stopConnection}=ctx.module.exports;delete ctx.module;
 vm.runInContext(fs.readFileSync('src/shopping.js','utf8'),ctx);
 return {shared,personal,initial,stopConnection,calls,state:()=>JSON.parse(storage['shopibag-shopping-v1']),native:()=>({...cfg})};
}
const tick=()=>new Promise(setImmediate);
test('Joiner removes only shared copy, selects remaining personal list, and native refresh cannot recreate it',async()=>{
 const h=setup('join');await h.stopConnection(true);await tick();assert.deepEqual(h.calls,[false,true]);assert.equal(h.native().payload,'');assert.equal(h.native().role,'');assert.deepEqual(h.state().lists,[h.personal]);assert.equal(h.state().active,h.personal.id);assert.deepEqual(h.state().products,h.initial.products);
});
test('Host disconnects without deleting original list or catalog',async()=>{
 const h=setup('host');await h.stopConnection(true);await tick();assert.deepEqual(h.state(),h.initial);assert.equal(h.native().payload,'');
});
test('Pause preserves both roles and their lists; explicit removal after pause removes joiner copy',async()=>{
 for(const role of ['host','join']){const h=setup(role);await h.stopConnection(false);await tick();assert.deepEqual(h.state(),h.initial);assert.equal(h.native().role,role);assert(h.native().payload);await h.stopConnection(true);await tick();assert.equal(h.state().lists.length,role==='host'?2:1);}
});
test('Removing only list leaves a valid empty state; removing inactive shared list retains active personal list',async()=>{
 const a=setup('join',{only:true});await a.stopConnection(true);await tick();assert.deepEqual(a.state().lists,[]);assert.equal(a.state().active,'');
 const b=setup('join',{inactive:true});await b.stopConnection(true);await tick();assert.equal(b.state().active,b.personal.id);
});
test('Failure to clear native connection does not delete local shared list',async()=>{
 const h=setup('join',{fail:true});await assert.rejects(h.stopConnection(true),/native discard failed/);await tick();assert.deepEqual(h.state(),h.initial);assert(h.native().payload);
});
