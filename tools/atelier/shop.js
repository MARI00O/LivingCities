// R38 | Boutique, fitting room and packaging.
const {box:b,bone,finish}=require('./geometry');
const {ivory,silver,black,blue,brass,coral}=require('./samples');
const {tint}=require('./materials');
const oak=0xae7750,walnut=0x77482e,jade=0x295b58,cream=0xe6d9bb,indigo=0x354e6b;

function booth(open){
    bone('Fitting room');
    b('Lining',0,0,7.53,14,32,.94,0xceb997,'linen');
    b('Kickboard',0,0,7.03,14,1.08,.06,walnut,'wood');
    b('Back trim',0,29.52,7.03,14,1.42,.06,oak,'wood');
    for(let s of [-1,1]){
        b('End panel',s*7.5,0,.62,1,32,14.76,jade,'flute');
        b('Jamb',s*7.5,0,-7.38,1,32,1.24,oak,'oak');
        b('Brass end',s*7.5,.04,-7.72,1,1.32,.56,brass,'metal');
        b('Crown',s*7.5,30.77,-7.72,1,1.23,.56,brass,'metal')
    }
    b('Track',0,30.93,-7.3,14,1.07,1.4,black,'metal');
    b('Rail',0,30.51,-7.33,14,.42,.53,brass,'metal');
    // Match the 2-unit pocket of the open frame at Java X = 1..3.
    bone('Pleated curtain');
    const count=open?6:14,step=(open?1.95:13.97)/count;
    for(let i=0;i<count;i++){
        const x=6.985-(i+.5)*step,z=i%2?-7.16:-7.52;
        const cloth=i%2?0x863c39:0xb75848;
        b('Loop',x,29.81,-7.33,Math.min(.4,step*.82),.7,.44,brass,'metal');
        b('Linen',x,1.73,z,step,28.08,.73,cloth,'linen',open?3:4);
        b('Turned hem',x,1.25,z,step,.48,.73,tint(cloth,-12),'rib');
        b('Piping',x,2.1,z-.389,step,.14,.05,0xd19664,'stitch');
    }
    const edge=open?5.18:-6.7;
    b('Pull',edge,12.76,-7.94,.27,3.04,.12,brass,'metal');
    {
        b('Mirror frame',-.28,3.31,7.04,8.52,23.36,.055,walnut,'wood');
        b('Mirror',-.28,3.72,6.996,7.68,22.53,.033,0x9eb7bf,'glass');
        for(let x of [-5.66,5.51])b('Hook stud',x,21.5,7,.54,.69,.15,brass,'metal');
        b('Light',0,28.25,7,9.21,.68,.14,0xffe6b2,'enamel')
    }
    finish('fitting_booth',{tall:true,open,particle:'rtx_jade'})
}
booth(false);booth(true);

bone('Shoe cabinet');
b('Plinth',0,0,0,15,1,13.33,black,'rubber');
b('Back',0,1,6.65,14.52,6.94,.7,walnut,'wood');
for(const s of [-1,1])b('Side',s*7.62,1,0,.76,6.94,14,oak,'oak');
b('Divider',0,1,0,.41,6.94,12.61,walnut,'oak');
b('Riser',0,7.94,0,16,1.06,14,oak,'wood');
b('Edge',0,8.04,-7.0625,16,.47,.125,brass,'metal');
for(let j=0;j<2;j++)for(const s of [-1,1]){
    const x=s*3.7,y=1.09+j*3.38,col=[0x3c545f,0x9e5438,0xb88550,0x49736a][j*2+(s>0?1:0)];
    b('Box',x,y,-.21,6.58,2.59,12.67,col,'paper');
    b('Lid',x,y+2.59,-.21,6.81,.68,12.89,tint(col,17),'paper');
    b('Pull',x+1.79,y+1.51,-6.61,.91,.58,.14,black,'rubber');
    b('Size',x-1.42,y+.52,-6.62,2.41,1.25,.16,cream,'ticket',5);
}
bone('Ankle boots');
for(const s of [-1,1]){
    const x=s*3.39,z=s*.32,body=0x985434;
    b('Heel',x,9,3.44+z,4.52,.49,3.47,black,'rubber');
    b('Tread',x,9,-2.62+z,4.62,.49,5.36,black,'rubber');
    b('Welt',x,9.49,z,4.84,.49,10.72,0x57392e,'leather');
    b('Toe',x,9.98,-3.54+z,4.51,1.73,3.35,body,'suede',4);
    b('Vamp',x,9.98,-.81+z,4.49,2.33,2.11,body,'suede',4);
    b('Upper',x,9.98,2.55+z,4.41,4.71,4.61,body,'suede',4);
    b('Lining',x,14.69,2.56+z,4.49,.50,4.71,0x573427,'leather');
    b('Inside',x,15.19,2.55+z,3.34,.06,3.54,black,'cloth');
    b('Tongue',x,12.31,-.27+z,2.08,2.67,1.03,0x703b29,'suede');
    for(let i=0;i<3;i++){
        const h=12.4+i*.72;
        b('Lace',x,h,z-.96,2.57,.21,.38,cream,'stitch',5);
        for(let t of [-1,1])b('Eyelet',x+t*1.29,h-.11,z-.36,.4,.42,1.21,brass,'metal');
    }
}
finish('boot_display');

