const fs=require('fs'),acorn=require('acorn');const M='/home/claude/menu/src/';
const cut=(f,name,end)=>{const s=fs.readFileSync(M+f,'utf8'),a=s.indexOf('const '+name+' = '),b=s.indexOf(end,a)+end.length;return s.slice(a,b)};
const srcs={SCENES:cut('art.js','SCENES','\n];'),BG:cut('theme.js','BG','\n];'),PROP:cut('layout.js','PROP','\n};')};
const HELP=new Set(['R','disc','tri','pine','cog','cloud','isle','bolt','sky','stars','moon','ground','grave','peaks']);
const hexI=(s)=>{let m;if(s[0]=='#'){let h=s.slice(1);if(h.length==3)h=[...h].map(c=>c+c).join('');return '0xFF'+h.toUpperCase()}if(m=/rgba\((\d+),(\d+),(\d+),([\d.]+)\)/.exec(s))return '0x'+[Math.round(m[4]*255),+m[1],+m[2],+m[3]].map(v=>v.toString(16).padStart(2,'0')).join('').toUpperCase();throw Error('str '+s)};
const J=(n)=>n==='double'||n==='int'?n+'_':n;
let uid=0;
class S{constructor(p){this.p=p;this.v={}}get(n){return n in this.v?this.v[n]:this.p?this.p.get(n):undefined}}
const num=(v)=>Number.isInteger(v)?v+'.0':String(v).replace(/^\./,'0.');
const E=(n,s)=>{switch(n.type){
case 'Literal':return typeof n.value==='string'?hexI(n.value):num(n.value);
case 'Identifier':return J(n.name);
case 'UnaryExpression':return n.operator==='!'?'!('+C(n.argument,s)+')':'(-'+E(n.argument,s)+')';
case 'BinaryExpression':if(n.operator==='**')return `Math.pow(${E(n.left,s)}, ${E(n.right,s)})`;if(n.operator==='|')return `(double) ((int) ${P(n.left,s)} | (int) ${P(n.right,s)})`;if(n.operator==='>>')return `(double) ((int) ${P(n.left,s)} >> (int) ${P(n.right,s)})`;{const o=n.operator.replace('===','==').replace('!==','!=');return `(${E(n.left,s)} ${o} ${E(n.right,s)})`}
case 'LogicalExpression':return `(${C(n.left,s)} ${n.operator} ${C(n.right,s)})`;
case 'ConditionalExpression':return `(${C(n.test,s)} ? ${E(n.consequent,s)} : ${E(n.alternate,s)})`;
case 'AssignmentExpression':if(n.left.type==='MemberExpression'&&n.left.property.name==='globalAlpha')return `g.alpha = ${E(n.right,s)}`;return `${E(n.left,s)} ${n.operator} ${E(n.right,s)}`;
case 'UpdateExpression':return `${E(n.argument,s)}${n.operator}`;
case 'MemberExpression':{if(n.computed){if(n.object.type==='ArrayExpression')return `Art.pick(${E(n.property,s)}, ${n.object.elements.map(e=>E(e,s)).join(', ')})`;return `${E(n.object,s)}[(int) ${P(n.property,s)}]`}if(n.object.name==='Math')return 'Math.'+n.property.name;throw Error('member '+n.property.name)}
case 'ArrayExpression':return 'new double[]{'+n.elements.map(e=>E(e,s)).join(', ')+'}';
case 'CallExpression':{const c=n.callee;
 if(c.type==='MemberExpression'){if(c.object.name==='Math')return `Math.${c.property.name}(${n.arguments.map(a=>E(a,s)).join(', ')})`.replace(/^Math\.round\((.*)\)$/s,'(double) Math.round($1)');if(c.property.name==='forEach')return each(n,s);throw Error('call '+c.property.name)}
 const f=c.name;
 if(f==='css')return E(n.arguments[0],s);
 if(f==='mix'){const q=n.arguments.map(a=>a.type==='ArrayExpression'?`Art.rgb(${a.elements.map(e=>E(e,s)).join(', ')})`:E(a,s));return `Art.mix(${q.join(', ')})`}
 if(f==='k')return `k.a(${E(n.arguments[0],s)})`;
 const t=s.get(f);if(t)return `${J(f)}.a(${n.arguments.map((a,i)=>i==0&&t==='CF'?'(int) '+P(a,s):E(a,s)).join(', ')})`;
 if(f==='curve')return `Art.curve(${n.arguments.map(a=>E(a,s)).join(', ')})`;
 if(f==='rnd')return `Art.rnd(${E(n.arguments[0],s)})`;
 if(HELP.has(f)){return `Art.${f.toLowerCase()==='r'?'r':f}(${n.arguments.map((a,i)=>{
   if(a.name==='g')return 'g';if(a.name==='k')return 'k';
   if(a.type==='ArrowFunctionExpression')return `q -> ${E(a.body,s)}`;
   if(f==='peaks'&&i===3)return 'new double[][]{'+a.elements.map(e=>'{'+e.elements.map(z=>E(z,s)).join(', ')+'}').join(', ')+'}';
   const isC=(i===1&&f!=='sky'&&f!=='stars'&&f!=='moon'&&f!=='grave')||(f==='peaks'&&i===2)||(f==='isle'&&i===2)||(f==='cog'&&i===2)||(f==='stars'&&i===2);
   return isC?'(int) '+P(a,s):E(a,s)}).join(', ')})`}
 throw Error('fn '+f)}
case 'ArrowFunctionExpression':throw Error('arrow');
default:throw Error('expr '+n.type)}};
const P=(n,s)=>{const e=E(n,s);return /^[\w.]+$|^\(/.test(e)&&!/^\(double\)/.test(e)?e:'('+e+')'};
const C=(n,s)=>{if(n.type==='BinaryExpression'&&/[<>=]=?/.test(n.operator)&&n.operator!=='>>'||n.type==='LogicalExpression'||(n.type==='UnaryExpression'&&n.operator==='!'))return E(n,s);return `(${E(n,s)} != 0)`};
const each=(n,s)=>{const arr=n.callee.object,f=n.arguments[0],a='a'+(uid++),i=f.params[1]?.name,ix='n'+uid;const s2=new S(s);let out='{ ';
 const p=f.params[0];
 if(p.type==='ArrayPattern'){out+=(arr.type==='ArrayExpression'?`double[][] ${a} = {${arr.elements.map(e=>'{'+e.elements.map(z=>E(z,s)).join(', ')+'}').join(', ')}}; `:`double[][] ${a} = ${E(arr,s)}; `);}
 else out+=`double[] ${a} = {${arr.elements.map(z=>E(z,s)).join(', ')}}; `;
 out+=`for (int ${ix} = 0; ${ix} < ${a}.length; ${ix}++) { `;
 if(i)out+=`double ${J(i)} = ${ix}; `;
 if(p.type==='ArrayPattern')p.elements.forEach((e,j)=>{if(e)out+=`double ${J(e.name)} = ${a}[${ix}][${j}]; `});else out+=`double ${J(p.name)} = ${a}[${ix}]; `;
 out+=f.body.type==='BlockStatement'?f.body.body.map(x=>ST(x,s2)).join(' '):semi(E(f.body,s2));return out+' } }'};
const semi=(x)=>/\}$/.test(x)&&x[0]==='{'?x:x+';';
const ST=(n,s)=>{switch(n.type){
case 'ExpressionStatement':return semi(E(n.expression,s));
case 'BlockStatement':{const q=new S(s);return '{ '+n.body.map(x=>ST(x,q)).join(' ')+' }'}
case 'IfStatement':return `if (${C(n.test,s)}) ${ST(n.consequent,s)}`+(n.alternate?` else ${ST(n.alternate,s)}`:'');
case 'ContinueStatement':return 'continue;';
case 'ForStatement':{const d=n.init.declarations.map(x=>`${J(x.id.name)} = ${E(x.init,s)}`).join(', ');return `for (double ${d}; ${C(n.test,s)}; ${E(n.update,s)}) ${ST(n.body,s)}`}
case 'VariableDeclaration':return n.declarations.map(d=>{const f=d.init;if(f.type==='ArrowFunctionExpression'){const ps=f.params.map(p=>p.name),s2=new S(s);if(ps[0]==='c'){s.v[d.id.name]='CF';return `CF ${d.id.name} = (c, v) -> { ${ps.slice(1).map((p,i)=>`double ${J(p)} = v[${i}];`).join(' ')} ${f.body.type==='BlockStatement'?f.body.body.map(x=>ST(x,s2)).join(' '):semi(E(f.body,s2))} };`}s.v[d.id.name]='D1';return `D1 ${d.id.name} = ${J(ps[0])} -> ${E(f.body,s2)};`}return `double ${J(d.id.name)} = ${E(f,s)};`}).join(' ');
default:throw Error('stmt '+n.type)}};
let out=`package ua.rasy.client.gfx;

/** Тло дерев, сцени барабана й великі деталі побудов. Згенеровано з макета; координати в сітці 400×225 (сцени 100×100). */
@SuppressWarnings({"UnnecessaryLocalVariable", "SameParameterValue"})
final class Scenes {
    interface K { int a(double q); }
    interface Paint { void a(Px g, double t, K k); }
    private interface CF { void a(int c, double... v); }
    private interface D1 { double a(double x); }
`;
const reg={};
for(const [n,src] of Object.entries(srcs)){const ast=acorn.parse(src,{ecmaVersion:2022});const init=ast.body[0].declarations[0].init;const list=init.type==='ArrayExpression'?init.elements.map((e,i)=>[i,e]):init.properties.map(p=>[p.key.value,p.value]);reg[n]=[];
 for(const [i,f] of list){const s=new S(null);let b;try{b=f.body.type==='BlockStatement'?f.body.body.map(x=>ST(x,s)).join('\n        '):semi(E(f.body,s))}catch(e){console.error(n,i,e.message);process.exit(1)}
  const m=n.toLowerCase()+i;reg[n][i]=m;out+=`\n    private static void ${m}(Px g, double t, K k) {\n        ${b}\n    }\n`}}
