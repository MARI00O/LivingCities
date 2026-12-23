const fs=require('node:fs'),path=require('node:path');
const {png}=require('../citizens/generate');
const {standard,tint,R}=require('../atelier/materials');
// The three child models supply one of the following lamp sheets in #front.
function lenses(){
    ['red','yellow','green'].forEach((key,active)=>{
        const data=Buffer.alloc(64*257);
        for(let y=0;y<64;y++)for(let x=0;x<64;x++){
            const id=(x>>5)+2*(y>>5),i=x%32-15.5,j=y%32-15.5,r=Math.hypot(i,j);
            const on=active===id;
            let col=0x20282c;
            if(r<15.2)col=j<-10?0x616d70:0x39464b;
            if(r<14)col=0x101a1f;
            if(r<12.97){
                const dot=(x+y)%3===1&&x%2===0;
                if(on){
                    const base=[0xff3020,0xffab0d,0x0ae98a][id];
                    col=tint(base,(dot?65:0)+(r>11?-39:r<7?19:0)+(j<-7?8:0));
                }else{
                    const base=[0x3c2427,0x383125,0x183636,0x233136][id];
                    col=tint(base,(dot?12:0)+(j<-6&&i<6?11:0)+(r>11?-8:0));
                }
            }
            data.writeUInt32BE(col*256+255,y*257+1+x*4);
        }
        fs.writeFileSync(path.resolve(__dirname,'../../src/main/resources/assets/livingcities/textures/block/traffic_light_'+key+'.png'),png(data,64,64))
    })
}
const glyph=['75557','26227','71747','71717','55711','74717','74757','71111','75757','75717'];
function num(x,y,val){
    const digits=String(val);
    if(x<0||y<0||y>=5||x>=4*digits.length)return false;
    return (glyph[+digits[x>>2]][y] & (4>>(x%4)))!==0
}
function shader(m,c,x,y,w,h,f,s,p){
    const u=(x+.5)/w,v=(y+.5)/h,e=Math.min(x,w-1-x,y,h-1-y),front=f==='north',side=f==='east'||f==='west';
    const X=Math.floor(u*32),Y=Math.floor(v*24);
    if(m==='tube')return tint(c,(x===0?13:x===w-1?-15:0)+Math.sin(u*5.4)*7);
    if(m==='prism'){
        if(!side&&!front&&f!=='south')return c;
        return tint(c,(x%3===0?-12:6)+(v<.09||v>.9?-25:v>.78?-10:3))
    }
    if(m==='timber'){
        const top=f==='up',across=p<6?top:front;
        const t=(w>h?y:x),a=w>h?x:y;
        const line=t+Math.floor(.69*Math.sin(a*.12+s+t*.25)+.38);
        const delta=R(0,line,s)*14-7+(R(a>>3,line,s)-.5)*15;
        if(across&&w>38&&Math.abs(Math.abs(u-.5)*w-23.84)<1.02&&Math.abs(y-h*.5+.5)<1)return x%2?0x625e51:0xa7a696;
        if(side&&w>3&&h>2&&p!==0)return tint(c,-16+Math.sin(1.7*Math.hypot(x,y))*8);
        return tint(c,delta+(y===h-1?-14:y===0?14:0)+(x===0?4:x===w-1?-5:0));
    }
    if(m==='badge'&&front){
        if(!e)return 0x795b35;
        return num(x-5,y-1,16)||x===2||x===w-3?0x443b32:0xcfa45e
    }
    if(m==='enamel'||m==='signalCase'||m==='cabinet'){
        let a=Math.sin(u*5.5)*6+(R(x>>2,y>>2,s)-.5)*3+(x===0?14:x===w-1?-14:0)+(y===0?10:y===h-1?-12:0);
        if(m==='cabinet'&&(side||f==='south')&&w>9&&h>18){
            if(x===2||x===w-3)a-=22;
            if(x===3||x===w-2)a+=9;
            if((x===4||x===w-5)&&(y===2||y===h-3))a-=47;
            if(v>.69&&v<.91&&u>.24&&u<.76&&h>35)return tint(c,y%3===0?-54:y%3===1?10:0);
        }
        return tint(c,a)
    }
    if(m==='rear'&&f==='south'){
        if(x>1&&x<w-2&&y%15<3&&y%15>0)return tint(c,y%15===1?-20:14);
        return tint(c,e===0?14:-2)
    }
    if(m==='vent'&&(front||side&&w>6)){
        if(e<1)return tint(c,17);
        return tint(c,y%3===1?-37:y%3===2?13:0)
    }
    if(m==='keypad'&&(p?f==='up':front)){
        const a=Math.floor(u*20),b=Math.floor(v*20);
        if(a%5===0||b%5===0)return 0x232e32;
        const base=a<15?0xb7bbb4:[0xb44b3b,0xd39839,0x606f76,0x35846e][Math.floor(b/5)];
        return tint(base,b%5===1?23:b%5===4?-35:a%5===2&&b%5===3?-53:0)
    }
    if(m==='fascia'&&front){
        // A banknote between guides, legible from across the pavement.
        const a=Math.abs(x-w/2+.5),b=Math.abs(y-h/2+.5);
        if(a<12&&b<=6){
            if(a>10||b>4||Math.hypot(a,b)<3||a>8&&b>2)return 0xe9f9e9;
            return 0x388882
        }
        if(a>15&&a<35&&b<=.5)return 0x62ada7;
        return tint(c,y<2?15:y>h-3?-17:0)
    }
    if(m==='display'&&front){
        // ATM interface. A card pictogram, action rows, status band and keypad prompt.
        const white=0xe6f4ea;
        let col=0x113440;
        if(Y<4)col=0x16877f;
        if(Y===2&&(X>=2&&X<7||X>25&&X<30&&X%2))col=white;
        if(Y>=6&&Y<=18&&X>=2&&X<16)col=0x20515c;
        if(Y>=9&&Y<=15&&X>=4&&X<=13)col=Y===11||Y===14&&X<9&&X>4?0x23626b:0xc9e2d4;
        if(X>=18&&X<30&&Y>=6&&Y<=19&&Y%5!==0){
            col=Y<10?0x289f8e:0x356271;
            if(Y%5===3&&(X>18&&X<24||X===28))col=white
        }
        if(Y===21&&X>=2&&X<12&&X!==7)col=0x70b0aa;
        return tint(col,u+v*.45>.68&&u+v*.45<.83?9:0)
    }
    if(m==='reader'&&front){
        const d=Math.hypot((u-.28)*1.3,v-.5);
        if(u>.39&&Math.abs(v-.5)<u*.52&&Math.floor(d*13)%2===0&&d<.72)return 0xc3e6dc;
        return tint(c,e===0?12:-4)
    }
    if(m==='ticket'&&front)return num(x-1,y-1,p)?0x303036:0xede4c9;
    if(m==='readout'&&front){
        if(y===7&&x>=3&&x<=14&&(x-3)%5<3)return 0xb9ffd1;
        return tint(c,e===0?-11:4);
    }
    if(m==='product'&&front){
        const kind=p%5,band=0xffecd0;
        if(y===0||y===h-1)return tint(c,x%2?-21:4);
        if(y===1||y===h-2)return tint(c,16);
        let col=c;
        if(kind===0&&v>.25&&v<.67)col=band;
        if(kind===1&&Math.abs(v-.36-(u-.5)*.4)<.135)col=0xffcd65;
        if(kind===2&&Math.hypot(u-.5,v-.49)<.29)col=0xf5c679;
        if(kind===3&&v>.45&&v<.8)col=0x512d25;
        if(kind===4&&v>.23&&v<.72)col=0xe2e8d6;
        if(v>.31&&v<.42&&u>.16&&u<.84)col=kind===4?0x326153:kind===0?c:band;
        if(v>.56&&v<.78&&Math.hypot(u-.45,(v-.67)*1.42)<.18)col=[0xb94529,0x813929,0xf7e5cd,0xb57541,0xdd8a27][kind];
        return tint(col,x===0?-24:x===1?21:x===w-1?-38:0);
    }
    if(m==='security'&&front){
        const r=Math.hypot(u-.5,v-.5);
        return r>.46?0x273238:r>.31?0x6a797b:r<.24&&x<.49*w&&v<.45?0x98c6ce:0x111f28
    }
    if(m==='lit')return tint(c,x%5===0?-4:4);
    return standard(m,c,x,y,w,h,f,s,p);
}
module.exports={shader,lenses};

