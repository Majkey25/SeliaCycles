const DAY=86400000;
export const MAX=40000, MAX_BYTES=15*1024*1024;
const encoder=new TextEncoder(), decoder=new TextDecoder('utf-8',{fatal:true});
const magic='seliacycles-web/1', aad=encoder.encode(magic), rounds=600000;
export const dateKey=d=>d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
export function validDate(s){if(typeof s!=='string'||!/^\d{4}-\d{2}-\d{2}$/.test(s)||s<'1900-01-01'||s>'2199-12-31')return false;const n=Date.parse(s+'T12:00:00Z');return Number.isFinite(n)&&new Date(n).toISOString().slice(0,10)===s}
const guard=(v,msg)=>{if(!v)throw Error(msg)};
export function record(r){
guard(r && typeof r==='object' && !Array.isArray(r) && validDate(r.date),'Neplatné datum.');
guard(['','spot','light','medium','heavy'].includes(r.flow)&&typeof r.start==='boolean'&&['','low','neutral','good'].includes(r.mood),'Neplatný denní záznam.');
guard((r.pain===null||Number.isInteger(r.pain)&&r.pain>=0&&r.pain<=10)&&(r.temp===null||Number.isFinite(r.temp)&&r.temp>=30&&r.temp<=45),'Neplatná hodnota.');
guard(typeof r.note==='string'&&r.note.length<=2000&&typeof r.symptoms==='string'&&r.symptoms.length<=160,'Příliš dlouhý text.');
guard(Object.keys(r).every(k=>['date','flow','start','mood','pain','temp','note','symptoms'].includes(k)),'Neznámé položky záznamu.');
return {date:r.date,flow:r.flow,start:r.start,mood:r.mood,pain:r.pain,temp:r.temp,note:r.note,symptoms:r.symptoms}}
export function blank(date){return {date,flow:'',start:false,mood:'',pain:null,temp:null,note:'',symptoms:''}}
export function empty(r){return !r.flow&&!r.start&&!r.mood&&r.pain===null&&r.temp===null&&!r.note&&!r.symptoms}
export function normalize(rows){guard(Array.isArray(rows)&&rows.length<=MAX,'Záloha má neplatnou velikost.');const checked=rows.map(record);guard(new Set(checked.map(r=>r.date)).size===checked.length,'Záloha obsahuje duplicitní dny.');return checked.sort((a,b)=>a.date.localeCompare(b.date))}
export function summary(rows){
 const starts=rows.filter(r=>r.start).map(r=>r.date).sort(), intervals=starts.slice(1).map((s,i)=>(Date.parse(s)-Date.parse(starts[i]))/DAY);
 const recent=intervals.slice(-6).sort((a,b)=>a-b),mid=Math.floor(recent.length/2),typical=recent.length?Math.round((recent[mid]+recent[Math.floor((recent.length-1)/2)])/2):null;
 const next=typical?new Date(Date.parse(starts.at(-1))+typical*DAY).toISOString().slice(0,10):null;
 return {starts,intervals,typical,next,logged:rows.length,bleeding:rows.filter(r=>r.flow&&r.flow!=='spot').length,spot:rows.filter(r=>r.flow==='spot').length}}
const b64=bytes=>{let s='';for(let i=0;i<bytes.length;i+=16000)s+=String.fromCharCode(...bytes.slice(i,i+16000));return btoa(s)};
function bytes(s,max){guard(typeof s==='string'&&s.length>0&&s.length<=max&&s.length%4===0&&/^[A-Za-z0-9+/]+={0,2}$/.test(s),'Poškozená záloha.');return Uint8Array.from(atob(s),x=>x.charCodeAt(0))}
async function key(pass,salt){guard(typeof pass==='string'&&pass.length>=12&&pass.length<=256,'Heslo musí mít 12–256 znaků.');const material=await crypto.subtle.importKey('raw',encoder.encode(pass),'PBKDF2',false,['deriveKey']);return crypto.subtle.deriveKey({name:'PBKDF2',hash:'SHA-256',salt,iterations:rounds},material,{name:'AES-GCM',length:256},false,['encrypt','decrypt'])}
export async function encrypt(rows,pass){const data=encoder.encode(JSON.stringify({version:1,days:normalize(rows)}));guard(data.length<=MAX_BYTES,'Záloha překračuje 15 MiB.');const salt=crypto.getRandomValues(new Uint8Array(16)),iv=crypto.getRandomValues(new Uint8Array(12));const c=await crypto.subtle.encrypt({name:'AES-GCM',iv,additionalData:aad},await key(pass,salt),data);return JSON.stringify({format:magic,salt:b64(salt),iv:b64(iv),ciphertext:b64(new Uint8Array(c))})}
export async function decrypt(text,pass){guard(typeof text==='string'&&text.length<=21*1024*1024,'Záloha je příliš velká.');const e=JSON.parse(text);guard(e?.format===magic,'Neznámý formát zálohy.');const salt=bytes(e.salt,24),iv=bytes(e.iv,16),ct=bytes(e.ciphertext,21*1024*1024);guard(salt.length===16&&iv.length===12&&ct.length>=16,'Poškozená záloha.');const k=await key(pass,salt);let p;try{p=await crypto.subtle.decrypt({name:'AES-GCM',iv,additionalData:aad},k,ct)}catch{throw Error('Chybné heslo nebo poškozená záloha.')}const data=JSON.parse(decoder.decode(p));guard(data?.version===1,'Nepodporovaná verze zálohy.');return normalize(data.days)}
