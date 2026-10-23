// Reproduce runtime parts from the separately saved Blockbench relief project.
// Existing elements are copied unchanged from the baseline; this is additive only.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
if(!process.argv.includes('--experimental-relief'))throw Error('The relief model was withdrawn by the user. Runtime uses the original model. Pass --experimental-relief only when deliberately revisiting the archived experiment.');
const root=path.resolve(__dirname,'..'),art=JSON.parse(fs.readFileSync(path.join(root,'art/archive/withdrawn-models/devourer-depth-v3.bbmodel'),'utf8'));
const baseline=path.join(root,'art/model-depth/baseline'),destination=path.join(root,'src/main/resources/assets/wsdog/models/item');
const results=[];
for(const [part,dz] of [['head',0],['jaw_left',0],['jaw_right',0],['body',20],['tail',40]]){
 const filename=part+'_model.json',base=JSON.parse(fs.readFileSync(path.join(baseline,filename),'utf8'));
 for(const [i,e] of base.elements.entries()){
  const c=art.elements.find(c=>c.name===part+'_base_'+i);assert(c,'Missing original cube');
  assert.deepEqual(c.from.map((v,a)=>v-(a===2?dz:0)),e.from,'Original from moved');
  assert.deepEqual(c.to.map((v,a)=>v-(a===2?dz:0)),e.to,'Original to moved');
  const rotation=[0,0,0];if(e.rotation)rotation['xyz'.indexOf(e.rotation.axis)]=e.rotation.angle;
  assert.deepEqual(c.rotation||[0,0,0],rotation,'Original rotation moved');
  for(const [face,data] of Object.entries(e.faces))assert.deepEqual(c.faces[face].uv,data.uv.map(v=>v*16),'Original UV changed');
 }
 const added=art.elements.filter(c=>c.name.startsWith(part+'_relief_')).map(c=>{
  const from=c.from.map((v,a)=>v-(a===2?dz:0)),to=c.to.map((v,a)=>v-(a===2?dz:0));
  assert(from.every((v,i)=>v<to[i]),'Inverted relief');
  const faces={};for(const [f,data] of Object.entries(c.faces))if(data.texture!==null){
   faces[f]={uv:data.uv.map(v=>v/16),texture:'#0'};if(data.rotation)faces[f].rotation=data.rotation;
  }
  const e={from,to,faces},rotation=c.rotation||[0,0,0],axes=rotation.map((v,i)=>v?i:-1).filter(i=>i>=0);
  assert(axes.length<=1,'Only one rotation axis is valid in Java item models');
  if(axes.length){const a=axes[0];e.rotation={angle:rotation[a],axis:'xyz'[a],origin:c.origin.map((v,i)=>v-(i===2?dz:0))};}
  return e;
 });
 const model={...base,elements:[...base.elements,...added]};
 fs.writeFileSync(path.join(destination,filename),JSON.stringify(model,null,2)+'\n');
 results.push({part,original:base.elements.length,added:added.length,total:model.elements.length});
}
console.log(JSON.stringify(results,null,2));
