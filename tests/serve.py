# Doet in de browsertest hetzelfde als MainActivity.answer
import http.server,os,re,subprocess,sys,mimetypes
W='app/src/main/assets/www/';C='/tmp/ayac/';os.makedirs(C,exist_ok=True);OFF='/tmp/aya_offline'
def get(u,n):
    f=C+n
    if os.path.exists(f): return open(f,'rb').read()
    if os.path.exists(OFF): return None
    return open(f,'rb').read() if subprocess.run(['curl','-sf','-m','30','-o',f,u]).returncode==0 else None
class H(http.server.BaseHTTPRequestHandler):
    def log_message(s,*a): pass
    def do_GET(s):
        p=s.path.split('?')[0][1:]
        if m:=re.fullmatch(r'(audio|live)/(.+)',p): f=C+(m[2] if m[1]=='audio' else m[2].replace('/','')[0]+'_'.join(m[2].split('/')[1:])); b=open(f,'rb').read() if os.path.isfile(f) else None  # alleen wat bewaard is
        elif m:=re.fullmatch(r'pak/audio/(\d{6}\.mp3)',p): b=get('https://www.everyayah.com/data/Yasser_Ad-Dussary_128kbps/'+m[1],m[1])
        elif m:=re.fullmatch(r'pak/live/w/(\d+)/(\d+)',p): b=get(f'https://api.quran.com/api/v4/verses/by_key/{m[1]}:{m[2]}?language=en&words=true',f'w{m[1]}_{m[2]}')
        elif m:=re.fullmatch(r'pak/live/t/(\d+)',p): b=get(f'https://api.qurancdn.com/api/qdc/audio/reciters/97/audio_files?chapter={m[1]}&segments=true','t'+m[1])
        else: f=W+('start.json' if p=='state.json' else p or 'index.html'); b=open(f,'rb').read() if os.path.isfile(f) else None
        s.send_response(200 if b else 404); s.send_header('Content-Type','application/json' if 'live' in p else mimetypes.guess_type(p)[0] or 'text/html'); s.end_headers(); s.wfile.write(b or b'')
http.server.ThreadingHTTPServer(('127.0.0.1',8140),H).serve_forever()
