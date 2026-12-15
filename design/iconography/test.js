// Offline integration test. No connection to a Figma account or file.
const assert=require('node:assert/strict')
const vm=require('node:vm'),fs=require('node:fs')
const iconData=require('./preview')
const nodes=new Map()
function create(type){
  const meta=new Map()
  const n={id:String(nodes.size+1),name:'',type,children:[],x:0,width:0,
    getPluginData:k=>meta.get(k)||'',setPluginData:(k,v)=>meta.set(k,v),
    appendChild(child){this.children.push(child)},
    resize(w,h){this.width=w;this.height=h},rescale(){},remove(){},
    setTextStyleIdAsync(){},findAll(fn){return this.children.flatMap(c=>[...(fn(c)?[c]:[]),...c.findAll(fn)])},
    createInstance(){const instance=create('INSTANCE');instance.appendChild(create('VECTOR'));return instance}}
  nodes.set(n.id,n)
  return n
}
const page=create('PAGE')
page.loadAsync=async()=>{}
const layout=create('FRAME')
layout.setPluginData('proof','spec-0')
layout.name='Incrio / Layout foundations • For review'
page.appendChild(layout)
const figma={
  createText:()=>create('TEXT'),createRectangle:()=>create('RECTANGLE'),
  createFrame:()=>create('FRAME'),createComponent:()=>create('COMPONENT'),
  createNodeFromSvg(){const g=create('FRAME');g.appendChild(create('VECTOR'));return g},
  getNodeByIdAsync:id=>nodes.get(id),setCurrentPageAsync(){},loadFontAsync(){},viewport:{scrollAndZoomIntoView(){}}
}
const source=fs.readFileSync(__dirname+'/../color-foundations/icons.js','utf8')
const operation=vm.runInNewContext(source+'\niconOperation',{figma,iconData})
const run=(task,ids=[],apply=true)=>operation({page,task,ids,apply,roles:require('../color-foundations/type.json').map(([id])=>({id})),paint:k=>k,appearance:()=>({collection:{modes:[1]}})})
async function test(){
  const ids=iconData.catalog.map(o=>o.id)
  await run('layoutStatus',[],false)
  assert(layout.name.endsWith('For review'))
  await run('layoutStatus')
  assert(layout.name.endsWith('Approved'))
  await run('icons',ids,false)
  assert.equal(page.children.length,1)
  await run('icons',['add'])
  const original=page.findAll(n=>n.type==='COMPONENT')[0]
  original.name='Manual edit'
  await assert.rejects(run('iconGuide'),/missing icons/)
  await run('icons',ids)
  await run('iconGuide')
  const total=nodes.size
  await run('icons',ids)
  await run('iconGuide')
  assert.equal(nodes.size,total)
  assert.equal(original.name,'Manual edit')
  assert.equal(page.findAll(n=>n.type==='COMPONENT').length,ids.length)
  assert.equal(page.findAll(n=>n.relativeTransform).length,2)
  console.log('Offline checks passed: read-only inspection, subset, approval, manual edits, reruns and RTL.')
}
test().catch(e=>{console.error(e);process.exitCode=1})
