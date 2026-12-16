const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
let App;
const mode={matches:true};
class Component {setState(p,cb){Object.assign(this.state,typeof p==='function'?p(this.state):p);cb?.();}}
const ctx={crypto:require('node:crypto').webcrypto,React:{Component,createElement:(type,props,...children)=>({type,props,children}),Fragment:'fragment'},ReactDOM:{createRoot:()=>({render:e=>{App=e.type}})},window:{matchMedia:()=>mode,crypto:require('node:crypto').webcrypto},navigator:{},history:{state:null},localStorage:{getItem:()=>null,setItem(){}},document:{getElementById(){}},URL,location:{protocol:'https:',hash:''},console,setTimeout,clearTimeout};
vm.runInNewContext(fs.readFileSync('src/app.js','utf8'),ctx);
const a=new App();Object.assign(a.state,{loading:false,installed:true,cards:[{id:'a',name:'PAYBACK',favorite:true,category:'Kundenkarte',color:1,created:1},{id:'b',name:'Other',favorite:false,category:'Coupon',color:2,created:2}]});
function flatten(x){return Array.isArray(x)?x.flatMap(flatten):x&&typeof x==='object'?[x,...flatten(x.children)]:[];}
function texts(x){return Array.isArray(x)?x.flatMap(texts):typeof x==='string'?[x]:x&&typeof x==='object'?texts(x.children):[];}
function findClass(x,c){return flatten(x).filter(n=>(n.props?.className||'').split(' ').includes(c));}
function assertLegalLinks(r){const links=flatten(r).filter(n=>n.type==='a').map(n=>n.props.href);for(const file of ['impressum.html','datenschutz.html','lizenz.html']){assert(links.includes('./'+file));assert(fs.existsSync('public/'+file));assert(fs.readFileSync('public/sw.js','utf8').includes("'./"+file+"'"));}}
function favorites(){a.state.tab='favorites';const r=a.render(),t=texts(r);for(const word of ['Hinzufügen','Exportieren','Importieren','Erste Karte hinzufügen','Auswählen'])assert(!t.includes(word),word);assert.equal(findClass(r,'nav-add').length,1);assert.equal(findClass(r,'transfer-shortcuts').length,0);assert.equal(findClass(r,'search').length,1);assert.equal(findClass(r,'filters').length,1);return r;}
assert.equal(findClass(favorites(),'wallet-card').length,1);
a.state.query='not found';assert.equal(findClass(favorites(),'wallet-card').length,0);a.state.query='';
a.state.filter='Coupon';assert.equal(findClass(favorites(),'wallet-card').length,0);a.state.filter='Alle';
a.state.selecting=true;a.state.selectedIds=['a'];let r=a.render();assert.equal(findClass(r,'selection-export').length,1);assert.equal(findClass(r,'selection-delete').length,1);a.state.selecting=false;a.state.selectedIds=[];
a.state.cards=[];assert(texts(favorites()).includes('Noch keine Favoriten'));
a.state.tab='all';r=a.render();assert.equal(findClass(r,'nav-add').length,1);assert.equal(findClass(r,'transfer-shortcuts').length,1);assert(texts(r).includes('Erste Karte hinzufügen'));
a.state.tab='settings';r=a.render();assert(!texts(r).includes('Installationshilfe'));assert(texts(r).includes('Karten auswählen & exportieren'));assertLegalLinks(r);
for(const tab of ['all','favorites','settings','vault']){a.state.tab=tab;const nav=findClass(a.render(),'nav-add');assert.equal(nav.length,1,tab);nav[0].props.onClick();assert(a.state.form,tab+' opens new card');a.state.form=null;}
a.state.installed=false;r=a.render();assert.equal(findClass(r,'nav-add').length,0);assert(texts(r).includes('ShopiBag installieren'));assertLegalLinks(r);
console.log('PASS: favorites with/without cards, search, filters, hidden actions, selection mode, wallet, profile, landing.');
