const {test}=require('node:test');const assert=require('node:assert/strict');
const M=require('../src/shopping-model.js');global.window={ShopiShoppingModel:M};global.React={createElement(){}};
const {serialize,parse,reconcile}=require('../src/bluetooth.js');
test('Native bridge snapshot strips unrelated data and rejects invalid lists',()=>{const l=M.make('Woche');const wire=serialize({...l,fileId:'drive',secret:'private',items:[]});assert(!wire.includes('private'));assert(!wire.includes('drive'));assert.deepEqual(parse(wire),M.validate(l));assert.throws(()=>parse('{"format":"wrong"}'));assert.throws(()=>parse('x'.repeat(1024*1024+1)));});
test('Remote additions merge with local edits made during an asynchronous exchange',()=>{let l=M.make('Woche');const a=M.add(l,{name:'Eier'},'actorA'),b=M.add(l,{name:'Butter'},'actorB');const merged=reconcile(a,b);assert.equal(merged.items.length,2);assert.deepEqual(reconcile(b,merged),merged);assert.throws(()=>reconcile(a,M.make('Other')));});
test('Deleted item remains deleted and duplicate exchanges are idempotent',()=>{let l=M.add(M.make('Woche'),{name:'Eier'},'actorA');let d=M.change(l,l.items[0].id,{deleted:true},'actorB');const merged=reconcile(d,l);assert.equal(merged.items[0].deleted,true);assert.deepEqual(reconcile(merged,d),merged);});
test('Exact timestamp/actor collision has deterministic field ordering',()=>{let a=M.add(M.make('Woche'),{name:'Eier'},'actorA');let b={...a,items:a.items.map(x=>({...x,note:'B'}))};let c={...a,items:a.items.map(x=>({...x,note:'A'}))};assert.deepEqual(M.merge(b,c),M.merge(c,b));assert.equal(M.merge(b,c).items[0].note,'B');});
test('Product metadata survives repeated bridge snapshots and category edits in both directions',()=>{
 const initial=M.add(M.make('Gemeinsam'),{name:'Spezialhonig',category:'Imkerbedarf',icon:'1f36f'},'phone1');
 const id=initial.items[0].id;
 const phone2=parse(serialize(initial));
 assert.equal(phone2.items[0].category,'Imkerbedarf');assert.equal(phone2.items[0].icon,'1f36f');
 const edited=M.change(initial,id,{category:'Hofladen',icon:'1f9c8'},'phone1');
 const received=reconcile(phone2,parse(serialize(edited)));
 assert.equal(received.items[0].category,'Hofladen');assert.equal(received.items[0].icon,'1f9c8');
 const returned=M.change(received,id,{category:'Bio-Laden',icon:'1f36f'},'phone2');
 assert.equal(reconcile(edited,parse(serialize(returned))).items[0].category,'Bio-Laden');
});
