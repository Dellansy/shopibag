const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
let App, stored=null, cards=[], confirm=true, fail=false, writes=0, reads=0;
class Component {setState(p,cb){Object.assign(this.state,typeof p==='function'?p(this.state):p);cb?.();}}
const mode={matches:true};
const crypto=require('node:crypto').webcrypto;
const db={transaction(name,type){assert.equal(name,'cards');assert.equal(type,'readonly');reads++;const tx={objectStore(){return {getAll(){return {result:cards.slice()}}}}};queueMicrotask(()=>{if(fail){tx.error=Error('read failed');tx.onerror();}else tx.oncomplete();});return tx;}};
const indexedDB={open(){const req={result:db};queueMicrotask(()=>req.onsuccess());return req;}};
const ctx={React:{Component,createElement:(type,props,...children)=>({type,props,children}),Fragment:'fragment'},ReactDOM:{createRoot:()=>({render:e=>{App=e.type}})},window:{Capacitor:{getPlatform:()=>mode.matches?'android':'web'},matchMedia:()=>mode,crypto,indexedDB,confirm:()=>confirm},navigator:{},history:{state:null},localStorage:{getItem:()=>stored,setItem(k,v){stored=v;writes++;}},crypto,indexedDB,document:{getElementById(){}},URL,location:{protocol:'https:',hash:''},setTimeout,clearTimeout,console};
vm.runInNewContext(fs.readFileSync('src/app.js','utf8'),ctx);
function flatten(x){return Array.isArray(x)?x.flatMap(flatten):x&&typeof x==='object'?[x,...flatten(x.children)]:[];}
function button(a,c){return flatten(a.renderCategories()).find(n=>n.props?.['aria-label']==='Kategorie '+c+' löschen');}
(async()=>{
const a=new App();a.state.loading=false;a.state.tab='settings';a.state.categoryDraft='Drogerie';a.addCategory();a.state.categoryDraft='Reisen';a.addCategory();
cards=[{id:'a',category:'Drogerie',favorite:true,expiry:'2000-01-01'},{id:'b',category:'Coupon',favorite:false}];a.state.cards=cards.slice();
assert.equal(button(a,'Drogerie').props.disabled,true);assert.equal(button(a,'Coupon').props.disabled,true);assert.equal(button(a,'Reisen').props.disabled,false);
let before=writes;await a.removeCategory('Drogerie');assert.equal(writes,before);assert.equal(reads,0);
confirm=false;await a.removeCategory('Reisen');assert(a.allCategories().includes('Reisen'));assert.equal(reads,0);confirm=true;
// A stale view must not allow removal when IndexedDB contains a card.
cards.push({id:'c',category:'Reisen'});await a.removeCategory('Reisen');assert(a.allCategories().includes('Reisen'));assert.equal(writes,before);assert.equal(a.categoryCount('Reisen'),1);
cards=cards.filter(c=>c.id!=='c');a.state.cards=cards.slice();a.state.filter='Reisen';await a.removeCategory('Reisen');assert(!a.allCategories().includes('Reisen'));assert.equal(a.state.filter,'Alle');assert.equal(cards.length,2);
await a.removeCategory('Kundenkarte');assert(!a.allCategories().includes('Kundenkarte'));
let b=new App();b.state.loading=false;b.state.cards=cards.slice();assert(!b.allCategories().includes('Kundenkarte'));assert(!b.allCategories().includes('Reisen'));assert(b.allCategories().includes('Drogerie'));
b.openNew();assert.equal(b.state.form.category,'Coupon');b.state.form=null;
b.state.categoryDraft='kundenkarte';b.addCategory();assert(b.allCategories().includes('Kundenkarte'));assert(!b.state.custom.includes('Kundenkarte'));
fail=true;before=writes;await b.removeCategory('Gutschein');assert(b.allCategories().includes('Gutschein'));assert.equal(writes,before);fail=false;
// Last category can be removed; a new card must then get a new category.
cards=[];b.state.cards=[];for(const c of b.allCategories())await b.removeCategory(c);assert.equal(b.allCategories().length,0);b.openNew();assert.equal(b.state.form.category,'');await b.save({preventDefault(){}});assert.match(b.state.error,/Kategorie/);b.state.categoryDraft='Sport';b.addCategory();assert.equal(b.state.form.category,'Sport');
// A restored card must never disappear from the category filters.
b.state.cards=[{id:'old',category:'Kundenkarte'},{id:'old2',category:'Reisen'}];assert(b.allCategories().includes('Kundenkarte'));assert(b.allCategories().includes('Reisen'));
console.log('PASS: category counts, disabled deletion, cancel, current DB recheck, persistence, restore, read failure and empty category list.');
})().catch(e=>{console.error(e);process.exitCode=1;});
