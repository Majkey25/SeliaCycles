import test from 'node:test';
import assert from 'node:assert/strict';
import {blank} from '../core.mjs';
import {planRange,reversed,cycleDay,cycleHistory,sameDay} from '../journal.mjs';
const row=(date,changes)=>({...blank(date),...changes});
const options={from:'2024-02-28',to:'2024-03-01',mode:'add',flow:'medium',markStart:true,today:'2025-01-01'};
test('range crosses leap day without inventing further days and preserves existing data',()=>{
 const saved=row('2024-02-29',{flow:'heavy',note:'fixture',pain:0});
 const spot=row('2024-03-01',{flow:'spot',symptoms:'fixture'}), state=new Map([[saved.date,saved],[spot.date,spot]]);
 const edits=planRange(state,options); assert.equal(edits.length,2);assert.equal(edits[0].after.start,true);assert.equal(edits[1].after.flow,'medium');assert.equal(edits[1].after.symptoms,'fixture');
 assert.equal(state.get(saved.date),saved);assert.deepEqual(reversed(reversed(edits)),edits);
});
test('clearing deletes empty days, retains diary-only records, empty range is no-op',()=>{
 const note=row('2024-02-28',{flow:'medium',note:'fixture',start:true});
 const only=row('2024-02-29',{flow:'light'});
 const state=new Map([[note.date,note],[only.date,only]]);
 const edits=planRange(state,{...options,mode:'clear'});assert.equal(edits.length,2);assert.deepEqual(edits[0].after,row(note.date,{note:'fixture'}));assert.equal(edits[1].after,null);
 assert.deepEqual(planRange(new Map(),{...options,mode:'clear'}),[]);
});
test('invalid dates, future dates, reversed and overly wide ranges, nested starts rejected',()=>{
 for(const e of [{from:'2023-02-29'},{from:'2025-01-02'},{to:'2025-01-02'},{to:'2024-08-01'},{to:'2024-02-01'},{flow:'unknown'}])assert.throws(()=>planRange(new Map(),{...options,...e}));
 const later=row('2024-02-29',{start:true,flow:'heavy'});assert.throws(()=>planRange(new Map([[later.date,later]]),options));
});
test('observed history does not assume bleeding on unrecorded days',()=>{
 const rows=[row('2024-01-29',{flow:'spot'}),row('2024-02-01',{start:true,flow:'light'}),row('2024-02-12',{note:'fixture'}),row('2024-03-02',{start:true,flow:'heavy'})];
 assert.deepEqual(cycleHistory(rows),[{start:'2024-03-02',length:null,logged:1,bleeding:1},{start:'2024-02-01',length:30,logged:2,bleeding:1}]);
 assert.equal(cycleDay(rows,'2024-01-30'),null);assert.equal(cycleDay(rows,'2024-02-01'),1);assert.equal(cycleDay(rows,'2024-03-01'),30);
 assert.equal(sameDay(rows[0],{...rows[0],note:'changed'}),false);assert(sameDay(undefined,null));
});
