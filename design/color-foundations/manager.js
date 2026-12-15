// Local only. Read-only inspection never creates Figma objects.
const {modes,primitives,semantic,components}=data
const prefix='Incrio Colors / '
const names=['Semantic','Semantic dark','Semantic light contrast','Semantic dark contrast']
const keys=Object.keys(semantic).concat(Object.keys(components))
const rgb=h=>({r:parseInt(h.slice(0,2),16)/255,g:parseInt(h.slice(2,4),16)/255,b:parseInt(h.slice(4),16)/255})
const json=JSON.stringify
function unique(list,name){
  const hits=list.filter(n=>n.name===name)
  if(hits.length>1)throw Error('Ambiguous name: '+name)
  return hits[0]
}
function signature(v){
  if(typeof v==='number')return String(v)
  if(v.type==='VARIABLE_ALIAS')return v.id
  return [v.r,v.g,v.b,v.a===undefined?1:v.a].map(x=>Math.round(x*255)).join(',')
}
function typography(t){
  return json([t.fontName.family,t.fontName.style,t.fontSize,t.lineHeight.value,t.letterSpacing.value])
}
async function operate({task,mode,role,apply,ids=[]}){
  const page=unique(figma.root.children,'Brand Identity')
  if(!page)throw Error('Open the Incrio file containing Brand Identity.')
  const collections=await figma.variables.getLocalVariableCollectionsAsync()
  const vars=await figma.variables.getLocalVariablesAsync()
  const styles=await figma.getLocalTextStylesAsync()
  const roles=specs.map(([name])=>unique(styles,'Incrio/'+name))
  const isSpec=task==='spec'
  const index=isSpec?0:modes.indexOf(mode)
  const notes=[]
  const get=name=>unique(collections,name)
  const find=(c,name)=>c&&unique(vars.filter(v=>v.variableCollectionId===c.id),name)
  if(task==='approve'){
    await page.loadAsync()
    const pending=page.children.filter(n=>modes.some((label,i)=>
      n.getPluginData('proof')==='proof-'+i&&n.name==='Incrio / Color / '+label+' • For review'&&!n.locked))
    if(apply)for(const f of pending)f.name=f.name.replace(' • For review',' • Approved')
    return pending.length+' color proof labels '+(apply?'approved.':'to approve. No color changes.')
  }
  if(task==='all'){
    const reports=[]
    for(const name of modes)reports.push(await operate({task:'proof',mode:name,apply}))
    return reports.join('\n')
  }
  if(task==='check'){
    const owned=vars.filter(v=>collections.some(c=>c.id===v.variableCollectionId&&c.name.startsWith(prefix)))
    const values=owned.flatMap(v=>Object.values(v.valuesByMode))
    let mismatch=0
    const base=get(prefix+'Primitive')
    function compare(c,id,key,expected){
      const v=find(c,key)
      const actual=v&&v.valuesByMode[id]
      if(!actual||signature(actual)!==expected)mismatch++
    }
    for(const [k,h] of Object.entries(primitives))compare(base,base&&base.defaultModeId,k,signature(rgb(h)))
    for(const [i,label] of modes.entries()){
      const c=get(prefix+names[i])||get(prefix+names[0])
      const id=c&&(unique(c.modes,label)||{}).modeId
      for(const [k,v] of Object.entries(semantic))compare(c,id,k,(find(base,v[i])||{}).id)
      for(const [k,v] of Object.entries(components))compare(c,id,k,(find(c,v)||{}).id)
    }
    await page.loadAsync()
    const proofs=page.children.filter(n=>n.getPluginData('proof').startsWith('proof-'))
    return 'Proof IDs: '+proofs.map(n=>n.id).join('  ')+'\nDesktop · '+figma.root.name+' · '+roles.filter(Boolean).length+'/6 styles. '+owned.length+' colors, '+values.filter(v=>v.type==='VARIABLE_ALIAS').length+' aliases. '+mismatch+' missing or different values.\n'+collections.map(c=>c.name+' '+c.modes.length).join('\n')
  }

  if(task==='syncLayout'){
    const report=await operate({task:'layout',mode,apply})
    if(!apply)return report+' Then refresh layout diagrams and approve existing color labels.'
    const labels=await operate({task:'approve',mode,apply})
    const proof=await operate({task:'spec',mode,apply})
    return proof+'\n'+report+labels
  }
  if(task==='type'){
    for(const [i,[name,size,line,weight,spacing]] of specs.entries()){
      const font={family:'Inter',style:weight===600?'Semi Bold':'Regular'}
      if(roles[i]){
        if(typography(roles[i])!==json(['Inter',font.style,size,line,spacing]))notes.push('Preserved '+name)
        continue
      }
      await figma.loadFontAsync(font)
      notes.push('Missing '+name)
      if(apply){
        const t=figma.createTextStyle()
        t.name='Incrio/'+name
        t.fontName=font
        t.fontSize=size
        t.lineHeight={unit:'PIXELS',value:line}
        t.letterSpacing={unit:'PERCENT',value:spacing}
      }
    }
    return notes.join('\n')||'All six styles present.'
  }
  if(task==='colors'||task==='layout'){
    const isColor=task==='colors'
    const relevant=collections.filter(c=>isColor?c.name.startsWith(prefix):c.name==='Incrio / Layout')
    if(!apply)return (isColor?'Four appearances · native modes where available, separate collections otherwise.':'Layout numeric variables only.')+'\nExisting: '+relevant.map(c=>c.name).join(', ')+'\nMissing values will be added. Edited values are protected.'
    let created=0,updated=0
    function collection(name){
      let c=get(name)
      if(!c){c=figma.variables.createVariableCollection(name);collections.push(c)}
      return c
    }
    function put(c,name,id,value){
      const type=isColor?'COLOR':'FLOAT'
      let v=find(c,name)
      const fresh=!v
      if(!v){v=figma.variables.createVariable(name,c,type);vars.push(v);created++}
      if(v.resolvedType!==type)throw Error('Type conflict: '+name)
      const previous=v.valuesByMode[id],key='baseline_'+id.replace(/[^a-zA-Z0-9]/g,'_')
      const baseline=v.getPluginData(key)
      if(!fresh&&previous!==undefined&&signature(previous)!==signature(value)){
        if(signature(previous)!==baseline){notes.push('Preserved '+name);return v}
      }
      if(fresh||previous===undefined||signature(previous)!==signature(value)){
        v.setValueForMode(id,value)
        updated++
      }
      v.setPluginData(key,signature(value))
      return v
    }
    if(!isColor){
      const c=collection('Incrio / Layout')
      for(const [k,n] of Object.entries(layout))put(c,k,c.defaultModeId,n)
    }else{
      const base=collection(prefix+'Primitive')
      const refs={}
      for(const [name,h] of Object.entries(primitives))refs[name]=put(base,name,base.defaultModeId,rgb(h))
      const main=collection(prefix+names[0])
      const rename=(c,label)=>{
        if(c.modes[0].name===label)return
        if(c.modes.length!==1||c.variableIds.length)throw Error('Unrecognized mode in '+c.name)
        c.renameMode(c.defaultModeId,label)
      }
      rename(main,modes[0])
      for(const [i,label] of modes.entries()){
        let c=get(prefix+names[i])||main
        let id=(unique(c.modes,label)||{}).modeId
        if(!id&&c===main){
          try{id=c.addMode(label)}
          catch(e){
            if(!/limit|maximum|plan|modes|upgrade/i.test(String(e)))throw e
            c=collection(prefix+names[i])
          }
        }
        if(!id){rename(c,label);id=c.defaultModeId}
        const map={}
        for(const [k,aliases] of Object.entries(semantic)){
          map[k]=put(c,k,id,figma.variables.createVariableAlias(refs[aliases[i]]))
        }
        for(const [k,target] of Object.entries(components))put(c,k,id,figma.variables.createVariableAlias(map[target]))
      }
    }
    return created+' variables added. '+updated+' values written.\n'+notes.join('\n')
  }
  if(index<0)throw Error('Choose an appearance.')
  const c=get(prefix+names[index])||get(prefix+names[0])
  const m=c&&unique(c.modes,mode)
  if(!m)throw Error('Sync color tokens first.')
  function appearance(i){
    const collection=get(prefix+names[i])||get(prefix+names[0])
    const target=collection&&unique(collection.modes,modes[i])
    if(!target)throw Error('Missing appearance: '+modes[i])
    return {collection,target}
  }
  function paint(k,i=index){
    const v=find(appearance(i).collection,k)
    if(!v)throw Error('Missing '+k)
    return figma.variables.setBoundVariableForPaint({type:'SOLID',color:rgb(primitives[semantic[components[k]||k][i]])},'color',v)
  }
  if(['icons','iconGuide','layoutStatus'].includes(task)){
    return iconOperation({task,ids,apply,page,roles,paint,appearance})
  }
  if(task==='bind'){
    const selected=figma.currentPage.selection
    const n=selected[0]
    if(selected.length!==1||!('fills' in n)||n.fills===figma.mixed||n.fills.length!==1||n.fills[0].type!=='SOLID')throw Error('Select one solid-fill layer.')
    for(let a=n;a;a=a.parent){
      if(a.locked||a.type==='INSTANCE'||/logo|incrio[.\-]|shared initial|shared i |brand identity|typography|color and themes|wordmark|lockup/i.test(a.name))throw Error('Protected artwork, instance or locked layer.')
    }
    if(!apply)return 'Change the selected fill on '+n.name+' to '+role+'. Native modes inherit from its parent. Split collections use '+mode+'.'
    n.fills=[figma.variables.setBoundVariableForPaint(n.fills[0],'color',find(c,role))]
    return 'Bound '+n.name+' to '+role
  }
  if(!isSpec&&!['proof','widget'].includes(task))throw Error('Unknown operation.')
  if(roles.some(t=>!t))throw Error('Check typography first.')
  await page.loadAsync()
  const key=task+'-'+index
  const old=page.children.filter(n=>n.type==='SECTION'&&n.name.startsWith('Color and themes /'))
  if(task==='proof'&&old.some(n=>n.children.some(f=>f.name===mode)))throw Error('Existing legacy proof found. Preserved without duplicating.')
  const title=isSpec?'Incrio / Layout foundations':'Incrio / '+(task==='widget'?'Widget':'Color')+' / '+mode
  const prior=page.children.find(n=>n.getPluginData('proof')===key)
  if(!prior&&page.children.some(n=>n.name===title||n.name.startsWith(title+' • ')))throw Error('Unmanaged proof exists.')
  const items=[]
  const numbers=get('Incrio / Layout')
  const measure=v=>typeof v==='string'?layout[v]:v
  if(isSpec){
    for(const [name,value] of Object.entries(layout)){
      const v=find(numbers,name)
      if(!v||v.valuesByMode[numbers.defaultModeId]!==value)throw Error('Check layout variable '+name)
    }
    for(const o of diagrams)items.push(o)
  }else board(o=>{
    if(task==='widget'){
      if(o.x<32||o.x>=222||o.y<486||o.y>=676)return
      o.x-=32;o.y-=486
    }
    items.push(o)
  },()=>mode)
  for(const o of items)paint(o.c,o.mode)
  if(!apply)return (prior?'Refresh untouched layers in ':'Create ')+title
  await Promise.all(roles.map(t=>figma.loadFontAsync(t.fontName)))
  const frame=prior||figma.createFrame()
  if(!prior){
    page.appendChild(frame)
    frame.x=Math.max(0,...page.children.filter(n=>n!==frame).map(n=>n.x+n.width))+120
    frame.y=-331
    frame.resize(isSpec?1200:task==='widget'?190:584,isSpec?specHeight:task==='widget'?190:1300)
    frame.fills=[]
    frame.name=title+" • Approved"
    frame.setPluginData('proof',key)
    frame.setExplicitVariableModeForCollection(c,m.modeId)
  }
  if(isSpec&&prior&&frame.height!==specHeight){
    if(frame.locked||frame.width!==1200||frame.height!==2540)throw Error('Custom frame size preserved. Review layout bounds.')
    frame.resize(1200,specHeight)
  }
  const snapshot=n=>json([n.name,n.x,n.y,n.width,n.height,n.fills,n.cornerRadius,n.characters,n.textStyleId,n.visible,n.locked,n.rotation])
  const existing=new Map(frame.children.map(n=>[n.getPluginData('slot'),n]))
  let skipped=0
  for(const [i,o] of items.entries()){
    const slot='slot'+i
    let n=existing.get(slot)
    if(n){
      if(frame.locked||n.locked||snapshot(n)!==n.getPluginData('baseline')){skipped++;continue}
    }else{
      if(frame.getPluginData(slot)){skipped++;continue}
      n=o.t?figma.createText():figma.createRectangle()
      frame.appendChild(n)
      n.setPluginData('slot',slot)
      frame.setPluginData(slot,'managed')
    }
    const desired=json(o)
    if(n.getPluginData('source')===desired)continue
    n.name=o.t||o.c
    if(o.t){await n.setTextStyleIdAsync(roles[o.style].id);n.characters=o.t}
    else{
      n.resize(measure(o.w),measure(o.h))
      n.cornerRadius=measure(o.r)
      if(isSpec)for(const [field,key] of [['width',o.w],['height',o.h],['cornerRadius',o.r]]){
        if(typeof key==='string')n.setBoundVariable(field,find(numbers,key))
      }
    }
    n.x=o.x;n.y=o.y;n.fills=[paint(o.c,o.mode)]
    if(o.mode!==undefined){
      const {collection,target}=appearance(o.mode)
      if(collection.modes.length>1)n.setExplicitVariableModeForCollection(collection,target.modeId)
    }
    n.setPluginData('baseline',snapshot(n))
    n.setPluginData('source',desired)
  }
  if(isSpec){
    await figma.setCurrentPageAsync(page)
    const samples=frame.children.filter(n=>n.y>=2540)
    figma.viewport.scrollAndZoomIntoView(samples.length?samples:[frame])
    const overflow=frame.children.filter(n=>n.x<0||n.y<0||n.x+n.width>1200.1||n.y+n.height>specHeight+.1)
    return 'Layout '+frame.id+' · '+frame.children.length+' layers · '+skipped+' skipped · '+overflow.length+' out of bounds. '+Object.keys(layout).length+' values verified.'
  }
  return title+' · '+skipped+' edited or deleted layers skipped.'
}
figma.showUI(__html__,{width:400,height:490})
figma.ui.postMessage({keys,modes,icons:iconData.catalog.map(item=>item.id)})
let ticket='',busy=false
figma.ui.onmessage=async msg=>{
  if(busy)return
  busy=true
  try{
    const request=json([msg.task,msg.mode,msg.role,msg.ids,figma.currentPage.id,figma.currentPage.selection.map(n=>[n.id,'fills' in n?n.fills:null])])
    if(msg.apply&&ticket!==request)throw Error('Selection changed. Inspect again.')
    ticket=''
    const message=await operate(msg)
    if(msg.apply&&msg.task==='all'){
      const page=unique(figma.root.children,'Brand Identity')
      await figma.setCurrentPageAsync(page)
      figma.viewport.scrollAndZoomIntoView(page.children.filter(n=>n.getPluginData('proof').startsWith('proof-')))
    }
    if(!msg.apply&&msg.task!=='check')ticket=request
    figma.ui.postMessage({message,ready:!!ticket})
  }catch(e){figma.ui.postMessage({message:String(e),ready:false})}
  finally{busy=false}
}
