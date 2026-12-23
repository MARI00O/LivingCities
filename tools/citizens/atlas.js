// Identical islands, including matching sleeves and cuffs, occupy a single region on the shared sheet.
const {prepare,rects,png,assets,save}=require('./generate');
const {faces,hair,lev}=require('./styles');
const {tops,bottoms,shoes,extras}=require('./tailor');
const palette=require('./palette');
const path=require('path');
function build(){
    const parts={},tiles=new Map();
    function emit(name,boxes,count){
        if(parts[name])throw Error(name);
        let shape=prepare({boxes});
        parts[name]=shape.boxes;
        for(const box of shape.boxes)box.swatches=[];
        for(let i=0;i<count;i++){
            const dye=palette(name,i);
            for(const [seed,b] of shape.boxes.entries()){
                const [dx,dy,dz]=b.map,W=2*(dx+dz),H=dy+dz;
                const pixels=Buffer.alloc(W*H*4);
                for(const [dir,[u,v,w,h]] of Object.entries(rects(0,0,b.map))){
                    if(!b.faces.includes(dir))continue;
                    for(let y=0;y<h;y++)for(let x=0;x<w;x++){
                        const rgb=dye(b,dir,x,y,w,h,seed);
                        if(rgb===-1)continue;
                        if(!Number.isInteger(rgb)||rgb<0||rgb>16777215)throw Error([name,b.cloth,x,y,rgb]);
                        pixels.writeUInt32BE((rgb*256+255)>>>0,4*((v+y)*W+u+x));
                    }
                }
                const hash=W+'x'+H+':'+pixels.toString('base64');
                if(!tiles.has(hash))tiles.set(hash,{W,H,pixels,uv:[]});
                b.swatches.push(tiles.get(hash).uv);
            }
        }
        for(const b of shape.boxes){
            delete b.uv;
            if(/^(Tassel|Pouch lip|Quilting|Quilt|Hip pocket|Rivet|Snap placket|Cord|Strap keeper|Ear cup inset|Welt|Lower pocket|Pocket|Flap|Coil tip|Reflector|Eyelet|Loop|Drawstring|Cheek|Shoulder|Loose fold|Blade|Pleat|Pencil|Bow knot|Clip|Hinge|Chest pocket flap|Brass slider|Vertical seam|Buckle|Tongue|Epaulette|Toe seam|Point|Antenna|Belt pouch|Medallion|Fringe tip)$/.test(b.name))b.lod=true;
        }
    }
    for(const category of [faces,hair,tops,bottoms,shoes,extras])category(emit);
    const sorted=[...tiles.values()].sort((a,b)=>b.H-a.H||b.W-a.W);
    const width=2048;
    let u=0,v=0,row=0;
    for(const tile of sorted){
        if(u+tile.W>width){v+=row+1;row=u=0}
        tile.uv.push(u,v);u+=tile.W+1;row=Math.max(row,tile.H);
    }
    const height=Math.ceil((v+row)/64)*64;
    if(height>4096)throw Error('Sheet height '+height);
    const sheet=Buffer.alloc((width*4+1)*height);
    for(const {pixels,W,H,uv:[x,y]} of sorted)for(let k=0;k<H;k++)
        pixels.copy(sheet,(y+k)*(width*4+1)+x*4+1,k*W*4,(k+1)*W*4);
    save(path.join(assets,'textures/entity/citizen/wardrobe.png'),png(sheet,width,height));
    save(path.join(assets,'citizen_models/wardrobe.json'),JSON.stringify({joints:lev.joints,width,height,parts})+'\n');
    console.log(Object.keys(parts).length,'parts,',sorted.length,'unique islands',width,height);
}
module.exports={build};
if(require.main===module)build();

