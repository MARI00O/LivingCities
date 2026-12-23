// R38 | Author in front view, with x growing to the customer's right.
// Carve solid intersections, clip tall parts at block boundaries and remap UVs.
const fs=require('node:fs'),path=require('node:path');
const {png}=require('../citizens/generate');
const {paint}=require('./patterns');
const root=path.resolve(__dirname,'../../src/main/resources/assets/livingcities');
const models=path.join(root,'models/block/furniture'),sheets=path.join(root,'textures/block/furniture');
const ns='livingcities:block/furniture/';
const display=JSON.parse(fs.readFileSync(path.join(models,'tool_wall_item.json'))).display;
const round=x=>Math.round(x*1000000)/1000000;
const names=['west','east','down','up','north','south'];
// Signed axes for image-space U and V, in Java block coordinates.
const map=[ [3,-2],[-3,-2],[1,-3],[1,3],[-1,-2],[1,-2] ];
const pieces=[];
let section='Frame';
function bone(name){section=name}
function box(name,x,y,z,w,h,d,c,mat='paint',px=2,p=0){
    const from=[8-x-w/2,y,8+z-d/2].map(round),to=[8-x+w/2,y+h,8+z+d/2].map(round);
    if(from.some((v,i)=>v<0||to[i]<v+.001||to[i]>[16,32,16][i]))throw Error(name+' '+from+' '+to);
    const src={name,section,from,to,c,mat,px,p,id:pieces.length,faces:{}};
    pieces.push({src,from,to});
}
const spans=(a,b,i)=>a.from[i]<b.to[i]&&b.from[i]<a.to[i];
function split(q,k,t){
    const hi=q.to.slice(),lo=q.from.slice();
    hi[k]=lo[k]=t;
    return [{...q,to:hi},{...q,from:lo}];
}
function carve(a,b){
    if(![0,1,2].every(i=>spans(a,b,i)))return [a];
    const out=[];
    const fraction=i=>(Math.min(a.to[i],b.to[i])-Math.max(a.from[i],b.from[i]))/(a.to[i]-a.from[i]);
    for(const k of [1,0,2].sort((x,y)=>fraction(x)-fraction(y))){
        if(b.from[k]>a.from[k]){
            const [low,high]=split(a,k,b.from[k]);out.push(low);a=high
        }
        if(b.to[k]<a.to[k]){
            const [low,high]=split(a,k,b.to[k]);out.push(high);a=low
        }
    }
    return out;
}
function visible(q,n,boxes){
    const k=n>>1,i=(k+1)%3,j=(k+2)%3;
    const join=n%2?'from':'to',z=q[n%2?'to':'from'][k];
    const cover=boxes.filter(b=>b[join][k]===z&&spans(q,b,i)&&spans(q,b,j));
    if(!cover.length)return true;
    function cuts(d){
        return [...new Set([q.from[d],q.to[d],...cover.flatMap(b=>[b.from[d],b.to[d]]).filter(v=>v>q.from[d]&&v<q.to[d])])].sort((a,b)=>a-b)
    }
    const xs=cuts(i),ys=cuts(j);
    for(let x=1;x<xs.length;x++)for(let y=1;y<ys.length;y++){
        if(!cover.some(b=>xs[x-1]>=b.from[i]&&xs[x]<=b.to[i]&&ys[y-1]>=b.from[j]&&ys[y]<=b.to[j]))return true;
    }
    return false;
}
function finish(key,options={}){
    const {tall=false,open=false,lit=false}=options;
    const name=key+(open?'_open':'');
    const volume=q=>q.to.reduce((v,t,k)=>v*(t-q.from[k]),1);
    const order=[...pieces].sort((a,b)=>volume(b)-volume(a)),boxes=[];
    // Trim inset details at the supporting body. Cutting in one pass preserves the original surface coordinates.
    for(const [idx,q] of order.entries()){
        let parts=[q];
        for(let j=0;j<idx&&parts.length;j++)parts=parts.flatMap(a=>carve(a,order[j]));
        for(const a of parts)boxes.push(...(a.from[1]<16&&a.to[1]>16?split(a,1,16):[a]));
    }
    const stem=options.stem||'at_'+name;
    const textures={sheet:ns+stem,particle:'#sheet',...options.slots};
    const shader=options.shader||paint;
    const tiles=new Map(),output=[];
    function tile(src,n){
        if(src.faces[n])return src.faces[n];
        const dim=d=>Math.max(1,Math.round((src.to[Math.abs(d)-1]-src.from[Math.abs(d)-1])*src.px));
        const [w,h]=map[n].map(dim),buf=Buffer.alloc(w*h*4);
        for(let y=0;y<h;y++)for(let x=0;x<w;x++){
            const col=shader(src.mat,src.c,x,y,w,h,names[n],src.id*7+[2,3,5,4,0,1][n]+7,src.p);
            if(!Number.isInteger(col)||col<0||col>0xffffff)throw Error(src.name);
            buf.writeUInt32BE((col*256+255)>>>0,(y*w+x)*4)
        }
        const token=w+'x'+h+':'+buf.toString('base64');
        if(!tiles.has(token))tiles.set(token,{w,h,buf});
        return src.faces[n]=tiles.get(token)
    }
    for(const q of boxes){
        const src=q.src,faces={};
        for(let n=0;n<6;n++){
            if(options.hide?.(q,n)||!visible(q,n,boxes))continue;
            const custom=options.slot?.(src,n);
            if(custom){
                faces[names[n]]=custom;
                continue;
            }
            const variant=['woodSlot','fabricSlot'].includes(src.mat);
            const t=variant?null:tile(src,n);
            const ratio=(d,end)=>{
                const k=Math.abs(d)-1;
                const f=(q[end===(d>0)?'to':'from'][k]-src.from[k])/(src.to[k]-src.from[k]);
                return d>0?f:1-f;
            };
            const [u,v]=map[n];
            const uv=[ratio(u,false),ratio(v,false),ratio(u,true),ratio(v,true)];
            if(variant){
                const slot=src.mat.replace('Slot','');
                textures[slot]=ns+'at_'+(slot==='wood'?'wood_oak':'fabric_beige');
                faces[names[n]]={texture:'#'+slot,uv:uv.map((f,i)=>round(f*16))};
            }else{
                const face={texture:'#sheet',uv};
                if(lit&&src.mat==='sign'&&n===4)face.neoforge_data={block_light:15,sky_light:15};
                if(options.glow?.(src,n))face.neoforge_data={block_light:15,sky_light:15,ambient_occlusion:false};
                faces[names[n]]=face;
                (t.refs??=[]).push(face);
            }
        }
        if(Object.keys(faces).length)output.push({from:q.from,to:q.to,faces,label:src.name,section:src.section});
    }
    const sorted=[...tiles.values()].sort((a,b)=>b.h-a.h||b.w-a.w);
    let side=64;
    for(;;side*=2){
        if(side>512)throw Error(name+' sheet overflow');
        let x=0,y=0,max=0;
        for(const t of sorted){
            if(x+t.w+2>side){x=0;y+=max;max=0}
            t.x=x+1;t.y=y+1;x+=t.w+2;max=Math.max(max,t.h+2)
        }
        if(y+max<=side&&sorted.every(t=>t.w+2<=side))break
    }
    const data=Buffer.alloc((side*4+1)*side);
    for(const t of sorted){
        for(const f of t.refs)f.uv=f.uv.map((v,i)=>round(16*((i%2?t.y:t.x)+v*(i%2?t.h:t.w))/side));
        for(let y=-1;y<=t.h;y++)for(let x=-1;x<=t.w;x++){
            const src=4*(Math.min(t.h-1,Math.max(0,y))*t.w+Math.min(t.w-1,Math.max(0,x)));
            data.writeUInt32BE(t.buf.readUInt32BE(src),(t.y+y)*(side*4+1)+1+4*(t.x+x));
        }
    }
    fs.writeFileSync(path.join(sheets,stem+'.png'),png(data,side,side));
    // A solid particle sprite keeps break particles away from atlas gutters.
    const particle=options.particle||'rtx_cedar';
    textures.particle=options.particleRef||ns+particle;
    function emit(file,level){
        const elements=output.filter(q=>level==null||(q.from[1]>=16?1:0)===level).map(({from,to,faces})=>{
            const local=a=>level===1?[a[0],round(a[1]-16),a[2]]:a;
            return {from:local(from),to:local(to),faces}
        });
        if(!elements.length||elements.some(e=>e.from[1]<0||e.to[1]>(tall&&level==null?32:16)))throw Error(file);
        const model={parent:'minecraft:block/block',render_type:'minecraft:cutout',textures,elements};
        if(options.tinted)for(const e of elements)for(const face of Object.values(e.faces))face.tintindex=0;
        if(tall&&level==null&&!options.standalone)model.display=display;
        fs.writeFileSync(path.join(options.street?path.dirname(models):models,file+'.json'),JSON.stringify(model,null,1)+'\n');
    }
    if(options.standalone)emit(key,null);
    else if(tall){
        for(const [i,suffix] of ['_lower','_upper'].entries())emit(key+suffix+(open?'_open':''),i);
        if(options.item!==false&&(!open||key!=='fitting_booth'))emit(options.item||key+'_item',null)
    }else emit(key,null);
    if(process.argv[2])editor(name,output,textures,side,options.editions);
    console.log(name,output.length,'parts',side+'px');
    pieces.length=0;section='Frame';
}
function editor(name,output,textures,side,editions){
    const dir=path.resolve(process.argv[2]);fs.mkdirSync(dir,{recursive:true});
    const options=editions?Object.keys(editions):name==='mannequin'?['beige','gray','charcoal','red','blue','green','yellow','pink']:
        name==='dressing_mirror'?['oak','spruce','birch','dark_oak','cherry','white']:[''];
    for(const variant of options){
        let number=0;
        const id=()=>'ac470806-a7f3-484f-b4f9-'+String(++number).padStart(12,'0');
        const title=name+(variant?'_'+variant:'');
        const keys=Object.keys(textures).filter(k=>k!=='particle');
        const doc={meta:{format_version:'4.10',model_format:'free',box_uv:false},name:title,resolution:{width:side,height:side},outliner:[],elements:[],textures:[]};
        for(const [i,k] of keys.entries()){
            const custom=editions?.[variant]?.[k];
            const ref=custom||((k==='wood'||k==='fabric')?ns+'at_'+k+'_'+variant:textures[k]);
            const file=path.basename(ref)+'.png';
            const image=fs.readFileSync(path.join(root,'textures',ref.split(':')[1]+'.png'));
            const width=image.readUInt32BE(16),height=image.readUInt32BE(20);
            doc.textures.push({id:String(i),uuid:id(),name:file,width,height,uv_width:side,uv_height:side,source:'data:image/png;base64,'+image.toString('base64'),visible:true,mode:'bitmap'})
        }
        for(const e of output){
            let group=doc.outliner.find(v=>v.name===e.section);
            if(!group){group={name:e.section,uuid:id(),children:[],origin:[0,0,0]};doc.outliner.push(group)}
            const faces={};
            for(const k of names){
                const f=e.faces[k];
                faces[k]=f?{uv:f.uv.map(v=>v*side/16),texture:keys.indexOf(f.texture.substring(1))}:{uv:[0,0,0,0],texture:null};
            }
            const point=a=>[round(a[0]-8),a[1],round(a[2]-8)];
            const uuid=id();group.children.push(uuid);
            doc.elements.push({name:e.label,uuid,from:point(e.from),to:point(e.to),origin:[0,0,0],type:'cube',autouv:0,box_uv:false,faces})
        }
        fs.writeFileSync(path.join(dir,title+'.bbmodel'),JSON.stringify(doc))
    }
}
module.exports={bone,box,finish};



