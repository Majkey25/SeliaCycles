import {sameDay} from './journal.mjs';
export async function openDB(){if (!globalThis.seliaCyclesAllowsOrigin?.(location.href) || !isSecureContext || window.top !== window.self) throw Error("Calendar origin is not approved.");return new Promise((ok,fail)=>{const q=indexedDB.open('selia-cycles-web-v1',1);q.onupgradeneeded=()=>q.result.createObjectStore('days',{keyPath:'date'});q.onsuccess=()=>{const d=q.result;d.onversionchange=()=>d.close();ok(d)};q.onerror=()=>fail(q.error);q.onblocked=()=>fail(Error('Zavři ostatní karty s kalendářem.'))})}
export function transaction(db,mode,fn){return new Promise((ok,fail)=>{const tx=db.transaction('days',mode);let req;try{req=fn(tx.objectStore('days'))}catch(e){tx.abort();fail(e);return}tx.oncomplete=()=>ok(req?.result);tx.onabort=()=>fail(tx.error??Error('Operace byla zrušena.'));tx.onerror=()=>fail(tx.error)})}
export const readAll=d=>transaction(d,'readonly',s=>s.getAll());
export const put=(d,r)=>transaction(d,'readwrite',s=>s.put(r));
export const remove=(d,date)=>transaction(d,'readwrite',s=>s.delete(date));
export const replace=(d,rows)=>transaction(d,'readwrite',s=>{s.clear();for(const r of rows)s.put(r)});

/** Compare and apply all intended edits in one transaction, or none at all. */
export function applyRange(db, edits) {
  return new Promise((ok, fail) => {
    const tx = db.transaction('days', 'readwrite'), store = tx.objectStore('days');
    let conflict = false;
    tx.oncomplete = () => ok();
    tx.onabort = () => fail(conflict ? Error('Záznam byl mezitím změněn. Obnov kalendář a zkus to znovu.') : (tx.error ?? Error('Uložení nebylo dokončeno.')));
    tx.onerror = () => {}; // abort carries the final state; do not report partial success.
    for (const {date,before,after} of edits) {
      const q = store.get(date);
      q.onsuccess = () => {
        if (conflict) return;
        if (!sameDay(q.result,before)) { conflict=true; tx.abort(); return; }
        if (after) store.put(after); else store.delete(date);
      };
    }
  });
}
