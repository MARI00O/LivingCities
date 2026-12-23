// Standalone editor exports. Repack the same painted UV islands onto a compact sheet per sample.
const fs=require('fs'), path=require('path');
const {png,save,assets,rects,blockbench,out}=require('./generate');
const palette=require('./palette');
const samples=require('./samples.json');
function collection(){
    const atlas=JSON.parse(fs.readFileSync(path.join(assets,'citizen_models/wardrobe.json'),'utf8'));
    return samples.map(({pieces,skirt},i)=>{
        const boxes=[],joints=structuredClone(atlas.joints);
        if(skirt)joints.left_leg[1]=joints.right_leg[1]=22.1;
        for(const {key,dye} of pieces){
            const tint=palette(key,dye);
            for(const [seed,block] of atlas.parts[key].entries()){
                const {swatches,...b}=block;
                boxes.push({...b,tint,seed});
            }
        }
        let side=128;
        for(;;){
            let x=0,y=0,r=0;
            for(const b of [...boxes].sort((a,b)=>b.map[1]+b.map[2]-a.map[1]-a.map[2])){
                const [w,h,d]=b.map;
                if(x+2*(w+d)>side){x=0;y+=r+1;r=0}
                b.uv=[x,y];x+=2*(w+d)+1;r=Math.max(r,h+d);
            }
            if(y+r<=side)break;
            side*=2;
        }
        const pixels=Buffer.alloc((4*side+1)*side);
        for(const b of boxes){
            for(const dir of b.faces){
                const [u,v,w,h]=rects(...b.uv,b.map)[dir];
                for(let y=0;y<h;y++)for(let x=0;x<w;x++){
                    const rgb=b.tint(b,dir,x,y,w,h,b.seed);
                    if(rgb!==-1)pixels.writeUInt32BE((rgb*256+255)>>>0,(y+v)*(4*side+1)+(x+u)*4+1);
                }
            }
            delete b.seed;delete b.tint;
        }
        const name='pair_'+String(Math.floor(i/2)+1).padStart(2,'0')+(i%2?'_b':'_a');
        const src='data:image/png;base64,'+png(pixels,side,side).toString('base64');
        const age=Math.floor(+pieces[0].key.slice(4)/2);
        const model={name,side,joints,boxes,src,age};
        save(path.join(out,name+'.bbmodel'),JSON.stringify(blockbench(model,src)));
        return model;
    });
}
module.exports=collection;

