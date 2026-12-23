// Terminal faces are recessed from z=0. Apart from handles, the keyboard is the closest surface.
const {box:b,bone,finish}=require('../atelier/geometry');
const {shader}=require('./surfaces');
const black=0x1b262c,trim=0x34434a,steel=0x9ca7a7,pearl=0xc6ceca,teal=0x126b6d,green=0x76ebba;
const glow=(q,n)=>q.mat==='lit'||(['display','readout'].includes(q.mat)&&n===4);
bone('Safe and service door');
b('Plinth',0,0,0,16,1,16,0x26343a,'cast');
b('Safe',0,1,.5,15.5,13.25,15,0x45535b,'cabinet');
b('Door gasket',0,1.58,-7.079,14.22,11.86,.158,black,'rubber');
b('Safe door',0,1.78,-7.255,13.79,11.46,.21,0x56646c,'cabinet');
for(const y of [2.41,10.17])b('Hinge',-6.64,y,-7.49,.46,1.86,.32,0x374348,'metal');
b('Barrel lock',5.81,10.91,-7.44,.58,.58,.21,steel,'security',12);
b('Intake',0,2.38,-7.48,10.86,1.68,.27,trim,'vent',6);
b('Note shutter',0,9.49,-7.53,9.79,2.74,.34,black,'rubber');
b('Flap',0,10.07,-7.72,8.95,1.73,.14,0x829092,'metal',4);
b('Lip',0,10.04,-7.87,8.95,.32,.21,0x425057,'metal');
b('Note guide',0,11.93,-7.75,7.23,.135,.17,green,'lit');
bone('Control deck');
b('Head',0,14.25,1.875,15.5,12.75,12.25,pearl,'cabinet');
b('Recess',0,16,-4.8125,13,11,1.125,0x596970,'paint');
for(const s of [-1,1]){
    b('Privacy wing',s*7,14.25,-5.6875,1.5,12.75,2.875,pearl,'paint');
    b('Wing edge',s*7,14.46,-7.2375,1.36,12.45,.225,0x93a4a6,'metal');
    b('Inset edge',s*6.28,16.33,-6.27,.15,10.27,1.85,trim,'rubber');
    b('Pin guard',s*3.23,14.25,-5.68,.32,1.15,2.86,trim,'cast')
}
b('Pin pad',0,14.25,-5.63,5.98,.49,2.76,black,'rubber');
b('Steel keys',0,14.74,-5.66,5.54,.19,2.56,steel,'keypad',8,1);
b('Card cassette',4.49,17.92,-5.72,3.09,2.01,.71,black,'rubber');
b('Reader trim',4.49,18.43,-6.27,2.74,.9,.42,0x329d79,'paint',4);
b('Card slit',4.49,18.73,-6.6,2.42,.25,.26,black,'rubber');
b('Contactless pad',4.49,20.54,-5.61,2.88,2.7,.49,trim,'reader',6);
b('Printer',4.49,24.09,-5.51,2.98,1.24,.31,steel,'metal');
b('Paper slit',4.49,24.64,-5.72,2.64,.24,.21,black,'rubber');
b('Monitor frame',-1.72,17.59,-5.66,8.56,7.79,.61,black,'rubber',3);
b('Touch screen',-1.72,18.17,-6.01,7.76,6.69,.13,teal,'display',6);
b('Audio jack',-5.48,16.29,-5.56,.68,.68,.39,steel,'security',12);
b('Speaker',-3.59,16.26,-5.51,1.99,.74,.34,trim,'vent',8);
bone('Canopy and camera');
b('Crown',0,27,.175,16,4.54,15.65,0xabb9ba,'cabinet');
b('Recessed fascia',0,27,-7.825,16,4.54,.35,teal,'fascia',5);
b('Top skin',0,31.54,0,16,.46,16,trim,'metal');
b('Light under hood',0,26.83,-6.43,11.66,.17,.57,0xfff0cc,'lit');
b('Camera bar',0,26.39,-5.58,4.73,.61,.41,black,'rubber');
b('Lens',0,26.41,-5.83,.56,.56,.14,0x264052,'security',15);
b('Status LED',1.72,26.62,-5.83,.24,.16,.13,green,'lit');
finish('atm',{tall:true,stem:'st39_atm',shader,glow,particleRef:'livingcities:block/atm_metal'});

