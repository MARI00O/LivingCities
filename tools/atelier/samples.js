const {tint}=require('./materials');
// R38 | Two approved studies in the same footprint and orientation as the original furniture.
const {box,bone,finish}=require('./geometry');
const ivory=0xdedbcf, silver=0x9ca9aa, black=0x29333a, blue=0x33797d,brass=0xb88a54, coral=0xb44340;

{
const b=(name,x,y,z,w,h,d,...args)=>box(name,x,y,(z+.0725)*10/10.145,w,h,d*10/10.145,...args);
bone('Bed');
b('Rubber sole',0,0,0,13.68,.37,9.54,black,'rubber');
b('Base',0,.37,0,14,.91,10,ivory,'enamel');
b('Base trim',0,1.28,0,13.83,.24,9.84,0xbcc0ba,'enamel');
b('Free arm',-1.42,1.52,-.22,8.94,.37,4.32,ivory,'enamel');
b('Plate',-3.98,1.89,-.77,3.54,.1,2.95,silver,'steel');
b('Feed',-4.01,1.99,-.87,1.12,.06,1.41,black,'vent',6);
b('Drawer seam',-1.02,.42,-5.015,.08,.82,.05,0x697379);
b('Recessed grip',-3.72,.84,-5.02,2.83,.19,.08,0x758588,'metal');
b('Extension table',-3.85,1.52,-3.69,4.24,.54,2.61,ivory,'enamel');
bone('Sample cloth');
b('Cotton lawn',-3.85,2.06,-2.62,3.91,.1,4.73,coral,'print',6);
b('Fold',-3.85,1.91,-4.98,3.91,.25,.24,coral,'print',6);
b('Drape',-3.85,.75,-5.03,3.91,1.18,.13,coral,'print',6);
b('Hem',-3.85,.64,-5.05,3.94,.19,.19,0xa5443c,'stitch',5);
bone('Housing');
b('Pillar',3.73,1.52,.24,4.27,5.12,5.6,ivory,'enamel');
b('Shoulder',3.56,5.38,.22,4.72,.85,5.46,ivory,'enamel');
b('Arm',.03,6.12,.21,11.86,2.76,5.71,ivory,'enamel');
b('Cap',.03,8.88,.21,11.58,.32,5.35,0xe6e1d6,'enamel');
b('Panel',-.44,6.42,-2.667,10.81,1.75,.16,blue,'enamel');
b('Nose',-4.51,5.29,.17,2.85,1.09,4.75,ivory,'enamel');
b('Lower edge',-4.45,5.03,.15,2.39,.27,4.03,blue,'enamel');
b('Tension slot',-4.77,6.21,-2.776,.27,2.47,.16,black);
b('Tension lever',-4.71,7.02,-2.94,.45,.44,.28,silver,'metal');
b('Stitch selection',-.84,6.64,-2.779,4.9,1.36,.1,0xe5e2d5,'stitches',8);
b('Stitch regulator',3.71,6.43,-2.79,1.87,1.83,.15,0xd4d8d2,'dial',11);
b('Regulator grip',3.71,6.98,-3.04,.8,.78,.42,ivory,'rib');
b('Mark',3.71,7.37,-3.27,.1,.38,.07,0x904635);
b('Panel well',3.73,3.02,-2.6,3.1,2.49,.18,0xb0b9b4,'enamel');
b('Control panel',3.73,3.16,-2.73,2.83,2.23,.17,ivory,'enamel');
b('Window',3.73,4.28,-2.85,2.19,.82,.16,black,'rubber');
for(let i=0;i<5;i++)b('Setting',2.99+i*.37,4.52,-2.945,.16,.31,.06,i===2?0xe9b25d:0x81b5a7);
for(let i=0;i<3;i++)b('Key',2.96+i*.76,3.47,-2.91,.59,.45,.23,i===2?blue:0x859395,'enamel');
b('Motor',6.06,4.18,.32,.55,3.82,3.87,0x46676e,'rubber');
b('Wheel',6.54,4.35,.32,.76,3.5,3.58,ivory,'rib');
b('Hub',6.92,5.12,.32,.1,1.99,2.05,silver,'steel');
b('Clutch',6.96,5.48,.32,.08,1.21,1.35,blue,'enamel');
b('Vents',5.89,2.11,.45,.13,1.47,3.22,0x9baba6,'vent',6);
bone('Needle and foot');
b('Needle bar',-4,3.24,-.87,.34,1.88,.37,silver,'steel',5);
b('Clamp',-4,3.13,-.87,.71,.43,.65,black,'metal');
b('Needle',-4,2.22,-.87,.085,.96,.08,0xc0caca,'metal');
b('Shank',-4,2.21,.04,.32,2.96,.29,silver,'steel');
b('Presser foot',-4,2.17,-.55,.88,.18,1.4,0x869aa1,'steel');
b('Toe',-4,2.26,-1.34,.88,.19,.26,silver,'metal');
bone('Thread');
b('Spool foot',2.89,9.2,.52,1.83,.18,1.84,0xe1be89,'wood');
b('Cotton',2.89,9.38,.52,1.58,1.24,1.59,coral,'yarn',7);
b('Spool cap',2.89,10.62,.52,1.83,.18,1.84,0xe1be89,'wood');
b('Pin',2.89,10.8,.52,.33,.2,.3,silver,'metal');
b('Thread guide',-4.72,9.2,.52,.19,.65,.24,silver,'metal');
b('Thread run',-1.08,9.71,.52,7.2,.055,.05,coral);
b('Thread run',-4.72,9.71,-.93,.05,.055,2.91,coral);
b('Thread run',-4.72,9.18,-2.38,.05,.58,.06,coral);
finish('sewing_machine',{particle:'rtx_ivory'});
}
const b=box;
bone('Stand');
for(let s of [-1,1]){
    let x=s*7.38;
    for(let z of [-4.26,4.26]){
        b('Pad',x,0,z,1.24,.33,1.48,black,'rubber');
        b('Foot cap',x,.33,z,1.16,.52,1.44,brass,'metal')
    }
    b('Runner',x,.35,0,1.03,.67,7.08,black,'metal');
    b('Socket',x,1.02,0,1.12,1.03,1.18,black,'metal');
    for(const [lo,hi] of [[2.05,8.94],[9.64,14.52]])b('Upright',x,lo,0,.68,hi-lo,.72,0x35444a,'metal');
    b('Coupler',x,8.94,0,.78,.7,.84,brass,'metal');
    b('Height stop',x,9.12,-.49,.34,.29,.26,black,'metal');
    b('Corner',x,14.52,0,1.04,1.13,1.06,black,'metal');
}
b('Lower brace',0,1.02,0,13.64,.56,.67,0x435155,'metal');
b('Rail',0,14.91,0,13.72,.55,.6,brass,'metal',4);
for(let i=0;i<3;i++){
    bone(['Trench','Breton','Denim'][i]);
    const x=(i-1)*4.48, z=[-.39,.58,-.12][i], hem=[2.6,4.35,3.54][i],color=[0xb45035,0xe6d9bb,0x3f6282][i];
    let mat=['twill','knit','twill'][i],bright=tint(color,15),shade=tint(color,-21);
    b('Hook',x,15.46,0,.26,.54,1.16,silver,'steel');
    b('Return',x,15.13,.53,.26,.51,.19,silver,'metal');
    b('Neck',x,13.85,-.49,.24,1.79,.22,silver,'metal');
    b('Cedar hanger',x,13.21,0,1.37,.64,1.81,0xa3683e,'wood');
    for(let s of [-1,1]){
        b('Wing',x+s*1.18,13,0,1,.41,1.53,0xc08651,'wood');
        b('Shoulder',x+s*1.44,12.6,z,1.14,.4,2.32,bright,mat,4);
        b('Sleeve',x+s*1.72,hem+1.2,z+.02,.86,11.4-hem,2.36,color,mat,4);
        b('Cuff',x+s*1.72,hem+.58,z-.02,.94,.62,2.44,i===1?0x275958:shade,'rib',4);
        if(i!==1)b('Snap',x+s*1.72,hem+.79,z-1.26,.19,.2,.11,brass,'metal');
    }
    b('Body',x,hem+.39,z,2.91,12.6-hem,2.57,color,mat,4);
    b('Bottom welt',x,hem,z-.04,2.99,.39,2.68,i===1?0x285657:shade,'rib',5);
    b('Back collar',x,12.6,z+.85,1.88,.63,.36,shade,'cloth');
    b('Lining',x,11.62,z-1.35,1.35,1.46,.13,i===1?0x324d4b:0xe9dcc3,'rib');
    if(i===1){
        b('Rib collar',x,11.92,z-1.44,1.32,.42,.29,0x28635f,'rib');
        for(let s of [-1,1])b('Neck binding',x+s*.74,12.2,z-1.39,.43,.98,.44,0x29615f,'rib');
        b('Label',x,12.73,z-1.41,.63,.29,.09,0xdac597,'stitch');
        continue
    }
    b('Placket',x,hem+.39,z-1.42,.4,11.23-hem,.27,shade,'twill',5);
    for(let s of [-1,1]){
        b('Lapel',x+s*.78,12.17,z-1.38,.85,1.13,.59,bright,'twill',5);
        b('Peak',x+s*.57,11.44,z-1.48,.67,.91,.59,tint(color,7),'twill',5);
        if(i===0)b('Lapel fold',x+s*.35,10.73,z-1.4,.51,.89,.46,bright,'twill');
        let y=i===0?5.27:9.11;
        b('Pocket',x+s*.82,y,z-1.385,.97,1.02,.2,tint(color,-6),'twill',6);
        b('Flap',x+s*.82,y+1.02,z-1.445,1.05,.48,.32,bright,'twill',6);
        b('Button',x+s*.82,y+1.09,z-1.66,.22,.21,.11,brass,'metal');
        if(i===0)b('Dart',x+s*.91,hem+.32,z-1.29,.17,2.15,.09,shade,'cloth');
        if(i===2)b('Yoke seam',x+s*.83,10.85,z-1.35,1.18,.13,.14,0xb0905b,'stitch',6);
    }
    for(let j=0;j<5;j++)b('Fastener',x,10.44-j*1.32,z-1.56,.23,.26,.13,i===0?0x49332b:brass,'metal');
    if(i===0){
        b('Belt',x,7.61,z-1.62,3.11,.58,.13,shade,'twill',5);
        b('Buckle',x,7.54,z-1.66,.77,.71,.26,brass,'metal');
        b('Tongue',x+.04,7.7,z-1.81,.42,.36,.15,shade,'leather');
        b('Belt tail',x+.46,6.45,z-1.69,.42,1.51,.19,bright,'twill',4)
    }
    if(i===2){
        b('Tag string',x+.91,8.61,z-1.48,.075,.79,.09,0x5b4834);
        b('Kraft tag',x+.91,7.4,z-1.69,.79,1.21,.14,0xd7b882,'cloth');
        b('Eyelet',x+.91,8.26,z-1.8,.18,.17,.1,black,'metal');
    }
}
finish('clothes_rack',{particle:'rtx_ink'});
module.exports={ivory,silver,black,blue,brass,coral};


