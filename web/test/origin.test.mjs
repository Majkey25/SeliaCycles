import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { runInNewContext } from 'node:vm';
const source = await readFile(new URL('../origin.js', import.meta.url), 'utf8');
const env = {URL}; runInNewContext(source, env);
test('fail closed on shared hosting, unknown hosts, protocol and hostname tricks', () => {
 for (const url of ['https://majkey25.github.io/SeliaCycles/app/', 'https://majkey25.github.io/SeliaCycles/app/?origin=localhost','https://unverified.test','https://localhost.example.com','file:///local/index.html','null','https://localhost@evil.example','https://user@example.com','ftp://localhost']) assert.equal(env.seliaCyclesAllowsOrigin(url), false, url);
 for (const url of ['https://localhost/', 'http://127.0.0.1:8765/', 'http://[::1]:8765/']) assert.equal(env.seliaCyclesAllowsOrigin(url), true, url);
});
test('shared host cannot access the journal or enable browser storage',async()=>{
 const entry = await readFile(new URL('../../site/app/index.html',import.meta.url),'utf8');
 assert.doesNotMatch(entry,/<(?:input|form|textarea|button)\b|allow-same-origin|serviceWorker\.register\s*\(/i);
 assert.match(entry,/sandbox="allow-scripts allow-downloads"/);
 assert.match(entry,/worker-src 'none'/);assert.match(entry,/\.\.\/legal-cs.html/);
});
test('calendar is not mounted without boot approval',async()=>{
 const index=await readFile(new URL('../index.html',import.meta.url),'utf8');
 assert.match(index,/<template id="calendar-template">/);
 assert.doesNotMatch(index.replace(/<template[\s\S]*?<\/template>/,''),/<(?:input|form|textarea)\b|src="app.js"/);
 const boot=await readFile(new URL('../boot.mjs',import.meta.url),'utf8');
 for(const url of ['https://majkey25.github.io/SeliaCycles/app/','https://random.example/']){
  const w={};w.top=w;w.self=w;
  runInNewContext(boot.replace("await import('./app.js')","appRequested()"), {
   window:w,self:{isSecureContext:true},location:{href:url},seliaCyclesAllowsOrigin:env.seliaCyclesAllowsOrigin,
   document:{getElementById(){throw Error('UI access on forbidden origin')}},appRequested(){throw Error('app loaded on forbidden origin')}
  });
 }
});
