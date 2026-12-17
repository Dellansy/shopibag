import {cp, mkdir, rm, copyFile, access} from 'node:fs/promises';
import {fileURLToPath} from 'node:url';
import path from 'node:path';
const base=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
process.chdir(base);
await rm('dist',{recursive:true,force:true});await mkdir('dist/vendor',{recursive:true});await cp('public','dist',{recursive:true});
for(const f of ['app.js','browser.js','styles.css','crop.js','vault.js','transfer.js','catalog.js','shopping-model.js','shopping-transfer.js','native-files.js','bluetooth.js','shopping.js'])await copyFile('src/'+f,'dist/'+f);
for(const p of ['react','react-dom']) {const f=p+'.production.min.js';await access('node_modules/'+p+'/umd/'+f);await copyFile('node_modules/'+p+'/umd/'+f,'dist/vendor/'+f);await copyFile('node_modules/'+p+'/LICENSE','dist/vendor/'+p+'-LICENSE.txt');}
await copyFile('node_modules/jsqr/dist/jsQR.js','dist/vendor/jsQR.js');
await copyFile('node_modules/jsqr/LICENSE','dist/vendor/jsQR-LICENSE.txt');
await copyFile('LICENSE','dist/LICENSE.txt');await copyFile('THIRD_PARTY_NOTICES.md','dist/THIRD_PARTY_NOTICES.txt');
console.log('ShopiBag build in dist/');
