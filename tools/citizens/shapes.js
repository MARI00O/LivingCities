// R36. Player coordinates face north, X runs left to right on the front view.
// Y is measured down from the crown. Each box gets a dedicated UV island.
const joints = {head:[0,8,0],body:[0,8,0],right_arm:[-5,10,0],left_arm:[5,10,0],
                right_leg:[-1.9,20,0],left_leg:[1.9,20,0]};
function design(mira) {
    const boxes=[];
    let joint='head';
    function box(name, cloth, x,y,z, w,h,d, density=2) {
        const size=[w,h,d], map=size.map(v=>Math.max(1,Math.round(v*density)));
        boxes.push({name,cloth,joint,from:[x,y,z],size,map});
    }
    function pair(fn){for(const i of [-1,1]) fn(i,(x,w)=>i>0?x:-x-w,i>0?'left':'right')}
    box('Portrait','face',-4,0,-4,8,8,8);
    box('Nape','hair',-4.25,.25,3.54,8.5,mira?7.88:6.14,1.08);
    box('Fringe roots','hair',-4.18,.08,-4.32,8.36,2.1,1.04);
    box('Crown','crown',-4.24,-.47,-4.23,8.48,1.33,8.62);
    pair((i,side)=>{
        box('Temple','hair',side(3.79,.79),.23,-4.03,.79,5.08,8.24);
        box('Behind the ear','hair',side(3.61,.91),3,.25,.91,mira?5.22:3.26,4.14);
        box('Sideburn','hair',side(3.67,1),2.77,-4.1,1,mira?5.28:3.11,1.45);
        box('Ear','skin',side(3.98,.49),5.24,-2.14,.49,1.72,1.93);
    });
    if(!mira){
        // Chunky asymmetric locks sweep across the forehead under the headband.
        box('Sweep','hair',-3.77,-.73,-3.85,4.36,1.05,4.22);
        box('Part','hair',1.22,-.62,-3.97,2.52,1.04,3.4);
        box('Cowlick','hair',-2.9,-1,-3.44,2.14,.58,1.91);
        box('Back lock','hair',-.75,-.7,1.13,3.93,.74,2.86);
        for(const [x,y,z,w,end] of [[-4.04,.66,-4.69,1.34,4.03],[-3.13,.14,-4.83,1.58,3.12],
             [-2.26,.43,-4.68,1.7,3.74],[-1.28,-.12,-4.94,1.47,4.41],[-.44,.42,-4.76,1.43,5.11],
             [.72,.45,-4.53,1.03,2.76],[1.56,.33,-4.79,1.54,3.62],[2.65,.91,-4.67,1.48,4.37]])
            box('Swept fringe','bang',x,y,z,w,end-y,1.35);
        box('Fringe tip','bang',-.19,4.05,-4.61,.72,1.69,.83);
        box('Padded headband','graphite',-4.59,-1.05,-.96,9.18,.76,1.77);
        box('Headband inlay','ocean',-3.25,-1.13,-.66,6.5,.18,1.21);
        pair((i,side)=>{
            box('Headband arch','graphite',side(4.18,.82),-.48,-.91,.82,3.77,1.64);
            box('Brass slider','metal',side(4.61,.55),2.17,-.65,.55,2.43,1.18);
            box('Earpad','rubber',side(4.16,1.07),3.7,-2.04,1.07,3.83,3.79);
            box('Headphone cup','graphite',side(4.89,.93),4.09,-1.78,.93,3.14,3.25);
            box('Ear cup inset','disc',side(5.79,.25),4.53,-1.24,.25,2.15,2.15,4);
        });
    }else{
        box('Side part','crown',-.72,-.74,-3.88,4.52,.88,6.33);
        box('Side part','crown',-3.83,-.63,-3.79,2.76,.86,6.53);
        for(const [x,y,z,w,end] of [[-4.04,.45,-4.68,1.1,5.63],[-3.27,.13,-4.79,1.32,4.03],
            [-2.39,.06,-4.61,1.08,3.52],[-1.02,.12,-4.47,.94,2.8],[-.47,-.15,-4.66,1.21,3.79],
            [.41,.12,-4.86,1.55,4.33],[1.62,.31,-4.73,1.49,4.14],[2.85,.54,-4.65,1.38,4.95]])
            box('Curtain bangs','bang',x,y,z,w,end-y,1.26);
        pair((i,side)=>{
            box('Face frame','hair',side(3.27,1.15),3.77,-4.43,1.15,4.41,1.62);
            box('Wave','hair',side(3.91,.92),1.14,-3.34,.92,3.01,2.4);
            box('Ear stud','gold',side(4.37,.35),6.21,-1.84,.35,.72,.72,3);
            box('Side wave','hair',side(4.16,.85),2.15,.06,.85,5.76,3.72);
            box('Back wave','hair',side(1.38,2.54),1.91,3.96,2.54,6.32,1.05);
        });
        // A small enamel daisy, visible in profile.
        box('Leaf','leaf',2.52,2.88,-4.89,1.16,.55,.49);
        box('Leaf','leaf',3.76,1.42,-4.76,.7,1.41,.56);
        box('Petals','ivory',3.22,1.93,-5.17,.77,2.24,.74);
        box('Petals','ivory',2.53,2.64,-5.23,2.14,.78,.72);
        box('Pollen','gold',3.17,2.6,-5.38,.84,.83,.47);
        box('Leaf','leaf',4.24,2.87,-4.04,.46,.91,1.49);
        box('Barrette','metal',4.54,2.94,-3.22,.31,.52,1.72,3);
    }
    joint='body';
    if(!mira){
        box('Tee','ivory',-3.91,8,-2.03,7.82,11.56,4.07);
        box('Bomber back','jacket',-4,8.12,1,8,10.89,1.51);
        box('Hood','fleece',-3.68,7.79,1.61,7.36,3.32,2.41);
        box('Hood point','fleece',-2.66,10.26,2.21,5.32,1.94,1.46);
        pair((i,side)=>{
            box('Varsity front',i>0?'patch':'jacket',side(.93,3.15),8.09,-2.46,3.15,10.81,4.13);
            box('Snap placket',i>0?'snaps':'seam',side(.74,.58),9.06,-2.72,.58,9.56,.86,3);
            if(i>0)box('Chest pocket flap','ocean',1.64,11.02,-2.62,2.1,.74,.34);
            box('Welt','ocean',side(2.21,1.48),15.94,-2.63,1.48,.55,.36);
            box('Hood fold','fleece',side(1.32,2.49),7.88,-2.79,2.49,1.34,4.77);
            box('Hood turn','ivory',side(.69,1.57),8.62,-2.87,1.57,1.02,1.39);
            box('Drawstring','lace',side(.9,.26),9.37,-2.92,.26,i>0?2.36:3.06,.28,4);
        });
        box('Knit waistband','stripe',-4.02,18.42,-2.54,8.04,1.28,5.08,3);
        box('Tee hem','ivory',-3.85,19.65,-2.18,7.7,.73,4.4);
    }else{
        box('Fair Isle jumper','knit',-3.97,8,-2.26,7.94,9.76,4.54);
        box('Roll neck','rib',-3.12,7.89,-2.54,6.24,1.69,4.98,3);
        box('Roll neck bottom','rib',-2.12,9.51,-2.46,4.24,.69,1.02);
        box('Gathered skirt','check',-3.98,17.42,-2.31,7.96,3.12,4.62);
        box('Jumper hem','wine',-4.06,16.91,-2.53,8.12,1.44,5.06);
        box('Skirt folds','check',-4.25,20.18,-2.56,8.5,2.25,5.12);
        for(let i=0;i<4;i++){
            const x=-4+i*2.15;
            for(let s of [-1,1])box('Knife pleat','fold',x,18.34,s<0?-2.68:2.17,1.49,4.39,.54);
        }
        // The long sections hang from the shoulders so they never sweep through the arms on a head turn.
        box('Long hair','hair',-4.05,7.63,2.23,8.1,6.75,2.28);
        for(const [x,dy,z,w] of [[-4.32,7.9,3.01,1.69],[-2.85,9.42,3.55,1.95],[-1.18,10.2,3.27,2.29],[.96,8.83,3.48,1.63],[2.46,7.7,2.92,1.99]]){
            box('Back tresses','hair',x,7.94+x*.02,z,w,dy,1.33);
            box('Taper','bang',x+.31,7.28+dy,z-.13,w-.59,1.52,1.14);
        }
        pair((i,side)=>{
            let len=i<0?5.38:6.05;
            box('Front tress','hair',side(2.7,1.56),7.72,-4.09,1.56,len,1.89);
            box('Front curl','hair',side(2.13,1.39),9.43,-4.34,1.39,len-.05,1.39);
            box('Front tip','bang',side(2.37,.82),8.91+len,-4.05,.82,1.56,1.08);
        });
        for(let i=0;i<8;i++)box('Crossbody strap','strap',2.56-i*.86,8.6+i*1.12,-2.93-i*.009,1.1,1.29,.49);
        box('Strap keeper','gold',-.29,12.41,-3.05,1.12,.65,.37);
        box('Satchel','leather',-4.51,16.19,-4.01,4.31,3.94,1.69);
        box('Flap','flap',-4.62,16.03,-4.26,4.53,2.22,1.44,3);
        box('Clasp','buckle',-2.98,17.69,-4.45,1.21,1.18,.42,4);
    }
    pair((i,side,name)=>{
        joint=name+'_arm';
        const w=mira?3.14:4.08, sleeve=mira?'knit':'canvas';
        box('Fingers','skin',side(4.07,w-.45),16.02,-1.85,w-.45,3.89,3.65);
        box('Sleeve',sleeve,side(3.91,w),8.03,-2.19,w,8.75,4.38);
        box('Shoulder',mira?'wine':'canvas',side(3.93,w+.08),7.95,-2.26,w+.08,1.86,4.52);
        box('Loose fold',mira?'wine':'canvas',side(3.94,w+.18),15.15,-2.36,w+.18,1.84,4.72);
        box('Cuff',mira?'cuff':'stripe',side(4.01,w-.18),16.85,-2.07,w-.18,1.42,4.14,3);
        if(!mira) box('Sleeve tape','stripe',side(3.94,w+.09),10.32,-2.29,w+.09,1.56,4.58,3);
        joint=name+'_leg';
        if(mira){
            box('Tights','stocking',side(.13,3.54),20,-1.78,3.54,9.42,3.56);
            box('Knit sock','rib',side(.14,3.58),25.71,-1.91,3.58,1.98,3.82,3);
            box('Boot','boot',side(.09,3.71),27.13,-2.06,3.71,4.27,4.12,3);
            box('Pull loop','boot',side(1.48,.93),26.42,1.79,.93,1.71,.56);
            box('Boot collar','leather',side(.06,3.82),26.91,-2.19,3.82,.81,4.38);
            box('Toe cap','leather',side(.08,3.74),29.77,-2.89,3.74,1.72,1.53);
            box('Tread','rubber',side(.05,3.85),31.21,-2.95,3.85,.79,5.14);
        }else{
            box('Jeans','denim',side(.04,3.88),19.7,-2.04,3.88,8.74,4.08);
            box('Pocket','pocket',side(1.09,2.45),20.31,1.93,2.45,2.66,.35);
            box('Turn up','denimHem',side(.025,3.96),27.21,-2.22,3.96,1.59,4.44);
            box('High top','trainer',side(.13,3.78),28.52,-2.18,3.78,2.93,4.36,3);
            box('Tongue','trainer',side(.99,1.9),28.59,-2.36,1.9,1.66,.47,4);
            box('Toe box','ivory',side(.09,3.81),29.96,-2.95,3.81,1.49,1.93);
            box('Outsole','sole',side(.03,3.91),31.19,-3.01,3.91,.81,5.31,3);
        }
    });
    // Set the hinge inside the hem. A standard hip pivot pushes tights through the pleats.
    const bones=structuredClone(joints);
    if(mira)bones.left_leg[1]=bones.right_leg[1]=22.1;
    return {joints:bones,boxes};
}
module.exports=design;
