// Textile repeats, work surfaces and the two pictograms on 32-unit grids.
const {standard,tint,R}=require('./materials');
function emblem(c,x,y,w,h,p){
    const tailor=p%2===0,lit=p>1;
    const ink=0x203f43,iv=0xffefcd,gold=0xf0b766;
    let a=Math.floor(x*32/w),b=Math.floor(y*32/h),k=Math.abs(a-15.5);
    const ring=(X,Y,r)=>Math.hypot(a-X,b-Y)<r;
    let v=c;
    if(tailor){
        for(const z of [9,22]){
            if(ring(z,22,4.7))v=gold;
            if(ring(z,22,2.4))v=c;
        }
        if(b>=5&&b<=19&&Math.abs(k-(15-b)*.8)<1.9)v=iv;
        if(b>=15&&b<=20&&Math.abs(k-(b-15)*.98)<1.8)v=gold;
        if(ring(15.5,15,2))v=ink;
        if(ring(15.5,15,1))v=gold;
    }else{
        if((b>=10&&b<=24&&k<6.9)||(b>=6&&b<15&&k<b+1&&k<11&&k>=3&&k>=(b-11)*2))v=iv;
        if(b>=6&&b<10&&k<4&&k>=10-b)v=gold;
        if(b===23&&k<7||b>10&&b<15&&k>=2&&k<5&&a>16)v=gold;
        if(b===12&&k>=7&&k<=11)v=gold;
    }
    return lit?v:tint(v,-22)
}
function paint(mat,c,x,y,w,h,f,s,p){
    const v=y/h,u=x/w,a=Math.min(x,w-1-x),e=Math.min(a,y,h-1-y);
    if(mat==='sign'&&f==='north')return emblem(c,x,y,w,h,p);
    if(mat==='weave'){
        const col=standard('cloth',c,x,y,w,h,f,s,p);
        if(y===h-2||y===1)return tint(c,14);
        if(p===1&&(x%9<2||y%9<2))return x%9<2&&y%9<2?0xa9bbc0:tint(c,31);
        if(p===2&&x%5===1)return 0xcaa783;
        if(p===3){
            let t=x%9,q=(y+(x>7?4:0))%10;
            if(t===4&&q===4)return 0xd5984a;
            if((t===4&&q>=2&&q<=6)||(q===4&&t>=2&&t<=6)||((t===3||t===5)&&(q===3||q===5)))return 0xffdfb5;
            if(t===3&&q===7||t===6&&q===1)return 0xd7b177;
        }
        if(p===4&&(x+y)%8===0)return tint(c,21);
        return tint(col,a===0?-12:a===1?10:0);
    }
    if(mat==='linen'){
        const creases=[-11,-5,-3,3,7,5,0,-2,-5,-8,-14,-17];
        return tint(c,(R(x>>1,y>>2,s)-.5)*5+creases[Math.floor(u*12)]+(y===h-3||y===3?10:v<.06?-7:0));
    }
    if(mat==='glass'&&f==='north'){
        let d=u+v*1.55;
        const beam=(d>.59&&d<.74||d>1.82&&d<1.88)?20:(d>.79&&d<.824||d>1.36&&d<1.45)?10:0;
        return tint(c,beam+(e===0?-21:0)+(u<.25?5:0)-Math.floor(v*13))
    }
    if(mat==='oak'){
        const t=f==='up'||f==='down'||f==='north'||f==='south'?x:y;
        const line=Math.floor(t*.5+Math.sin(y*.19+s)*.45);
        return tint(c,(R(line,0,s)-.5)*15+(R(line,Math.floor(y/9),s)-.5)*8+(e===0?-7:2))
    }
    if(mat==='scale'){
        if(y<(x%8===0?.67:x%4===0?.39:x%2===0?.22:0)*h)return 0x655440;
        return tint(c,y===h-1?-15:1)
    }
    if(mat==='cut'&&f==='up'){
        if(e===0)return 0x23575a;
        if(x%8===0||y%8===0)return 0x729d91;
        if(x%4===0&&y%4===0||((x+y)%32===0&&x<w/2))return 0x5d9487;
        return tint(c,(R(x>>2,y>>2,s)-.5)*5)
    }
    if(mat==='stone'){
        let j=x+Math.round(y*.85+Math.sin(y*.35)*2);
        return tint(c,(R(x>>1,y>>1,s)-.5)*6+(j%27===4?-8:j%27===5?4:0)-(e===0?5:0))
    }
    if(mat==='ticket'&&f==='north'){
        if(e===0)return 0xb9a584;
        if(y===1&&x<.58*w)return 0x986047;
        if(v>.41&&v<.85&&u>.38&&x%3!==0)return 0x3e4849;
        if(v>.38&&u<.25&&v<.71)return 0x366164;
        return 0xf0e3c9
    }
    if(mat==='suede')return tint(c,(R(x>>1,y>>1,s)-.5)*9+(e===1&&(x+y)%3!==0?18:e===0?-13:0)+(u>.3&&u<.6?7:0));
    if(mat==='flute')return tint(c,[-20,4,8,-2][x%4]-(y===0?8:0));
    if(mat==='paper')return tint(c,(R(x>>2,y>>2,s)-.5)*4+(e===0?-18:a<=1?6:0)+(y===2?9:0));
    return standard(mat,c,x,y,w,h,f,s,p)
}
module.exports={paint}

