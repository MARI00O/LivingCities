// Run with Node.js. No package installation or external art is needed.
const fs=require('fs'), path=require('path'), zlib=require('zlib'), design=require('./shapes');
const assets=path.resolve(__dirname,'../../src/main/resources/assets/livingcities');
const out=path.resolve(process.argv[2]||'out/citizens');
const side=256, directions=['west','east','down','up','north','south'];
function save(file,content){
    fs.mkdirSync(path.dirname(file),{recursive:true});
    fs.writeFileSync(file,content);
}
function png(pix,width=side,height=side){
    const number=n=>{const b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b};
    function chunk(tag,data){
        const body=Buffer.concat([Buffer.from(tag),data]); let crc=-1;
        for(let x of body){
            crc^=x;
            for(let k=0;k<8;k++)crc=(crc>>>1)^(crc&1?0xedb88320:0);
        }
        return Buffer.concat([number(data.length),body,number(~crc)]);
    }
    const header=Buffer.concat([number(width),number(height),Buffer.from([8,6,0,0,0])]);
    return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',header),chunk('IDAT',zlib.deflateSync(pix)),chunk('IEND',Buffer.alloc(0))]);
}
function rects(u,v,[w,h,d]){
    return {down:[u+d,v,w,d],up:[u+d+w,v,w,d],north:[u+d,v+d,w,h],south:[u+2*d+w,v+d,w,h],
            west:[u,v+d,d,h],east:[u+d+w,v+d,d,h]};
}
function prepare(shape){
    const list=shape.boxes;
    let u=0,v=0,row=0;
    for(const b of [...list].sort((a,b)=>b.map[1]+b.map[2]-a.map[1]-a.map[2])){
        const [w,h,d]=b.map;
        if(u+(w+d)*2>side){v+=row+1;row=u=0}
        b.uv=[u,v];u+=2*(w+d)+1;row=Math.max(row,h+d);
        if(v+row>side)throw Error('Overflow');
        b.end=b.from.map((x,i)=>+(x+b.size[i]).toFixed(4));
    }
    // Only occlusion within the same joint is permanent. Split at every edge to detect partial coverage.
    for(const b of list){
        b.faces=directions.filter((dir,n)=>{
            if(b.surface && dir!=="north")return false;
            const k=n>>1,i=(k+1)%3,j=(k+2)%3, z=(n%2?b.end[k]+.0001:b.from[k]-.0001);
            const cover=list.filter(c=>c.joint===b.joint && c.from[k]<z && c.end[k]>z &&
                c.end[i]>b.from[i]&&c.from[i]<b.end[i]&&c.end[j]>b.from[j]&&c.from[j]<b.end[j]);
            function cuts(a){return [b.from[a],b.end[a],...cover.flatMap(c=>[c.from[a],c.end[a]]).filter(x=>x>b.from[a]&&x<b.end[a])].sort((x,y)=>x-y)}
            const xs=cuts(i),ys=cuts(j);
            for(let l=1;l<xs.length;l++)for(let m=1;m<ys.length;m++){
                const x=(xs[l-1]+xs[l])/2,y=(ys[m-1]+ys[m])/2;
                if(xs[l]-xs[l-1]>.0001 && ys[m]-ys[m-1]>.0001 && !cover.some(c=>x>=c.from[i]&&x<=c.end[i]&&y>=c.from[j]&&y<=c.end[j]))return true;
            }
            return false;
        });
    }
    shape.boxes=list.filter(b=>b.faces.length);
    for(const a of shape.boxes)for(const b of shape.boxes.slice(shape.boxes.indexOf(a)+1)){
        if(a.joint!==b.joint || a.surface || b.surface)continue;
        for(let n=0;n<6;n++){
            let k=n>>1,t=n%2?'end':'from',dir=directions[n],i=(k+1)%3,j=(k+2)%3;
            if(a[t][k]===b[t][k]&&a.faces.includes(dir)&&b.faces.includes(dir)&&[i,j].every(r=>a.from[r]<b.end[r]-.001&&b.from[r]<a.end[r]-.001))
                console.log('Check',a.name,b.name,dir,a.from,b.from);
        }
    }
    return shape;
}
function blockbench(model,source,side=model.side){
    const {name,joints,boxes}=model;
    let count=0; const id=()=>'ec8d03b4-7e53-4092-a372-'+String((name==='mira'?2000:1000)+count++).padStart(12,'0');
    const groups=Object.entries(joints).map(([name,[x,y,z]])=>({name,origin:[-x,32-y,z],uuid:id(),children:[]}));
    const elements=boxes.map(b=>{
        let uuid=id(),group=groups.find(g=>g.name===b.joint);group.children.push(uuid);
        const [x,y,z]=b.from,[a,c,e]=b.end,faces={};
        const flip={north:'north',south:'south',west:'east',east:'west',down:'up',up:'down'};
        for(const [key,[u,v,w,h]] of Object.entries(rects(...b.uv,b.map))){
            const uv=key==='down'?[u+w,v+h,u,v]:key==='up'?[u+w,v,u,v+h]:[u,v,u+w,v+h];
            faces[flip[key]]={uv,texture:b.faces.includes(key)?0:null};
        }
        return {uuid,name:b.name,origin:group.origin,from:[-a,32-c,z],to:[-x,32-y,e],type:'cube',autouv:0,box_uv:false,faces};
    });
    const resolution={width:side,height:side};
    return {meta:{format_version:'4.10',model_format:'free',box_uv:false},name,resolution,elements,outliner:groups,
        textures:[{uuid:id(),id:'0',name:name+'.png',source,...resolution,uv_width:side,uv_height:side,visible:true,mode:'bitmap'}]};
}
function create(name){
    const mira=name==='mira',paint=require('./weave')(mira);
    const shape=prepare(design(mira));
    const pixels=Buffer.alloc((side*4+1)*side);
    for(const [seed,b] of shape.boxes.entries())for(const [dir,[u,v,w,h]] of Object.entries(rects(...b.uv,b.map))){
        for(let y=0;y<h;y++)for(let x=0;x<w;x++){
            const rgb=paint(b,dir,x,y,w,h,seed);
            if(!Number.isInteger(rgb)||rgb<0||rgb>16777215)throw Error([b.cloth,dir,x,y,rgb]);
            pixels.writeUInt32BE((rgb*256+255)>>>0,(v+y)*(side*4+1)+1+(u+x)*4);
        }
    }
    const image=png(pixels),src='data:image/png;base64,'+image.toString('base64');
    const model={name,side,...shape};
    console.log(name,shape.boxes.length,'boxes',shape.boxes.reduce((s,b)=>s+b.faces.length,0),'quads');
    save(path.join(assets,'textures/entity/citizen/study',name+'.png'),image);
    save(path.join(assets,'citizen_models',name+'.json'),JSON.stringify(model)+'\n');
    save(path.join(out,name+'.bbmodel'),JSON.stringify(blockbench(model,src)));
    return {...model,src};
}
module.exports={png,rects,prepare,save,blockbench,assets,out};
if(require.main===module){
    const models=['lev','mira'].map(create);
    require('./atlas').build();
    models.push(...require('./collection')());
    save(path.join(out,'Viewer.html'),fs.readFileSync(path.join(__dirname,'gallery.html'),'utf8').replace('/*DATA*/',()=>JSON.stringify(models)));
}
