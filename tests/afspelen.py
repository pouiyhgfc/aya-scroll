from playwright.sync_api import sync_playwright
import subprocess,time,json,os,glob
os.makedirs('/tmp/ayac',exist_ok=True)
os.chdir(os.path.dirname(os.path.abspath(__file__))+'/..')  # serve.py haalt ontbrekende verzen zelf op
if os.path.exists('/tmp/aya_offline'): os.remove('/tmp/aya_offline')
srv=subprocess.Popen(['python3','tests/serve.py'],stderr=subprocess.DEVNULL);time.sleep(1)
def run(p,name,delay,ok):
    b=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required']);g=b.new_page(viewport=dict(width=393,height=800));errs=[];g.on('pageerror',lambda e:errs.append(str(e)))
    g.add_init_script("window.App={save:x=>{},bars:x=>{},offline:()=>JSON.stringify({run:false,done:6236,msg:''}),download:x=>{},want:p=>setTimeout(()=>got(p,%s),%d)}"%(ok,delay))
    g.goto('http://127.0.0.1:8140/index.html');g.wait_for_selector('.rate');T=[]
    for s in (2,18,36,55,67):
      g.evaluate(f"(()=>{{const e=document.getElementById('s-surah');e.value='{s}';e.onchange({{target:e}})}})()");g.wait_for_timeout(500)
      for i in (1,3):
        g.evaluate(f"feed.scrollTop=feed.clientHeight*{i}");g.wait_for_timeout(450)
        T.append(g.evaluate("""i=>new Promise(r=>{const c=feed.children[i],t=performance.now();c.querySelector('.play').click();const f=()=>c.querySelector('.lit')?r(Math.round(performance.now()-t)):performance.now()-t>9000?r(-1):setTimeout(f,10);f()})""",i));g.evaluate("leave()")
    print(name,'start na (ms):',T,'fouten',errs);b.close()
try:
  with sync_playwright() as p:
    run(p,'vliegtuigstand',20,'false'); run(p,'heel traag internet',8000,'true'); run(p,'goed internet',300,'true')
finally: srv.kill()
