import {blank,dateKey,decrypt,empty,encrypt,record,summary,validDate} from './core.mjs';
import {cycleDay,cycleHistory,planRange,reversed} from './journal.mjs';
import {openDB,readAll,put,remove,replace,applyRange} from './db.mjs';
if (!globalThis.seliaCyclesAllowsOrigin?.(location.href) || window.top !== window.self || !isSecureContext) throw Error("Calendar origin is not approved.");
const $=id=>document.getElementById(id), todayKey=()=>dateKey(new Date()), focusDate=s=>new Date(s+'T12:00:00'), short=s=>focusDate(s).toLocaleDateString('cs-CZ');
let lastRange=null, historyLimit=12;
let selected=todayKey(), month=new Date(new Date().getFullYear(),new Date().getMonth(),1,12), db, records=new Map(), dirty=false,busy=false,timer;
const buttons=['backup','restore','wipe','report','range-apply','range-undo'];
function notice(s){$('status').textContent=s;clearTimeout(timer);timer=setTimeout(()=>{$('status').textContent=''},12000)}
function lock(){ const blocked=!db||busy;$('fields').disabled=blocked;for(const id of buttons)$(id).disabled=blocked;for(const id of ['days','prev','next','today'])$(id).inert=busy;}
async function task(fn){if(!db||busy)return;busy=true;lock();try{await fn()}catch(e){notice(e instanceof Error?e.message:'Operaci se nepodařilo dokončit.')}finally{busy=false;lock()}}
function discard(){return !dirty||confirm('Zahodit neuložené změny vybraného dne?')}
function renderCalendar(){
 $('month').textContent=month.toLocaleDateString('cs-CZ',{month:'long',year:'numeric'});const d=$('days');d.replaceChildren();let gap=(month.getDay()+6)%7;while(gap--)d.append(document.createElement('span'));
 const count=new Date(month.getFullYear(),month.getMonth()+1,0).getDate();
 for(let i=1;i<=count;i++){const day=new Date(month.getFullYear(),month.getMonth(),i,12),k=dateKey(day),r=records.get(k),b=document.createElement('button');b.type='button';b.textContent=String(i);b.dataset.date=k;b.setAttribute('aria-pressed',String(k===selected));b.setAttribute('aria-label',short(k)+(r?', se záznamem':''));if(k===todayKey()){b.classList.add('current');b.setAttribute('aria-current','date')}
 if(r){if(r.flow==='spot')b.classList.add('spot');else if(r.flow||r.start)b.classList.add('period');if(r.note||r.mood||r.temp!==null||r.pain!==null||r.symptoms)b.classList.add('recorded')}
 b.onclick=()=>choose(k);d.append(b)}
 renderJournal();
 const s=summary([...records.values()]);$('stat').textContent=s.starts.length?'Zaznamenané začátky: '+s.starts.length+' · Dny s krvácením: '+s.bleeding:'Zatím není zaznamenaný začátek menstruace.';
 $('estimate').textContent=s.next?'Typická délka: '+s.typical+' dní. Odhad následujícího začátku od posledního záznamu: '+short(s.next)+'.':'Pro první odhad označ začátek alespoň dvou menstruací.'}
