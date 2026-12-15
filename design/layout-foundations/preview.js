const {tokens,shapes,styles,colors,value}=require('./code')
const fs=require('fs')
let s='<meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Incrio • Layout proposal</title><body style="background:#F4F7F5;margin:auto;max-width:1200px;font-family:Inter,Arial,sans-serif"><svg viewBox="0 0 1200 2540" width="100%">'
for(const {x,y,text,c,w,h,r,style} of shapes){
const fill='#'+colors[c]
if(text){
const [,size,line,weight,spacing]=styles[style]
s+='<text x="'+x+'" y="'+(y+line/2+size*.35)+'" fill="'+fill+'" font-size="'+size+'" font-weight="'+weight+'" letter-spacing="'+spacing*size/100+'">'+text.replace(/</g,'&lt;')+'</text>'
}else{
if(!(x+value(w)<=1200&&y+value(h)<=2540&&value(r)>=0))throw Error('Invalid shape')
s+='<rect x="'+x+'" y="'+y+'" width="'+value(w)+'" height="'+value(h)+'" rx="'+value(r)+'" fill="'+fill+'"/>'
}}
fs.writeFileSync(__dirname+'/index.html',s+'</svg>')
console.log(Object.keys(tokens).length,shapes.length)
