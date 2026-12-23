// R38 | Workroom fixtures. Keep the table level for a second block above it.
const {box:b,bone,finish}=require('./geometry');
const {ivory,silver,black,blue,brass,coral}=require('./samples');
const {tint}=require('./materials');
const oak=0xaa7147,walnut=0x77482e,jade=0x266261,cream=0xe6d9bb,indigo=0x37536e;
const pair=fn=>[-1,1].forEach(fn);
bone('Oak and steel');
for(const s of [-1,1]){
    for(const z of [-5.98,5.98]){
        b('Shoe',6*s,0,z,2,.61,2.04,black,'rubber');
        b('Leg',6*s,.61,z,1.66,13.39,1.66,jade,'metal');
        b('Collar',6*s,1.02,z,1.71,.42,1.71,brass,'metal')
    }
    b('Runner',6*s,2.01,0,1.32,.81,10.3,jade,'metal');
    b('Apron',6*s,11.46,0,1.58,2.54,10.3,jade,'metal');
}
b('Stretcher',0,2.07,5.85,10.34,.83,1.37,jade,'metal');
b('Side cabinet',-4.1,2.41,0,2.1,11.59,12.85,oak,'oak');
for(const y of [2.83,6.6,10.36]){
    b('Organizer',-4.1,y,-6.61,1.81,3.43,.37,0xbd8757,'wood');
    b('Cup pull',-4.1,y+2.01,-7.03,1.13,.53,.51,brass,'metal');
}
b('Drawer',1.06,11.19,.07,8.07,2.81,12.45,walnut,'wood');
b('Drawer front',1.06,11.37,-6.51,7.77,2.43,.71,oak,'wood');
for(const s of [-1,1])b('Boss',1.06+1.52*s,12.4,-7.29,.43,.36,.85,brass,'metal');
b('Handle',1.06,12.4,-7.77,3.47,.36,.37,brass,'metal');
bone('Cutting surface');
b('Slab',0,14,.06,16,1.69,15.88,oak,'wood');
b('Cutting mat',0,15.69,.55,16,.31,14.9,0x346f66,'cut',4);
b('Ruler',0,15.69,-7.45,16,.31,1.1,0xe6ba72,'scale',5);
b('Edge rule',0,14.55,-7.94,16,1.14,.12,0xd4b383,'scale',5);
b('Bullnose',0,14,-7.94,16,.55,.12,oak,'wood');
finish('cutting_table');

bone('Cloth merchant');
b('Plinth',0,0,1.71,15.31,1.35,12.58,black,'rubber');
b('Base',0,1.35,1.5,16,1.59,13,oak,'wood');
b('Back',0,2.94,7.52,14,25.94,.96,0x76513b,'oak');
for(const s of [-1,1]){
    b('Side',7.5*s,2.94,1.5,1,25.94,13,oak,'oak');
    b('Trim',7.48*s,2.94,-5.06,.37,25.94,.13,brass,'metal');
}
b('Crown',0,28.88,1.5,16,1.12,13,oak,'wood');
for(const y of [1.71,20.78,24.88]){
    if(y>3)b('Shelf',0,y,1.02,14,.82,12.04,oak,'wood');
    b('Lip',0,y,-5.03125,14,.81,.0625,jade,'enamel');
    for(let i=0;i<4;i++)b('Card',-5.22+i*3.47,y+.09,-5.09375,1.97,.64,.0625,cream,'ticket',7)
}
bone('Bolts');
const bolts=[indigo,0xc15846,0x337f72,0xd19c54];
for(const [i,col] of bolts.entries()){
    const x=-5.19+i*3.46,H=[16.13,13.46,15.15,14.55][i],front=-3.81+[.33,.06,.65,.25][i];
    b('Roll',x,2.94,front+2.75,3.14,H,4.52,col,'weave',3,i+1);
    b('Nose',x,2.94,front+.245,2.53,H,.49,col,'weave',3,i+1);
    b('Backing',x,2.94,front+5.23,2.53,H,.44,col,'cloth');
    b('Swatch',x,7.87,front-.115,2.52,1.22,.23,cream,'paper');
    b('Clip',x,8.08,front-.26,1.62,.75,.08,brass,'ticket',7);
    b('Tube',x,2.94+H,front+2.62,1.67,.68,1.7,0xb28964,'oak');
    b('Core',x,3.62+H,front+2.62,1.09,.06,1.13,0x443329,'cloth');
}
bone('Folded lengths');
for(const [y,cols] of [[21.60,[cream,blue,indigo,coral,cream,0xbb8246]],[25.7,[0x417560,cream,0xdca657,indigo,0xbc6761,0x347775]]]){
    for(let i=0;i<3;i++)for(let j=0;j<2;j++){
        const c=cols[i*2+j],x=(i-1)*4.5;
        b('Fold',x,y+j*1.39,.51+j*.23,4.25,1.39,9.17-j*.44,c,'weave',3,(i+j*2)%5);
        b('Selvedge',x,y+j*1.39+.32,-4.13+j*.45,3.94,.14,.12,tint(c,-24),'stitch')
    }
}
finish('bolt_rack',{tall:true});

