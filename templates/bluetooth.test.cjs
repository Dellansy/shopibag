const {test}=require('node:test');const assert=require('node:assert/strict');
const M=require('../src/shopping-model.js');
global.window={ShopiShoppingModel:M};global.React={createElement(){}};
const {encode,decode}=require('../src/bluetooth.js');
test('Bluetooth roundtrip only serializes a validated shopping list',()=>{const l=M.make('Wocheneinkauf');const message=encode({...l,secret:'never send',fileId:'old-drive-id'});assert.deepEqual(decode(message),M.validate(l));assert.ok(!message.includes('never send'));assert.ok(!message.includes('old-drive-id'));});
test('Reject foreign protocols and invalid shopping lists',()=>{assert.throws(()=>decode('{"protocol":"other","list":{}}'));assert.throws(()=>decode('{"protocol":"shopibag-bluetooth-v1","list":{}}'));assert.throws(()=>decode('x'.repeat(1024*1024+1)));});
test('Independent changes merge without removing the other item',()=>{const l=M.make('Wocheneinkauf');const a=M.add(l,{name:'Eier',category:'Kühlregal',icon:'1f95a'},M.id());const b=M.add(l,{name:'Butter',category:'Kühlregal',icon:'1f9c8'},M.id());const merged=M.merge(a,b);assert.deepEqual(merged.items.map(i=>i.name).sort(),['Butter','Eier']);assert.deepEqual(decode(encode(merged)),M.validate(merged));});
