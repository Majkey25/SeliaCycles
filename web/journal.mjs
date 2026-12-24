import { blank, empty, record, validDate } from './core.mjs';

const DAY = 86400000;
export const dayDistance = (from, to) => Math.round((Date.parse(to) - Date.parse(from)) / DAY);
const addDays = (day, n) => new Date(Date.parse(day) + n * DAY).toISOString().slice(0, 10);
export function sameDay(a, b) {
  if (a == null || b == null) return a == null && b == null;
  // Normalize known v1 keys before comparison; key insertion order is irrelevant.
  return JSON.stringify(record(a)) === JSON.stringify(record(b));
}
export function planRange(records, { from, to, mode, flow, markStart, today }) {
  if (![from, to, today].every(validDate) || to < from || to > today)
    throw Error('Vyber dokončené nebo dnešní dny ve správném pořadí.');
  const count = dayDistance(from, to) + 1;
  if (count > 62) throw Error('Jednou lze upravit nejvýše 62 dní.');
  if (!['add', 'clear'].includes(mode) || !['light','medium','heavy'].includes(flow))
    throw Error('Neplatná změna.');
  const edits = [];
  for (let i = 0; i < count; i++) {
    const date = addDays(from, i), before = records.get(date) || null;
    const next = { ...(before || blank(date)) };
    if (mode === 'add') {
      if (i && markStart && next.start) throw Error('Uvnitř rozsahu už je jiný začátek. Rozděl úpravu na dvě části.');
      if (!next.flow || next.flow === 'spot') next.flow = flow;
      if (!i && markStart) next.start = true;
    } else {
      next.flow = ''; next.start = false;
    }
    const after = empty(next) ? null : record(next);
    if (!sameDay(before, after)) edits.push({date, before, after});
  }
  return edits;
}
export const reversed = edits => edits.map(({date,before,after}) => ({date,before:after,after:before}));
export function cycleHistory(rows) {
  const sorted = [...rows].sort((a,b)=>a.date.localeCompare(b.date));
  const history = []; let current;
  for (const row of sorted) {
    if (row.start) {
      if (current) current.length = dayDistance(current.start,row.date);
      current = {start:row.date,length:null,bleeding:0,logged:0}; history.push(current);
    }
    if (current) {
      current.logged++;
      if (['light','medium','heavy'].includes(row.flow)) current.bleeding++;
    }
  }
  return history.reverse();
}
export function cycleDay(rows, date) {
  const last = rows.filter(r=>r.start && r.date<=date).map(r=>r.date).sort().at(-1);
  return last ? dayDistance(last,date)+1 : null;
}
