// Pixel recipes for upholstery, hardware and small details.
const clamp=v=>Math.max(0,Math.min(255,Math.round(v)));
const tint=(c,a)=>((clamp((c>>16)+a)<<16)|(clamp((c>>8&255)+a)<<8)|clamp((c&255)+a));

const R=(x,y,n=0)=>{let r=(x*198491317+y*6542989+n*357239)|0;r=Math.imul(r^r>>>16,0x45d9f3b);r=Math.imul(r^r>>>16,0x45d9f3b);return ((r^r>>>16)>>>0)/4294967296};
function surface(mat,c,x,y,w,h,face,s,part){
    const edge=Math.min(x,y,w-1-x,h-1-y),u=x/w,v=y/h;
    const r=R(x,y,s),cluster=R(x>>1,y>>1,s);
    let a=0;
    if(mat==='wood'){

        let t=(face==='up'||face==='down')?y:x;
        if(face==='north'||face==='south')t=y;
        const line=t+Math.floor(.79*Math.sin(x*.15+s+t*.25)+.35);
        a=R(0,line,s)*18-9+(R(x>>3,line,s)-.5)*15;
        if(x>1&&Math.abs((x+s*3)%37-6)<3&&t===2)a-=16;
        
        if(y===h-1)a-=9;
        if(y===0)a+=10;
    }else if(mat==='cloth'||mat==='leather'||mat==='denim'){
        a=(cluster-.5)*6+(r-.5)*4;
        const l=Math.min(x,w-1-x);
        if(l<1&&w>4)a-=9;
        if(l===1&&w>5)a+=4;
        if(v>.84&&h>5)a-=6;
        if(y===h-2&&h>5)a+=6;
        if(h>=9&&w>=5&&(l<3||v>.58&&v<.72)){
            const row=y+Math.floor(x*.4);
            if((row+s)%11===1&&l<w*.34)a-=11;
            if((row+s)%11===0&&l<w*.34)a+=7;
        }
        if(mat==='denim'&&w>4&&h>8)a+=v>.44&&v<.65&&l>1?7:0;
        if(mat==='leather'&&edge===1&&x%2===0)a+=14;
    }else if(mat==='rib'){a=x%2?4:-6}
    else if(mat==='rubber'){a=(y===0?7:0)+(x%3===0&&y===h-1?-10:0)}
    else if(mat==='zip'){a=y%2?-4:16}
    else if(mat==='stitch'){a=x%3?7:-9}
    else if(mat==='glass'){a=(u+v*.45>.54&&u+v*.45<.67?12:0)-v*12}
    else if(mat==='metal'||mat==='paint'||mat==='cast'){
        a=(cluster-.5)*(mat==='cast'?9:4)+(r-.5)*2;
        if(y===0)a+=mat==='metal'?28:9;
        if(y===h-1)a-=13;
        if(x===0)a+=10;if(x===w-1)a-=9;
        if(mat==='metal')a+=Math.round(Math.sin(u*5)*11)+R(y,2,s)*6;
    }
    return tint(c,a);
}
function standard(mat,c,x,y,w,h,face,s,p){
    const edge=Math.min(x,y,w-1-x,h-1-y),front=face==='north',v=y/h;
    if(mat==='stitches'&&front){
        let t=x%9;
        if(x>1&&x<w-1&&y>1&&y<h-2){
            if(x<10?x===5&&y%3!==0:x<19?Math.abs(y%6-3)===t-2:x<28?t===2||t===6||t===3+y%3:Math.abs(t-4)===Math.abs(y%5-2))return 0x364952;
            if(y===h-4&&t>1&&t<7)return 0x588f8f;
        }return c
    }
    if(mat==='print'){
        let a=x%12,b=(y+Math.floor(x/12)*5)%11;
        if(x===1||x===w-2)return y%3?0xffddbe:0x9c4341;
        if((a===5&&b===5)||(a===6&&b===5))return 0xe59a42;
        if(((a===5||a===6)&&b>=3&&b<=7)||(a>=3&&a<=8&&b>=4&&b<=6))return 0xffe6be;
        if(a===3&&b===7||a===4&&b===8||a===8&&b===3||a===9&&b===2)return 0x375955;
        return tint(c,(R(x>>1,y>>1,s)-.5)*7)
    }
    if(mat==='yarn')return tint(c,(y%3===0?-14:5)+Math.floor(R(x>>1,y,s)*8)-10);
    if(mat==='dial'&&front){
        let a=x-w/2+.5,b=y-h/2+.5,r=Math.hypot(a,b)/w;
        return r<.30?0xe1e0cf:r<.37?0x48787b:r<.48&&Math.cos(14*Math.atan2(a,b))>.08?0x445556:c;
    }
    if(mat==='knit'){
        let base=(y+1)%10<3?0x245654:c;
        return tint(base,(x%3===0?-7:1)+(R(x>>1,y>>1,s)-.5)*10+(edge===0?-9:0))
    }
    if(mat==='selvedge')return tint(c,y%3===1?10:-7);
    if(mat==='twill'){
        let a=surface('denim',c,x,y,w,h,face,s,p);
        if(w>=6&&h>=6&&edge===1&&(x+y)%3!==1)return tint(c,22);
        return tint(a,(x+y)%4===0?-4:1);
    }
    if(mat==='steel')return tint(c,Math.round(19*Math.sin(x/w*7)+9*Math.sin(y/h*8))+(edge===0?-10:0));
    if(mat==='enamel')return tint(c,(y===0?7:0)+(y===h-1?-11:0)+(x===0?3:0)-Math.round(v*3));
    return surface(mat,c,x,y,w,h,face,s,p)
}

module.exports={standard,tint,R}