bone('Refrigerated cabinet');
b('Foot',0,0,.41,15.27,1,13.87,black,'rubber');
b('Case',0,1,1.22,15.72,30.65,13.56,0x677278,'cabinet');
b('Roof',0,31.65,.32,16,.35,15.36,trim,'metal');
b('Door',0,1,-6.18,15.94,30.65,1.24,trim,'paint');
for(const s of [-1,1]){
    b('Side panel',s*7.93,1.92,.92,.14,28.73,12.34,0,'finish');
    b('Steel seam',s*7.84,1.04,-5.73,.27,30.5,.57,steel,'metal');
    b('Enamel return',s*7.79,1,-6.99,.37,30.56,.38,0,'finish')
}
b('Colour band',0,28.83,-6.965,15.39,2.62,.33,0,'finish');
b('Luminous strip',-1.83,29.52,-7.22,10.2,.39,.18,0xdcf1ed,'lit');
b('Window rubber',-1.79,8.04,-6.94,11.47,20.51,.28,black,'rubber');
b('Window',-1.79,8.31,-7.125,10.97,19.94,.09,0x243b45,'glass');
for(const s of [-1,1])b('Cool light',-1.79+s*5.29,8.58,-7.35,.15,19.49,.36,0xc0e1e6,'lit');
const colors=[0xbe5536,0xd19a39,0x24827b,0xb13732,0x779343,0x3f6797,0xb2793d,0x813248,0x715ba0,0x2e7294];
const rows=[[2,2,3,3,9],[7,7,1,1,4],[0,0,4,4,5,5],[6,6,8,2,2],[3,1,1,5]];
for(const [r,items] of rows.entries()){
    bone('Tray '+(r+1));
    const step=10.14/items.length,y=8.67+r*3.89;
    b('Tray',-1.79,y,-7.49,10.29,.57,.64,black,'metal');
    for(const [i,t] of items.entries()){
        const x=-6.86+(i+.5)*step,col=colors[t];
        b('Slot code',x,y+.055,-7.86,1.08,.46,.12,0xe9e3ce,'ticket',15,(5-r)*10+i+1);
        if(r<2){
            b('Label',x,y+.58,-7.48,1.23,2.22,.62,col,'product',7,t);
            b('Shoulder',x,y+2.8,-7.48,.9,.34,.51,0xa9cccc,'glass');
            b('Cap',x,y+3.14,-7.48,.72,.36,.46,r?0xb82522:0x26879c,'paint',4)
        }else{
            b('Pouch',x,y+.58,-7.48,step-.34,2.57+(r-2)*.14,.59,col,'product',6,t);
            b('Spiral',x,y+.89,-7.84,step-.21,.17,.19,0x9eaeab,'metal');
            if(i!==0)b('Guide',x-step*.5,y+.58,-7.51,.12,1.53,.61,0x5d7277,'metal')
        }
    }
}
bone('Payment and collection');
b('Console',5.79,9.42,-7.015,3.53,18.79,.43,0x1c2429,'rubber');
b('Readout',5.78,24.65,-7.38,3,2.31,.31,0x174342,'readout',6);
b('Coin acceptor',5.79,21.52,-7.43,2.4,2.04,.41,steel,'metal');
b('Coin slit',5.79,22.43,-7.73,1.45,.26,.23,black,'rubber');
b('Keypad',5.79,16.83,-7.41,2.89,3.42,.39,steel,'keypad',7);
b('NFC case',5.79,12.73,-7.48,2.78,3.18,.52,trim,'paint');
b('Contactless pad',5.79,13.09,-7.85,2.28,2.21,.25,black,'reader',6);
b('Ready',5.79,15.46,-7.8,1.39,.16,.15,green,'lit');
b('Return',5.79,10.13,-7.47,2.24,1.44,.49,0x809293,'metal');
b('Flap',-1.79,3.97,-7.05,10.67,3.45,.51,black,'rubber');
b('Chute',-1.79,4.79,-7.45,9.83,2.38,.33,0,'finish');
b('Grab',-1.79,4.83,-7.76,8.79,.36,.36,steel,'metal');
b('Air intake',0,1.49,-7.06,14.18,1.71,.56,0x39464d,'vent',6);
b('Filter',5.79,4.25,-7.09,3.28,3.12,.6,0x536269,'vent',5);
const finishes=Object.fromEntries(['red','blue','black'].map(k=>[k,{finish:'livingcities:block/furniture/finish_'+k}]));
finish('vending_machine',{tall:true,stem:'st39_vending_machine',shader,glow,particleRef:'#finish',slots:finishes.red,editions:finishes,
    slot:(q,n)=>q.mat==='finish'?{texture:'#finish',uv:[0,0,16,16]}:null});

