const fs=require('fs'),W=__dirname+'/../app/src/main/assets/www/';
const html=fs.readFileSync(process.argv[2]||W+'index.html','utf8');
const IT0=JSON.parse(fs.readFileSync(W+'items.json'));
const a=html.indexOf("const F=['longer"),b=html.indexOf('const esc='),c=html.indexOf('/* ---------- Het algoritme'),d=html.indexOf('/* ---------- Tekst laden');
const txt={};for(const f of fs.readdirSync(W+'c'))for(const v of JSON.parse(fs.readFileSync(W+'c/'+f)))txt[v.s+':'+v.a]=v.t;
const strip=w=>w.replace(/[^\u0621-\u063a\u0641-\u064a\u0671]/g,'');
function make(D){
  return new Function('Date','IT0','SAME',`const PER=10,DAY=864e5;${html.slice(a,b)} let IT=IT0,ix={};IT.forEach((x,i)=>ix[x[0]+':'+x[1]+(x[3]>1?'/'+x[2]:'')]=i);${html.slice(c,d)};if(typeof twin==='object') for(const g of SAME) for(const i of g) twin[i]=g; return {S,next,key,chance,hard,learn,plan,show:typeof show==='function'?show:null}`)(D,IT0,JSON.parse(fs.readFileSync(W+'meta.json')).same);
}
function run(lvl,truth,behave,rounds=40){
  let clock=1.8e12; const D={now:()=>clock};
  const api=make(D);
  const {S,next,key}=api; S.lvl=lvl; const seen=new Map(),texts=new Map(); let pr=0,ms=0,rep=0,sim=0,tot=0,su=[],chap={};
  for(let r=0;r<rounds;r++){
    const h0=process.hrtime.bigint(),L=next();ms=Math.max(ms,Number(process.hrtime.bigint()-h0)/1e6); clock+=behave.gap*6e4; su.push(new Set(L.map(x=>x[0])).size);
    L.forEach((x,i)=>{ const k=key(x),t=(txt[x[0]+':'+x[1]].slice(x[4],x[5]||undefined)).map(strip).join(' '); 
      if(i<behave.look){tot++; pr+=1/(1+Math.exp(api.hard(x)-truth)); if(seen.has(k))rep++; else if(texts.has(t))sim++; seen.set(k,1);texts.set(t,1);chap[x[0]]=(chap[x[0]]||0)+1; if(api.show) api.show(x);
        if(Math.random()<behave.rate){const p=1/(1+Math.exp(api.hard(x)-truth)),ok=Math.random()<p?1:0;S.n++;api.learn(x,ok,1);api.plan(k,ok)} else if(Math.random()<behave.read&&!S.rep[k])S.rep[k]=[3,Math.round((clock+21*864e5)/6e4)];}
      clock+=8000;});
  }
  const top=Object.values(chap).sort((p,q)=>q-p).slice(0,5).reduce((p,q)=>p+q,0)/tot;
  return [`herhaald ${(rep/tot*100).toFixed(0)}%`,`zelfde tekst ${(sim/tot*100).toFixed(0)}%`,`soera's per rondje ${(su.reduce((p,q)=>p+q)/su.length).toFixed(1)}`,`soera's totaal ${Object.keys(chap).length}`,`top5 soera's ${(top*100).toFixed(0)}%`,`makkelijk ${(pr/tot*100).toFixed(0)}%`,`max ${ms.toFixed(0)} ms`,`eindniveau ${S.lvl.toFixed(1)}`].join(' | ');
}
for(const [n,l,t] of [['beginner',5.6,5.6],['midden',6.6,7],['goed',7.8,10],['vindt alles makkelijk',5.6,14],['vindt veel moeilijk',5.6,4]])
 for(const [m,bh] of [['beoordeelt alles',{rate:1,read:1,look:10,gap:30}],['scrolt snel, weinig oordeel',{rate:.15,read:.3,look:10,gap:60}],['opent kort, 4 verzen',{rate:.3,read:.4,look:4,gap:120}]]) console.log(n.padEnd(22),m.padEnd(28),run(l,t,bh));

