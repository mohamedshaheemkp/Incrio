const fs=require('fs'),assert=require('assert').strict
const {primitives,semantic,components,modes}=require('./tokens.json')
const board=require('./board')
const styles=require('./type.json')
const rows=[]
function luminance(hex){
  return hex.match(/../g).reduce((sum,byte,i)=>{
    const v=parseInt(byte,16)/255
    return sum+[.2126,.7152,.0722][i]*(v<=.04045?v/12.92:((v+.055)/1.055)**2.4)
  },0)
}
const keys=Object.keys(semantic)
assert.equal(new Set(Object.values(primitives)).size,Object.keys(primitives).length)
for(const refs of Object.values(semantic))assert.equal(refs.length,4)
for(const key of Object.values(components))assert(keys.includes(key))
let html='<meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Incrio · Approved colors</title><style>body{font:16px Inter,Arial,sans-serif;margin:32px auto;max-width:1200px;padding:12px}main{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,500px),1fr));gap:20px}svg{width:100%}td,th{padding:8px;text-align:left}table{width:100%}article{overflow:auto}</style><h1>Incrio / Color foundations</h1><p>All four appearances approved · sRGB · <a href="contrast.csv">Contrast results</a></p><main>'
for(const [i,mode] of modes.entries()){
  const color=k=>primitives[semantic[components[k]||k][i]]
  function test(f,b,graphic=false){
    const a=luminance(color(f))+.05,c=luminance(color(b))+.05
    const ratio=Math.max(a/c,c/a),min=graphic?(i<2?3:4.5):(i<2?4.5:7)
    if(/^(Text\/Primary|Counter\/Value|Widget\/Label|Widget\/Count|Counter\/On widget)$/.test(f))
      assert(ratio>=7,mode+' · '+f+' on '+b+' below 7:1')
    rows.push([mode,f,b,color(f),color(b),ratio.toFixed(3),min,ratio>=min?'PASS':'FAIL'])
  }
  for(const b of keys.filter(k=>k.startsWith('Surface/'))){
    for(const f of keys){
      if(/^(Text|Feedback|Counter)\//.test(f))test(f,b)
      if(/^(Border\/(Control|Focus)|Action\/(Default|Hover|Pressed))$/.test(f))test(f,b,true)
    }
  }
  for(const state of ['Default','Hover','Pressed'])test('Action/On','Action/'+state)
  test('Action/On disabled','Action/Disabled')
  test('Widget/Count','Widget/Surface')
  test('Widget/Label','Widget/Surface')
  test('Button/Label','Button/Fill')
  test('Field/Outline','Surface/Card',true)
  test('Field/Focus','Surface/Canvas',true)
  test('Text/Primary','Tracker/Selected')
  test('Counter/On widget','Widget/Surface')
  html+='<svg viewBox="0 0 584 1300">'
  board(o=>{
    const fill='#'+color(o.c)
    if(o.t){
      const [,sz,lh,w,ls]=styles[o.style]
      html+='<text x="'+o.x+'" y="'+(o.y+lh/2+sz*.35)+'" fill="'+fill+'" font-size="'+sz+'" font-weight="'+w+'" letter-spacing="'+ls*sz/100+'">'+o.t+'</text>'
    }else html+='<rect x="'+o.x+'" y="'+o.y+'" width="'+o.w+'" height="'+o.h+'" rx="'+o.r+'" fill="'+fill+'"/>'
  },()=>mode)
  html+='</svg>'
}
const fails=rows.filter(r=>r.at(-1)==='FAIL')
assert(!fails.length,JSON.stringify(fails))
html+='</main><article><table><tr><th>Role<th>'+modes.join('<th>')
for(const [key,refs] of Object.entries(semantic))html+='<tr><td>'+key+refs.map(p=>'<td><span style="color:#'+primitives[p]+';background:#808080">■</span> '+p).join('')
html+='</table></article><h2>Component aliases</h2>'+Object.entries(components).map(([a,b])=>a+' → '+b).join('<br>')
fs.writeFileSync(__dirname+'/index.html',html)
fs.writeFileSync(__dirname+'/contrast.csv','Mode,Foreground,Background,Ink,Surface,Ratio,Minimum,Result\n'+rows.map(r=>r.join(',')).join('\n')+'\n')
for(const m of modes)console.log(m,...[false,true].map(g=>Math.min(...rows.filter(r=>r[0]===m&&([3,4.5][modes.indexOf(m)<2?0:1]===r[6])===g).map(r=>+r[5]))))
console.log(rows.length,'passed')
