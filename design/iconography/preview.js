const fs=require('fs')
const assert=require('node:assert/strict')
const proof=require('./board')
const {semantic,primitives,modes}=require('../color-foundations/tokens.json')
const type=require('../color-foundations/type.json')
const catalog=require('./catalog.json').map(item=>{
  const svg=fs.readFileSync(__dirname+'/'+item.id+'.svg','utf8').trim()
  assert(svg.includes('viewBox="0 -960 960 960"')&&/^<svg [^>]*><path d="[0-9a-zA-Z., -]+"\/><\/svg>$/.test(svg),item.id)
  return {...item,svg}
})
assert.equal(new Set(catalog.map(a=>a.svg)).size,catalog.length)
const {width,height,items}=proof
const seen=new Set()
let html='<meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Incrio · Iconography 06.1</title><body style="margin:auto;max-width:1224px;font-family:Inter,Arial,sans-serif"><svg width="100%" viewBox="0 0 '+width+' '+height+'">'
for(const o of items){
  const {x,y,mode,ink,w,h,r,t,style,id,px,rtl}=o
  const fill='#'+primitives[semantic[ink][mode]]
  assert(fill.length===7&&x>=0&&y>=0&&x+(w||px||0)<=width&&y+(h||px||0)<=height)
  if(id){
    const item=catalog.find(v=>v.id===id)
    const flip=rtl&&item.mirror
    const path=item.svg.match(/<path [^>]+>/)[0]
    html+='<g fill="'+fill+'" transform="translate('+(flip?x+px:x)+' '+(y+px)+') scale('+(flip?-px:px)/960+' '+px/960+')">'+path+'</g>'
    seen.add(id)
  }else if(t){
    const [,size,line,weight,tracking]=type[style]
    html+='<text x="'+x+'" y="'+(y+line/2+size*.35)+'" fill="'+fill+'" font-size="'+size+'" font-weight="'+weight+'" letter-spacing="'+tracking*size/100+'">'+t+'</text>'
  }else html+='<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" rx="'+r+'" fill="'+fill+'"/>'
}
assert.equal(seen.size,catalog.length)
for(const i of modes.keys())assert(items.some(o=>o.mode===i&&o.id==='widgets_selected'))
fs.writeFileSync(__dirname+'/index.html',html+'</svg>')
console.log(catalog.length+' icons verified · '+modes.length+' appearances')
module.exports={catalog,proof}
