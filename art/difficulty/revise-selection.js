// Executed through Blockbench MCP. The caller supplies the approved HUD PNG as a data URL.
(async () => {
const uuid='b539d3fa-8604-bfda-0172-8d0dcebcd4d5';
if(Project.uuid!==uuid || Texture.all.length!==10) throw Error('Wrong difficulty project');
const root='E:/无声无息/彩蛋boss：神明吞噬者/';
const source=new Image(); source.src='__SOURCE_DATA__'; await source.decode();
if(Project.uuid!==uuid) throw Error('Project changed while loading source');
const canvas=(w,h)=>Object.assign(document.createElement('canvas'),{width:w,height:h});
const stroke=(g,points,color,width=1)=>{g.beginPath();points.forEach(([x,y],i)=>i?g.lineTo(x,y):g.moveTo(x,y));g.strokeStyle=color;g.lineWidth=width;g.stroke();};
const colors=['#77e5e4','#9abffc','#c296fa','#ecafff'];
const portraits=[];
for(let tier=0;tier<4;tier++){
 const c=canvas(80,80),g=c.getContext('2d'),color=colors[tier];
 const halo=g.createRadialGradient(40,40,12,40,40,39);
 halo.addColorStop(0,color+'50');halo.addColorStop(.7,color+'18');halo.addColorStop(1,color+'00');g.fillStyle=halo;g.fillRect(0,0,80,80);
 // Lightning is a separate runtime mesh, never baked into the portrait.
 g.imageSmoothingEnabled=false;
 // Original WSDoG HUD head, including the approved open jaws and armour.
 g.save();g.translate(40,40);g.rotate(Math.PI/2);
 g.drawImage(source,0,0,99,96,-36,-33,69,67);g.restore();
 if(tier===3){
  g.globalCompositeOperation='screen';g.globalAlpha=.22;
  const energy=g.createRadialGradient(42,30,1,42,30,16);energy.addColorStop(0,'#f6bfff');energy.addColorStop(1,'#8f32e000');g.fillStyle=energy;g.fillRect(24,12,36,36);
  g.globalAlpha=1;g.globalCompositeOperation='source-over';
 }
 portraits.push(c);
}
const changed=Texture.all.filter(t=>/^sigil_/.test(t.name)||t.name==='preview.png');
const plane=Cube.all.find(c=>c.name==='UI layout preview (editable textures at left)');
if(!plane)throw Error('Missing preview plane');
Undo.initEdit({textures:changed,bitmap:true,elements:[plane]});
for(let i=0;i<4;i++){
 const data=portraits[i].toDataURL();Texture.all.find(t=>t.name==='sigil_'+i+'.png').fromDataURL(data);
 Blockbench.writeFile(root+'src/main/resources/assets/wsdog/textures/gui/difficulty/sigil_'+i+'.png',{content:data,savetype:'image'});
}
const c=canvas(1000,600),g=c.getContext('2d');
const img=name=>Texture.all.find(t=>t.name===name+'.png').canvas;
g.imageSmoothingEnabled=false;g.drawImage(img('panel'),0,0,1000,600);
g.textAlign='center';g.textBaseline='top';
let title=g.createLinearGradient(370,0,630,0);title.addColorStop(0,'#77e5e4');title.addColorStop(1,'#c296fa');
g.font='22px Microsoft YaHei';g.fillStyle=title;g.fillText('神明吞噬者 · 难度选择',500,56);
g.font='17px Microsoft YaHei';g.fillStyle='#9fafc6';g.fillText('选择本次战斗难度',500,84);
for(let i=0;i<4;i++){
 const x=44+i*230;g.drawImage(img(i?'card':'card_selected'),x,124,222,200);
 g.save();g.translate(x+51,136);g.scale(120/80,120/80);
 for(const side of [-1,1]){
  const points=[];
  for(let k=0;k<=14;k++){
   const u=k/14,r=22+10*Math.sin(u*Math.PI)+(k%2?1.8:-1.8);
   const px=40+side*r,py=6+u*67;points.push([px,py]);
   if(k>1&&k<13&&(k+i)%4===0){const tx=Math.max(3,Math.min(77,px+side*(3+i*.6)));stroke(g,[[px,py],[tx,py+4],[tx-side*1.5,py+8]],colors[i]+'88',.7);}
  }
  g.shadowColor=colors[i];g.shadowBlur=3;stroke(g,points,colors[i]+'cc',1);g.shadowBlur=0;
 }
 g.restore();
 g.drawImage(portraits[i],x+51,136,120,120);
 g.font='21px Microsoft YaHei';g.fillStyle=i?'#d6c6ec':'#a5f2e9';g.fillText(['正常','普通','困难','炼狱'][i],x+111,264);
 g.font='18px monospace';g.fillStyle='#adbdd3';g.fillText([1000,2000,6000,12000][i]+' HP',x+111,288);
}
g.font='17px Microsoft YaHei';g.fillStyle='#cfc3e1';g.fillText('原版毕业装备 · 早期 1000 血基线',500,344);
g.fillStyle='#b8d8e5';g.fillText('头 / 体 / 火球 / 激光：16 / 4 / 7 / 12',500,370);
g.fillStyle='#b5a4c9';g.fillText('身体承伤 20% · 灼烧 2 / 0.5 秒',500,394);
g.fillStyle='#8496ae';g.fillText('单人血量 · 二阶段直伤 ×1.5 · 世界难度仍生效',500,418);
g.fillText('确认后准备 20.5 秒 · 取消不召唤',500,448);
g.drawImage(img('button'),260,476,176,48);g.drawImage(img('button_hover'),448,476,292,48);
g.fillStyle='#d1cce6';g.fillText('取消',348,492);g.fillText('确认召唤',594,492);
Texture.all.find(t=>t.name==='preview.png').fromDataURL(c.toDataURL());
plane.from[1]=-9.6;plane.to[1]=9.6;
const previewTexture=Texture.all.find(t=>t.name==='preview.png');
plane.faces.south.uv=[0,0,previewTexture.uv_width,previewTexture.uv_height];Canvas.updateAll();
Blockbench.writeFile(root+'art/difficulty/preview.png',{content:c.toDataURL(),savetype:'image'});
Undo.finishEdit('Separate centred portraits from animated bilateral lightning');
Blockbench.writeFile(Project.save_path,{content:Codecs.project.compile()});Project.saved=true;
return {uuid:Project.uuid,portraits:4,source:Project.save_path};
})()
