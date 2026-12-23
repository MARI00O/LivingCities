// Separate grain and weave for these two fixtures. Other furniture retains its own textures.
const fs=require('node:fs'),path=require('node:path');
const {png}=require('../citizens/generate');
const {tint,R}=require('./materials');
const root=path.resolve(__dirname,'../../src/main/resources/assets/livingcities/textures/block/furniture');
const colors={
    fabric:{beige:0xc19670,gray:0x727c83,charcoal:0x394554,red:0xa44339,blue:0x375681,green:0x336956,yellow:0xd19c44,pink:0xc57976},
    wood:{oak:0xa87347,spruce:0x785337,birch:0xcfa777,dark_oak:0x553b30,cherry:0x9c5946,white:0xd6cfc0}
};
for(const [kind,swatches] of Object.entries(colors)){
    for(const [name,base] of Object.entries(swatches)){
        const side=32,data=Buffer.alloc(side*(side*4+1));
        for(let y=0;y<side;y++)for(let x=0;x<side;x++){
            const l=Math.min(x,side-1-x);
            let d=0;
            if(kind==='wood'){
                const line=x+Math.round(.86*Math.sin(y*.16+x*.51));
                d=11*(R(line,0)-.5)+6*(R(line,y>>3)-.5)+2*(R(x,y)-.5);
                if(x===0)d+=9;
                if(x===1)d-=7;
            }else{
                d=(R(x>>1,y>>2)-.5)*7 + (x+y)%3-1;
                if(l<3)d-=9-l;
                if(l===3)d+=4;
                if(y<3)d+=7-y;
                if(y===29)d-=9;
                if(y===28&&x%3)d+=6;
                if(y>=16&&y<=24&&l<6)d+=Math.floor(6*Math.cos(.82*y+l*.65));
                if(x%8===3&&name==='charcoal')d+=6;
            }
            data.writeUInt32BE((tint(base,d)*256+255)>>>0,y*(side*4+1)+x*4+1);
        }
        fs.writeFileSync(path.join(root,'at_'+kind+'_'+name+'.png'),png(data,side,side));
    }
}
