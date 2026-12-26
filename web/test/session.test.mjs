import test from 'node:test';
import assert from 'node:assert/strict';
import {blank,MAX,MAX_BYTES} from '../core.mjs';
import {applyRange,openDB,put,readAll,remove,replace} from '../session.mjs';

const day = i => new Date(Date.UTC(1900,0,i+1)).toISOString().slice(0,10);
const entry = i => ({...blank(day(i)), mood:'good'});
test('a full session can still be edited but cannot exceed the portable backup limit',()=>{
  const db = openDB();
  replace(db, Array.from({length:MAX},(_,i)=>entry(i)));
  put(db,{...entry(1),note:'Updated'});
  assert.throws(()=>put(db,entry(MAX)),/velikost zálohy/);
  assert.equal(readAll(db).length,MAX);
  remove(db,day(0));
  put(db,entry(MAX));
  assert.equal(readAll(db)[0].note,'Updated');
});

test('UTF-8 budget and stale range checks reject an entire change without losing the previous diary',()=>{
  const db = openDB();
  const original = entry(0);
  put(db,original);
  const large = {...entry(1),note:'Ž'.repeat(2000)};
  const many = Array.from({length:4000},(_,i)=>({...large,date:day(i+1)}));
  assert.throws(()=>replace(db,many),/velikost zálohy/);
  assert.throws(()=>applyRange(db,many.map(after=>({date:after.date,after}))),/velikost zálohy/);
  assert.throws(()=>applyRange(db,[{date:large.date,after:large},{date:original.date,before:null}]),/změnil/);
  assert.deepEqual(readAll(db),[original]);
  put(db,large);
  const actual = JSON.stringify({version:1,days:readAll(db)});
  assert.equal(db.bytes-1+Buffer.byteLength('{"version":1,"days":[]}'),Buffer.byteLength(actual));
  assert.ok(db.bytes<MAX_BYTES);
});
