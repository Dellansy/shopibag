const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
let App, stored=null, fail=false;
const mode={matches:true};
class Component {setState(p,cb){Object.assign(this.state,typeof p==='function'?p(this.state):p);cb?.();}}
const ctx={crypto:require('node:crypto').webcrypto,React:{Component,createElement:(type,props,...children)=>({type,props,children}),Fragment:'fragment'},ReactDOM:{createRoot:()=>({render:e=>{App=e.type}})},window:{Capacitor:{getPlatform:()=>mode.matches?'android':'web'},matchMedia:()=>mode,crypto:require('node:crypto').webcrypto},navigator:{},history:{state:null},localStorage:{getItem:()=>stored,setItem(k,v){if(fail)throw Error("quota");stored=v;}},document:{getElementById(){}},URL,location:{protocol:'https:',hash:''},console,setTimeout,clearTimeout};
vm.runInNewContext(fs.readFileSync('src/app.js','utf8'),ctx);
const a=new App();
const cards=[{id:'a',name:'PAYBACK',favorite:true,category:'Kundenkarte',color:1,created:1},{id:'b',name:'Lidl',favorite:true,category:'Coupon',color:2,created:2},{id:'c',name:'Rossmann',favorite:false,category:'Drogerie',color:3,created:3}];
Object.assign(a.state,{loading:false,installed:true,cards});
function flatten(x){return Array.isArray(x)?x.flatMap(flatten):x&&typeof x==='object'?[x,...flatten(x.children)]:[];}
function nodes(a,c){return flatten(a.render()).filter(n=>(n.props?.className||'').split(' ').includes(c));}
function chips(a){return nodes(a,'chip').map(n=>n.props.key);}
function toggle(a,c,checked){const n=flatten(a.renderCategories()).find(n=>n.props?.['aria-label']==='Kategorie '+c+' im Filter anzeigen');assert(n);assert.equal(n.props.checked,!checked);n.props.onChange({target:{checked}});}
assert(chips(a).includes('Kundenkarte'));assert(chips(a).includes('Drogerie'));
a.state.filter='Kundenkarte';toggle(a,'Kundenkarte',false);assert.equal(a.state.filter,'Alle');
toggle(a,'Drogerie',false);assert(!chips(a).includes('Kundenkarte'));assert(!chips(a).includes('Drogerie'));assert.equal(nodes(a,'wallet-card').length,3);assert(chips(a).includes('Alle'));
a.state.tab='favorites';assert(!chips(a).includes('Kundenkarte'));assert.equal(nodes(a,'wallet-card').length,2);a.state.query='PAYBACK';assert.equal(nodes(a,'wallet-card').length,1);a.state.query='';
a.openNew();let formOptions=flatten(a.render()).filter(n=>n.type==='option').map(n=>n.props?.key);assert(formOptions.includes('Drogerie'));assert(formOptions.includes('Kundenkarte'));a.state.form=null;
a.state.tab='settings';a.prefs({theme:'green'});const b=new App();Object.assign(b.state,{loading:false,cards});assert(!chips(b).includes('Kundenkarte'));assert(!chips(b).includes('Drogerie'));assert.equal(b.state.theme,'green');
assert.equal(b.categoryCount('Kundenkarte'),1);assert(flatten(b.renderCategories()).find(n=>n.props?.['aria-label']==='Kategorie Kundenkarte löschen').props.disabled);
toggle(b,'Kundenkarte',true);assert(chips(b).includes('Kundenkarte'));b.state.categoryDraft='Sport';b.addCategory();assert(chips(b).includes('Sport'));
fail=true;toggle(b,'Coupon',false);assert(chips(b).includes('Coupon'));fail=false;
for(const c of b.filterCategories())toggle(b,c,false);assert.equal(chips(b).join(','),'Alle');assert.equal(nodes(b,'wallet-card').length,3);
mode.matches=false;const c=new App();assert.equal(c.state.hiddenFilterCategories.length,0);
console.log('PASS: filter visibility, both tabs, search, form options, persistence, deletion guard, new categories, failure handling and all-hidden state.');
