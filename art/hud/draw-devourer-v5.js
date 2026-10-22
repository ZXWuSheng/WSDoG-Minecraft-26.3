if(Project.uuid!=="00a5bb3d-74fa-6870-a7d5-c2d8077e2ea3"||Cube.all.length!==0||Texture.all.length!==0)throw Error("Wrong or nonempty HUD project");
Undo.initEdit({elements:[],textures:[],outliner:true});
Project.texture_width=512;Project.texture_height=96;
const made=[];
function canvas(){const c=document.createElement("canvas");c.width=512;c.height=96;return c}
function polygon(g,points,color,stroke){g.beginPath();points.forEach((p,i)=>i?g.lineTo(p[0],p[1]):g.moveTo(p[0],p[1]));g.closePath();g.fillStyle=color;g.fill();if(stroke){g.lineWidth=1.5;g.strokeStyle=stroke;g.stroke()}}
function line(g,points,color,width=1){g.beginPath();points.forEach((p,i)=>i?g.lineTo(p[0],p[1]):g.moveTo(p[0],p[1]));g.strokeStyle=color;g.lineWidth=width;g.stroke()}
function gem(g,x,y,r,color){polygon(g,[[x,y-r],[x+r*.7,y],[x,y+r],[x-r*.7,y]],color,"#18213d");line(g,[[x-r*.4,y],[x,y-r*.6],[x+r*.4,y]],"#e2fcff")}
function makeTexture(name,c){const t=new Texture({name:name+".png",render_mode:"emissive",render_sides:"double"}).fromDataURL(c.toDataURL()).add(false);made.push(t);Blockbench.writeFile("E:/无声无息/彩蛋boss：神明吞噬者/src/main/resources/assets/devourer_of_gods/textures/gui/"+name+".png",{content:c.toDataURL(),savetype:"image"});return t}
const frame=canvas(),g=frame.getContext("2d");
g.imageSmoothingEnabled=false;