bone('Gift wrapping station');
b('Plinth',0,0,0,15.5,1.43,14.57,black,'rubber');
b('Brass reveal',0,1.43,0,15.79,.31,14.94,brass,'metal');
b('Fluted front',0,1.74,-7.41,16,12.52,.26,jade,'flute',4);
b('Cabinet',0,1.74,-.08,16,12.52,14.4,jade,'flute',4);
for(let i=0;i<3;i++){
    const y=1.95+i*4.07;
    b('Drawer',0,y,7.26,15.31,3.83,.28,oak,'wood');
    b('Finger pull',0,y+2.65,7.6,4.1,.42,.4,brass,'metal');
}
b('Top seam',0,14.26,0,16,.37,15.86,black,'rubber');
b('Countertop',0,14.63,0,16,1.37,16,0xe3dbc7,'stone',3);
for(let s of [-1,1])b('Fillet',s*6.92,1.74,-7.63,.19,12.52,.18,brass,'metal');
finish('shop_wrap',{particle:'rtx_jade'});

bone('Shopping bags');
for(let i of [0,1]){
    const x=i?3.6:-3.6,z=i?-2.395:1.41,h=i?8.3:10,c=i?jade:0xd19c68;
    b('Paper base',x,0,z,6.8,.51,6.8,c,'paper');
    for(const s of [-1,1]){
        b('Gusset',x+3.26*s,.51,z,.28,h-.51,6.16,tint(c,-13),'paper');
        b('Fold',x+3.19*s,.55,z,.15,h-.59,.56,tint(c,-21),'paper');
        b('Paper bag',x,.51,z+s*3.24,6.8,h-.51,.32,c,'paper',3);
        b('Cording',x,h-.93,z+s*3.41,6.8,.16,.03,brass,'metal');
        for(let j of [-1,1]){
            b('Ferrule',x+j*1.57,h-.72,z+s*3.45,.49,.5,.13,brass,'metal');
            b('Handle',x+j*1.57,h-.43,z+s*3.48,.29,3.1,.22,walnut,'leather');
        }
        b('Grip',x,h+2.67,z+s*3.48,3.43,.33,.22,walnut,'leather')
    }
    b('Tissue',x,h-1.93,z,6.23,1.8,5.87,ivory,'paper');
    for(let j=0;j<3;j++)b('Silk paper',x+j*.48-.51,h-.13,z+j*1.43-1.43,4.92,[.66,1.31,.91][j],1.22,[cream,ivory,0xd9c4aa][j],'linen');
    b('Hang tag',x+1.49,h-2.95,z-3.52,1.18,1.78,.13,i?cream:jade,'paper');
    b('String',x+1.51,h-1.29,z-3.54,.12,.87,.13,brass,'metal');
}
finish('packing_bags',{particle:'rtx_oat'});

bone('Phone accessories');
b('Base',0,0,0,14,1.5,12,jade,'flute');
b('Upper tier',0,1.5,2.62,14,2.5,6.76,black,'rubber');
for(let j=0;j<2;j++)for(let i=0;i<3;i++){
    const x=(i-1)*4.41,y=j?4:1.5,z=j?1.5:-4.41,c=[0x346789,coral,cream,indigo,0xc88c51,0x478579][j*3+i];
    b('Case',x,y,z,3.71,5,1.04,c,'suede',4);
    b('Camera inset',x+.94,y+3.41,z-.59,1.27,1.26,.14,0x272c36,'rubber');
    b('Sleeve',x,y+.75,z-.63,3.71,1.22,.22,ivory,'paper');
    b('Ticket',x+.39,y+.99,z-.79,1.74,.81,.1,0xcebb8b,'ticket',6);
    b('Stop',x,y,z-.89,3.85,.56,.74,brass,'metal')
}
finish('case_tray',{particle:'rtx_ink'});

bone('Fascia');
b('Back',0,1,7.11,16,14,1.78,black,'metal');
b('Panel',0,1.69,5.61,16,12.62,1.22,jade,'flute',4);
for(const y of [1,14.31])b('Lip',0,y,5.67,16,.69,1.34,brass,'metal');
finish('shop_fascia',{particle:'rtx_jade'});
for(const label of ['tailor','clothing'])for(const on of [false,true]){
    bone('Enamel sign');
    b('Case',0,0,6.86,16,16,2.28,black,'metal');
    b('Rim',0,.52,5.14,15.1,14.96,1.16,brass,'metal');
    b('Face',0,1.1,4.28,13.8,13.8,.56,label==='tailor'?0x26726e:0xa94d37,'sign',3,(label==='clothing'?1:0)+(on?2:0));
    for(let x of [-7.21,7.21])for(let y of [1.32,14.39])
        b('Fastener',x,y,4.43,.34,.33,.26,black,'metal');
    finish(label+'_lightbox'+(on?'_on':''),{lit:on,particle:'rtx_ink'})
}



