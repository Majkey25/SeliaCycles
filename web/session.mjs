import {MAX, MAX_BYTES} from './core.mjs';
import {sameDay} from './journal.mjs';

// The Pages edition lives in an opaque sandbox. No browser storage or messages to the host.
const encoder = new TextEncoder();
const byteLength = value => encoder.encode(JSON.stringify(value)).byteLength;
const envelopeBytes = byteLength({version:1,days:[]});
const rowBytes = row => row ? byteLength(row) + 1 : 0;

export function openDB() {
  return {days:new Map(), bytes:0};
}
export const readAll = db => Array.from(db.days.values());
export const put = (db, row) => applyRange(db, [{date:row.date, before:db.days.get(row.date), after:row}]);
export const remove = (db, date) => applyRange(db, [{date, before:db.days.get(date), after:null}]);
export function replace(db, rows) {
  const next = openDB();
  for (const row of rows) put(next, row);
  Object.assign(db, next);
}
export function applyRange(db, edits) {
  // Preflight the complete change. An encrypted file is the only way to keep this session.
  let count = db.days.size, bytes = db.bytes;
  for (const {date, before, after} of edits) {
    if (!sameDay(db.days.get(date), before)) {
      throw Error('Záznam se mezitím změnil. Zkontroluj vybrané dny.');
    }
    count += Number(!!after) - Number(!!before);
    bytes += rowBytes(after) - rowBytes(before);
  }
  // Each row includes a separator except the last.
  if (count > MAX || envelopeBytes + Math.max(0, bytes - 1) > MAX_BYTES) {
    throw Error('Změna by překročila velikost zálohy. Zkrať text nebo odeber starší záznamy.');
  }
  for (const {date, after} of edits) {
    if (after) db.days.set(date, after);
    else db.days.delete(date);
  }
  db.bytes = bytes;
}

// Browsers can suppress native confirm() in cross-origin frames.
export function ask(message) {
  return new Promise(resolve => {
    const dialog = document.createElement('dialog');
    const question = document.createElement('p');
    question.id = 'question';
    question.textContent = message;
    dialog.setAttribute('aria-labelledby', question.id);
    dialog.append(question);
    for (const [label, value] of [['Zrušit', 'cancel'], ['Potvrdit', 'accept']]) {
      const button = document.createElement('button');
      button.textContent = label;
      if (value === 'accept') button.className = 'primary';
      button.onclick = () => dialog.close(value);
      dialog.append(button);
    }
    dialog.onclose = () => {
      dialog.remove();
      resolve(dialog.returnValue === 'accept');
    };
    document.body.append(dialog);
    dialog.showModal();
  });
}
