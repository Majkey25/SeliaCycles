importScripts('./origin.js');
if (!self.isSecureContext || !self.seliaCyclesAllowsOrigin(self.location.href)) throw Error('This origin is not allowed to install the calendar.');
// Cache only this bundle, not other projects or user data.
const base=self.registration.scope, prefix='selia-cycles:'+base+':', cache=prefix+'v4';
const paths=['origin.js','boot.mjs','index.html','app.css','app.js','core.mjs','journal.mjs','db.mjs','icon-192.png','icon-512.png','manifest.webmanifest'];
const targets=paths.map(p=>new URL(p,base).href);
self.addEventListener('install',e=>e.waitUntil(caches.open(cache).then(c=>c.addAll(targets))));
self.addEventListener('activate',e=>e.waitUntil((async()=>{for(const k of await caches.keys())if(k.startsWith(prefix)&&k!==cache)await caches.delete(k);await self.clients.claim()})()));
self.addEventListener('fetch',e=>{if(e.request.method!=='GET')return;let key=e.request.url;if(key===base || key===base+'index.html')key=new URL('index.html',base).href;if(!targets.includes(key))return;e.respondWith((async()=>{const c=await caches.open(cache),r=await c.match(key);return r??fetch(e.request)})())});
