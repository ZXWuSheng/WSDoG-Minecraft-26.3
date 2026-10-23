(() => {
if (Project.uuid !== 'b539d3fa-8604-bfda-0172-8d0dcebcd4d5' || Cube.all.length || Texture.all.length !== 9) throw Error('Wrong difficulty project or preview already present');
const root='E:/无声无息/彩蛋boss：神明吞噬者/art/difficulty/';
const c=document.createElement('canvas');c.width=512;c.height=320;const g=c.getContext('2d');
const img=name=>Texture.all.find(t=>t.name===name+'.png').canvas;
g.drawImage(img('panel'),0,0);g.textAlign='center';g.textBaseline='top';
const title=g.createLinearGradient(180,0,332,0);title.addColorStop(0,'#72e8df');title.addColorStop(1,'#cd8bec');
g.fillStyle=title;g.font='14px Microsoft YaHei';g.fillText('神明吞噬者 · 难度选择',256,29);
g.fillStyle='#96abc0';g.font='10px Microsoft YaHei';g.fillText('选择本次战斗难度',256,49);
for(let i=0;i<4;i++){
 const x=31+i*114;g.drawImage(img(i?'card':'card_selected'),x,77,108,135);
 g.drawImage(img('sigil_'+i),x+24,85,60,60);g.fillStyle=i?'#cbbce2':'#94eadb';g.font='13px Microsoft YaHei';g.fillText(['正常','普通','困难','炼狱'][i],x+54,174);
 g.fillStyle='#b6c6d8';g.font='11px monospace';g.fillText([1000,2000,6000,12000][i]+' HP',x+54,191);
}
g.font='11px Microsoft YaHei';g.fillStyle='#d2c6e0';g.fillText('原版毕业装备 · 早期 1000 血基线',256,224);
g.fillStyle='#adcbdc';g.fillText('头 / 体 / 火球 / 激光：16 / 4 / 7 / 12',256,241);
g.fillStyle='#a092be';g.fillText('身体承伤 20% · 灼烧 2 / 0.5 秒',256,256);
g.drawImage(img('button'),142,277,90,26);g.drawImage(img('button_hover'),238,277,142,26);g.fillStyle='#d8d6e7';g.fillText('取消',187,284);g.fillText('确认召唤',309,284);
Undo.initEdit({elements:[],textures:[],outliner:true});
const texture=new Texture({name:'preview.png',render_mode:'emissive',render_sides:'double'}).fromDataURL(c.toDataURL()).add(false);
const plane=new Cube({name:'UI layout preview (editable textures at left)',from:[-16,-10,0],to:[16,10,0],faces:{south:{uv:[0,0,512,320],texture:texture.uuid},north:{texture:null},east:{texture:null},west:{texture:null},up:{texture:null},down:{texture:null}}}).init();
plane.select();texture.select();
Undo.finishEdit('Add difficulty UI layout preview',{elements:[plane],textures:[texture],outliner:true});
Blockbench.writeFile(root+'preview.png',{content:c.toDataURL(),savetype:'image'});
Blockbench.writeFile(root+'wsdog-difficulty.bbmodel',{content:Codecs.project.compile()});Project.saved=true;
return {uuid:Project.uuid,source:root+'wsdog-difficulty.bbmodel',preview:root+'preview.png'};
})()
