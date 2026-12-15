// Icon-only operations. No component library publication or Android output.
async function iconOperation({task,ids,apply,page,roles,paint,appearance}){
  await page.loadAsync()
  const selected=iconData.catalog.filter(item=>ids.includes(item.id))
  const {items,width,height}=iconData.proof
  const masters=new Map()
  const layoutFrame=page.children.find(n=>n.getPluginData('proof')==='spec-0')
  const pending=layoutFrame&&!layoutFrame.locked&&layoutFrame.name==='Incrio / Layout foundations • For review'
  const approveLayout=()=>{
    if(pending)layoutFrame.name='Incrio / Layout foundations • Approved'
  }
  if(task==='layoutStatus'){
    if(apply)approveLayout()
    return pending?(apply?'Layout marked approved.':'Approve the managed layout frame label only.'):'No pending managed layout label.'
  }
  if(task==='icons'&&!selected.length)throw Error('Select at least one icon.')
  const prefix='Incrio / Icon / '
  // Registry IDs survive manual renaming and movement. Never replace an unknown object.
  async function lookup(key,name){
    const id=page.getPluginData(key)
    const existing=id&&await figma.getNodeByIdAsync(id)
    if(existing&&!existing.removed)return existing
    const matches=page.findAll(n=>n.type!=='INSTANCE'&&(n.getPluginData('asset')===key||n.name===name))
    if(matches.length>1||matches.some(n=>n.getPluginData('asset')!==key))throw Error('Name conflict: '+name)
    if(matches.length)return matches[0]
    if(id)throw Error('A managed item was removed. Restore it before syncing: '+name)
    return null
  }
  function register(n,key,name){
    n.name=name
    n.setPluginData('asset',key)
    page.setPluginData(key,n.id)
  }
  const place=(n,w,h)=>{
    page.appendChild(n)
    n.x=Math.max(0,...page.children.filter(o=>o!==n).map(o=>o.x+o.width))+120
    n.y=-331
    n.resize(w,h)
  }
  function tint(node,key,i){
    if(appearance(i).collection.modes.length>1){
      const {collection,target}=appearance(i)
      node.setExplicitVariableModeForCollection(collection,target.modeId)
    }
    const paths=node.findAll(n=>n.type==='VECTOR')
    if(!paths.length)throw Error('Missing vector geometry: '+node.name)
    for(const path of paths)path.fills=[paint(key,i)]
  }
  const required=task==='icons'?selected:iconData.catalog
  for(const {id} of required){
    const master=await lookup('symbol-'+id,prefix+id)
    if(master){
      if(master.type!=='COMPONENT')throw Error('Unexpected asset type: '+id)
      masters.set(id,master)
    }
  }
  const missing=required.filter(item=>!masters.has(item.id))
  if(task==='icons'){
    const title='Incrio / Iconography masters'
    let frame=await lookup('icon-masters',title)
    if(frame&&frame.locked)throw Error('Icon masters frame is locked.')
    paint('Text/Primary',0)
    if(!apply)return missing.length+' new masters · '+masters.size+' preserved.\n'+missing.map(o=>o.id).join(', ')
    if(!missing.length)return 'No changes. Preserved '+masters.size+' masters.'
    if(!frame){
      frame=figma.createFrame()
      place(frame,392,296)
      register(frame,'icon-masters',title)
      frame.fills=[paint('Surface/Card',0)]
      frame.clipsContent=false
    }
    for(const item of missing){
      const {id,svg}=item
      const index=iconData.catalog.findIndex(entry=>entry.id===id)
      const glyph=figma.createNodeFromSvg(svg)
      const master=figma.createComponent()
      try{
        frame.appendChild(master)
        master.resize(24,24)
        master.x=40+(index%5)*72
        master.y=40+Math.floor(index/5)*88
        master.fills=[]
        master.appendChild(glyph)
        glyph.name='Glyph'
        glyph.x=0;glyph.y=0
        glyph.constraints={horizontal:'SCALE',vertical:'SCALE'}
        for(const n of glyph.findAll(n=>n.type==='VECTOR'))n.constraints={horizontal:'SCALE',vertical:'SCALE'}
        tint(master,'Text/Primary',0)
        master.description=item.description+' · '+(item.mirror?'Mirror in RTL':'Keep in RTL')+' · Material Symbols Rounded'
        master.exportSettings=[{format:'SVG'}]
        register(master,'symbol-'+id,prefix+id)
      }catch(error){master.remove();throw error}
    }
    await figma.setCurrentPageAsync(page)
    figma.viewport.scrollAndZoomIntoView([frame])
    return missing.length+' added · '+masters.size+' preserved.'
  }
  if(missing.length)throw Error('Generate missing icons first: '+missing.map(item=>item.id).join(', '))
  const title='Incrio / Iconography 06.1 • For review'
  const existing=await lookup('icon-proof',title)
  if(existing){
    if(apply){
      await figma.setCurrentPageAsync(page)
      figma.viewport.scrollAndZoomIntoView([existing])
    }
    return 'Review already exists. Existing layers preserved.'
  }
  if(roles.some(s=>!s))throw Error('Missing typography. Inspect the six Incrio styles.')
  for(const o of items)paint(o.ink,o.mode)
  if(!apply)return 'Build one editable review with all four appearances using existing masters.'
  await Promise.all(roles.map(s=>figma.loadFontAsync(s.fontName)))
  const frame=figma.createFrame()
  try{
    place(frame,width,height)
    frame.fills=[]
    for(const o of items){
      const n=o.id?masters.get(o.id).createInstance():o.t?figma.createText():figma.createRectangle()
      frame.appendChild(n)
      if(o.id){
        if(o.px!==24)n.rescale(o.px/24)
        tint(n,o.ink,o.mode)
      }else{
        if(o.t){await n.setTextStyleIdAsync(roles[o.style].id);n.characters=o.t}
        else{n.resize(o.w,o.h);n.cornerRadius=o.r}
        n.name=o.t||o.ink
        const {collection,target}=appearance(o.mode)
        if(collection.modes.length>1)n.setExplicitVariableModeForCollection(collection,target.modeId)
        n.fills=[paint(o.ink,o.mode)]
      }
      n.x=o.x;n.y=o.y
      if(o.rtl&&iconData.catalog.find(item=>item.id===o.id).mirror)
        n.relativeTransform=[[-1,0,o.x+o.px],[0,1,o.y]]
    }
    register(frame,'icon-proof',title)
  }catch(error){frame.remove();throw error}
  await figma.setCurrentPageAsync(page)
  figma.viewport.scrollAndZoomIntoView([frame])
  return 'Review ready. Check the weight, alignment, RTL pair and four appearances.'
}
