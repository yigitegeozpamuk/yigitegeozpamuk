import test from 'node:test';import assert from 'node:assert/strict';import {region,smooth,mirror} from '../geometry.mjs';
test('corner order does not matter',()=>assert.deepEqual(region({x:100,y:80},{x:20,y:10},960,540),[20,10,80,70]));
test('region stays within frame',()=>assert.deepEqual(region({x:959,y:539},{x:1200,y:800},960,540),[952,532,8,8]));
test('minimum area avoids zero-size canvas operations',()=>assert.deepEqual(region({x:10,y:20},{x:10,y:20},960,540),[10,20,8,8]));
test('smoothing interpolates',()=>assert.deepEqual(smooth([0,10,20,30],[10,20,30,40],.5),[5,15,25,35]));
test('mirroring matches selfie view',()=>assert.deepEqual(mirror({x:.25,y:.5},960,540),{x:720,y:270}));
