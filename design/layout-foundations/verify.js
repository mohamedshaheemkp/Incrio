const assert=require('node:assert/strict')
const {tokens:t,shapes,value,height}=require('./code')
for(const [key,n] of Object.entries(t)){
  if(/^(Space|Size|Icon|Touch)\//.test(key))assert.equal(n%4,0,key)
}
for(const [width,expected] of [[320,4],[599,4],[600,8],[839,8],[840,12],[1200,12],[1600,12]]){
  const size=width<t['Grid/mediumStart']?'compact':width<t['Grid/expandedStart']?'medium':'expanded'
  const grid=key=>t['Grid/'+size+key]
  const cols=grid('Columns'),gap=grid('Gap')
  assert.equal(cols,expected)
  const available=Math.min(width,t['Grid/maxWidth'])-2*grid('Margin')
  const col=(available-(cols-1)*gap)/cols
  assert(4*col+3*gap>=t['Size/cardMin'])
}
for(const o of shapes){
  assert(o.x>=0&&o.y>=0)
  if(!o.text){
    assert(o.x+value(o.w)<=1200&&o.y+value(o.h)<=height)
    assert(value(o.r)<=Math.min(value(o.w),value(o.h))/2+.001)
  }
}
const pitches=shapes.filter(o=>o.text&&o.text.endsWith('px pitch')).map(o=>parseInt(o.text,10))
assert.deepEqual(pitches,[3,8,6])
assert(t['Touch/minimum']>=48&&t['Touch/gap']>=8)
console.log('Layout checks passed. 7 widths, 3 pitches, target sizes and diagram bounds.')
