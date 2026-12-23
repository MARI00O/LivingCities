const {part,lev,mira}=require('./styles');
// Build the actual silhouette of each garment before choosing a fabric swatch.
function tops(emit){
    for(let id=0;id<=16;id++)for(const slim of [0,1]){
        const {boxes,body,add,pair,copy}=part();
        const match=(model,pattern)=>copy(model,b=>b.joint==='body'&&pattern.test(b.name));
        const w=slim?3.14:4.08;
        if(id===0)match(lev,/^(Tee|Bomber|Hood|Varsity|Snap|Welt|Chest pocket|Drawstring|Knit)/);
        else if(id===1)match(mira,/^(Fair Isle|Roll neck|Jumper)/);
        else{
            const material=['','','sweat','twill','shirt','ribbed','shell','suit','braid','flannel','band','bib','sport','canvascoat','bloom','shirt','navy'][id];
            const length=id===13?12.23:11.42;
            body('Torso',material,-3.98,8,-2.16,7.96,length,4.32);
            body('Hem',id===16?'duty':id===11?'twill':material,-4.04,7.69+length,-2.28,8.08,.96,4.56);
            const zip=(c='edge')=>body('Closure',c,-.32,8.16,-2.44,.64,10.97,.47,3);
            const hood=()=>{
                body('Lined hood',material,-3.42,7.91,1.51,6.84,3.98,2.38);
                body('Hood turn',material,-2.21,11.46,2.02,4.42,1.67,1.42);
                pair((s,x)=>{
                    body('Collar',material,x(.21,3.18),7.8,-2.71,3.18,1.56,4.33);
                    body('Cord','lace',x(.76,.27),9.16,-2.79,.27,s>0?3.12:2.41,.38,4,true);
                });
            };
            const collar=(cloth='ivory')=>pair((s,x)=>{
                body('Collar',cloth,x(.64,2.21),7.92,-2.51,2.21,.97,2.08);
                body('Point',cloth,x(.71,1.2),8.79,-2.52,1.2,.69,.76);
            });
            const pocket=(s,y,cloth,flap=true)=>{
                const x=s>0?1.13:-3.52;
                body('Pocket',cloth,x,y,-2.42,2.39,2.61,.39);
                if(flap)body('Flap','edge',x-.03,y-.08,-2.64,2.45,.84,.38,3,true);
            };
            switch(id){
            case 2:
                hood();
                body('Pouch','sweat',-2.87,15.4,-2.48,5.74,2.94,.69);
                body('Pouch lip','edge',-1.98,14.61,-2.32,3.96,.97,.45);
                break;
            case 3: // denim trucker
                zip('brass');collar('twill');
                pair((s,x)=>{
                    pocket(s,10.32,'twill');
                    body('Vertical seam','edge',x(2.42,.39),13.11,-2.31,.39,5.73,.46,3,true);
                });break;
            case 4:zip('button');collar();pocket(1,11.34,'shirt',false);break;
            case 5:body('Funnel neck','ribbed',-3.23,7.86,-2.55,6.46,1.72,5.1);break;
            case 6:
                zip();hood();
                for(let y=10;y<=17;y+=2)pair((s,x)=>body('Quilting','shell',x(.42,3.59),y,-2.53,3.59,1.87,.69));
                break;
            case 7:
                body('Shirt','ivory',-1.96,8.03,-2.32,3.92,4.22,.42);
                body('Tie','tie',-.58,8.28,-2.56,1.16,4.43,.5);
                pair((s,x)=>{
                    for(let k=0;k<4;k++)body('Lapel','suit',x(1.69-k*.55,1.13),8.14+k*1.12,-2.6-k*.016,1.13,1.34,.69);
                    body('Welt','edge',x(1.67,1.92),16.33,-2.41,1.92,.52,.42);
                });
                body('Buttons','brass',-.34,13.21,-2.32,.68,4.81,.38,3,true);break;
            case 8:
                body('Knit vest','braid',-3.61,8.1,-2.34,7.22,10.65,.53);
                collar();zip('button');
                pair((s,x)=>body('Lower pocket','ribbed',x(1.47,2.29),15.39,-2.58,2.29,2.83,.48));
                break;
            case 9:
                collar('flannel');zip('button');pocket(-1,11.19,'flannel');break;
            case 10:
                body('Boat neck','edge',-2.73,7.99,-2.33,5.46,.86,.46);break;
            case 11:
                body('Apron','twill',-3.79,11.03,-2.45,7.58,8.69,.55);
                pair((s,x)=>{
                    body('Strap','canvas',x(1.84,1.18),8.04,-2.39,1.18,3.59,.48);
                    body('Rivet','gold',x(2.03,.59),11.31,-2.64,.59,.63,.36,3,true);
                });
                body('Apron pouch','leather',-2.73,15.36,-2.77,5.46,3.22,.55);
                body('Pencil','gold',1.67,14.3,-2.61,.36,1.43,.28,4,true);break;
            case 12:
                zip();body('Stand collar','sport',-3.27,7.89,-2.53,6.54,1.12,4.85);break;
            case 13:
                collar('canvascoat');
                pair((s,x)=>{
                    body('Front seam','brass',x(.88,.52),10.21,-2.4,.52,7.87,.47,3);
                    body('Pocket','edge',x(1.81,1.97),16.43,-2.39,1.97,.74,.36);
                });body('Belt','leather',-4.1,14.5,-2.58,8.2,.97,5.16);
                body('Buckle','buckle',-.79,14.33,-2.81,1.58,1.28,.45,3);break;
            case 14:
                collar();body('Bow knot','tie',-.54,8.8,-2.98,1.08,1.19,.66);
                pair((s,x)=>body('Bow loop','tie',x(.51,1.09),8.68,-2.79,1.09,1.48,.61));break;
            case 15:
                zip('button');collar();
                pair((s,x)=>{body('Suspenders','leather',x(2.06,.87),8.12,-2.46,.87,10.78,.53);
                    body('Clip','buckle',x(1.93,1.13),16.23,-2.65,1.13,1.23,.37,4,true)});
                break;
            case 16:
                zip('duty');collar('navy');
                body('Utility belt','duty',-4.05,17.26,-2.57,8.1,1.59,5.14);
                body('Buckle','buckle',-.89,17.39,-2.85,1.78,1.29,.43,3);
                body('Radio','radio',-3.73,10.46,-3.12,2.34,3.55,1.07,3);
                body('Antenna','duty',-3.61,8.84,-2.89,.44,1.84,.49);
                pocket(1,11.43,'navy');
                body('Reflective tab','reflect',1.22,10.51,-2.37,2.12,.41,.42,3);
                body('Storm flap','duty',-3.85,9.53,2.04,7.7,1.03,.39);
                body('Reflective seam','reflect',-3.82,10.25,2.31,7.64,.29,.26);
                pair((s,x)=>body('Belt pouch','navy',x(2.03,1.74),16.91,-3.06,1.74,2.33,.88));
                break;
            }
        }
        pair((s,x,n)=>{
            const arm=(...a)=>add(n+'_arm',...a);
            const mat=['canvas','knit','sweat','twill','shirt','ribbed','shell','suit','braid','flannel','band','ivory','sport','canvascoat','bloom','shirt','navy'][id];
            arm('Sleeve',mat,x(3.91,w),8.03,-2.19,w,8.75,4.38);
            arm('Shoulder',id===1?'wine':mat,x(3.93,w+.08),7.95,-2.26,w+.08,1.86,4.52);
            const width=[2,6,8,14].includes(id)?.36:.14;
            arm('Fold',id===1?'wine':mat,x(3.94,w+width),15.15,-2.36,w+width,1.84,4.72);
            arm('Cuff',id===0?'stripe':id===1?'cuff':[4,8,9,10,11,14,15].includes(id)?'ivory':id===16?'duty':'edge',x(4.01,w-.18),16.85,-2.07,w-.18,1.42,4.14,3);
            if(id===0||id===12)arm('Team stripes','stripe',x(3.94,w+.09),10.32,-2.29,w+.09,1.56,4.58,3);
            if(id===6)for(let k=0;k<2;k++)arm('Quilt','shell',x(3.97,w+.25),10.15+k*2.52,-2.33,w+.25,2.29,4.66);
            if(id===16)arm('Safety trim','reflect',x(3.96,w+.13),11.23,-2.26,w+.13,.45,4.52);
            if(id===16)arm('Epaulette','duty',x(4.43,w-1.13),7.73,-1.23,w-1.13,.53,2.46);
        });
        emit('top'+id+'_'+slim,boxes,id===16?1:16);
    }
}
function bottoms(emit){
    for(let id=0;id<=10;id++){
        const {boxes,add,pair,body,copy}=part();
        const skirt=[2,3,6].includes(id);
        if(skirt){
            body('Waist','weft',-3.93,17.81,-2.26,7.86,2.91,4.52);
            body('Hem',id===2?'check':id===3?'weft':'border',-4.25,20.18,-2.56,8.5,2.25,5.12);
            if(id!==6)for(let k=0;k<4;k++)for(let s of [-1,1])
                body('Pleat',id===2?'fold':'weft',-4+k*2.15,19.69,s<0?-2.68:2.17,1.49,3.04,.54);
        }else body('Waist',id===10?'navy':'weft',-3.94,17.73,-2.07,7.88,2.28,4.14);
        pair((s,x,n)=>{
            const leg=(...a)=>add(n+'_leg',...a);
            const cloth=['denim','weft','stocking','stocking','cord','work','stocking','run','check','chino','navy'][id];
            leg('Trouser',cloth,x(skirt?.13:.04,skirt?3.54:3.88),19.79,skirt?-1.78:-2.04,skirt?3.54:3.88,9.78,skirt?3.56:4.08);
            if([0,5,9].includes(id))leg('Hip pocket','pocket',x(1.09,2.45),20.31,1.96,2.45,2.66,.35);
            if(id===5||id===10)leg('Cargo pouch',cloth,x(3.49,.97),22.56,-1.24,.97,3.27,2.48);
            if(id===10)leg('Reflector','reflect',x(3.87,.17),25.98,-1.54,.17,.48,3.08);
            if(id===7)leg('Piping','ivory',x(3.78,.29),20.1,-.57,.29,7.6,1.14);
            if([0,1,4,5,8,9].includes(id))leg('Cuff',id===0?'denimHem':cloth,x(.023,3.97),26.71,-2.13,3.97,1.19,4.26);
            if(skirt)leg('Knit sock','rib',x(.14,3.58),25.71,-1.91,3.58,3.52,3.82,3);
        });
        emit('lower'+id,boxes,id===10?1:16);
    }
}
function shoes(emit){
    for(let id=0;id<=10;id++){
        const {boxes,add,pair}=part();
        const ankle=[28.52,27.13,29.03,28.59,28.03,29.05,28.29,27.52,29.15,28.26,27.68][id];
        const high=[1,4,7,10].includes(id),shoe=high?'boot':id%2?'oxford':'trainer';
        const cap=[0,3,8].includes(id)?'ivory':high?'soleCap':'toe';
        pair((s,x,n)=>{
            const leg=(...a)=>add(n+'_leg',...a);
            leg('Upper',shoe,x(.06,3.95),ankle,-2.23,3.95,31.42-ankle,4.46,3);
            if(high){
                leg('Loop','soleCap',x(1.48,.93),ankle-.55,1.87,.93,1.71,.56);
                leg('Collar','soleCap',x(.027,4.03),ankle-.19,-2.29,4.03,.72,4.58);
            }
            if([0,3,6].includes(id))leg('Tongue','trainer',x(.99,1.9),ankle-.16,-2.39,1.9,1.65,.47,4);
            if([3,5,9].includes(id))leg('Strap','strap',x(.19,3.54),29.72,-2.52,3.54,.55,.49);
            leg('Toe',cap,x(.05,3.94),id===2?30.19:29.98,-2.98,3.94,1.48,1.33);
            leg('Tread',high||id%2?'rubber':'sole',x(.025,4.04),31.26,-3.03,4.04,.74,5.38,3);
        });
        emit('shoe'+id,boxes,1);
    }
}
function extras(emit){
    for(let id=1;id<=11;id++){
        const {copy,body,head,boxes,pair}=part();
        switch(id){
        case 1: case 4:{
            const mat=id===1?'frame':'brass';
            const width=id===1?2.96:2.71,thick=id===1?.34:.27;
            pair((s,x)=>{
                head('Bridge rim',mat,x(.43,width),4.59,-4.85,width,thick,.24);
                head('Lower rim',mat,x(.43,width),6.89,-4.86,width,thick,.25);
                for(const a of [.43,.43+width-thick])head('Rim',mat,x(a,thick),4.59+thick,-4.84,thick,2.3-thick,.26);
                head('Arm',mat,x(3.88,.29),5.07,-4.54,.29,.37,4.33);
                head('Hinge',mat,x(.39+width,4.16-width),4.96,-4.74,4.16-width,.46,.61);
            });
            head('Bridge',mat,-.47,5.16,-4.8,.94,.33,.32);break;
        }
        case 2:copy(lev,b=>/headband|brass slider|earpad|headphone cup|ear cup/i.test(b.name));
            for(const b of boxes){
                if(b.name==='Earpad')b.from[0]+=.025;
                if(b.name==='Padded headband')b.from[1]-=.028;
            }
            break;
        case 3:copy(mira,b=>/crossbody|strap keeper|satchel|flap|clasp/i.test(b.name));break;
        case 5:copy(mira,b=>/petals|pollen|leaf|barrette/i.test(b.name));
            head('Grip','leaf',3.24,2.58,-4.71,.81,.82,1.04);break;
        case 6:
            body('Scarf','scarf',-3.88,8.05,-3.13,7.76,1.76,6.07);
            body('Scarf tail','scarf',-.21,9.13,-3.31,2.39,6.21,1.19);
            for(let i=0;i<3;i++)body('Tassel','wool',.08+i*.76,15.13,-3.19,.39,.86,.62,3,true);
            break;
        case 7:pair((s,x)=>{
            head('Stud','gold',x(4.23,.44),6.33,-1.93,.44,.69,.75,3);
            head('Drop','jewel',x(4.36,.41),6.93,-1.94,.41,.81,.79,3);
        });break;
        case 8:
            body('Rucksack','suede',-3.77,9.64,2.11,7.54,8.96,3.25);
            body('Front pocket','suede',-3.18,13.73,4.89,6.36,3.84,1.58);
            body('Zip','gold',-3.03,14.11,6.36,6.06,.37,.31);
            pair((s,x)=>body('Webbing','strap',x(2.64,.87),8.19,-2.82,.87,7.25,5.79));break;
        case 9:
            head('Turned brim','ribbed',-5.09,1.29,-5.17,10.18,1.66,10.28);
            head('Cap','braid',-4.98,-1.81,-5.02,9.96,3.37,9.98);
            head('Cap crown','braid',-3.85,-2.54,-3.77,7.7,1.24,7.45);break;
        case 10:
            body('Camera','frame',-2.53,13.62,-3.96,5.06,3.45,1.89);
            body('Lens','lenses',-.97,14.11,-4.75,2.38,2.33,1.14,4);
            body('Viewfinder','metal',-1.61,13.05,-3.31,1.46,.68,.94);
            pair((s,x)=>body('Lanyard','strap',x(1.65,.46),8.53,-2.99,.46,5.31,1.17));
            break;
        case 11:
            head('Band','duty',-4.95,.64,-5.07,9.9,1.35,10.13);
            head('Patrol cap','navy',-5.03,-1.83,-5.16,10.06,2.59,10.32);
            head('Visor','duty',-4.29,1.79,-6.29,8.58,.44,2.24);
            head('Piping','ivory',-4.92,.83,-5.13,9.84,.24,.31);
            break;
        }
        emit('extra'+id,boxes,[6,8,9].includes(id)?8:1);
    }
}
module.exports={tops,bottoms,shoes,extras};