function renderEditor(){
  $('range-from').value=selected;$('range-to').value=selected;
  $('range-from').max=todayKey();$('range-to').max=todayKey();
$('jumpDate').value=selected;const r=records.get(selected)??blank(selected);$('selected').textContent=focusDate(selected).toLocaleDateString('cs-CZ',{weekday:'long',day:'numeric',month:'long',year:'numeric'});for(const id of ['flow','mood','pain','temp','note','symptoms'])$(id).value=r[id]??'';$('start').checked=r.start;$('remove').disabled=!records.has(selected);$('more').open=Boolean(r.mood||r.symptoms||r.pain!==null||r.temp!==null);dirty=false}
function choose(k){if(k===selected)return;if(!discard())return;selected=k;let dt=focusDate(k);month=new Date(dt.getFullYear(),dt.getMonth(),1,12);renderCalendar();renderEditor()}
function jump(diff){const d=new Date(month.getFullYear(),month.getMonth()+diff,1,12);if(d.getFullYear()<1900||d.getFullYear()>2199)return;choose(dateKey(d))}
$('prev').onclick=()=>jump(-1);$('next').onclick=()=>jump(1);$('today').onclick=()=>choose(todayKey());
$('jumpDate').onchange=()=>{const v=$('jumpDate').value;if(validDate(v))choose(v);$('jumpDate').value=selected};
$('entry').oninput=()=>{dirty=true};
$('entry').onsubmit=e=>{e.preventDefault();task(async()=>{let r=blank(selected);for(const id of ['flow','mood','note','symptoms'])r[id]=$(id).value.trim();for(const id of ['pain','temp'])r[id]=$(id).value===''?null:Number($(id).value);r.start=$('start').checked;record(r);if(empty(r)){notice('Prázdný den se neukládá. K odstranění použij Smazat den.');return}await put(db,r);records.set(selected,r);renderCalendar();renderEditor();notice('Den je uložený v tomto zařízení.')})};
$('remove').onclick=()=>task(async()=>{if(!confirm('Smazat celý záznam pro '+short(selected)+'?'))return;await remove(db,selected);records.delete(selected);renderCalendar();renderEditor();notice('Záznam smazán.')});
function saveFile(content){const url=URL.createObjectURL(new Blob([content],{type:'application/json'})),a=document.createElement('a');a.href=url;a.download='selia-cycles-'+todayKey()+'.scycles';document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),60000)}
$('backup').onclick=()=>task(async()=>{if(dirty){notice('Před zálohou ulož rozpracovaný den.');return}const out=await encrypt(await readAll(db),$('password').value);saveFile(out);$('password').value='';notice('Šifrovaná záloha je připravena ke stažení.')});
$('restore').onclick=()=>{if($('password').value.length<12){notice('Nejprve zadej heslo zálohy.');$('password').focus();return}$('file').value='';$('file').click()};
$('file').onchange=()=>task(async()=>{const f=$('file').files[0];if(!f)return;if(f.size>21*1024*1024)throw Error('Záloha je příliš velká.');const rows=await decrypt(await f.text(),$('password').value);$('password').value='';if(!confirm('Nahradit všechny místní záznamy obsahem zálohy ('+rows.length+' dní)? Neuložené změny se ztratí.'))return;await replace(db,rows);lastRange=null;await reload();renderEditor();notice('Záloha obnovena.')});
$('wipe').onclick=()=>task(async()=>{if(!confirm('Trvale vymazat všechny denní záznamy této webové verze?'))return;await replace(db,[]);lastRange=null;await reload();renderEditor();$('password').value='';notice('Všechny záznamy byly vymazány.')});
$('report').onclick=()=>{const rows=[...records.values()],s=summary(rows);$('print-data').textContent='Vytvořeno '+short(todayKey())+'\nPočet zaznamenaných dní: '+s.logged+'\nDnů s krvácením (mimo špinění): '+s.bleeding+'\nDnů se špiněním: '+s.spot+'\nZaznamenané začátky: '+(s.starts.map(short).join(', ')||'—')+'\nDnů se zaznamenanou bolestí nad 0: '+rows.filter(r=>r.pain>0).length+'\n\nBez soukromých poznámek a slovního popisu příznaků.';window.print()};
window.addEventListener('afterprint',()=>{$('print-data').textContent=''});
$('persist').onclick=async()=>{try{const ok=await navigator.storage?.persist?.();notice(ok?'Prohlížeč schválil trvalé úložiště. Záloha je stále důležitá.':'Prohlížeč trvalé uložení nepotvrdil. Pravidelně zálohuj.')}catch{notice('Tento prohlížeč trvalé úložiště nepovolil.')}};
async function reload(){records=new Map((await readAll(db)).map(r=>[r.date,r]));renderCalendar()}
function showView(view){
 const ids={calendar:'calendar-view',history:'history-view',privacy:'privacy'};
 if(!Object.hasOwn(ids,view))return;
 for(const [key,id] of Object.entries(ids))$(id).hidden=key!==view;
 for(const b of document.querySelectorAll('[data-view]'))b.setAttribute('aria-pressed',String(b.dataset.view===view));
 window.scrollTo({top:0,behavior:'instant'});
}
for (const b of document.querySelectorAll('[data-view]')) b.onclick=()=>showView(b.dataset.view);
function renderJournal(){
 const rows=[...records.values()], now=todayKey(), n=cycleDay(rows,now), s=summary(rows), h=cycleHistory(rows);
 $('local-today').textContent='Dnes je '+focusDate(now).toLocaleDateString('cs-CZ',{day:'numeric',month:'long'});
 $('day-number').textContent=n??'—';
 $('today-title').textContent=n?'Poslední začátek '+short(s.starts.filter(k=>k<=now).at(-1)):'Zaznamenej první den';
 $('today-message').textContent=n?'Číslo dne se počítá od posledního zaznamenaného začátku.':'Vyber datum a označ první den menstruace. Další údaje jsou na tobě.';
 $('count-starts').textContent=s.starts.length;$('count-days').textContent=s.logged;$('median-days').textContent=s.typical?s.typical+' dní':'—';
 const box=$('cycle-list');box.replaceChildren();
 if(!h.length){const p=document.createElement('p');p.className='empty-state';p.textContent='Historie se objeví po označení prvního začátku menstruace.';box.append(p)}
 for(const cycle of h.slice(0,historyLimit)){
  const b=document.createElement('button');b.className='history-row';b.type='button';
  const label=document.createElement('strong');label.textContent=short(cycle.start);
  const meta=document.createElement('small');meta.textContent='Zapsané dny: '+cycle.logged+' · s krvácením: '+cycle.bleeding;
  const duration=document.createElement('span');duration.textContent=cycle.length?cycle.length+' dní':'Bez dalšího začátku';
  const group=document.createElement('span');group.append(label,meta);b.append(group,duration);
  b.onclick=()=>{if(selected!==cycle.start){if(!discard())return;dirty=false;choose(cycle.start)}showView('calendar')};box.append(b)
 }
 $('history-more').hidden=h.length<=historyLimit;$('range-undo').hidden=!lastRange;
}
$('history-more').onclick=()=>{historyLimit+=12;renderJournal()};
$('range-mode').onchange=()=>{$('range-add').hidden=$('range-mode').value!=='add'};
$('range-apply').onclick=()=>task(async()=>{
 if(dirty){notice('Nejprve ulož změny v denním záznamu.');return}
 const options={from:$('range-from').value,to:$('range-to').value,mode:$('range-mode').value,flow:$('range-flow').value,markStart:$('range-start').checked,today:todayKey()};
 const edits=planRange(records,options);
 if(!edits.length){notice('V tomto rozsahu není co změnit.');return}
 if(!confirm('Uložit změny ve dnech '+short(options.from)+' – '+short(options.to)+'? Počet upravených dní: '+edits.length+'. Poznámky a ostatní denní údaje zůstanou.'))return;
 await applyRange(db,edits);lastRange=edits;await reload();renderEditor();notice('Rozsah uložen. Poslední úpravu můžeš vrátit.')
});
$('range-undo').onclick=()=>task(async()=>{
 if(!lastRange)return;if(dirty){notice('Nejprve ulož změny v denním záznamu.');return}
 await applyRange(db,reversed(lastRange));lastRange=null;await reload();renderEditor();notice('Poslední úprava rozsahu byla vrácena.')
});

lock();renderCalendar();renderEditor();
try{db=await openDB();await reload();renderEditor();lock()}catch{db=null;lock();notice('Místní úložiště není dostupné. Zápis je zakázán, aby nedošlo ke ztrátě dat.')}
document.addEventListener('visibilitychange',()=>{if(document.visibilityState==='visible'&&db&&!busy&&!dirty)task(async()=>{await reload();renderEditor()})});
if('serviceWorker'in navigator){try{await navigator.serviceWorker.register('./sw.js');await navigator.serviceWorker.ready;$('offline').textContent='Offline režim je připravený.'}catch{$('offline').textContent='Offline režim se nepodařilo připravit. Zkus znovu načíst stránku online.'}}else $('offline').textContent='Tento prohlížeč nepodporuje offline aplikaci.';
