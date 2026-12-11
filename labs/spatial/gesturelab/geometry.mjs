export const clamp=(n,lo,hi)=>Math.max(lo,Math.min(hi,n));
export function region(a,b,w,h,min=8){const x=clamp(Math.min(a.x,b.x),0,w-min),y=clamp(Math.min(a.y,b.y),0,h-min);return [x,y,clamp(Math.abs(a.x-b.x),min,w-x),clamp(Math.abs(a.y-b.y),min,h-y)];}
export function smooth(previous,next,alpha=.35){return previous?previous.map((v,i)=>v+(next[i]-v)*alpha):next.slice();}
export function mirror(point,w,h){return {x:(1-point.x)*w,y:point.y*h};}
