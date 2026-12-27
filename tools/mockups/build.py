import sys
NAME,TPL,FILES,OUT=[('Baraban','template.html',('data.js','art.js','main.js'),'/tmp/prev.html'),('Evolution','evo.html',('data.js','art.js','quests.js','pos.js','theme.js','layout.js','evo.js'),'/tmp/evo.html'),('Inventar','trans.html',('data.js','art.js','quests.js','pos.js','theme.js','layout.js','evo.js','invparts.js','trans.js'),'/tmp/inv.html'),('Spovishchennia','toast.html',('data.js','art.js','quests.js','theme.js','toast.js'),'/tmp/toast.html')][int(sys.argv[1])]
import re
def src(f):
    if f!='COMMON': return open('src/'+f).read()
    return '\n'.join(l for l in open('src/art.js').read().split('\n') if re.match(r'const (hex|mix|css|DARK|rnd|R|disc|tri|icon|pine) ',l))
p=f'project/{NAME}.dc.html'
s=open('src/'+TPL).read();js='\n'.join(src(f) for f in FILES)
i=s.index('data-dc-script');i=s.index('>\n',s.index("}}'",i))+2;j=s.rindex('</script>')
s=s[:i]+js+s[j:]
open(p,'w').write(s)
# локальний перегляд
h=re.search(r'<helmet>(.*?)</helmet>(.*?)</x-dc>',s,re.S)
st=h[1].replace('/_blob/5c7ffdbcf01292d96b8b7951c0911cef','/home/claude/menu/body.woff2').replace('/_blob/d975c5a6d2abe9edf94b1f98b7f01ea7','/home/claude/menu/head.woff2')
tpl=re.sub(r'<(/?)sc-for',r'<\1template-for',h[2])
BLOBS={'5d7b20271144a944a4bc10d0c272f41b':'quest.mp4','af66bbbc07f19ed732ae475b19046ddc':'snd/a_postup.mp4','256264a9cc51e8f5d492d6888e1b027a':'snd/a_done.mp4','cc3d24acc4512f87957cf205afe787f6':'snd/a_fail.mp4','34c3f9c1060c65c42ece9802b9724566':'snd/a_tier.mp4','727dde2dac282a5a28e9f493b4b0668d':'snd/b_postup.mp4','1ffe7c7a7698c10d6b1d406f8bcfeac0':'snd/b_done.mp4','c86db0a5fa7d024a5b7d4eb21318632e':'snd/b_fail.mp4','f7678b508379016db2e01d3f253c04d1':'snd/b_tier.mp4'}
for k,v in BLOBS.items(): js=js.replace('/_blob/'+k,'file:///home/claude/menu/'+v)
open(OUT,'w').write('<!doctype html><meta charset=utf8>'+st+'<div id=root></div><script>const TPL='+__import__('json').dumps(h[2]).replace('</','<\\/')+''';
class DCLogic{constructor(p){this.props=p}setState(f){Object.assign(this.state,typeof f==='function'?f(this.state):f);paint()}}
'''+js+'''
let H=[];const get=(o,p)=>p.trim().split('.').reduce((a,k)=>a==null?a:a[k],o);
function ex(t,sc){let m;while((m=/<sc-for list="\\{\\{(.*?)\\}\\}" as="(\\w+)"[^>]*>/.exec(t))){let d=1,re=/<sc-for|<\\/sc-for>/g,e;re.lastIndex=m.index+5;while(d&&(e=re.exec(t)))d+=e[0]==='<sc-for'?1:-1;const inn=t.slice(m.index+m[0].length,e.index);t=fill(t.slice(0,m.index),sc)+get(sc,m[1]).map(x=>ex(inn,{...sc,[m[2]]:x})).join('')+'\\u0001'+t.slice(e.index+9);const k=t.indexOf('\\u0001');return t.slice(0,k)+ex(t.slice(k+1),sc)}return fill(t,sc)}
function fill(t,sc){return t.replace(/(\\w+)="\\{\\{([^}]*)\\}\\}"/g,(a,n,p)=>{const v=get(sc,p);if(typeof v==='function'){H.push(v);return 'data-'+n.toLowerCase()+'="'+(H.length-1)+'"'}if(n==='disabled')return v?'disabled':'';return n+'="'+v+'"'}).replace(/\\{\\{([^}]*)\\}\\}/g,(a,p)=>get(sc,p))}
const app=new Component({});function paint(){H=[];root.innerHTML=ex(TPL,app.renderVals());root.querySelectorAll('[data-ref]').forEach(e=>H[e.dataset.ref](e));root.querySelectorAll('[data-onclick]').forEach(e=>e.onclick=H[e.dataset.onclick])}
paint();app.componentDidMount();window.app=app;
</script>''')
