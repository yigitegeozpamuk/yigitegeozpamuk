export const clamp=(v,a=0,b=1)=>Math.max(a,Math.min(b,v));
const palette=[[23,38,59],[55,107,129],[106,166,161],[200,203,140],[246,215,154]];
export function heat(t){const p=clamp(t)*4,i=Math.min(3,Math.floor(p)),f=p-i;return palette[i].map((x,j)=>Math.round(x+(palette[i+1][j]-x)*f));}
export function normalize(values){let lo=Infinity,hi=-Infinity;for(const x of values)if(Number.isFinite(x)){lo=Math.min(lo,x);hi=Math.max(hi,x)}return Float32Array.from(values,x=>Number.isFinite(x)&&hi>lo?clamp((x-lo)/(hi-lo)):0.5);}
// Unitless, view-dependent surface projection. Higher inverse depth = nearer.
export function pointsFromFrame(rgb,depth,w,h,step=3,relief=1){if(!Number.isInteger(step)||step<1||w<1||h<1||rgb.length!==w*h*4||depth.length!==w*h)throw Error('Invalid frame');const pts=[];const f=w*.9;for(let y=0;y<h;y+=step)for(let x=0;x<w;x+=step){const i=y*w+x,d=depth[i];if(!Number.isFinite(d))continue;const z=1/(.24+.76*clamp(d));pts.push({x:(x-w/2)*z/f,y:(h/2-y)*z/f,z:(z-2.2)*relief,r:rgb[i*4],g:rgb[i*4+1],b:rgb[i*4+2],d:clamp(d)});}return pts;}
export function ply(points){return ['ply','format ascii 1.0','comment AETHER relative single-view surface, arbitrary units',`element vertex ${points.length}`,'property float x','property float y','property float z','property uchar red','property uchar green','property uchar blue','end_header',...points.map(p=>`${p.x.toFixed(5)} ${p.y.toFixed(5)} ${p.z.toFixed(5)} ${p.r} ${p.g} ${p.b}`),''].join('\n');}
const boxes=[ // room furnishings, axis-aligned bounds, RGB
[[-2.2,-1.2,2.4],[-.35,-.98,4.0],[125,101,74]], // desk top (adjusted below)
[[-2.2,-1.2,3.8],[-2.03,-.25,4],[100,91,76]],
[[-.52,-1.2,3.8],[-.35,-.25,4],[100,91,76]],
[[-2.2,-1.2,2.4],[-2.03,-.25,2.6],[100,91,76]],
[[-.52,-1.2,2.4],[-.35,-.25,2.6],[100,91,76]],
[[-1.95,-.2,3.45],[-.65,.55,3.6],[46,66,66]],
[[-1.85,-.13,3.42],[-.75,.46,3.45],[113,154,148]],
[[.6,-1.2,3.8],[2.25,-.95,5.2],[132,139,112]],
[[.6,-.95,4.85],[2.25,-.05,5.2],[159,163,126]],
[[.6,-.95,3.8],[.82,-.5,4.85],[145,148,114]],
[[2.03,-.95,3.8],[2.25,-.5,4.85],[145,148,114]],
[[.85,-1.2,1.9],[1.8,-1.03,2.85],[171,127,82]],
[[.88,-1.65,1.93],[1,-1.2,2.05],[112,90,65]],
[[1.65,-1.65,2.7],[1.77,-1.2,2.82],[112,90,65]],
[[1.15,-1.03,2.2],[1.5,-.87,2.5],[208,194,158]],
[[-2.35,-1.65,5.2],[-1.7,-.9,5.8],[137,112,83]],
[[-2.2,-.9,5.35],[-1.85,.1,5.65],[80,124,80]],
[[-2.5,-.35,5.1],[-1.55,-.03,5.8],[85,137,86]],
[[-.55,.1,5.95],[1.15,1.05,6],[186,193,171]],
[[-.38,.26,5.92],[.98,.89,5.95],[115,150,151]]];
boxes[0]=[[-2.2,-.25,2.4],[-.35,-.07,4],[157,126,87]];
function hitBox(dir,box){let lo=0,hi=Infinity,axis=0;for(let k=0;k<3;k++){if(Math.abs(dir[k])<1e-8){if(0<box[0][k]||0>box[1][k])return null;continue}let a=box[0][k]/dir[k],b=box[1][k]/dir[k];if(a>b)[a,b]=[b,a];if(a>lo){lo=a;axis=k}hi=Math.min(hi,b);if(lo>hi)return null;}return hi>0&&lo>0?{z:lo,shade:[.78,.93,1][axis]}:null;}
export function demoScene(w=480,h=270){const rgb=new Uint8ClampedArray(w*h*4),inverse=new Float32Array(w*h);for(let y=0;y<h;y++)for(let x=0;x<w;x++){let dir=[(x-w/2)/(w*.9),(h/2-y)/(w*.9),1];let z=6,c=[170,174,157],shade=1;for(const [axis,pos,color,s] of [[0,-2.6,[146,154,145],.83],[0,2.6,[156,162,149],.92],[1,-1.65,[116,113,99],.93],[1,1.55,[191,194,179],.98]]){let t=pos/dir[axis];if(t>0&&t<z){z=t;c=color;shade=s;if(axis===1&&pos<0){const tile=Math.floor(dir[0]*t*2)+Math.floor(t*2);shade*=tile%2===0?.95:1.04}}}for(const box of boxes){const hit=hitBox(dir,box);if(hit&&hit.z<z){z=hit.z;c=box[2];shade=hit.shade}}let i=y*w+x;const ambient=.82+.17*(1-y/h);for(let k=0;k<3;k++)rgb[4*i+k]=Math.round(c[k]*shade*ambient);rgb[4*i+3]=255;inverse[i]=1/z;}return {rgb,depth:normalize(inverse),w,h};}