for(const n in reg)out+=`\n    static final Paint[] ${n} = {${Array.from({length:20},(_,i)=>reg[n][i]?'Scenes::'+reg[n][i]:'null').join(', ')}};\n`;
out+='\n    private Scenes() {}\n}\n';
fs.mkdirSync('/home/claude/rasy/src/main/java/ua/rasy/client/gfx',{recursive:true});fs.writeFileSync('/home/claude/rasy/src/main/java/ua/rasy/client/gfx/Scenes.java',out);console.log(out.length);
// ---- дані ----
const vm=require('vm');const code=['data.js','art.js','quests.js','pos.js','theme.js','layout.js','evo.js','invparts.js'].map(f=>fs.readFileSync(M+f,'utf8')).join('\n').replace('class Component extends DCLogic','class DCLogic{}\nclass Component extends DCLogic');
const c={console,Math,OUT:null};vm.createContext(c);vm.runInContext(code+`;
const toast=${JSON.stringify(eval(cut2(fs.readFileSync(M+'toast.js','utf8'))))};
const r2=(p)=>p.map(([x,y])=>[Math.round(x*100)/100,Math.round(y*100)/100]);
OUT={races:RACES.map((r,i)=>({n:r.n,c:r.c,f:FALL[r.f],tag:r.tag,d:r.d,h:r.h,p:r.p,m:r.m,t:r.t,i:r.icon,night:!!r.night,theme:TH[i],src:toast[i],w:LAY[i].w,orb:LAY[i].orb,tp:LAY[i].tp,
 trunk:TREE[i].trunk.map(q=>({a:q.a,b:q.b,p:r2(q.p)})),roots:TREE[i].roots.map(([p,w])=>({w,p:r2(p)})),
 quests:TREE[i].quests,nodes:TREE[i].sk.map(s=>({id:s.id,n:s.n,b:s.b||'',k:s.k,t:s.t,x:s.x,y:s.y,up:typeof s.up==='number'?s.up:-1,upn:typeof s.up==='number'?'':s.up,d:s.d,lv:s.lv||[],i:s.i,p:r2(s.path)}))})),veins:V1.map(r2)};`,c);
function cut2(s){const a=s.indexOf('const SRC = ')+12,b=s.indexOf(';\n',a);return s.slice(a,b)}
const o='/home/claude/rasy/src/main/resources/assets/rasy/ui';fs.mkdirSync(o,{recursive:true});fs.writeFileSync(o+'/races.json',JSON.stringify(JSON.parse(JSON.stringify(c.OUT),(k,v)=>Array.isArray(v)&&Array.isArray(v[0])?v.filter(q=>!Array.isArray(q)||q[0]!==null):v)));console.log(fs.statSync(o+'/races.json').size,c.OUT.races[0].nodes.map(n=>n.id).join(),c.OUT.races[0].quests[0].n);
