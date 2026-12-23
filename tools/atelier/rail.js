// R40. X increases to the viewer's right. Each joining end contributes half a post.
const {box:b,bone,finish}=require('./geometry');
const {standard,tint,R}=require('./materials');
const black=0x29343a,metal=0x465258,brass=0xb48b51,steel=0xa9b8b8,oak=0xb47d4d;
function textile(mat,c,x,y,w,h,face,s,p){
    if(mat!=='suiting'&&mat!=='selvage')return standard(mat,c,x,y,w,h,face,s,p);
    let u=x/w,v=y/h;
    const seam=Math.min(x,w-1-x),across=Math.min(y,h-1-y);
    let a=(R(x>>1,y>>1,s)-.5)*7+((x+y)%4===0?-3:1);
    // Folds start beneath the arms and soften down to the hem.
    if(w>4&&h>8){
        if(seam===0)a-=13;
        if(seam===1)a+=8;
        if(across===0)a-=11;
        if(across===1)a+=6;
        let l=Math.min(x,w-x-1)-Math.floor(Math.sin(y*.24+p)*.85);
        if(v>.12&&v<.87&&l===3)a-=9;
        if(v>.24&&v<.84&&l===4)a+=6;
        if(v>.7&&Math.floor(y+x*.31)%13===0)a-=6;
        if(mat==='selvage'&&((seam===1&&y%3!==0)||(across===1&&x%3!==0)))return tint(c,38)
    }
    return tint(c,a)
}
function stand(left,right){
    bone('Steel frame');
    for(const s of [-1,1]){
        const shared=s<0?left:right;
        // A pair at the boundary occupies the width of one upright, not two.
        function post(name,y,z,w,h,d,c,mat='metal'){
            const width=shared?w/2:w;
            b(name,s*(shared?8-width/2:7.32),y,z,width,h,d,c,mat,3)
        }
        for(const z of [-4.25,4.25]){
            post('Rubber shoe',0,z,1.36,.34,1.5,black,'rubber');
            post('Shoe cap',.34,z,1.23,.53,1.5,metal);
        }
        post('Runner',.36,0,1.04,.63,7,black);
        post('Socket',.99,0,1.17,1.15,1.28,black);
        post('Ferrule',2.14,0,1.09,.29,1.03,brass);
        post('Drawn upright',2.43,0,.83,12.42,.84,metal);
        post('Slide lock',14.85,0,1.04,.33,1.04,black);
        post('Slide lock',15.44,0,1.04,.51,1.04,black);
        post('Lock band',15.18,0,1.09,.26,1.12,brass);
        post('Top tube',15.95,0,.69,11.38,.73,0x697778);
        post('Rail socket',27.33,0,1.13,1.19,1.18,black);
        post('Cap',28.52,0,.88,.29,.9,brass);
    }
    const start=left?-7.435:-6.755,end=right?7.435:6.755;
    b('Brass rail',(start+end)/2,27.61,0,end-start,.68,.68,brass,'metal',4);
    b('Brace',(start+end)/2,1.21,0,end-start-.04,.63,.66,metal,'metal',3)
}
function hanger(x,z){
    bone('Cedar hanger');
    const offset=Math.sign(z);
    b('Hook crown',x,28.36,0,.29,.64,1.47,steel,'steel',4);
    b('Hook return',x,27.97,-offset*.6,.29,.45,.26,steel,'steel',4);
    b('Hook shank',x,26.75,offset*.59,.28,1.61,.29,steel,'steel',4);
    b('Offset hanger',x,26.41,(z+offset*.59)/2,.29,.34,Math.abs(z)-.35,steel,'metal');
    b('Hanger neck',x,25.51,z,.32,.9,.32,steel,'metal');
    b('Cedar hanger',x,24.89,z,2.52,.62,.96,oak,'wood',4);
    for(const s of [-1,1]){
        b('Hanger wing',x+s*1.99,24.63,z,1.46,.26,.9,oak,'wood',4);
    }
}
function garment(x,z,kind,col,hem){
    bone(kind);
    const sweater=['Breton','Cable','Hoodie'].includes(kind),coat=['Trench','Overcoat','Parka','Blazer'].includes(kind),jean=kind==='Denim';
    const cloth=kind==='Breton'?'knit':jean?'selvage':'suiting';
    const shade=tint(col,-22),light=tint(col,14),welt=kind==='Breton'?0x295759:shade;
    if(kind==='Hoodie'||kind==='Parka'){
        b('Hood',x,23.69,z+.75,3.8,1.8,1.06,shade,'suiting',3);
        for(const side of [-1,1]){
            b('Hood edge',x+side*1.14,22.88,z-1.37,.68,1.76,.51,light,'rib',4);
            b('Cord',x+side*.81,20.44,z-1.72,.14,2.52,.12,0xe6dcc4,'rib',4)
        }
        if(kind==='Hoodie')b('Pouch',x,hem+1,z-1.29,3.38,2.96,.28,light,'suiting',4)
    }
    for(const s of [-1,1]){
        b('Shoulder',x+s*2.62,23.78,z,.73,.85,2.11,light,cloth,3);
        b('Sleeve',x+s*3.06,hem+(coat?3.5:1.55),z+.11,1.21,23.78-hem-(coat?3.5:1.55),2.18,col,cloth,3);
        b('Cuff',x+s*3.04,hem+(coat?2.54:.59),z+.07,1.3,.96,2.31,welt,'rib',4);
        if(!sweater)b('Cuff stud',x+s*3.04,hem+(coat?2.88:.95),z-1.15,.26,.26,.15,brass,'metal')
    }
    b('Body',x,hem+.55,z,4.91,23.23-hem,2.31,col,cloth,3);
    b('Bottom welt',x,hem,z,5.02,.55,2.4,welt,'rib',3);
    b('Shoulder line',x,23.78,z,4.51,.85,2.11,col,cloth,3);
    b('Back collar',x,24.63,z+.55,2.36,.58,.64,shade,'cloth');
    b('Hanger label',x,24.33,z-.61,.84,.42,.18,0xe5d6b9,'cloth',4);
    b('Neck facing',x,22.58,z-1.265,1.72,1.75,.22,sweater?welt:0xe9dcc3,'rib',3);
    if(sweater){
        b('Collar',x,22.36,z-1.33,1.89,.48,.28,welt,'rib');
        for(const s of [-1,1])b('Neck binding',x+s*.99,22.72,z-1.29,.43,1.94,.39,welt,'rib');
        return
    }
    b('Closure',x,hem+.55,z-1.275,.53,22.03-hem,.24,shade,'suiting',4);
    for(const s of [-1,1]){
        b('Collar',x+s*1.34,23.48,z-1.44,.95,1.15,.57,light,cloth,4);
        b('Lapel',x+s*1.07,22.21,z-1.65,.94,1.27,.55,light,cloth,4);
        if(coat)b('Lapel fold',x+s*.65,20.86,z-1.49,.74,1.35,.46,light,cloth,3);
        if(kind==='Bomber'){
            b('Pocket welt',x+s*1.48,hem+1.6,z-1.26,.39,2.73,.27,light,'rib',4);
            b('Sleeve band',x+s*3.06,19.1,z+.11,1.29,.49,2.27,0xa47b50,'leather');
            continue
        }
        if(kind==='Shirt'&&s>0)continue;
        const y=coat?hem+2.73:18.22;
        b('Pocket',x+s*1.41,y,z-1.245,1.56,1.54,.21,tint(col,-6),cloth,4);
        b('Pocket flap',x+s*1.41,y+1.54,z-1.3,1.62,.66,.37,light,cloth,4);
        b('Stud',x+s*1.41,y+1.67,z-1.53,.28,.27,.12,brass,'metal');
        if(!coat)b('Yoke',x+s*1.35,20.64,z-1.21,2.14,.17,.15,tint(col,23),'stitch',4)
    }
    for(let i=0;i<5;i++)if(20.32-i*2.12>hem+.86&&(kind!=='Trench'||i!==2))b('Fastener',x,20.32-i*2.12,z-1.45,.31,.32,.19,coat?0x49332b:brass,'metal');
    if(kind==='Trench'){
        b('Belt',x,16,z-1.54,5,.87,.25,shade,'suiting',4);
        b('Buckle',x,16.02,z-1.795,1.09,.84,.26,brass,'metal');
        b('Tongue',x+.03,16.19,z-1.995,.63,.48,.14,shade,'leather');
        b('Belt end',x+.93,14.01,z-1.66,.57,1.99,.2,light,cloth)
    }else if(jean||kind==='Field'){
        b('Tag loop',x+.98,17.33,z-1.35,.11,1.11,.12,shade);
        b('Price tag',x+.98,15.72,z-1.52,1.04,1.72,.16,0xdac398,'cloth',5);
        b('Eyelet',x+.98,17,z-1.7,.26,.26,.22,black,'metal')
    }
}
for(const key of ['single','left','middle','right']){
    stand(key==='right'||key==='middle',key==='left'||key==='middle');
    hanger(-3.03,-1.62); hanger(3.03,1.62);
    finish('clothes_rack_'+key,{tall:true,particle:'rtx_ink',shader:textile,hide:(q,n)=>(n===0&&q.from[0]===0&&(key==='left'||key==='middle'))||
        (n===1&&q.to[0]===16&&(key==='right'||key==='middle')),item:key==='single'?'clothes_rack_item':false});
}


// A low ceiling retains R40's compact height; it uses the same removable clothes.
const path=require('node:path'),fs=require('node:fs');
const dir=path.resolve(__dirname,'../../src/main/resources/assets/livingcities/models/block/furniture');
const low=JSON.parse(fs.readFileSync(path.join(dir,'clothes_rack_item.json')));
delete low.display;
for(const el of low.elements)for(const p of [el.from,el.to])p[1]=Math.round(p[1]*16/29*1e6)/1e6;
fs.writeFileSync(path.join(dir,'clothes_rack.json'),JSON.stringify(low,null,1)+'\n');
require('./collection')({garment,textile});
