const assert=require('node:assert/strict');
const fs=require('node:fs');
const pkg=require('../package.json');
assert.equal(pkg.license,'SEE LICENSE IN LICENSE');
assert(fs.existsSync('LICENSE'));
assert(fs.existsSync('THIRD_PARTY_NOTICES.md'));
const html=fs.readFileSync('public/lizenz.html','utf8');
const build=fs.readFileSync('scripts/build.mjs','utf8');
assert(!fs.existsSync('public/sw.js'));
assert(!fs.existsSync('public/manifest.webmanifest'));
for(const file of ['LICENSE.txt','THIRD_PARTY_NOTICES.txt','vendor/react-LICENSE.txt','vendor/react-dom-LICENSE.txt','vendor/jsQR-LICENSE.txt']){
  assert(html.includes('./'+file),file+' link');
  assert(build.includes(file) || (file.startsWith('vendor/react') && build.includes("p+'-LICENSE.txt'")),file+' bundled');
}
assert(build.includes("copyFile('LICENSE','dist/LICENSE.txt')"));
assert(build.includes("copyFile('THIRD_PARTY_NOTICES.md','dist/THIRD_PARTY_NOTICES.txt')"));
assert(fs.readFileSync('public/index.html','utf8').includes('./lizenz.html'));
console.log('PASS: license metadata, public links, build copies and bundled licenses.');
