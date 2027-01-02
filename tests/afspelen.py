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
    # 2b. Alles bewaard: geen enkele vraag aan internet, behalve de betekenis van een woord waar je op tikt
    g=page(b,"p=>{(window.asked??=[]).push(p);setTimeout(()=>got(p,false),20)}",E); g.goto(URL); g.wait_for_selector('.rate')
    for s in (2,18,36,55,67):
        go(g,s)
        for i in (1,3): g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}"); g.wait_for_timeout(450); assert g.evaluate(PLAY,i)>=0; g.evaluate('leave()')
    assert not g.evaluate('window.asked'),g.evaluate('window.asked'); g.evaluate("feed.children[3].querySelector('.w').click()"); g.wait_for_timeout(300)
    A=g.evaluate('window.asked'); print('alles bewaard, gevraagd na tik op woord:',A); assert len(A)==1 and A[0].startswith('live/w/'); g.close()
    # 2c. Nog niet alles bewaard: betekenis en timing komen wel van internet
    g=page(b,"p=>{(window.asked??=[]).push(p);setTimeout(()=>got(p,false),20)}",E); g.add_init_script("App.offline=()=>JSON.stringify({run:false,done:300,msg:''})"); g.goto(URL); g.wait_for_selector('.rate'); g.wait_for_timeout(800); assert g.evaluate('asked.length')>0; g.close()
    # 2d. Onzekere timing: in 3:7 begint een stukje echt op 33,6 s. Vroeger begon de app op 24 s, nu hooguit een paar tellen te vroeg
    g=page(b,REAL,E,json.dumps(dict(full=True,ts=9,mode='fav',fav=[f'3:7/{i}' for i in range(2,8)],asked=1)))
    g.add_init_script("window.at=[];const P=HTMLMediaElement.prototype,o=P.play;P.play=function(){at.push(this.currentTime);return o.call(this)}"); g.goto(URL); g.wait_for_selector('.rate')
    for i in range(6): g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}"); g.wait_for_timeout(450); g.evaluate(f"feed.children[{i}].querySelector('.play').click()"); g.wait_for_timeout(700); g.evaluate('leave()')
    at=[round(x,1) for x in g.evaluate('at')]; print('3:7 begint op',at,g.evaluate("[...feed.children].map(c=>c.dataset.k)")); assert len(at)==6 and any(29<x<=34 for x in at); g.close()
    # 2e. Woord met onzekere timing: geen verkeerd geluid, wel een melding, en het woord blijft gemarkeerd. Een zeker woord klinkt wel
    g=page(b,REAL,E,json.dumps(dict(full=True,ts=9,mode='fav',fav=['3:7/5'],asked=1))); g.add_init_script("window.at=[];const P=HTMLMediaElement.prototype,o=P.play;P.play=function(){at.push(this.currentTime);return o.call(this)}")
    g.goto(URL); g.wait_for_selector('.rate'); g.click('.w >> nth=0'); g.wait_for_timeout(1500); print('onzeker woord:',g.inner_text('.gl >> nth=0')); assert g.evaluate('at')==[] and 'no exact audio' in g.inner_text('.gl >> nth=0') and g.locator('.w.lit').get_attribute('data-i')=='26'
    g.close()
    g=page(b,REAL,E,json.dumps(dict(full=True,ts=9,mode='fav',fav=['3:7/3'],asked=1))); g.add_init_script("window.at=[];const P=HTMLMediaElement.prototype,o=P.play;P.play=function(){at.push(this.currentTime);return o.call(this)}")
    g.goto(URL); g.wait_for_selector('.rate'); g.click('.w >> nth=0'); g.wait_for_timeout(900); at=g.evaluate('at'); print('zeker woord begint op',at,g.inner_text('.gl >> nth=0')); assert len(at)==1 and abs(at[0]-16.22)<.1; g.close()
    # 2f. Download klaar terwijl de app dicht was: na terugkomst meteen zonder internet verder
    g=page(b,"p=>{(window.asked??=[]).push(p);setTimeout(()=>got(p,false),20)}",E); g.add_init_script("window.D=300;App.offline=()=>JSON.stringify({run:false,done:D,msg:''})"); g.goto(URL); g.wait_for_selector('.rate'); g.wait_for_timeout(1500)
    g.evaluate("leave();D=6236;enter();asked=[]"); g.evaluate("document.querySelectorAll('dialog[open]').forEach(d=>d.close())"); go(g,18); g.wait_for_timeout(600); print('na download gevraagd:',g.evaluate('asked')); assert not [x for x in g.evaluate('asked') if '/18' in x]; g.close()
    # 2g. Timing die te laat kwam voor de eerste keer wordt daarna wel gebruikt
    g=page(b,"p=>fetch('/pak/'+p).then(r=>setTimeout(()=>got(p,r.ok),400))",E,json.dumps(dict(ts=9,mode='fav',fav=['3:7/5'],asked=1))); g.add_init_script("App.offline=()=>JSON.stringify({run:false,done:300,msg:''});window.at=[];const P=HTMLMediaElement.prototype,o=P.play;P.play=function(){at.push(this.currentTime);return o.call(this)}")
    g.goto(URL); g.wait_for_selector('.rate'); g.wait_for_timeout(3000); g.click('.play'); g.wait_for_timeout(500); at=g.evaluate('at'); print('met timing van internet begint op',at); assert abs(at[0]-33.6)<.2; g.close()
    # 2h. Afwisseling: met veertig moeilijke verzen die 'terug moeten komen' en zonder oordelen zie je toch steeds iets anders
    old=json.dumps(dict(full=True,ts=9,n=60,asked=1,rep={f'78:{i}':[0,1] for i in range(1,41)}))
    g=page(b,REAL,E,old); g.goto(URL); g.wait_for_selector('.rate'); seen=[]
    for r in range(6):
        K=g.evaluate("[...feed.children].map(c=>c.dataset.k).filter(Boolean)"); assert sum(k.startswith('78:') for k in K)<=3,K
        for i in range(len(K)): g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}"); g.wait_for_timeout(120)
        seen+=K; g.evaluate('leave()'); g.reload(); g.unroute('**/state.json'); g.route('**/state.json',lambda r:r.fulfill(body='{}')); g.reload(); g.wait_for_selector('.rate')
    print('zes keer geopend:',len(seen),'verzen,',len(set(seen)),'verschillend'); assert len(set(seen))==len(seen); g.close()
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