const metal=g.createLinearGradient(0,15,0,80);metal.addColorStop(0,"#9b94b5");metal.addColorStop(.3,"#4c4d6c");metal.addColorStop(.55,"#262a46");metal.addColorStop(1,"#665077");
g.save();g.shadowColor="#7b3db4";g.shadowBlur=8;
polygon(g,[[76,31],[116,22],[166,27],[217,21],[278,26],[334,19],[390,25],[439,26],[474,34],[495,47],[478,65],[443,75],[391,71],[337,78],[277,73],[219,77],[165,71],[112,76],[77,65]],"#0a0c1d");
g.restore();
polygon(g,[[77,33],[117,25],[166,30],[218,25],[278,29],[335,23],[391,28],[440,29],[471,36],[485,47],[473,62],[442,71],[391,67],[337,74],[277,69],[219,73],[165,67],[111,72],[78,62]],metal,"#a596bb");
polygon(g,[[82,36],[112,32],[444,32],[468,38],[479,48],[467,61],[444,65],[111,65],[82,61]],"#11182c","#79718f");
polygon(g,[[87,39],[112,35],[443,35],[465,40],[471,48],[463,59],[442,62],[112,62],[87,58]],"#080f24","#53738d");
const opening=[[87,38],[123,36],[437,36],[465,40],[471,48],[463,59],[442,62],[112,62],[87,58]];
g.save();g.globalCompositeOperation="destination-out";polygon(g,opening,"#ffffff");g.restore();
line(g,[[87,38],[123,36],[437,36],[464,39]],"#62647d",1.6);
line(g,[[87,62],[128,64],[431,64],[464,61]],"#a36bea",1.7);
const plates=[
{p:[[86,29],[105,20],[123,19],[149,30],[140,37],[118,32],[100,36]],edge:[[94,28],[107,23],[121,22],[139,29]],cut:[[108,26],[120,25],[133,30]]},
{p:[[149,30],[169,18],[202,22],[220,30],[207,35],[185,29],[168,35]],edge:[[159,28],[172,22],[199,25],[211,30]],cut:[[177,25],[192,27],[186,30]]},
{p:[[219,28],[238,17],[266,20],[281,31],[268,35],[246,29],[233,34]],edge:[[230,27],[240,21],[262,23],[271,29]],cut:[[245,24],[255,24],[261,29]]},
{p:[[286,29],[309,18],[332,14],[350,27],[339,34],[316,29],[303,35]],edge:[[297,27],[312,22],[330,18],[341,26]],cut:[[314,25],[329,22],[333,27]]},
{p:[[355,28],[375,20],[405,24],[425,34],[405,36],[383,29],[370,35]],edge:[[366,27],[378,24],[401,27],[415,33]],cut:[[381,27],[394,29],[391,32]]},
{p:[[424,30],[440,23],[461,28],[475,39],[462,40],[445,33],[435,37]],edge:[[434,30],[443,27],[458,31],[467,37]],cut:[[444,30],[455,34]]}
];
for(let i=0;i<plates.length;i++){const p=plates[i];polygon(g,p.p,metal,"#14182c");line(g,p.edge,"#b1a6c4",1.6);line(g,p.cut,i%2?"#ac73db":"#74c6d5",1.2)}
const fins=[
[[106,23],[104,9],[112,15],[124,22]],
[[174,21],[181,5],[182,17],[196,24]],
[[240,20],[243,10],[250,17],[264,24]],
[[315,21],[329,3],[327,17],[340,25]],
[[380,24],[385,9],[388,21],[405,28]],
[[442,27],[450,15],[452,26],[462,32]]
];
for(const p of fins){polygon(g,p,"#424c68","#141c31");line(g,[p[0],p[1],p[2]],"#a4a7c6",1.5)}
const bottoms=[
[[89,65],[108,60],[129,66],[145,78],[126,75],[110,69],[98,73]],
[[147,65],[170,60],[193,66],[212,81],[193,76],[176,69],[160,75]],
[[216,65],[237,60],[260,65],[279,79],[260,76],[244,70],[228,76]],
[[286,66],[311,60],[333,68],[350,85],[331,77],[315,72],[300,78]],
[[356,65],[378,60],[400,67],[418,79],[400,75],[384,70],[369,75]],
[[424,64],[441,61],[459,65],[473,74],[455,72],[440,68],[432,72]]
];
for(let i=0;i<bottoms.length;i++){polygon(g,bottoms[i],"#3c3655","#11172a");const p=bottoms[i];line(g,[p[0],p[1],p[2],p[3]],"#8a7ca5",1.5);line(g,[[p[1][0]+3,p[1][1]+4],[p[2][0]-4,p[2][1]+2]],i%2?"#9d66d6":"#6dafc8",1.2)}
for(const x of [120,247,386]){gem(g,x,30,3,"#54d9df")}
polygon(g,[[465,30],[482,24],[498,26],[487,32],[480,40],[489,42],[496,49],[487,55],[480,59],[486,67],[498,72],[480,74],[465,65],[473,57],[477,49],[473,40]],"#2e344f","#9b90b3");
polygon(g,[[480,27],[491,27],[482,34],[477,43],[483,47],[477,53],[475,61],[485,70],[480,70],[469,62],[475,50],[472,38]],"#515572","#17192f");
line(g,[[488,27],[480,33],[476,40]],"#c1bbce",1.5);
line(g,[[477,58],[481,67],[489,71]],"#bc9fcc",1.5);
gem(g,481,49,8,"#803cb6");gem(g,481,49,4,"#80f5eb");
line(g,[[104,70],[118,75],[128,74]],"#497789");
line(g,[[298,75],[311,79],[322,77]],"#7953a0");
g.save();g.translate(53,48);g.rotate(-Math.PI/2);g.translate(-53,-48);
polygon(g,[[32,45],[73,45],[86,63],[80,78],[76,94],[30,94],[25,78],[20,63]],"#11162c","#576184");
polygon(g,[[29,58],[43,46],[62,46],[78,59],[72,77],[65,91],[41,91],[32,77]],"#32394f","#8b83ad");
for(let j=0;j<4;j++){
 const y=61+j*8;
 polygon(g,[[31+j*2,y],[44,y-5],[52,y],[43,y+7],[34+j*2,y+7]],j%2?"#414359":"#50516b","#1d2338");
 polygon(g,[[75-j*2,y],[62,y-5],[54,y],[63,y+7],[72-j*2,y+7]],j%2?"#414359":"#50516b","#1d2338");
 line(g,[[34+j*2,y],[43,y-2],[48,y+1]],"#7f82aa",1.5);
 line(g,[[72-j*2,y],[63,y-2],[58,y+1]],"#7f82aa",1.5);
}
polygon(g,[[43,13],[63,13],[76,39],[67,60],[54,72],[39,61],[28,39]],"#050b18","#454569");
polygon(g,[[36,29],[44,25],[48,35],[44,44],[48,51],[41,56],[35,44]],"#5b2765");
polygon(g,[[70,29],[62,25],[58,35],[62,44],[58,51],[65,56],[71,44]],"#5b2765");
for(let j=0;j<4;j++){
 const y=29+j*7;
 polygon(g,[[36+j,y],[43+j,y+1],[49,y+8],[40+j,y+4]],"#dd6edb","#7b3d92");
 polygon(g,[[70-j,y],[63-j,y+1],[57,y+8],[66-j,y+4]],"#dd6edb","#7b3d92");
}
polygon(g,[[44,56],[54,50],[64,56],[59,65],[53,70],[47,64]],"#354863","#7579a8");
gem(g,53,61,6,"#78eee4");
polygon(g,[[45,1],[35,11],[28,23],[22,38],[22,51],[29,61],[35,55],[32,43],[35,29],[40,14]],"#252b43","#0e1326");
polygon(g,[[45,1],[36,13],[31,28],[28,42],[30,51],[27,49],[26,37],[30,22],[37,10]],"#727a99","#8d8daf");
line(g,[[41,7],[34,22],[30,39],[31,48]],"#bbc2d6",1.5);
polygon(g,[[61,1],[71,11],[78,23],[84,38],[84,51],[77,61],[71,55],[74,43],[71,29],[66,14]],"#252b43","#0e1326");
polygon(g,[[61,1],[70,13],[75,28],[78,42],[76,51],[79,49],[80,37],[76,22],[69,10]],"#727a99","#8d8daf");
line(g,[[65,7],[72,22],[76,39],[75,48]],"#bbc2d6",1.5);
polygon(g,[[31,17],[25,20],[19,35],[16,47],[24,58],[27,51],[23,43],[26,29]],"#343852","#777795");
polygon(g,[[75,17],[81,20],[87,35],[90,47],[82,58],[79,51],[83,43],[80,29]],"#343852","#777795");
polygon(g,[[23,51],[12,45],[17,62],[25,69],[29,62]],"#4a4d66","#9390af");
polygon(g,[[83,51],[94,45],[89,62],[81,69],[77,62]],"#4a4d66","#9390af");
line(g,[[25,55],[24,61],[29,65]],"#65c6dc",1.4);
line(g,[[81,55],[82,61],[77,65]],"#65c6dc",1.4);
polygon(g,[[37,25],[43,20],[46,23],[40,28],[35,34]],"#54d9e3","#1d506b");
polygon(g,[[69,25],[63,20],[60,23],[66,28],[71,34]],"#54d9e3","#1d506b");
line(g,[[37,28],[42,24]],"#b4fff6",1.7);line(g,[[69,28],[64,24]],"#b4fff6",1.7);
polygon(g,[[35,68],[42,65],[48,71],[45,80],[37,77]],"#203b54","#6ba2bf");
polygon(g,[[71,68],[64,65],[58,71],[61,80],[69,77]],"#203b54","#6ba2bf");
line(g,[[38,71],[43,69],[44,75]],"#65e4df",1.5);
line(g,[[68,71],[63,69],[62,75]],"#65e4df",1.5);
gem(g,53,79,7,"#b266d7");gem(g,53,79,3,"#a7ffff");
polygon(g,[[28,76],[21,72],[25,87],[33,94],[35,86]],"#434459","#8981a5");
polygon(g,[[78,76],[85,72],[81,87],[73,94],[71,86]],"#434459","#8981a5");
line(g,[[34,89],[43,85],[49,91]],"#9391b7");line(g,[[72,89],[63,85],[57,91]],"#9391b7");
g.restore();
const frameT=makeTexture("devourer_frame",frame);
const empty=canvas();polygon(empty.getContext("2d"),opening,"#080f24");makeTexture("devourer_empty",empty);

