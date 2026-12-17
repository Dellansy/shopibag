const {test}=require('node:test');const assert=require('node:assert/strict');const fs=require('node:fs');
const css=fs.readFileSync('src/styles.css','utf8'),js=fs.readFileSync('src/shopping.js','utf8');
test('catalog uses page scroll rather than a capped inner scroller',()=>{
 const grid=css.match(/\.product-grid\{([^}]+)\}/)[1];assert.doesNotMatch(grid,/max-height|overflow-y|overscroll-behavior/);assert.match(css,/\.shopping-catalog-panel \.product-grid\{max-height:none;overflow:visible;overscroll-behavior:auto\}/);assert.match(css,/\.product-tile\{[^}]*touch-action:pan-y/);
});
test('catalog search and confirmation remain accessible with main navigation',()=>{
 assert.match(css,/\.shopping-catalog-panel \.shopping-search\{position:sticky;top:0/);assert.match(css,/\.shopping-catalog-actions\{position:fixed;[^}]*bottom:var\(--catalog-nav-height\)/);assert.match(css,/\.app-shell:has\(\.shopping-catalog-actions\) \.main-nav\{height:var\(--catalog-nav-height\)/);assert.match(css,/\.shopping-catalog-panel\{padding-bottom:76px/);assert.match(js,/className:'shopping-catalog-actions'\},action\('Auswahl übernehmen/);assert.match(js,/view==='catalog'\?' shopping-catalog-panel':''/);
});
