// Shared drawing instructions for the local preview and the editable Figma proof.
const catalog=require('./catalog.json')
const {modes}=require('../color-foundations/tokens.json')
const size=require('../layout-foundations/tokens.json')
const width=1224,height=1472,items=[]
let mode=0
const rect=(x,y,w,h,ink,r=0)=>items.push({x,y,w,h,ink,r,mode})
const text=(x,y,t,style=2,ink='Text/Primary')=>items.push({x,y,t,style,ink,mode})
const icon=(x,y,id,ink='Text/Primary',px=24,rtl=false)=>items.push({x,y,id,ink,px,rtl,mode})
rect(0,0,width,height,'Surface/Canvas')
text(48,36,'Iconography',0)
text(927,48,'INCRIO    /    06.1    /    FOR REVIEW',5)
text(48,100,'Material Symbols Rounded     /     400 weight     /     Grade 0     /     Optical size 24     /     Outline by default',2)
rect(48,156,1128,292,'Surface/Card',16)
catalog.forEach(({id,name},i)=>{
  const x=76+Math.floor(i/5)*368,y=182+(i%5)*52
  icon(x,y,id)
  text(x+44,y,name)
})
text(812,360,'Filled widget marks selection only.',4)
text(812,393,'Keep action icons outlined.',4)
text(48,488,'Size and alignment',1)
rect(48,540,548,190,'Surface/Card',16)
;['inline','small','standard','feature'].forEach((key,i)=>{
  const px=size['Icon/'+key],x=80+i*130
  icon(x+(48-px)/2,578+(48-px)/2,'edit','Text/Primary',px)
  text(x,650,px+' dp',3)
  text(x,682,key,4)
})
rect(612,540,564,190,'Surface/Card',16)
for(const [i,id] of ['arrow_back','undo','history'].entries()){
  const x=652+i*64
  icon(x,578,id)
  icon(x,654,id,'Text/Primary',24,true)
}
text(858,578,'LTR    /    Back, undo, history',3)
text(858,654,'RTL    /    Mirror back and undo only',3)
text(48,774,'State and appearance',1)
text(48,818,'Correct examples combine state and meaning. The examples labeled Avoid show ambiguous or undersized actions.',4)
modes.forEach((label,i)=>{
  mode=i
  const x=48+286*i
  rect(x,866,270,456,'Border/Control',18)
  rect(x+1,867,268,454,'Surface/Card',17)
  text(x+18,890,label,3)
  icon(x+18,940,'widgets')
  text(x+56,940,'Available',2)
  rect(x+12,986,246,48,'Surface/Selected',12)
  icon(x+18,998,'widgets_selected','Text/Link')
  text(x+56,998,'Selected')
  icon(x+218,998,'check','Text/Primary')
  icon(x+18,1058,'restart_alt','Feedback/Error')
  text(x+56,1058,'Reset count',2,'Feedback/Error')
  rect(x+16,1106,48,48,'Action/Disabled',8)
  icon(x+28,1118,'undo','Action/On disabled')
  text(x+78,1118,'Undo unavailable',4)
  rect(x+16,1176,238,1,'Border/Divider')
  text(x+18,1196,'AVOID',5,'Feedback/Error')
  icon(x+18,1230,'widgets','Text/Link')
  text(x+56,1230,'Tint alone',4)
  icon(x+18,1276,'edit','Text/Primary',16)
  text(x+56,1274,'16 dp tap target',4)
})
mode=0
text(48,1358,'Interaction     /     Center a 24 dp icon in a 48 dp target. Keep 8 dp clear between neighboring targets.',2)
text(48,1404,'TalkBack     /     Announce “Undo last Reading increment” once. Hide decorative icons from accessibility services.',2)
module.exports={width,height,items}
