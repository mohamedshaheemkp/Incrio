const tokens=require('./tokens.json')
const groups={}
for(const [key,v] of Object.entries(tokens)){const [g,n]=key.split('/');if(!groups[g])groups[g]={};groups[g][n]=v}
const palette=require('../color-foundations/tokens.json')
const roles=['Surface/Canvas','Surface/Card','Text/Primary','Text/Secondary','Action/Default',
  'Surface/Selected','Border/Divider','Widget/Surface','Surface/Raised','Border/Control',
  'Feedback/Error','Widget/Count','Widget/Label','Border/Focus','Counter/Value']
const colors=palette.modes.map((_,i)=>roles.map(k=>palette.primitives[palette.semantic[k][i]]))
const height=3456
const shapes=[]
const R=(x,y,w,h,c=1,r=0)=>shapes.push({x,y,w,h,c,r})
const T=(x,y,text,style=2,c=2)=>shapes.push({x,y,text,style,c})
const styles=require('../color-foundations/type.json')
const value=v=>typeof v==='string'?tokens[v]:v
R(0,0,1200,height,0)
T(48,36,'Layout foundations',0);T(912,48,'INCRIO    /    FOR APPROVAL    •    DP',5,4)
T(48,106,'01    Spacing and sizing',1)
R(48,154,1104,160,1,'Radius/card')
Object.entries(groups.Space).forEach(([key,n],i)=>{
const x=76+i*97
if(n)R(x,242-n,'Space/'+key,'Space/'+key,4)
T(x,258,String(n),3)
})
T(48,338,'Minimum heights     /     Control 48     •     Field 56     •     Row 64          Let content grow with text.',2)
T(48,408,'02    Responsive grids',1)
const grids=[['compact',groups.Grid.compactColumns,360],['medium',groups.Grid.mediumColumns,720],['expanded',groups.Grid.expandedColumns,1080]]
grids.forEach(([name,n,w],i)=>{
const x=48+374*i,m=groups.Grid[name+'Margin'],g=groups.Grid[name+'Gap'],scale=320/w
R(x,456,356,222,1,16)
T(x+18,474,['Compact   < 600','Medium   600–839','Expanded   ≥ 840'][i],3)
const cw=(w-2*m-(n-1)*g)/n
for(let j=0;j<n;j++)R(x+18+(m+j*(cw+g))*scale,520,cw*scale,84,5)
T(x+18,626,n+' cols   /   '+m+' margin   /   '+g+' gutter',4)
})
T(48,702,'Scale drawings at 360, 720 and 1080 dp. Center the grid at 1200 dp maximum. Keep reading width ≤ 640 dp.',2)
T(48,774,'03    Shape and surface',1)
R(48,826,532,204,1,16)
Object.entries(groups.Radius).forEach(([k,n],i)=>{R(74+i*100,854,72,72,4,'Radius/'+k);T(74+i*100,946,k,3);T(74+i*100,972,String(n),4)})
R(604,826,548,204,1,16)
;['Canvas','Card','Raised','Selected'].forEach((k,i)=>{R(625,840+i*44,506,40,[0,1,8,5][i],8);T(642,850+i*44,k,3);T(820,850+i*44,['0 dp','0 dp   /   1 dp divider','1 dp   /   overlay 3 dp','Checkmark + tint'][i],4)})
T(48,1082,'04    Touch and focus',1);T(604,1082,'05    Safe areas',1)
R(48,1130,532,238,1,16)
Object.entries(groups.Icon).forEach(([k,n],i)=>{
let x=78+i*96
R(x,1166,'Touch/minimum','Touch/minimum',5,12)
R(x+(48-n)/2,1166+(48-n)/2,'Icon/'+k,'Icon/'+k,4,3)
T(x,1228,n+' dp',3)
})
T(76,1270,'48 × 48 minimum target   /   8 between targets',4)
R(76,1298,84,60,13,18);R(79,1301,78,54,1,15);R(82,1304,72,48,9,12);R(83,1305,70,46,1,11)
T(174,1318,'3 focus ring   /   3 gap   /   1 outline',4)
R(604,1130,548,238,1,16)
R(628,1150,120,198,2,16);R(636,1174,104,146,5,4);R(652,1190,72,114,1,4)
T(772,1156,'System bars + display cutout',3)
T(772,1200,'Apply content margins inside safe bounds.',4)
T(772,1240,'Consume insets once. Let the keyboard',4)
T(772,1264,'move actions above the bottom edge.',4)
T(772,1314,'Inset bands are illustrative.',4,3)
T(48,1418,'06    Widget bounds',1)
R(48,1474,1104,286,1,16)
;[[80,96,96],[240,190,96],[490,190,190]].forEach(([x,w,h])=>{
const y=1500,p=h===96?12:16
R(x,y,w===96?'Widget/short':'Widget/long',h===96?'Widget/short':'Widget/long',7,'Widget/fallbackRadius')
R(x+p,y+p,w-2*p,h-2*p,5,24-p)
T(x+p+8,y+p+8,p+' dp',3,7)
T(x,1712,w+' × '+h,3)
})
T(730,1512,'Launcher sizing',1)
T(730,1566,'Compact   /   count only',2)
T(730,1604,'Wide   /   optional activity label',2)
T(730,1642,'Square   /   label, count and mode',2)
T(730,1706,'8 dp between visible elements',4,3)
T(48,1800,'07    Counter fit',1)
R(48,1850,1104,244,1,'Radius/card')
// Equal pitch on both axes. These specimens use a 1x reference density.
const digits={'0':[14,17,17,17,17,17,14],'2':[14,17,1,6,8,16,31],'4':[2,6,10,18,31,2,2]}
function count(x,y,w,h,pad,str,kind="sample"){
  const cols=7*str.length-2
  const pitch=Math.floor(Math.min((w-2*pad)/cols,(h-2*pad)/7))
  if(pitch<2)throw Error('Counter does not fit')
  if(kind!=='app')R(x,y,w,h,7,'Widget/fallbackRadius')
  const left=x+(w-cols*pitch)/2,top=y+(h-7*pitch)/2
  Array.from(str).forEach((d,i)=>digits[d].forEach((bits,row)=>{
    for(let col=0;col<5;col++)if(bits&(16>>col)){
      R(left+(7*i+col+.12)*pitch,top+(row+.12)*pitch,.76*pitch,.76*pitch,kind==="app"?14:11,.38*pitch)
    }
  }))
  if(kind==="sample")T(x,y+h+16,pitch+' px pitch',3)
}
count(80,1890,96,96,12,'024')
count(218,1890,190,96,12,'024')
count(450,1890,190,96,12,'0024')
T(712,1888,'Use the full value',1)
T(712,1934,'Reserve label space before fitting the dots.',4)
T(712,1968,'Remove optional captions before digits.',4)
T(712,2002,'Never stretch a glyph to fill the width.',4)
T(80,2050,'At 1× density   /   5 × 7 cells per digit   /   2 empty columns between digits   /   diameter 76% of pitch',4,3)
T(48,2140,'08    Usage checks',1)
for(const [x,correct] of [[48,true],[612,false]]){
  R(x,2190,540,244,1,'Radius/card')
  T(x+24,2210,correct?'Correct   /   Room to tap':'Incorrect   /   Crowded targets',3,correct?4:10)
  const size=correct?48:24
  for(const i of [0,1]){
    const left=x+24+i*(size+(correct?8:2))
    R(left,2254,correct?'Touch/minimum':24,size,5,8)
    R(left+size/2-8,2254+size/2-2,16,4,4,2)
    if(i)R(left+size/2-2,2254+size/2-8,4,16,4,2)
  }
  T(x+170,2264,correct?'48 dp targets with an 8 dp gap':'24 dp icons used as entire targets',4)
  R(x+24,2322,492,88,8,8)
  R(x+24,2386,492,24,6)
  R(x+40,correct?2330:2356,120,48,correct?4:10,12)
  T(x+58,correct?2348:2370,'Action area',3,1)
  T(x+180,2348,correct?'Clears navigation inset':'Overlaps navigation inset',4)
}
T(48,2472,'4 dp spacing rhythm     /     Host sizes, insets and fine strokes are independent of the spacing scale.',4,3)