console.log('--- een maand, 3 rondjes per dag'); for(const [n,l,t] of [['beginner',5.6,5.6],['midden',6.6,7],['vindt veel moeilijk',5.6,4],['goed',7.8,10]]) console.log(n.padEnd(22),run(l,t,{rate:.6,read:.5,look:10,gap:480},90));

// Komen moeilijke verzen terug? 90 dagen; 'nooit' is: meer dan 14 dagen geleden moeilijk en daarna op geen latere dag meer gezien.
function back(perDay,runs=6,start=6.6,truth=7){ let hardN=0,never=0,fresh=0,tot=0;
  for(let n=0;n<runs;n++){ let clock=1.8e12; const D={now:()=>clock}, api=make(D), H=new Map(); api.S.lvl=start;
    for(let d=0;d<90;d++) for(let r=0;r<perDay;r++){ clock=1.8e12+d*864e5+r*(864e5*.6/perDay);
      for(const x of api.next()){ const k=api.key(x); tot++; if(!api.S.rep[k]&&!api.S.seen[k]) fresh++; if(H.has(k)&&H.get(k).d<d) H.get(k).ok=1; api.show(x);
        if(Math.random()<.6){const ok=Math.random()<1/(1+Math.exp(api.hard(x)-truth))?1:0; api.S.n++; api.learn(x,ok,1); api.plan(k,ok); if(!ok){ if(!H.has(k)||H.get(k).ok) H.set(k,{d,ok:0}); if(Math.random()<.7) api.plan(k,1)}}
        else if(!api.S.rep[k]) api.S.rep[k]=[3,Math.round((clock+21*864e5)/6e4)]; } }
    for(const h of H.values()) if(h.d<76){hardN++; if(!h.ok) never++} }
  return `${perDay} rondjes per dag: moeilijk en nooit terug ${(never/hardN*100).toFixed(0)}% | nieuw ${(fresh/tot*100).toFixed(0)}%`; }
console.log('--- komt een moeilijk vers terug'); for(const n of [1,2,3]){const r=back(n); console.log(r); if(+r.match(/terug (\d+)%/)[1]>12){console.log('FOUT: te veel moeilijke verzen blijven weg');process.exitCode=1}}
for(const [n,a,b] of [['beginner',5.6,5.6],['vindt veel moeilijk',5.6,4]]) console.log(n,back(2,4,a,b));
// Randgevallen: alles al gezien, verkeerde klok, alleen via een tweeling gezien
{ let clock=1.8e12; const D={now:()=>clock}, api=make(D), now=clock/6e4, K=IT0.map(api.key), must=(b,t)=>{if(!b){console.log('FOUT: '+t);process.exitCode=1}};
  K.forEach((k,i)=>api.S.seen[k]=Math.round(now-3000-i)); const n=new Set(); for(let r=0;r<100;r++){clock+=36e5; for(const x of api.next()){n.add(api.key(x));api.show(x)}} must(n.size>950,'alles gezien geeft herhaling: '+n.size+' van 1000');
  const b=make(D); b.S.seen['2:3']=now+5e5; b.S.rep['2:3']=[0,Math.round(now-5000)]; b.next(); clock+=2*864e5; must(b.next().some(x=>b.key(x)==='2:3'),'verkeerde klok zet een vers vast'); clock-=30*864e5; const z=Object.keys(b.S.seen).length; b.next(); must(Object.keys(b.S.seen).length===z,'klok terug wist wat je zag');
  const e=make(D); K.forEach(k=>e.S.rep[k]=[3,9e9]); const su=new Set(); for(let q=0;q<50;q++) e.next().forEach(x=>su.add(x[0])); must(su.size>60,'alles op: maar '+su.size+' soera\'s');
  const c=make(D), i=K.indexOf('2:20/4'); c.show(IT0[i]); must(c.S.seen['2:20/4']>0&&Object.values(c.S.seen).some(v=>v<0),'tweeling'); console.log('randgevallen bekeken:',n.size,'van 1000 verschillend'); }
