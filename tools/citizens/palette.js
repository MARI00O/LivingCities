// Pigment ramps preserve a cool shadow and a warm, higher-value edge, even for near-black cloth.
const thread=require('./weave');
const skin=[0xffd9ba,0xf6c29d,0xeeb186,0xe6a078,0xcf8762,0xb87150,0x985737,0x81432e,0x683523,0x502725];
const hair=[0x302531,0x573533,0x77412e,0x98603c,0x9a3930,0xcd6433,0xe3b865,0xf2daac,0x91888b,0xe3ded3,0x395aa3,0xb85079];
const dyes=[0xe7d8bd,0x343546,0x304765,0x386999,0x77afbb,0x167667,0x467445,0x838348,
    0xd69833,0xce6532,0xb83937,0x95283f,0xd5848a,0x72528b,0x8e573d,0xc39e71];
function blend(a,b,t){
    let out=0;
    for(const n of [16,8,0])out|=Math.round(((a>>>n)&255)*(1-t)+((b>>>n)&255)*t)<<n;
    return out;
}
const ramp=(c,s=0x100e23,l=0xffe6bc)=>[.82,.64,.44,.22,0,-.17,-.37,-.61,-.77].map(t=>blend(c,t>=0?s:l,Math.abs(t)));
const skins=skin.map(c=>ramp(c,blend(0x731a22,c,.26),0xffe0b7));
const locks=hair.map(c=>ramp(c,0x130c20,blend(c,0xffdb94,.66)));
const fabrics=dyes.map(c=>ramp(c));
const iris=[0x815022,0x347989,0x33826b,0x543028,0x647347,0x4156a0,0xb16428,0x5c5b76].map(c=>ramp(c,0x110e1a,0xfff0bc));
const leather=ramp(0xa6522c), brass=ramp(0xcf8b36),carbon=ramp(0x2d3747),navy=ramp(0x283c5a);
const shoes=[5,14,1,10,7,2,8,14,3,11,1];
const index=n=>Math.min(8,Math.max(0,Math.floor(n)));
const ink=0x291822,cream=0xffeacb;
// Each half of a face is six texels across. Reverse only the glint to keep its direction consistent.
const eyes=[
 ['......','.####.','.wipp.','.wiii.','.wibg.'],
 ['......','..###.','.####.','.wipp.','.wibi.'],
 ['.#....','######','.wppp.','.wipi.','.wbbg.'],
 ['......','...##.','.##pp.','.wppi.','.wig..'],
 ['......','..###.','.#ppp.','.wipi.','..bbg.'],
 ['......','......','.####.','.wppi.','.wibb.'],
 ['....#.','.####.','..ppp.','..ipi.','..gbg.'],
 ['..#...','#####.','.wppp.','.wipi.','.wbgi.'],
 ['......','.###..','.wip#.','.wppi.','..big.'],
 ['......','.####.','..wpp.','..wpi.','..wgg.']
];
const brows=['.1111.','.0112.','.2111.','..111.','.0011.','..012.','.1001.','.1122.','..011.','.2211.'];
const mouths=[['......','..aa..','......'],['......','.aaaa.','......'],['......','..aaa.','......'],['......','..aa..','..bb..'],
    ['......','.aaa..','......'],['....a.','..aa..','......'],['......','..aa..','.a..a.'],['......','.awwa.','..aa..'],['......','..a...','......'],['......','.aaaa.','......']];