function energy(name,purple){
 const c=canvas(),q=c.getContext("2d"),grad=q.createLinearGradient(0,38,0,61);
 grad.addColorStop(0,purple?"#f4a1e9":"#86f7ee");grad.addColorStop(.18,purple?"#a250d2":"#36b3cf");grad.addColorStop(.48,purple?"#421363":"#173b73");grad.addColorStop(.73,purple?"#7821a2":"#4b4094");grad.addColorStop(1,purple?"#c571dd":"#818bdf");
 q.save();q.beginPath();opening.forEach((p,i)=>i?q.lineTo(...p):q.moveTo(...p));q.closePath();q.clip();
 q.fillStyle=grad;q.fillRect(87,35,385,28);
 for(let j=0;j<5;j++){
  const pts=[];for(let x=85;x<474;x+=5)pts.push([x,48+Math.sin(x*.034+j*1.15)*4+Math.sin(x*.07+j)*2]);
  q.shadowBlur=3;q.shadowColor=purple?"#d359ed":"#6de7f2";
  line(q,pts,purple?["#e887ff80","#8f55df70","#ffa1db55","#8d57d450","#c263eb66"][j]:["#6ff5ef88","#67afdf66","#9278ff66","#58c4dd66","#c2f7ff55"][j],j===0?1.7:.7);
 }
 q.shadowBlur=0;
 for(let j=0;j<51;j++){const x=91+(j*73)%369,y=40+(j*17)%19;q.fillStyle=j%4===0?"#e3ffffaa":purple?"#dca1f655":"#a5deff55";q.fillRect(x,y,j%5===0?2:1,1)}
 line(q,[[87,40],[463,40]],purple?"#ffd7ff44":"#d2fff544",1);
 line(q,[[87,60],[466,60]],purple?"#d984f466":"#9ba2ff55",1);
 q.restore();
 return {texture:makeTexture(name,c),canvas:c};
}
const blue=energy("devourer_energy_blue",false),purple=energy("devourer_energy_purple",true);
const crack=canvas(),cg=crack.getContext("2d");
for(const x of [130,231,330,430]){
 line(cg,[[x,27],[x+4,32],[x-2,36],[x+7,39]],"#0b061b",4);
 line(cg,[[x,27],[x+4,32],[x-2,36],[x+7,39]],"#fa9bff",1.4);
 line(cg,[[x+12,65],[x+7,69],[x+12,74]],"#e577ed",1.4)
}
const cracksT=makeTexture("devourer_cracks",crack);
const preview=canvas(),pg=preview.getContext("2d");pg.drawImage(blue.canvas,0,0);pg.drawImage(frame,0,0);const previewT=makeTexture("devourer_preview",preview);
const plate=new Cube({name:"血条成品预览_512x96",from:[-32,-6,0],to:[32,6,.1],autouv:0,shade:false}).init();
Object.values(plate.faces).forEach(f=>{f.texture=null});
plate.faces.south.texture=previewT.uuid;plate.faces.south.uv=[0,0,512,96];plate.faces.north.texture=previewT.uuid;plate.faces.north.uv=[512,0,0,96];
Canvas.updateAll();
Undo.finishEdit("修复血槽曲线尾端填充与顶部青色溢出",{elements:[plate],textures:made,outliner:true});
previewT.select();
JSON.stringify({project:Project.uuid,textures:made.map(t=>({name:t.name,uuid:t.uuid})),cubes:Cube.all.length})
