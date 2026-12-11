export const luma = (r,g,b) => Math.round(.2126*r+.7152*g+.0722*b);
export function analyze(src,w,h,mode='rgb',gain=1,threshold=40){
 if(!Number.isInteger(w)||!Number.isInteger(h)||w<1||h<1||src.length!==w*h*4) throw Error('Invalid image dimensions');
 const output=new Uint8ClampedArray(src.length),gray=new Uint8Array(w*h),hist=new Uint32Array(32);let sum=0,clipped=0;
 for(let i=0;i<gray.length;i++){const j=i*4,v=luma(src[j],src[j+1],src[j+2]);gray[i]=v;hist[v>>3]++;sum+=v;if(v<=5||v>=250)clipped++;}
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){let i=y*w+x,j=i*4,v=gray[i],r=src[j],g=src[j+1],b=src[j+2];
 const left=gray[y*w+Math.max(0,x-1)],right=gray[y*w+Math.min(w-1,x+1)],up=gray[Math.max(0,y-1)*w+x],down=gray[Math.min(h-1,y+1)*w+x];
 const edge=Math.min(255,Math.hypot(right-left,down-up)*1.5);
 if(mode==='mono') r=g=b=v;
 else if(mode==='false'){let t=v/255;r=255*Math.max(0,Math.min(1,2*t-.25));g=255*Math.max(0,1-Math.abs(2*t-1));b=255*Math.max(0,Math.min(1,1.25-2*t));}
 else if(mode==='edge'){r=10+edge*.2;g=18+edge*.8;b=23+edge*.7;}
 else if(mode==='focus'&&edge>=threshold){r=192;g=255;b=94;}
 else if(mode==='clip'&&(v>=250||v<=5)){[r,g,b]=v>=250?[255,106,82]:[74,137,255];}
 output[j]=r*gain;output[j+1]=g*gain;output[j+2]=b*gain;output[j+3]=255;
 }
 return {output,hist,mean:sum/gray.length,clipped:100*clipped/gray.length};
}
export function sample(src,w,h,x,y,radius=3){let sum=[0,0,0],n=0;const cx=Math.max(0,Math.min(w-1,Math.floor(x))),cy=Math.max(0,Math.min(h-1,Math.floor(y)));for(let yy=Math.max(0,cy-radius);yy<=Math.min(h-1,cy+radius);yy++)for(let xx=Math.max(0,cx-radius);xx<=Math.min(w-1,cx+radius);xx++){let i=(yy*w+xx)*4;for(let k=0;k<3;k++)sum[k]+=src[i+k];n++;}return sum.map(v=>Math.round(v/n));}
export const hex = rgb => '#'+rgb.map(v=>v.toString(16).padStart(2,'0')).join('').toUpperCase();
