// Colour ramps follow folds, strand direction, garment construction and edge wear.
// Coordinates refer to texels on a single rectangular face.
module.exports=function(mira,swatch={}){
    const hex=s=>s.split(' ').map(x=>parseInt(x,16));
    const skin=hex(mira?'a55349 c97660 e69578 f1ac8b f7bd9e ffd2ae ffe3bf':'87443b b0634f cd8061 dd926c eca87d f2b98c ffd1a2');
    const hair=hex(mira?'451d2b 642633 812e31 983d33 ac4c35 c35f3a d77643 ea9154 f5b56d':
                               '150f1e 211725 30202b 422934 573535 71453a 89533e a56d50 be8054');
    const wool=hex('70605b 988479 b19c89 cdbba4 dfceb5 efdfc4 f8ebd3 fff4de');
    const port=swatch.port||hex('431e35 5a1c33 781d38 912339 a43341 c84a4e e26556 f99d74');
    const ink=swatch.ink||hex('101524 172132 263147 303f56 405270 526b88 69839a a0b2bd');
    const pine=swatch.pine||hex('0b2028 103239 104646 115956 176d61 238574 4ea683 86c297');
    const leather=hex('411d22 632d23 813922 9c4a26 b96330 d88442 efa65a ffd483');
    const boot=swatch.boot||hex('1b1524 2d1b26 48292b 633633 824536 9f5b41 c07750 e79968');
    const metal=hex('593233 945138 b97039 dc964a ebb153 ffda74 fff1a6 fff5d5');
    const charcoal=hex('0c1020 131928 1d2534 303648 464e62 576476 768a98 9cb7bf');
    const plaid=swatch.plaid||hex('191425 261c30 35273b 483347 5b4151 73505b 95615d b57562');
    const sclera=mira?0xffead4:0xffe6c6;
    const iris=hex(mira?'280f20 50202c 8c3931 b8582b f29a41 ffd569':'121525 172b31 154648 1c7064 3dac8c 9bddad');
    const lash=mira?0x351222:0x231422;
    return function draw(b,dir,x,y,w,h,seed){
        const front=dir==='north',back=dir==='south',top=dir==='down',bot=dir==='up',flat=top||bot,side=!front&&!back&&!flat;
        const u=Math.min(x,w-1-x),v=Math.min(y,h-1-y), nx=(x+.5)/w,ny=(y+.5)/h;
        const border=(u===0&&w>2),rim=border || (v===0&&h>2);
        const tone=(arr,i)=>arr[Math.max(0,Math.min(arr.length-1,Math.floor(i)))];
        const shade=(bot?-1:top?1:0)+(border?-.8:0)+(y===0?.8:(y===h-1?-.7:0));
        const cut=y-Math.floor(x/2), rise=y+Math.floor(x/2);
        const bend=(cut+seed)%7===0 && x<w*.6 || (rise+seed)%8===1 && x>w*.45;
        const fabric=(p,t=4)=>tone(p,t+shade+(bend?-1:((rise+seed)%8===2&&x>w*.6)?1:0));
        switch(b.cloth){
        case 'face': {
            if(!front){
                if(side&&y>9&&y<14&&u<=3)return skin[3];
                return top||back||y<8?hair[2]:skin[y>13?3:4];
            }
            // Small, dark upper lids, iris flecks and one white catchlight.
            const eyeX=u-2;
            if(y===8&&u>=2&&u<=5)return hair[u===5?4:2];
            if(y===9&&u===5&&!mira)return hair[2];
            if(mira&&y===9&&u===1)return lash;
            if(y===9&&u>0&&u<5)return skin[2];
            if(y===10&&u>=1&&u<=5)return lash;
            if(y===11&&u===1&&mira)return lash;
            if(y>=11&&y<=13&&eyeX>=0&&eyeX<4){
                if(eyeX===0)return y===11?0xd4aba3:sclera;
                if(y===11&&x===(x<8?3:10))return 0xfffcde;
                if(mira&&y===12&&eyeX===1)return iris[1];
                if(y===12&&eyeX===2)return iris[1];
                if(y===13&&eyeX===3)return iris[5];
                return iris[y===11?1:y===12?3:4];
            }
            if(y===14&&u>=1&&u<5)return mira?(u===1?0xde786a:0xf28c76):skin[3];
            if(mira&&y===13&&u===1)return 0xc76857;
            if(mira&&y===13&&u===6)return 0xe79779;
            if(y===13&&x===7)return skin[3];
            if(y===14&&u===7)return mira?0xb75c57:0xbf724f;
            if(y===14&&x===9&&!mira)return 0xc9805a;
            if(y===15)return skin[3];
            return skin[y<5||u===0?2:y<9||u===1?3:(u>5&&y<12?5:4)];
        }
        case 'skin':
            if(b.name==='Ear')return skin[border||v===0?3:2];
            return skin[y<h*.57?2:u===0||y===h-1?3:4];
        case 'crown':
        case 'hair':
        case 'bang': {
            const j=Math.round(b.from[0]*2)+x+26;
            const strand=(j+(Math.floor((y+seed%4)/5)%2)+seed*3)%11;
            const ribbon=[-1,0,1,1,0,-1,-1,0,0,1,0][strand];
            let light=(b.cloth==='bang'?4:b.cloth==='crown'?3:3)+ribbon;
            if(flat){
                light=bot?1:3+ribbon+(u>1&&v>1&&((x+y*2)%10<4)?1:0);
            }else{
                const wave=(x+seed)%6<3?0:1;
                if(y===Math.floor(h*.38)+wave&&h>4&&strand!==0)light+=2;
                if(y===Math.floor(h*.38)+1+wave&&h>7&&strand<5)light+=1;
                if(h>4&&(y===0||y===h-1))light-=1;
                if(h>9&&ny>.69)light-=1;
                if(h>12&&ny>.79&&strand===2)light+=2;
                if(side&&b.cloth==='bang')light-=1;
                if(x===0&&w>2)light-=1;
            }
            return tone(hair,light);
        }
        case 'leaf':return pine[v===0?5:6];
        case 'gold':return metal[top?7:y===0?6:x===0?5:3];
        case 'metal':return metal[v===0?1:x===0?4:3];
        case 'disc': {
            let r=Math.hypot((nx-.5)*8,(ny-.5)*8);
            return r>3.9?charcoal[2]:r>2.65?metal[y<4?5:3]:r>1.3?pine[2]:pine[6];
        }
        case 'graphite':return tone(charcoal,3+shade+(u===1&&w>4?1:0));
        case 'ocean':return pine[v===0?3:5];
        case 'rubber':return charcoal[y===h-1?0:top?3:(x%3===0?1:2)];
        case 'ivory':return fabric(wool,b.name==='Petals'?7:5);
        case 'fleece':return tone(wool,(back&&y>1&&u<y*.75?3:5)+shade+(bend?1:0));
        case 'lace':return y===h-1?metal[3]:y===h-2?metal[5]:wool[7];
        case 'rib':return tone(wool,(x%3===0?4:6)+shade);
        case 'cuff':return flat?port[2]:y===1?wool[5]:port[x%3===0?2:4];
        case 'stripe':
            if(flat)return pine[3];
            return y===1?wool[6]:y===2&&h>4?wool[4]:tone(pine,4+shade+(x%3===0?-1:0));
        case 'jacket':
        case 'patch': {
            if(front && b.cloth==='patch' && x>0 && x<w-1 && y>=6 && y<=10){
                if(y===6)return wool[5];
                if(y===7)return pine[2];
                if(y===10 || x===1 || x===w-2)return pine[3];
                return pine[5];
            }
            if(back&&w>=14&&y===9)return pine[3];
            if(back&&w>=14&&y===10)return pine[5];
            if(front&&y>=17&&y<20&&u===1)return pine[2];
            return fabric(pine,y===h-2?3:4);
        }
        case 'snaps':return y%6===2?metal[5]:y%6===3?metal[2]:pine[x===0?2:4];
        case 'seam':return pine[x===w-1?2:5];
        case 'canvas':
            if(!flat&&y===h-3)return wool[3];
            return fabric(wool,5);
        case 'wine':return fabric(port,3+(x%3===0?-1:0));
        case 'knit': {
            const yy=y-6, sx=(x+(front||back?0:2))%8;
            if(!flat&&yy>=0&&yy<=7){
                const c=['aaaaaaaa','........','..w...w.','.w.w.w.w','w...w...','.w.w.w.w','..w...w.','aaaaaaaa'][yy][sx];
                if(c==='a')return port[6];
                if(c==='w')return wool[6];
                return port[yy===1?2:3];
            }
            return fabric(port,4+((x+Math.floor(y/3))%5===0?-1:0));
        }
        case 'stocking':return tone(plaid,(ny<.36?0:2)+shade+(x===2?1:0));
        case 'fold':
        case 'check':{
            const line=(y+Math.round(b.from[1]*2))%6;
            return tone(plaid,(b.cloth==='fold'?3:1)+(line===0?2:0)+(x%5===1?1:0)+(y===h-1?-1:0));
        }
        case 'strap':return leather[x===0?2:4];
        case 'leather':
            if(b.name==='Toe cap'&&front&&y===0&&u>0)return boot[5];
            if(b.name==='Boot collar'&&side&&u===2)return metal[y===0?4:2];
            return fabric(b.name==='Satchel'?leather:boot,4);
        case 'flap':
            if(front&&(u===1||y===h-2)&&(x+y)%2===0)return leather[6];
            return tone(leather,5+shade-(y===h-1?1:0));
        case 'buckle':return rim?metal[y===0?6:3]:boot[2];
        case 'boot':
        case 'trainer':{
            const trainer=b.cloth==='trainer',p=trainer?pine:boot;
            if(front && u>=2 && y>0 && y<=(trainer?5:8)){
                if(u===2)return y%3===2?metal[4]:p[1];
                return (trainer?y%3===2:(x+y)%4===0||(x-y)%4===0)?wool[6]:p[3];
            }
            if(trainer&&side&&(y===3+Math.floor(u/3)||y===4+Math.floor(u/3)))return wool[6];
            if(trainer&&back&&y===2)return metal[4];
            if(!trainer&&back&&u>=4&&y<9)return y===6?metal[4]:boot[x===4?4:2];
            if(!trainer&&side&&y===9)return boot[2];
            if(!trainer&&side&&(x===3||x===w-4)&&y<9)return y%2===0?boot[5]:boot[2];
            return tone(p,shade+(u===1?5:3));
        }
        case 'sole':return wool[y===h-1?3:u===0?5:6];
        case 'denim':{
            if(front&&y>=3&&y<=6&&((b.joint==='right_leg'?x:w-x-1)===6-y))return ink[2];
            if(y>h-6&&(y+Math.floor(x/3))%4===0)return ink[2];
            return tone(ink,3+shade+(u>1?1:0)-(bend?1:0));
        }
        case 'pocket':return ink[y===0?5:y===h-1||u===0?2:3];
        case 'denimHem':return tone(ink,5+shade);
        default:throw Error(b.cloth);
        }
    };
};

