// From project root: node tools/streets/generate.js [out/streets]
const {box:b,bone,finish}=require('../atelier/geometry');
const {tint}=require('../atelier/materials');
const {shader,lenses}=require('./surfaces');
const iron=0x323d42, edge=0x515e61, dark=0x1d272d, alloy=0x939fa1, bronze=0xb49158;
function street(k,options={}){
    finish(k,{street:true,stem:'st39_'+k,shader,particleRef:'livingcities:block/'+k,...options})
}
function drum(name,y,w,h,c,mat='cast',px=3){
    const a=w*.69;
    b(name,0,y,0,w,h,a,c,mat,px);
    for(const s of [-1,1])b(name,0,y,s*(a+w)/4,a,h,(w-a)/2,c,mat,px)
}
// Both seats have a load plane at y=8. Keep the park version flush for long runs.
for(const city of [false,true]){
    const wood=city?0x9b6240:0xb07c4d,frame=city?iron:0x364b48;
    const width=city?14.1:16, count=city?5:4;
    for(const s of [-1,1]){
        const x=s*5.96;
        bone(s<0?'Left trestle':'Right trestle');
        if(city)b('Runner',x,0,-.12,1.8,.56,10.86,frame,'cast',3);
        for(const z of [-3.88,3.54]){
            b('Shoe',x,city?.56:0,z,1.65,city?.49:.65,2.02,edge,'cast');
            b('Leg',x,city?1.05:.65,z,city?1.09:1.42,city?4.7:5.1,1.32,frame,'cast',3);
            b('Cap bolt',x,.26+(city?.56:0),z+Math.sign(z)*1.045,.4,.27,.12,alloy,'metal');
            b('Shoulder',x,5.25,z,1.35,.5,1.81,edge,'cast');
        }
        b('Seat bearer',x,5.75,-.26,1.43,1,10.94,frame,'cast',3);
        b('Upright',x,6.75,4.52,1.07,5.31,1.17,frame,'cast');
        b('Upright head',x,12.06,5.11,1.07,3.31,1.04,frame,'cast');
        if(city){
            b('Arm bracket',s*6.79,5.98,-3.45,1.57,.62,1.42,frame,'cast');
            b('Arm return',s*7.48,6.55,-3.45,.84,4.18,1,frame,'cast');
            b('Arm rail',s*7.48,10.73,.27,.84,.68,8.52,frame,'cast');
            b('Arm pad',s*7.48,11.41,.03,1.04,.46,7.63,tint(wood,-11),'timber',4);
            b('Rear gusset',s*6.82,10.68,4.25,1.6,.79,1.14,frame,'cast');
            b('Joint pin',s*7.95,9.97,-3.45,.1,.33,.32,alloy,'metal')
        }else b('Stretcher',x,2.52,-.17,.94,.67,6.4,frame,'cast');
    }
    bone('Seat and back');
    b('Tie',0,city?3.29:4.29,3.55,11.5,.84,.81,frame,'cast');
    for(let i=0;i<count;i++){
        const step=9.76/count,z=-6+(i+.5)*step;
        b('Seat slat',0,6.75,z,width,1.25,step-.22,tint(wood,[0,-6,6,-3,3][i]),'timber',4,i);
    }
    for(let i=0;i<count-1;i++){
        const step=city?1.8:2.41,y=8.6+i*step,z=3.45+(i>1?.66:0);
        b('Back slat',0,y,z,width,step-.25,1.03,tint(wood,[3,-6,5,-2][i]),'timber',4,i+6)
    }
    street(city?'city_bench':'park_bench')
}
bone('Foot and body');
const red=0xc33c2c,cap=0x374043,brass=0xc89a52;
drum('Plinth',0,8,1.15,cap);
drum('Seal',1.15,7.24,.39,dark);
drum('Anchor rim',1.54,7.94,.69,red);
drum('Foot',2.23,6.2,.7,0xa72d23);
drum('Barrel',2.93,5.64,7.55,red,'enamel',4);
drum('Collar',10.48,6.51,.59,0xb53528);
drum('Gasket',11.07,6.26,.24,dark);
drum('Flange',11.31,6.87,.48,red);
drum('Bonnet',11.79,5.81,.74,red);
drum('Crown',12.53,4.9,.46,0xd44834);
drum('Packing nut',12.99,2.42,.34,cap);
b('Valve key',0,13.33,0,1.45,.67,1.45,brass,'metal',4);
for(const s of [-1,1]){
    bone(s<0?'Left connection':'Right connection');
    for(const j of [-1,1]){
        b('Anchor',s*3.13,2.23,j*2.08,.61,.41,.62,alloy,'metal');
        b('Bonnet screw',s*2.92,11.79,j*1.94,.43,.28,.46,brass,'metal')
    }
    b('Reinforcing rib',s*2.27,2.93,-1.92,.58,3.55,.56,0xaf3024,'cast');
    b('Outlet',s*3.09,6.4,0,1.42,2.94,2.96,red,'cast');
    b('Brass sleeve',s*3.56,6.18,0,.61,3.37,3.42,brass,'metal',4);
    b('Cap',s*4.18,6,0,.84,3.74,3.78,cap,'cast',4);
    b('Wrench square',s*4.8,7.28,0,.4,1.13,1.17,brass,'metal');
    for(let i=0;i<4;i++)b('Grip',s*4.23,6.24+i*.98,-1.96,.68,.26,.23,edge,'cast')
}
bone('Pumper outlet');
b('Casting',0,6.07,-2.61,3.76,3.77,1.32,red,'cast');
b('Sleeve',0,5.94,-3.45,4.09,4,.46,brass,'metal',4);
b('Plug',0,5.88,-4.01,4.28,4.15,.66,cap,'cast',4);
b('Boss',0,6.4,-4.43,3.06,3.03,.18,edge,'cast');
b('Wrench square',0,7.29,-4.76,1.32,1.31,.48,brass,'metal');
b('Inspection tag',0,3.56,-2.93,2.59,1.16,.22,bronze,'badge',7);
for(let i=0;i<=14;i++){
    const t=i/14,h=6.12+1.12*t-3.45*Math.sin(Math.PI*t);
    b('Keeper link',1.15+3.03*t,h-.17,-4.17+2.18*t,i%2?.24:.42,i%2?.83:.64,.45,i%2?edge:0x9b9074,'metal')
}
street('fire_hydrant');
// A slim continuous shaft. The socket straddles the joint of stacked blocks.
bone('Street column');
drum('Socket',0,3.92,.53,iron,'cast');
drum('Lock ring',.53,3.54,.22,0x69787b,'metal');
drum('Drawn tube',.75,3.19,14.87,0x45535b,'tube',3);
drum('Spigot',15.62,3.92,.38,iron);
street('lamp_post');
bone('Lantern pedestal');
drum('Spigot',0,4,.77,iron);
drum('Neck',.77,3.12,1.66,edge,'tube');
drum('Collar',2.43,4.79,.5,iron);
drum('Gasket',2.93,5.86,.34,dark);
drum('Tray',3.27,8.2,.77,iron);
drum('Champagne trim',4.04,8.25,.25,bronze,'metal');
bone('Prismatic diffuser');
drum('Lens',4.29,7.87,6.34,0xffedc2,'prism',4);
for(const s of [-1,1])for(const j of [-1,1]){
    b('Corner rib',3.2*s,4.29,3.2*j,.97,6.34,.97,iron,'cast',3);
    b('Rib shoe',3.2*s,4.29,3.2*j,1.27,.64,1.27,edge,'cast');
}
bone('Heat sink');
drum('Seal',10.63,8.84,.44,0x202c32);
drum('Weather brim',11.07,10,.75,iron);
drum('Bead',11.82,9.74,.19,edge,'metal');
drum('Cap',12.01,8.14,.66,iron);
drum('Cooling plate',12.67,6.67,.43,edge);
drum('Lid',13.10,5.1,.4,iron);
drum('Photo sensor',13.5,1.36,.5,0x808d91,'glass');
street('street_lamp',{glow:q=>q.mat==='prism',particleRef:'livingcities:block/street_lamp_bottom'});
bone('Signal support');
drum('Socket',0,3.91,.73,iron);
b('Back housing',0,.73,.68,5.66,15.27,3.98,0x364046,'signalCase',3);
b('Back cover',0,1.03,2.92,4.95,14.55,.5,iron,'rear',3);
for(const s of [-1,1]){
    b('Reflective edge',s*2.915,.85,-1.4,.17,14.98,.49,0xb8c1be,'metal',4);
    for(let j=0;j<3;j++)b('Latch',s*2.88,2.7+j*5.03,.78,.18,1.02,1.2,0x697378,'metal',3)
}
for(let i=0;i<3;i++){
    bone(['Stop','Wait','Proceed'][i]);
    const y=13.34-5.01*i;
    b('Door',0,y-2.434,-1.57,5.58,4.87,.52,0x222b2e,'cast',4);
    b('Lens ring',0,y-2.115,-1.97,4.23,4.23,.29,dark,'lens',4,i);
    b('Hood crown',0,y+1.983,-3.03,3.64,.25,2.45,iron,'cast',4);
    for(const s of [-1,1]){
        b('Hood bend',s*1.933,y+1.62,-2.98,.49,.524,2.31,iron,'cast',4);
        b('Hood side',s*2.156,y+.28,-2.81,.25,1.46,1.97,iron,'cast',4);
        b('Hood tip',s*2.156,y-.65,-2.54,.25,.93,1.41,iron,'cast',4);
    }
}
lenses();
const phases=Object.fromEntries(['green','yellow','red'].map(k=>[k,{front:'livingcities:block/traffic_light_'+k}]));
street('traffic_light',{particleRef:'livingcities:block/traffic_light_side',slots:phases.green,editions:phases,
    slot:(q,n)=>{
        if(q.mat!=='lens'||n!==4)return;
        const x=(q.p%2)*8,y=(q.p>>1)*8;
        return {texture:'#front',uv:[x+.25,y+.25,x+7.75,y+7.75],neoforge_data:{block_light:15,sky_light:15,ambient_occlusion:false}}
    }});
require('./terminals');

