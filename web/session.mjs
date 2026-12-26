import {sameDay} from './journal.mjs';

// The Pages edition lives in an opaque sandbox. No browser storage or messages to the host.
export function openDB() {
  return new Map();
}
export const readAll = db => Array.from(db.values());
export const put = (db, row) => db.set(row.date, row);
export const remove = (db, date) => db.delete(date);
export function replace(db, rows) {
  db.clear();
  for (const row of rows) put(db, row);
}
export function applyRange(db, edits) {
  if (edits.some(({date, before}) => !sameDay(db.get(date), before))) {
    throw Error('Záznam se mezitím změnil. Zkontroluj vybrané dny.');
  }
  for (const {date, after} of edits) {
    if (after) put(db, after);
    else remove(db, date);
  }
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
