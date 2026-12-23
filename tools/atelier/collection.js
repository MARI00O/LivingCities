// R41. A single cut and palette drives the hanging model, wardrobe icon and equipment layer.
const path=require('node:path'),fs=require('node:fs');
const {png}=require('../citizens/generate');
const {box:b,bone,finish}=require('./geometry');
const {tint,R}=require('./materials');
const root=path.resolve(__dirname,'../../src/main/resources/assets/livingcities/textures');
const cuts={
    camel_trench:['Trench',0xb77e48,6.1],indigo_denim:['Denim',0x44698a,10.03],
    breton_knit:['Breton',0xe8dbc4,11.1],oxblood_coat:['Overcoat',0x83394a,5.63],
    olive_field:['Field',0x516552,9.3],flannel_shirt:['Plaid',0xa14635,10.8],
    navy_hoodie:['Hoodie',0x304966,10.38],cream_cable:['Cable',0xd9c7a6,10.85],
    leather_bomber:['Bomber',0x503932,10.59],ochre_parka:['Parka',0xcb822d,7.28],
    sky_shirt:['Shirt',0x87a9bf,11.12],graphite_blazer:['Blazer',0x434956,8.85],
    dark_jeans:['Jeans',0x344964,6],sand_chinos:['Chinos',0xbe9f76,6.42],
    green_cargo:['Cargo',0x606748,5.82],charcoal_pants:['Trousers',0x454451,6.1],
    armor_top:['Armor',0xe8eaed,11.5],armor_legs:['Armor legs',0xe8eaed,6.6]
};
const pants=k=>['Jeans','Chinos','Cargo','Trousers','Armor legs'].includes(k);
const knit=k=>['Breton','Hoodie','Cable'].includes(k);
const gunmetal=0x323d43,honey=0xd2a366;
function print(k,c,x,y){
    switch(k){
        case 'Cable':return tint(c,(x+(y%6<3?1:0))%4===0?-14:(x%4===2?9:0));
        case 'Plaid':return tint(c,(x%8<3?-33:0)+(y%8<3?-33:0)+(x%8===5||y%8===5?34:0));
        case 'Shirt':return tint(c,x%4===1?25:-2);
        case 'Blazer':return tint(c,x%5===1?11:-1);
        case 'Parka':return tint(c,y%7===6?-16:y%7===0?8:0);
        case 'Breton':return y%10<3?0x205651:c;
        case 'Trousers':return tint(c,x%8===4?10:-1);
        case 'Bomber':return tint(c,x%9===1?12:0);
        default:return c
    }
}
function bitmap(name,w,h,pixel){
    const data=Buffer.alloc(h*(w*4+1));
    for(let y=0;y<h;y++)for(let x=0;x<w;x++){
        const color=pixel(x,y);
        if(color!==null)data.writeUInt32BE(color*256+255,y*(w*4+1)+x*4+1);
    }
    const file=path.join(root,name+'.png');
    fs.mkdirSync(path.dirname(file),{recursive:true});
    fs.writeFileSync(file,png(data,w,h))
}
function cloth(k,c,x,y,w,h,part){
    const a=Math.min(x,w-1-x),mid=Math.abs(x-w/2+.5);
    let col=print(k,c,x,y);
    if(k==='Breton'&&y<3)col=c;
    if(part==='leg'){
        if(y<3)return y===1?honey:tint(c,-36);
        if(a===0||y===h-1)return tint(c,-24);
        if(x<3&&y===7-x)return tint(c,22);
        if(k==='Cargo'&&y>9&&y<17&&x>0&&x<w-1)return tint(c,y===10?22:y===12?-30:-7);
        if(k==='Jeans'&&y===h-3)return 0x99805b;
    }else{
        if(part==='front'){
            if(y<5&&mid<4-y*.68)return k==='Hoodie'?tint(c,-30):0xe9decd;
            if(y<8&&Math.abs(mid-(4-y*.41))<1.1)return tint(c,knit(k)?-37:24);
            if(!knit(k)&&mid<1)return y%4===1?honey:tint(c,-33);
            if((k==='Trench'||k==='Parka')&&y>h*.64&&y<h*.76)return mid<2?honey:tint(c,-33);
            if(k==='Hoodie'){
                if((x===5||x===10)&&y>=4&&y<=11)return 0xe7d9bb;
                if(y>h*.62&&y<h*.89&&mid<5)return tint(c,y===Math.floor(h*.62)+1?20:9);
            }
            if(['Denim','Field','Plaid','Shirt'].includes(k)&&mid>=2&&mid<7&&y>6&&y<12){
                if(k!=='Shirt'||x>w/2)return y===7?tint(c,32):y===8?tint(c,-29):tint(col,-8)
            }
            if(['Blazer','Overcoat','Bomber'].includes(k)&&y===h-6&&mid>2&&mid<7)return tint(c,34)
        }
        if(part==='back'&&y===6)return tint(col,-12);
        if(y>=h-2)return k==='Breton'?0x225256:tint(c,-23);
        if(part==='sleeve'&&k==='Bomber'&&y===8)return honey;
    }
    return tint(col,(a===0?-16:a===1?7:0)+(y===0?10:0)+(R(x>>1,y>>1,27)-.5)*7)
}
function wear(id,k,c){
    const legs=pants(k);
    // Standard biped atlas, at twice the base resolution.
    bitmap('models/armor/'+id+'_layer_'+(legs?2:1),128,64,(x,y)=>{
        if(y<32)return null;
        if(legs){
            if(x<32){
                if(y<40)return x>=8&&x<24?c:null;
                return cloth(k,c,x%8,y-40,8,24,'leg')
            }
            if(x<80&&y>=40&&y<45)return y===42?(x>=46&&x<=49?honey:tint(c,-38)):c;
            return null
        }
        if(x<32||x>=112)return null;
        if(y<40){
            if((x>=40&&x<72)||(x>=88&&x<104))return tint(c,x>=40&&x<48?-14:5);
            return null
        }
        if(x>=80)return cloth(k,c,x%8,y-40,8,24,'sleeve');
        if(x>=40&&x<56)return cloth(k,c,x-40,y-40,16,24,'front');
        if(x>=64)return cloth(k,c,x-64,y-40,16,24,'back');
        return cloth(k,c,x%8,y-40,8,24,'side')
    });
    function shape(x,y){
        const d=Math.abs(x-15.5);
        if(legs){
            if(y<3||y>28||d>=9||(y>11&&d<1))return null;
            return cloth(k,c,(x-7)%9,y-3,9,26,'leg')
        }
        if(y<4||y>27||d>13||(y<7&&d>5+(y-4)*3)||(y<=5&&d<3))return null;
        if(d>8){
            if(y>=25||d>14-Math.floor((y-6)/8))return null;
            return cloth(k,c,x<16?x-3:x-24,y-6,5,19,'sleeve')
        }
        return cloth(k,c,x-8,y-4,16,24,'front')
    }
    bitmap('item/'+id,32,32,(x,y)=>{
        const col=shape(x,y);
        if(col!==null)return col;
        return [[0,1],[0,-1],[1,0],[-1,0]].some(([i,j])=>shape(x+i,y+j)!==null)?0x20272a:null
    })
}
function trousers(k,c,hem){
    bone(k);
    const shade=tint(c,-24),thread=k==='Jeans'?0xac8855:tint(c,24);
    b('Waistband',0,23.13,0,5.27,1.48,1.93,shade,'suiting',4);
    b('Seat',0,20.5,0,5.11,2.63,1.8,c,'suiting',4);
    b('Buckle',0,23.35,-1.07,1.12,.8,.23,honey,'metal',4);
    b('Placket',0,20.54,-1,.44,2.59,.23,shade,'rib',4);
    for(const s of [-1,1]){
        b('Clip',s*1.94,23.81,-.77,.57,1.02,.62,0x899597,'metal');
        b('Belt loop',s*1.09,23.11,-1.08,.33,1.53,.28,c,'rib');
        b('Leg',s*1.36,hem+.68,0,2.33,19.82-hem,1.78,c,'suiting',4);
        b('Cuff',s*1.36,hem,0,2.43,.68,1.94,shade,'rib');
        b('Pocket',s*1.5,20.68,-1,1.63,.24,.21,thread,'stitch');
        b('Seam',s*2.48,hem+.8,-.81,.12,19.66-hem,.18,thread,'stitch');
        if(k==='Cargo'){
            b('Cargo pocket',s*1.69,14.2,-1.13,2.16,3.98,.49,tint(c,-8),'suiting',4);
            b('Flap',s*1.69,17.29,-1.52,2.23,.9,.29,tint(c,14),'suiting',4);
            b('Snap',s*1.69,17.5,-1.77,.27,.25,.23,gunmetal,'metal')
        }
    }
}
module.exports=({garment,textile})=>{
    for(const [id,[kind,c,hem]] of Object.entries(cuts)){
        const armor=id.startsWith('armor_');
        if(pants(kind))trousers(kind,c,hem);else garment(0,0,kind,c,hem);
        if(!armor)wear(id,kind,c);
        finish('hung_'+id,{tall:true,standalone:true,tinted:armor,particle:'rtx_ink',
            shader:(mat,col,x,y,w,h,f,s,p)=>{
                const color=textile(mat,col,x,y,w,h,f,s,p);
                return mat==='suiting'&&w>=3&&h>4?print(kind,color,x,y):color
            }});
    }
}

