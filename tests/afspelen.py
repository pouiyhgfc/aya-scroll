# Test de pagina van de app in Chromium met een nagebootste telefoon. Stopt met een fout als iets niet klopt.
from playwright.sync_api import sync_playwright
import subprocess,time,json,os
os.chdir(os.path.dirname(os.path.abspath(__file__))+'/..'); os.makedirs('/tmp/ayac',exist_ok=True)
URL='http://127.0.0.1:8140/index.html'; srv=subprocess.Popen(['python3','tests/serve.py'],stderr=subprocess.DEVNULL); time.sleep(1)
APP="window.saves=[];window.App={save:x=>saves.push(x),bars:x=>{},offline:()=>JSON.stringify({run:false,done:6236,msg:''}),download:x=>{},want:%s}"
def page(b,want,errs,state=None):
    g=b.new_page(viewport=dict(width=393,height=800)); g.on('pageerror',lambda e:errs.append(str(e))); g.add_init_script(APP%want)
    if state is not None: g.route('**/state.json',lambda r:r.fulfill(body=state) if state!='weg' else r.abort())
    return g
PLAY="i=>new Promise(r=>{const c=feed.children[i],t=performance.now();c.querySelector('.play').click();const f=()=>c.querySelector('.lit')?r(Math.round(performance.now()-t)):performance.now()-t>9000?r(-1):setTimeout(f,10);f()})"
def letters(g): return json.loads(g.evaluate('saves[saves.length-1]'))['letters']
def go(g,s): g.evaluate(f"(()=>{{const e=document.getElementById('s-surah');e.value='{s}';e.onchange({{target:e}})}})()");g.wait_for_timeout(500)
try:
  with sync_playwright() as p:
    b=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required']); E=[]
    REAL="p=>fetch('/pak/'+p).then(r=>got(p,r.ok)).catch(()=>got(p,false))"
    # 1. Nog niet bewaard: wordt opgehaald en speelt daarna
    f='/tmp/ayac/112001.mp3'
    if os.path.exists(f): os.remove(f)
    g=page(b,"p=>setTimeout(()=>got(p,false),20)",E); g.goto(URL); g.wait_for_selector('.rate'); go(g,112); assert g.evaluate(PLAY,0)==-1,'speelt zonder bestand'; g.close()
    g=page(b,REAL,E); g.goto(URL); g.wait_for_selector('.rate'); go(g,112); t=g.evaluate(PLAY,0); print('eerst ophalen, dan spelen na',t,'ms'); assert t>=0 and os.path.exists(f)
    for s in (2,18,36,55,67): # de verzen voor de tests hieronder klaarzetten
        go(g,s)
        for i in (1,3): g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}"); g.wait_for_timeout(450); g.evaluate(PLAY,i); g.evaluate('leave()')
    g.close()
    # 2. Bewaarde verzen starten snel, wat internet ook doet
    for name,want in (('vliegtuigstand',"p=>setTimeout(()=>got(p,false),20)"),('heel traag internet',"p=>setTimeout(()=>got(p,true),8000)"),('goed internet',REAL)):
        g=page(b,want,E); g.goto(URL); g.wait_for_selector('.rate'); T=[]
        for s in (2,18,36,55,67):
            go(g,s)
            for i in (1,3): g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}"); g.wait_for_timeout(450); T.append(g.evaluate(PLAY,i)); g.evaluate('leave()')
        print(name,'start na (ms):',T); assert min(T)>=0 and max(T)<2000,name; g.close()
    # 3. Voortgang blijft bestaan als state.json kapot, leeg of weg is
    mine=json.dumps(dict(n=250,fav=['2:255'],ts=5,pos='78:1'))
    for bad in ('\0\0\0\0','{}','{"n":2','weg'):
        g=page(b,REAL,E,bad); g.goto(URL); g.wait_for_selector('.rate'); g.wait_for_timeout(300); key='aya-scroll'; g.evaluate('([k,v])=>localStorage.setItem(k,v)',[key,mine]); g.reload(); g.wait_for_selector('.rate')
        last=json.loads(g.evaluate('saves[saves.length-1]')); print('state.json',repr(bad),'-> n =',last['n'],last['fav']); assert last['n']==250 and last['fav']==['2:255']; g.close()
    # 4. Laden mislukt: niets bewaren, en Try again laadt alles opnieuw
    g=page(b,REAL,E); g.route('**/items.json',lambda r:r.abort()); g.goto(URL); g.wait_for_selector('[data-more]'); g.click('[data-more]'); g.wait_for_timeout(500); assert g.evaluate('saves.length')==0
    g.unroute('**/items.json'); g.click('[data-more]'); g.wait_for_selector('.rate'); print('Try again werkt'); 
    # 5. Op de achtergrond telt een vers niet als gelezen, na terugkomst wel
    go(g,112); g.evaluate('leave()'); n=letters(g); g.wait_for_timeout(7000); assert letters(g)==n; g.evaluate('enter()'); g.wait_for_timeout(7000); assert letters(g)>n; print('leestimer goed'); g.close()
    assert not E,E; print('ALLES GOED')
finally: srv.kill()