module.exports=function paint(key,variant){
    const uniform=key.startsWith('top16_')||key==='lower10'||key==='shoe10';
    const boot=key.startsWith('shoe')?fabrics[shoes[+key.substring(4)]]:leather;
    const c=key.startsWith('extra')?[11,5,8,2,14,3,7,13][variant]:variant;
    const f=uniform?navy:fabrics[c], edge=c===0?navy:fabrics[0];
    const p=skins[variant],strand=locks[variant],i=iris[variant];
    const old=thread(false,{pine:key.startsWith('shoe')?boot:f,port:f,boot,plaid:f,ink:f});
    return function(b,dir,x,y,w,h,seed){
        const t=b.cloth,front=dir==='north',flat=dir==='down'||dir==='up',u=Math.min(x,w-1-x),v=Math.min(y,h-1-y);
        const shade=(dir==='up'?-1:dir==='down'?1:0)+(u===0&&w>2?-1:0)+(y===0?1:y===h-1?-1:0);
        const fold=(y+Math.floor((x+seed%4)/3)+seed)%9,lit=4+shade+(fold===2&&x>w*.4?-1:fold===3&&x>w*.67?1:0);
        if(t.startsWith('face')){
            const type=+t.slice(4),child=type<2,elder=type>=4;
            if(!front)return p[index((dir==='down'?5:dir==='up'?2:3)+(u>2&&v>1?1:0))];
            let base=p[index(y===15||u===0?3:y<3?3:u>5&&y<12?5:4)];
            if(y===13&&x===7)return p[3];
            if(y===12&&x===8)return p[5];
            if((type%2||child)&&y>=13&&y<15&&u>=1&&u<=4)base=blend(base,0xd85150,child?.32:.22);
            if(child&&y===13&&(u===1||u===4||x===6))return p[2];
            if(type===3&&x===12&&y===14)return blend(p[3],base,.47);
            if(elder&&((y===13&&[2,3,4].includes(u))||(u===1&&[11,14].includes(y))||(y===4&&u>4)))return p[3];
            if(elder&&y===14&&u===4)return p[2];
            return base;
        }
        if(t==='dermis')return p[index((b.name==='Ear'?3:4)+(u===0||v===0?-1:0))];
        if(t.startsWith('eye')){
            let k=+t.slice(3),ch=eyes[k][y][u-1];
            if(!ch||ch==='.')return -1;
            if((ch==='i'||ch==='p')&&x===(x<8?4:10)&&y===(k===5||k===1?3:2))return 0xfff9df;
            return ({'#':ink,w:0xffeede,i:i[3],p:i[0],g:i[7],b:i[5]})[ch];
        }
        if(t.startsWith('brow')){
            let k=+t.slice(4),sy=+brows[k][u-1];
            if(y===sy||([0,2,7].includes(k)&&sy===y+1))return strand[k===1?3:2];
            return -1;
        }
        if(t.startsWith('mouth')){
            const c=mouths[+t.slice(5)][y][x-5];
            if(c==='a')return blend(p[2],0x792333,.28);
            if(c==='b')return blend(p[3],0xcd5349,.38);
            return c==='w'?cream:-1;
        }
        if(t==='strand'||t==='fringe'){
            const strandId=(x+seed*3+Math.floor(y/5)%2)%11;
            let l=[-1,0,1,1,0,-1,-1,0,1,0,0][strandId]+(t==='fringe'?4:3);
            if(!flat){
                const k=y-Math.floor(h*.38)-((x+seed)%6<3?0:1);
                if(k===0&&h>4&&strandId!==0)l+=2;
                if(k===1&&h>8&&strandId<4)l++;
                if(y>h*.7&&h>9)l--;
                if(v===0||x===0&&w>2)l--;
                if(h>12&&y>h*.79&&strandId===2)l+=2;
            }else l+=dir==='up'?-2:u>0&&v>0?1:0;
            return strand[index(l)];
        }
        switch(t){
            case 'reflect':return [0x537586,0xacc4c4,0x7794a1][y%3];
            case 'frame':return carbon[index(2+shade)];
            case 'navy':return navy[index(lit)];
            case 'duty':return carbon[index(lit-2)];
            case 'leaf':return fabrics[5][index(lit+1)];
            case 'jewel':return [0x71d2c0,0x2b9987,0x76cebc][(x+y)%3];
            case 'ribbon':return [0x8f2734,0xd35b50,0x9d282a][(x+y)%3];
            case 'radio':return front&&y===2&&u>0?0x58aea9:carbon[front&&y>3&&y<8&&y%2===0?5:1];
            case 'lenses':return u*v===0?carbon[4]:x===3&&y===2?0xa9dfe9:u>1&&v>1?0x173249:carbon[1];
            case 'brass':return flat||h<5||y%7===1?brass[index(5+shade)]:f[2];
            case 'button':return front&&y%6===1?edge[6]:f[index(3+shade)];
            case 'edge':return f[index(2+shade+(u===1?1:0))];
            case 'tie':return c===11?navy[index(lit)]:fabrics[11][index(lit)];
            case 'wool':return cream;
            case 'twill':return f[index(lit+(x===1&&w>6?1:0))];
            case 'sweat':case 'weft':case 'chino':return f[index(lit)];
            case 'shirt':return f[index(lit-(x%4===0&&w>5?1:0))];
            case 'ribbed':case 'cord':return f[index(lit-(x%3===0?1:0))];
            case 'shell':return f[index(lit+(y===1?1:0)-(y===h-1?1:0))];
            case 'suit':return f[index(lit-(x%4===0?0:1))];
            case 'braid':return f[index(lit+((x+(y%4<2?0:1))%4===0?1:-1))];
            case 'flannel':return (x%7===1&&y%8===1)?edge[3]:f[index(lit+(x%7===1||y%8===1?2:x%7<4&&y%8<4?-2:0))];
            case 'band':case 'scarf':return !flat&&y%6<2?edge[index(lit)]:f[index(lit)];
            case 'bib':return edge[index(lit)];
            case 'sport':return (!flat&&y>=3&&y<=4)?edge[index(lit)]:f[index(lit)];
            case 'canvascoat':return f[index(lit+(u===1?1:0))];
            case 'bloom':{
                const a=(x+Math.floor(y/7)*3)%7,b=y%7;
                if(a===3&&b===3)return brass[5];
                if(Math.abs(a-3)+Math.abs(b-3)===1)return edge[6];
                return f[index(lit)];
            }
            case 'run':case 'work':return f[index(lit-(y===11||u===1?1:0))];
            case 'border':return y===h-2?edge[5]:f[index(lit)];
            case 'suede':return f[index(lit+(x===1?1:0))];
            case 'soleCap':case 'toe':return boot[index(lit)];
            case 'oxford':return front&&v>0&&u>2&&y%2===1?boot[1]:boot[index(lit)];
            case 'stocking':return carbon[index(lit-2)];
            case 'stripe':if(c===0&&y===1)return navy[4];break;
        }
        return old(b,dir,x,y,w,h,seed);
    };
};

