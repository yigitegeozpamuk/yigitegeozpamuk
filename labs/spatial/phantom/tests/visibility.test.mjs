import test from 'node:test';import assert from 'node:assert/strict';import {greenFraction,fresh,observe} from '../src/visibility.mjs';
test('aggregate green fraction',()=>assert.equal(greenFraction([0,180,0,255,90,90,90,255]),.5));
test('requires 3 valid samples for recovery',()=>{const s=fresh();observe(s,.5,0);observe(s,.5,100);assert.equal(s.status,'Hold');observe(s,.5,200);assert.equal(s.status,'Visible');});
test('loss enters hold immediately and is counted once',()=>{const s=fresh();for(let i=0;i<3;i++)observe(s,.5,i*100);observe(s,0,300);observe(s,0,400);assert.equal(s.status,'Hold');assert.equal(s.losses,1);});
test('invalid samples cannot establish visibility',()=>{const s=fresh();observe(s,NaN,0);observe(s,2,100);assert.equal(s.status,'Unknown');});
test('availability time remains bounded',()=>{const s=fresh();for(let i=0;i<10;i++)observe(s,i<5?.5:0,i*100);assert.ok(s.visibleMs<=s.totalMs);assert.equal(s.totalMs,900);});
