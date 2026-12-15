const tokens=require('./tokens.json')
const groups={Grid:{}}
for(const [k,v] of Object.entries(tokens))if(k.startsWith('Grid/'))groups.Grid[k.slice(5)]=v
for(const [key,v] of Object.entries(tokens)){const [g,n]=key.split('/');if(!groups[g])groups[g]={};groups[g][n]=v}
const colors=['F4F7F5','FFFFFF','212224','51645A','066839','E1F5EA','DCE5E0','14452F','EAF0EC','6B7C73']
const shapes=[]
const R=(x,y,w,h,c=1,r=0)=>shapes.push({x,y,w,h,c,r})
const T=(x,y,text,style=2,c=2)=>shapes.push({x,y,text,style,c})
const styles=require('../color-foundations/type.json')
const value=v=>typeof v==='string'?tokens[v]:v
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
const grids=[['compact',4,360],['medium',8,720],['expanded',12,1080]]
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
R(76,1308,76,40,4,12);R(79,1311,70,34,1,9);R(82,1314,64,28,5,6)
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
T(48,1800,'4 dp spacing rhythm     /     Host sizes, insets and fine strokes are independent of the spacing scale.',4,3)
module.exports={tokens,shapes,styles,colors,value}
