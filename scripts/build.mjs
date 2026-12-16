import {cp, mkdir, rm, copyFile, access} from 'node:fs/promises';
import {fileURLToPath} from 'node:url';
import path from 'node:path';
const base=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
process.chdir(base);
await rm('dist',{recursive:true,force:true});await mkdir('dist/vendor',{recursive:true});await cp('public','dist',{recursive:true});
for(const f of ['app.js','styles.css'])await copyFile('src/'+f,'dist/'+f);
for(const p of ['react','react-dom']) {const f=p+'.production.min.js';await access('node_modules/'+p+'/umd/'+f);await copyFile('node_modules/'+p+'/umd/'+f,'dist/vendor/'+f);await copyFile('node_modules/'+p+'/LICENSE','dist/vendor/'+p+'-LICENSE.txt');}
console.log('ShopiBag build in dist/');
