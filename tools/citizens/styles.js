// R36. Components share a 32-unit adult player rig. Authored from the front looking south.
const sample = require('./shapes');
const lev=sample(false),mira=sample(true);
function part(){
    const boxes=[];
    function add(joint,name,cloth,x,y,z,w,h,d,density=2,lod=false){
        const size=[w,h,d],map=size.map(n=>Math.max(1,Math.round(n*density)));
        const box={joint,name,cloth,from:[x,y,z],size,map,lod};
        boxes.push(box);
        return box;
    }
    function copy(model,filter){
        for(const b of model.boxes)if(filter(b))boxes.push(structuredClone(b));
    }
    function pair(fn){for(const i of [-1,1])fn(i,(x,w)=>i>0?x:-x-w,i>0?'left':'right')}
    const head=(...a)=>add('head',...a),body=(...a)=>add('body',...a);
    function surface(name,cloth,y,z,h){
        const b=head(name,cloth,-4,y,z,8,h,.018);
        b.surface=true;
    }
    return {boxes,add,pair,copy,head,body,surface};
}
function faces(emit){
    for(let i=0;i<6;i++){
        const {boxes,head,pair}=part();
        head('Portrait','face'+i,-4,0,-4,8,8,8);
        pair((s,x)=>head('Ear','dermis',x(3.91,.54),5.03,-2.14,.54,1.9,1.89));
        emit('face'+i,boxes,10);
    }
    for(let slim=0;slim<2;slim++){
        const {boxes,copy}=part();
        copy(slim?mira:lev,b=>b.name==='Fingers');
        for(const b of boxes)b.cloth='dermis';
        emit('hands'+slim,boxes,10);
    }
    for(let i=0;i<10;i++){
        for(const [key,n,y,z,h] of [['eye',8,4.5,-4.032,2.5],['brow',12,3.5,-4.061,1.5],['mouth',10,6.5,-4.084,1.5]]){
            const {boxes,surface}=part();
            surface(key,key+i,y,z,h);
            emit(key+i,boxes,n);
        }
        const {boxes,head,pair}=part();
        if([0,2,4,7,9].includes(i)){
            const len=i===9?1.89:i===4?.94:.52;
            head('Chin','strand',-2.51,7.61,-4.16,5.02,len,2.48);
            if(i===9)head('Taper','strand',-1.6,8.94,-4.32,3.2,1.31,1.96);
            pair((s,x)=>{
                head('Jaw','strand',x(2.35,1.67),7.04,-4.18,1.67,i===0?.99:1.47,2.21);
                head('Whiskers','strand',x(3.49,.62),5.96,-4.12,.62,1.84,3.15);
            });
        }
        if([1,2,3,5,7,8,9].includes(i)){
            const length=[1,1.78,1.65,1.13,1,2.32,1,1.32,2.05,2.29][i];
            pair((s,x)=>{
                head('Moustache','strand',x(.05,length),6.93,-4.32,length,.27,.42);
                if([1,5,8,9].includes(i))head('Tip','strand',x(length-.24,.49),i===8?6.67:7.01,-4.41,.49,.79,.53);
            });
        }
        if([3,6,8].includes(i))head('Goatee','strand',-.95,7.68,-4.23,1.9,i===6?1.22:.73,1.13);
        emit('beard'+(i+1),boxes,12);
    }
}
function hair(emit){
    for(let id=1;id<=22;id++){
        const {boxes,head,body,pair,copy}=part();
        const lock=(x,y,z,w,h,d,name='Lock')=>head(name,'strand',x,y,z,w,h,d);
        const drape=(x,y,z,w,h,d)=>body('Cascade','strand',x,y,z,w,h,d);
        if(id===1||id===5){
            copy(id===1?lev:mira,b=>['crown','hair','bang'].includes(b.cloth));
            for(const b of boxes)b.cloth=b.cloth==='bang'?'fringe':'strand';
        }else{
            const short=[2,3,4,9,10,12,13,14,15,16,21].includes(id);
            const fringe=(xs,start=-3.7,span=7.4)=>{
                const pitch=span/xs.length;
                xs.forEach((h,i)=>{
                    if(h===0)return;
                    const y=.08+(i%3)*.17;
                    head('Fringe','fringe',start+i*pitch,y,-4.5-((i*3+id)%5)*.084,pitch+.16,h-y+.021*i,1.33);
                });
            };
            const recede=id===13;
            if(!recede){
                lock(-4.2,-.44,-4.14,8.4,.94,8.32,'Crown');
                lock(-4.09,.29,-4.28,8.18,.81,1.08,'Roots');
                pair((s,x)=>lock(x(3.43,.74),.43,-4.21,.74,2.38,1.08,'Roots'));
            }
            lock(-4.14,recede?1.51:.28,3.57,8.28,recede?4.7:short?5.83:7.81,.94,'Nape');
            pair((s,x)=>{
                const front=recede?-1.82:-3.86;
                lock(x(3.82,.58),recede?2.36:.16,front,.58,recede?3.29:4.83,4.03-front,'Temple');
                lock(x(3.91,.53),3.22,.27,.53,short?2.93:4.95,3.92,'Behind ear');
                if(!recede)lock(x(3.55,.86),2.68,-4.24,.86,short?2.96:5.41,1.6,'Side lock');
            });
            switch(id){
            case 2: // tapered crew cut
                fringe([2.6,1.97,1.96,2.14,1.65,2.82]);
                lock(-3.87,-.84,-3.84,7.73,.63,6.75);
                for(let i=0;i<3;i++)lock(-2.95+i*2.15,-1.03-i*.04,-3.59+i*.13,1.98,.65,2.23);
                break;
            case 3: // deep side part
                fringe([3.68,3.44,2.79,2.46,1.67,1.03,2.26,3.7]);
                lock(-3.67,-1.11,-4.03,5.2,.92,6.46);
                lock(-3.29,-1.53,-3.74,3.63,.66,3.44);
                lock(2.24,-.72,-3.69,1.78,1.03,5.28);
                break;
            case 4: case 11: case 16: // curls, halo and short coils
                for(let a=0;a<3;a++)for(let b=0;b<3;b++){
                    const y=-.85-((a*2+b)%4)*.26-(id===11?.69:0);
                    lock(-4.33+a*2.82+b*.039,y,-4.23+b*2.75+a*.039,2.98,.53-y+.014*(a+3*b),2.99,'Coil');
                }
                fringe(id===16?[2,3,1.84,2.59,2.09,2.8]:[3.98,3.29,4.43,3.14,3.86,3.69]);
                pair((s,x)=>{
                    for(let k=0;k<3;k++){
                        let w=(id===11?1.65:id===4?1.06:.68)+k*.07;
                        lock(x(4.06,w),.3+k*.64,-3.85+k*2.53,w,3.18,2.72);
                        if(id===11)lock(x(3.89,w+.06),3.29+k*.26,-2.83+k*2.87,w+.06,3.93,2.61);
                    }
                });break;
            case 6: case 17: // blunt bob and asymmetric lob
                fringe(id===6?[4.22,4.01,4.12,3.83,4.08,4.15]:[4.84,4.2,3.48,2.35,1.29,1.91,2.87,4.34]);
                pair((s,x)=>{
                    const len=id===6?7.2:s<0?8.23:5.4;
                    lock(x(3.83,1.01),.81,-3.13,1.01,len,7.03);
                    lock(x(3.16,1.49),3.83,-4.51,1.49,len-2.16,1.94);
                    lock(x(3.65,1.33),2.62,2.71,1.33,len-1.22,1.81);
                });break;
            case 7: case 18: // tied high, braided
                fringe(id===7?[4.81,3.32,2.2,1.1,2.07,3.21,4.28]:[3.33,2.84,2.41,2.2,2.99,3.6]);
                if(id===7){
                    lock(-1.73,-1.18,2.49,3.46,2.78,2.66);
                    head('Elastic','ribbon',-1.52,-.65,4.21,3.04,1.9,1.81);
                    lock(-1.92,-.12,5.27,3.84,4.77,2.02);
                    lock(-1.57,3.96,5.02,3.14,3.56,2.05);
                    lock(-1.16,7.12,4.84,2.32,1.69,1.89);
                }else pair((s,x)=>{
                    lock(x(3.32,1.55),4.56,-3.67,1.55,3.74,2.26);
                    for(let a=0;a<4;a++)drape(x(2.72-(a%2)*.49,1.7),7.77+a*1.52,-4.01-.18*(a%2),1.7,1.84,1.63);
                    body('Ribbon','ribbon',x(2.33,1.52),13.97,-4.04,1.52,.83,1.57);
                    drape(x(2.49,1.11),14.71,-3.87,1.11,1.23,1.37);
                });break;
            case 8: case 19: // topknot, two buns
                fringe(id===8?[4.88,2.97,2,1.33,1.6,2.88,4.7]:[3.84,3.98,3.91,4.86,3.72,4]);
                for(const s of (id===8?[0]:[-1,1])){
                    const x=s*3.48;
                    head('Ribbon','ribbon',x-1.48,-1.19,.25,2.96,1.03,2.95);
                    lock(x-1.84,-3.06,0,3.68,2.29,3.54);
                    lock(x-1.25,-3.58,.73,2.5,.92,2.15);
                }break;
            case 9: // curtain cut
                fringe([4.78,4.43,4,2.86,1.42,2.52,4.04,4.6,5]);
                pair((s,x)=>{lock(x(.36,3.59),-1.03,-3.93,3.59,.98,6.63);lock(x(4.02,.91),1.32,-3.31,.91,2.84,2.12)});
                break;
            case 10: // brushed up quiff
                fringe([2.65,2,1.33,1.04,1.22,2.23,3.18]);
                for(let i=0;i<5;i++){
                    let y=-1.05-.49*(2-Math.abs(2-i));
                    lock(-3.51+1.41*i,y,-4.33+i*.1,1.55,.23-y+i*.021,4.72);
                }break;
            case 12: // soft shag
                fringe([5.08,3.45,3.87,5.32,4.01,1.79,3.42,4.62]);
                pair((s,x)=>{
                    lock(x(3.86,1.06),1.68,-2.86,1.06,3.04,2.61);
                    lock(x(3.44,1.24),3.08,.41,1.24,4.21,3.41);
                    lock(x(.62,2.91),4.86,3.91,2.91,2.67,1.13);
                });
                lock(-2.04,-1.29,-2.51,3.2,1.05,3.62);break;
            case 13:
                pair((s,x)=>lock(x(3.44,.75),1.6,-1.32,.75,1.64,4.69));break;
            case 14: case 21: // side sweep and textured crop
                fringe(id===14?[4.41,3.52,2.26,1.48,3.45,4.31,5.08]:[3.49,4.23,3.74,3.29,3.98,3.21,3.12]);
                for(let k=0;k<4;k++)lock(-3.43+1.76*k,-.73-(k%2)*.31,-3.91+k*.17,1.86,.97+(k%2)*.3,4.45);
                break;
            case 15: // flat top
                fringe([2.4,1.44,1.44,1.44,1.44,2.4]);
                lock(-3.83,-1.58,-3.97,7.66,1.28,7.78);break;
            case 20: case 22: // long centre part and waves
                fringe(id===20?[4.68,3.83,2.53,1.56,1.43,2.48,3.52,4.67]:[4.13,3.98,3.97,3.26,4.31,3.89]);
                drape(-4.12,7.88,2.22,8.24,8.72,2.47);
                for(let i=0;i<5;i++){
                    let end=(id===20?17.1:15.42)+(2-Math.abs(i-2))*.93;
                    drape(-4.14+i*1.66,8.13+i*.027,3.85+i*.061,1.75,end-8.13-i*.027,1.52);
                }
                pair((s,x)=>{
                    lock(x(3.18,1.57),3.56,-4.4,1.57,4.51,2.67);
                    const w=id===20?1.55:2.09;
                    drape(x(2.57,w),7.91,-4.18,w,6.64,1.94);
                    drape(x(id===20?2.67:2.02,1.43),11.98,-4.44,1.43,id===20?4.99:3.64,1.57);
                });break;
            }
        }
        emit('hair'+id,boxes,12);
    }
}
module.exports={part,faces,hair,lev,mira};

