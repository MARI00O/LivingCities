// R38 | Keep vanilla orientable parents and existing texture paths.
const fs=require('node:fs'),path=require('node:path');
const {png}=require('../citizens/generate');
const {paint}=require('./patterns');
const {tint}=require('./materials');
const root=path.resolve(__dirname,'../../src/main/resources/assets/livingcities');
const dir=path.join(root,'textures/block');
const brass=0xbb9057,night=0x293740,green=0x295b58;
const sides=['front','side','top'];
for(const f of sides){
    const w=64,buf=Buffer.alloc(w*(w*4+1));
    for(let y=0;y<w;y++)for(let x=0;x<w;x++){
        const a=Math.min(x,63-x),v=(y-8)%16;
        let c=paint('stone',0xe3dbc7,x,y,w,w,'up',4,0);
        if(f==='top'){
            const q=Math.min(a-9,y-9,54-y);
            if(q===0)c=brass;
            if(q>0)c=q===1?night:tint(0x415156,x%4===0?-10:0);
            if(y===60||y===59)c=brass;
        }else if(y>=5){
            if(y>=58)c=night;
            else if(y>=56)c=brass;
            else if(y<7)c=0x1e2b30;
            else if(f==='front'){
                c=paint('flute',green,x,y,64,64,'north',14,0);
                if(a===4||a===5)c=brass;
                if(x>=11&&x<=52&&y>=16&&y<=43){
                    const d=Math.min(a-11,y-16,43-y);
                    c=d===0?night:d<=2?brass:d<=4?0x233640:0x182b32;
                    // Payment card and contactless waves.
                    if(x>=19&&x<=33&&y>=25&&y<=34)c=x===19||x===33||y===25||y===34?0x95d1bd:0x33675f;
                    if(x>=19&&x<=33&&y===28)c=0xb3ded0;
                    if(x>=21&&x<25&&y>=30&&y<33)c=0xe3bb74;
                    for(const r of [4,7,10]){
                        if(x>34&&Math.abs(Math.hypot(x-33,y-29.5)-r)<.66&&Math.abs(y-29.5)<r*.82)c=0x9bdac4;
                    }
                }
            }else{
                c=night;
                if(y>=8&&a>=3&&v<15){
                    c=paint('wood',0xae7750,x,y,64,64,'north',53,0);
                    if(a>=24&&v>=3&&v<=5)c=v===5?0x604230:brass;
                }
            }
        }
        buf.writeUInt32BE((c*256+255)>>>0,y*(w*4+1)+1+x*4)
    }
    fs.writeFileSync(path.join(dir,'shop_counter_'+f+'.png'),png(buf,w,w))
}
if(process.argv[2]){
    // The cash register remains the original R18 accessory.
    const dest=path.resolve(process.argv[2]);
    for(const name of ['shop_counter','cash_register']){
        const counter=name==='shop_counter';
        const src=counter?{textures:Object.fromEntries(sides.map(s=>[s,'livingcities:block/shop_counter_'+s])),elements:[{
            from:[0,0,0],to:[16,16,16],faces:Object.fromEntries(['north','east','south','west','up','down'].map(d=>[d,{texture:d==='north'?'#front':d==='up'||d==='down'?'#top':'#side',uv:[0,0,16,16]}]))}]}:
            JSON.parse(fs.readFileSync(path.join(root,'models/block/furniture/cash_register.json')));
        let n=0,id=()=>'ac470806-a7f3-484f-b4f9-'+String(++n).padStart(12,'0');
        const keys=Object.keys(src.textures).filter(t=>t!=='particle');
        const bb={meta:{format_version:'4.10',model_format:'free',box_uv:false},name,resolution:{width:16,height:16},outliner:[],elements:[],textures:[]};
        for(const [i,k] of keys.entries()){
            const file=src.textures[k].split(':')[1]+'.png';
            const im=fs.readFileSync(path.join(root,'textures',file));
            bb.textures.push({id:String(i),uuid:id(),name:path.basename(file),width:im.readUInt32BE(16),height:im.readUInt32BE(20),uv_width:16,uv_height:16,source:'data:image/png;base64,'+im.toString('base64'),visible:true,mode:'bitmap'})
        }
        for(const e of src.elements){
            let uuid=id(),faces={};
            for(const [d,f] of Object.entries(e.faces))faces[d]={uv:f.uv,texture:keys.indexOf(f.texture.slice(1)),rotation:f.rotation||0};
            const point=a=>[a[0]-8,a[1],a[2]-8];
            bb.elements.push({name,uuid,type:'cube',autouv:0,box_uv:false,faces,from:point(e.from),to:point(e.to),origin:[0,0,0]});
            bb.outliner.push(uuid)
        }
        fs.writeFileSync(path.join(dest,name+'.bbmodel'),JSON.stringify(bb))
    }
}

