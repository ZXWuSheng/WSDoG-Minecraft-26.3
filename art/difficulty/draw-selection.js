(() => {
if (Project.uuid !== 'b539d3fa-8604-bfda-0172-8d0dcebcd4d5' || Texture.all.length || Cube.all.length) throw Error('Wrong or nonempty difficulty project');
const root = 'E:/无声无息/彩蛋boss：神明吞噬者/';
const output = root + 'src/main/resources/assets/wsdog/textures/gui/difficulty/';
const made = [];
Undo.initEdit({elements: [], textures: [], outliner: true});
Project.texture_width = 512; Project.texture_height = 320;
function canvas(w,h) {const c=document.createElement('canvas');c.width=w;c.height=h;return c;}
function poly(g,p,fill,stroke) {g.beginPath();p.forEach(([x,y],i)=>i?g.lineTo(x,y):g.moveTo(x,y));g.closePath();g.fillStyle=fill;g.fill();if(stroke){g.strokeStyle=stroke;g.lineWidth=1;g.stroke();}}
function line(g,p,color,width=1) {g.beginPath();p.forEach(([x,y],i)=>i?g.lineTo(x,y):g.moveTo(x,y));g.strokeStyle=color;g.lineWidth=width;g.stroke();}
function gradient(g,x,y,w,h,colors) {const a=g.createLinearGradient(x,y,w,h);colors.forEach((c,i)=>a.addColorStop(i/(colors.length-1),c));return a;}
function gem(g,x,y,r,tint) {poly(g,[[x,y-r],[x+r*.65,y],[x,y+r],[x-r*.65,y]],'#11213c','#687b9d');poly(g,[[x,y-r+2],[x+r*.4,y],[x,y+r-2],[x-r*.4,y]],tint);line(g,[[x-r*.3,y],[x,y-r+3],[x+r*.2,y]],'#e7ffff');}
function plate(g,x,y,s,flip) {g.save();g.translate(x,y);g.scale(s,flip?-s:s);poly(g,[[-17,3],[-8,-3],[-2,-15],[2,-5],[14,1],[19,6],[5,5],[-3,9]],gradient(g,0,-15,0,10,['#b5a8d7','#555778','#282b46','#746088']),'#151b30');line(g,[[-15,3],[-7,-1],[-2,-12],[2,-4],[13,2]],'#a6a7c9');line(g,[[-5,4],[1,0],[8,3]],'#8c69b9');g.restore();}
function save(name,c) {const t=new Texture({name:name+'.png',render_mode:'emissive',render_sides:'double'}).fromDataURL(c.toDataURL()).add(false);made.push(t);Blockbench.writeFile(output+name+'.png',{content:c.toDataURL(),savetype:'image'});return t;}
const panel=canvas(512,320),g=panel.getContext('2d');
poly(g,[[30,16],[211,16],[232,4],[280,4],[301,16],[482,16],[500,36],[500,284],[482,304],[294,304],[277,316],[235,316],[218,304],[30,304],[12,284],[12,36]],'#050916','#4c446a');
poly(g,[[32,22],[480,22],[494,38],[494,282],[480,298],[32,298],[18,282],[18,38]],gradient(g,0,20,512,300,['#18233a','#101226','#171329','#090d1c']),'#77718e');
const nebula=g.createRadialGradient(256,140,8,256,140,230);nebula.addColorStop(0,'#5d347528');nebula.addColorStop(1,'#14274000');g.fillStyle=nebula;g.fillRect(22,24,468,272);
for(let i=0;i<57;i++){const x=32+(i*137%447),y=30+(i*67%260);g.fillStyle=i%3?'#9bc9ec12':'#d7b7ff29';g.fillRect(x,y,1,i%5===0?2:1);}
for(let i=0;i<12;i++){plate(g,40+i*39,19,.85,false);plate(g,40+i*39,301,.85,true);}
for(const x of [16,496]){line(g,[[x,54],[x,132],[x+(x<100?5:-5),160],[x,188],[x,266]],'#6b5b8b');for(const y of [60,160,260])gem(g,x,y,5,y===160?'#b28aff':'#72c8da');}
line(g,[[50,70],[168,70],[185,64]],'#5e4e80');line(g,[[327,64],[344,70],[462,70]],'#5e4e80');
gem(g,256,15,9,'#9ddfec');gem(g,256,305,7,'#c78ce9');save('panel',panel);
for(let selected=0;selected<2;selected++){
 const c=canvas(112,144),q=c.getContext('2d');
 poly(q,[[13,5],[99,5],[107,15],[107,127],[96,139],[16,139],[5,127],[5,15]],gradient(q,0,0,112,144,selected?['#253955','#29213d','#121629']:['#192037','#17192e','#0c1222']),selected?'#aa90d0':'#53506d');
 poly(q,[[18,10],[94,10],[102,18],[102,123],[93,134],[19,134],[10,123],[10,18]],'#0a12294a',selected?'#72ced3':'#353d56');
 for(let i=0;i<3;i++){plate(q,22+i*34,8,.65,false);plate(q,22+i*34,136,.65,true);}

 if(selected){q.shadowColor='#86e1f5';q.shadowBlur=6;line(q,[[7,35],[7,72]],'#72d7e4',2);q.shadowColor='#c57aff';line(q,[[105,75],[105,112]],'#c795ef',2);q.shadowBlur=0;gem(q,56,135,5,'#aee9f4');}
 save(selected?'card_selected':'card',c);
}
const colors=['#7de3e1','#9bb8f2','#c78ef2','#f0a3e8'];
for(let tier=0;tier<4;tier++){
 const c=canvas(80,80),q=c.getContext('2d'),color=colors[tier];
 q.shadowColor=color;q.shadowBlur=10;gem(q,40,39,19,color);q.shadowBlur=0;
 poly(q,[[11,25],[20,30],[27,17],[33,7],[31,26],[24,40],[30,56],[19,51],[12,36]],gradient(q,10,10,40,60,['#b6b2d4','#44465f','#7f6d9c']),'#171c30');
 poly(q,[[69,25],[60,30],[53,17],[47,7],[49,26],[56,40],[50,56],[61,51],[68,36]],gradient(q,70,10,40,60,['#b6b2d4','#44465f','#7f6d9c']),'#171c30');
 line(q,[[15,28],[21,34],[29,18],[31,13]],'#d3c6ee');line(q,[[65,28],[59,34],[51,18],[49,13]],'#d3c6ee');
 poly(q,[[28,38],[35,31],[40,36],[45,31],[52,38],[47,49],[40,56],[33,49]],'#111427','#9a85bc');
 line(q,[[30,40],[35,37],[38,40]],color,2);line(q,[[50,40],[45,37],[42,40]],color,2);
 for(let k=0;k<=tier;k++)gem(q,40+(k-tier/2)*12,67,4,color);
 for(let side of [-1,1])for(let k=0;k<tier;k++) {q.save();q.translate(40,39);q.scale(side,1);poly(q,[[21+k*5,-2+k*4],[26+k*5,-18+k*3],[26+k*5,5+k*4],[20+k*5,16+k*3]],'#555275','#a18dba');q.restore();}
 save('sigil_'+tier,c);
}
for(let hover=0;hover<2;hover++){
 const c=canvas(208,36),q=c.getContext('2d');
 poly(q,[[13,3],[195,3],[205,18],[195,33],[13,33],[3,18]],gradient(q,0,0,208,36,hover?['#2c5b70','#493262','#224554']:['#233648','#2b2541','#172d3d']),hover?'#b1c3e4':'#796b9b');
 line(q,[[18,6],[98,6]],hover?'#9ce9e8':'#5d9ba7');line(q,[[110,30],[190,30]],hover?'#d6a6f3':'#8b65ac');gem(q,12,18,5,hover?'#befaff':'#83bccb');gem(q,196,18,5,hover?'#e4b7ff':'#b788cf');save(hover?'button_hover':'button',c);
}
Undo.finishEdit('Draw original WSDoG difficulty interface', {elements: [], textures: made, outliner: true});
Project.save_path=root+'art/difficulty/wsdog-difficulty.bbmodel';
Blockbench.writeFile(Project.save_path,{content:Codecs.project.compile()});
Project.saved=true;
return {project:Project.uuid,textures:made.map(t=>t.name),source:Project.save_path};
})()
