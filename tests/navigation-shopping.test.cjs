const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
let App;
const mode={matches:true};
class Component {setState(p,cb){Object.assign(this.state,typeof p==='function'?p(this.state):p);cb?.();}}
const ctx={crypto:require('node:crypto').webcrypto,React:{Component,createElement:(type,props,...children)=>({type,props,children}),Fragment:'fragment'},ReactDOM:{createRoot:()=>({render:e=>{App=e.type}})},window:{Capacitor:{getPlatform:()=>mode.matches?'android':'web'},matchMedia:()=>mode,crypto:require('node:crypto').webcrypto},navigator:{},history:{state:null},localStorage:{getItem:()=>null,setItem(){}},document:{getElementById(){}},URL,location:{protocol:'https:',hash:''},console,setTimeout,clearTimeout};
vm.runInNewContext(fs.readFileSync('src/app.js','utf8'),ctx);
const a=new App();Object.assign(a.state,{loading:false,installed:true,cards:[{id:'a',name:'PAYBACK',favorite:true,category:'Kundenkarte',color:1,created:1},{id:'b',name:'Other',favorite:false,category:'Coupon',color:2,created:2}]});
function flatten(x){return Array.isArray(x)?x.flatMap(flatten):x&&typeof x==='object'?[x,...flatten(x.children)]:[];}
function texts(x){return Array.isArray(x)?x.flatMap(texts):typeof x==='string'?[x]:x&&typeof x==='object'?texts(x.children):[];}
function findClass(x,c){return flatten(x).filter(n=>(n.props?.className||'').split(' ').includes(c));}
const Shopping=()=>null;ctx.window.ShopiShopping=Shopping;ctx.window.ShopiVault=()=>null;
const nodes=r=>flatten(r);const countShopping=r=>nodes(r).filter(n=>n.type===Shopping).length;
function navButton(r,label){const nav=findClass(r,'main-nav')[0];return nodes(nav).find(n=>n.type==='button'&&texts(n).includes(label));}
let r=a.render();assert.equal(countShopping(r),0);assert.equal(findClass(r,'wallet-card').length,2);
navButton(r,'Einkauf').props.onClick();assert.equal(a.state.tab,'shopping');r=a.render();assert.equal(countShopping(r),1);assert.equal(findClass(r,'shopping-page').length,1);assert.equal(findClass(r,'wallet-card').length,0);assert.equal(findClass(r,'search').length,0);assert.equal(findClass(r,'transfer-shortcuts').length,0);assert.equal(navButton(r,'Einkauf').props['aria-current'],'page');
for(const tab of ['all','favorites','shopping','settings','vault']){a.goTab(tab);r=a.render();assert.equal(countShopping(r),tab==='shopping'?1:0);assert.equal(findClass(r,'nav-add').length,0);const nav=findClass(r,'main-nav')[0];assert.deepEqual(nodes(nav).filter(n=>n.type==='button').map(n=>texts(n).join('')),['Einkauf','Tasche','Tresor']);const plus=findClass(r,'wallet-add');assert.equal(plus.length,tab==='all'?1:0);const settings=nodes(r).find(n=>n.type==='button'&&n.props?.['aria-label']==='Einstellungen');assert(settings);settings.props.onClick();assert.equal(a.state.tab,'settings');}
a.goTab('shopping');let closedDepth=-1;a.onShoppingNavigation(2,d=>{closedDepth=d});assert.equal(a.navDepth(a.state),3);a.handlePop({state:{shopibagNav:a.historyId,depth:2}});assert.equal(closedDepth,1);assert.equal(a.state.tab,'shopping');a.handlePop({state:{shopibagNav:a.historyId,depth:1}});assert.equal(closedDepth,0);assert.equal(a.state.tab,'shopping');a.goTab('shopping');a.handlePop({state:{shopibagNav:a.historyId,depth:0}});assert.equal(a.state.tab,'all');
(async()=>{let imported;ctx.window.confirm=()=>true;ctx.window.ShopiTransfer={read:async()=>({format:'shopibag-list-v1',name:'Testliste'})};ctx.window.ShopiShoppingModel={validate:x=>x};ctx.window.ShopiImportList=x=>{imported=x};await a.restoreFile({});assert.equal(imported.name,'Testliste');assert.equal(a.state.tab,'shopping');assert.equal(a.state.busy,false);assert.equal(a.state.cards.length,2);console.log('PASS: independent shopping and wallet screens, wallet add and header profile, Android back, shared list routing.');})().catch(e=>{console.error(e);process.exitCode=1;});
