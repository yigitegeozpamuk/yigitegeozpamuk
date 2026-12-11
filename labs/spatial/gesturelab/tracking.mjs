import {region,clamp} from './geometry.mjs';
// Time-based adaptive low-pass filtering, with a short hold (not extrapolation).
export class DualHandTracker {
  constructor({holdMs=220,minCutoff=4,maxCutoff=22}={}){Object.assign(this,{holdMs,minCutoff,maxCutoff});this.reset();}
  reset(){this.points=null;this.lastSeen=null;this.lastUpdate=null;}
  update(hands,time,w,h){
    const valid=(hands||[]).filter(hand=>hand?.length>=21 && hand.every(p=>Number.isFinite(p.x)&&Number.isFinite(p.y)));
    if(this.lastSeen!==null && time-this.lastSeen>this.holdMs)this.reset();
    if(valid.length<2)return this.snapshot(time,w,h,valid.length);
    // Stable spatial order for opposite corners; crossing does not change the box geometry.
    const raw=valid.slice(0,2).map(hand=>({x:clamp((1-hand[8].x)*w,0,w),y:clamp(hand[8].y*h,0,h)})).sort((a,b)=>a.x-b.x);
    if(!this.points)this.points=raw;
    else {const dt=clamp((time-this.lastUpdate)/1000,1/120,.1);this.points=raw.map((p,i)=>{const prev=this.points[i],speed=Math.hypot(p.x-prev.x,p.y-prev.y)/dt;const cutoff=clamp(this.minCutoff+speed/90,this.minCutoff,this.maxCutoff);const alpha=1-Math.exp(-2*Math.PI*cutoff*dt);return {x:prev.x+(p.x-prev.x)*alpha,y:prev.y+(p.y-prev.y)*alpha};});}
    this.lastSeen=time;this.lastUpdate=time;return this.snapshot(time,w,h,2);
  }
  snapshot(time,w,h,count){if(this.lastSeen===null||time-this.lastSeen>this.holdMs){this.reset();return {rect:null,points:[],state:'searching',count};}return {rect:region(...this.points,w,h,12),points:this.points,state:count>=2?'live':'holding',count};}
}