bone('Fitting stand');
b('Base',0,0,0,10,.64,6,black,'metal');
b('Tray',0,.64,0,9.29,.28,5.53,brass,'metal');
b('Post',0,.92,1.63,.65,12.24,.65,silver,'steel');
for(const s of [-1,1]){
    const x=s*1.7;
    b('Sole',x,.92,-.42,2.97,.49,4.83,black,'rubber');
    b('Boot',x,1.41,.03,2.89,2.34,3.93,walnut,'suede',4);
    b('Toe',x,1.41,-2.35,2.84,1.08,.83,oak,'leather');
    b('Boot strap',x,2.57,-1.98,2.43,.39,.18,0x634334,'leather');
    b('Keeper',x+s*.73,2.51,-2.13,.48,.54,.15,brass,'metal');
    b('Pants',x,3.75,0,3.14,9.41,3.21,0x344452,'denim',3);
    b('Turn up',x,3.75,-.03,3.25,.78,3.41,0x465969,'denim');
}
bone('Tailored jacket');
const dye=(name,x,y,z,w,h,d)=>b(name,x,y,z,w,h,d,ivory,'fabricSlot');
dye('Jacket',0,13.16,.06,6.66,9.96,3.59);
b('Blouse',0,14.37,-1.84,1.39,8.99,.23,cream,'rib',4);
b('Belt',0,14.03,-1.98,6.66,.77,.25,0x69432f,'leather');
b('Clasp',0,13.98,-2.19,1.21,.86,.21,brass,'metal');
b('Centre',0,14.13,-2.32,.77,.54,.11,walnut,'leather');
for(const s of [-1,1]){
    dye('Sleeve',s*4.15,15.56,0,1.64,7.27,3.3);
    b('Cuff',s*4.15,14.91,.02,1.7,.65,3.47,ivory,'rib');
    b('Hand',s*4.15,13.16,.07,1.25,1.75,2.44,0xd6b896,'oak');
    b('Pocket welt',s*2.08,16.59,-1.85,1.63,.39,.27,0x303b42,'twill');
    b('Button',s*2.06,16.61,-2.04,.36,.31,.16,brass,'metal');
    for(let i=0;i<3;i++)b('Lapel',s*(1.44-i*.4),22.02-i*1.13,-2.03,1.03,1.13,.53,black,'twill',4);
}
b('Placket',0,14.84,-2,.34,4.16,.24,black,'twill');
for(const y of [15.36,16.84,18.3])b('Shank button',0,y,-2.21,.35,.37,.18,brass,'metal');
bone('Linen head');
b('Neck',0,23.12,0,2.19,1.75,2.37,0xdabe98,'cloth');
b('Scarf',0,23.16,-.02,3.62,1.16,3.44,0x346b6a,'weave',4,3);
b('Knot',1.26,22.94,-1.97,1.15,1.12,.66,0x32615d,'weave',5,3);
b('Scarf end',1.67,19.7,-2.39,1.08,3.37,.32,0x397267,'weave',5,3);
b('Chin',0,24.87,0,3.22,.62,3.21,0xd5b18f,'cloth');
b('Canvas',0,25.49,0,3.97,3.91,3.93,0xe0c7a6,'cloth',4);
b('Crown',0,29.4,0,3.48,.6,3.51,0xdabf9c,'cloth');
finish('mannequin',{tall:true,particle:'rtx_oat'});

bone('Standing frame');
for(const s of [-1,1]){
    b('Foot',s*5,0,1.5,2,.86,7,0,'woodSlot');
    b('Slider',s*5,.86,1.51,1.59,.66,2.14,brass,'metal');
    b('Stile',s*5,1.52,1.51,1,14.48,1.58,0,'woodSlot');
    b('Pivot',s*5,13.71,.52,1.08,1.24,.46,brass,'metal');
    b('Pin',s*5,14.06,.18,.55,.55,.23,black,'metal');
    b('Post',s*5,16,1.62,1,14,1.44,0,'woodSlot')
}
b('Sill',0,1.04,1.67,9,1.41,1.53,0,'woodSlot');
b('Pediment',0,29.03,1.67,9,.97,1.53,0,'woodSlot');
b('Panel',0,2.45,1.83,9,26.58,1.22,0,'woodSlot');
b('Fillet',0,2.45,1.16,9,26.58,.12,brass,'metal');
b('Looking glass',0,2.72,.99,8.43,26.03,.22,0x98b5bf,'glass',3);
b('Clasp',0,1.47,.71,2.55,.61,.41,brass,'metal');
finish('dressing_mirror',{tall:true,particle:'rtx_steel'});