// Append specimens so the original diagram slots keep their identity.
T(48,2540,'09    Appearance follows Android',1)
T(48,2584,'Keep the active tracker and count when the system changes. Resolve each appearance independently.',2)
for(const [mode,label] of palette.modes.entries()){
  const x=48+mode*280
  T(x,2644,label,3)
  const start=shapes.length
  R(x,2680,264,400,9,17)
  R(x+1,2681,262,398,0,16)
  T(x+16,2704,'BASE    /    TRACKERS',5)
  R(x+16,2740,232,156,1,'Radius/card')
  T(x+32,2756,'Reading',1)
  R(x+208,2768,16,3,2,1)
  R(x+214.5,2761.5,3,16,2,1)
  count(x+32,2800,152,56,0,'024','app')
  T(x+32,2864,'DAYS DONE',5)
  R(x+16,2908,232,44,8,12)
  T(x+32,2920,'Elevated  /  Edit goal',3)
  count(x+16,2968,96,96,12,'024','widget')
  T(x+128,2984,'GLANCE',5)
  T(x+128,3012,'Compact',4)
  for(const o of shapes.slice(start))o.mode=mode
}
T(48,3120,'10    Essential labels',1)
for(const [x,ok] of [[48,true],[612,false]]){
  R(x,3170,540,164,1,'Radius/card')
  T(x+24,3190,ok?'Correct   /   Primary ink':'Avoid   /   Secondary ink for critical values',3,ok?4:10)
  T(x+24,3232,'DAILY GOAL     30 MINUTES',5,ok?2:3)
  T(x+24,3276,ok?'15.92:1    Meets the small-label target.':'6.33:1    Passes AA, below the 7:1 target.',2)
}
T(48,3368,'System change    /    Repaint text and icons, refresh bitmap ink and preserve progress. No manual restart.',2)
T(48,3404,'Use opaque surfaces. Keep the same hierarchy in the app and widget, including when contrast increases.',4,3)
module.exports={tokens,shapes,styles,colors,roles,value,height}
