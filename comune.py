import subprocess,re,time,base64,io
from PIL import Image
def sh(*a,t=60): return subprocess.run(["adb","shell",*a],capture_output=True,timeout=t).stdout.decode(errors="replace")
def adb(*a): r=subprocess.run(["adb",*a],capture_output=True,text=True); print(a,r.stdout[-200:],r.stderr[-300:]); return r
def foto(n):
    p=subprocess.run(["adb","exec-out","screencap","-p"],capture_output=True).stdout
    i=Image.open(io.BytesIO(p)).convert("RGB"); i.thumbnail((400,900)); b=io.BytesIO(); i.save(b,"JPEG",quality=60)
    s=base64.b64encode(b.getvalue()).decode()
    for k in range(0,len(s),4000): print(f"@@{n}@{s[k:k+4000]}")
def nodi():
    for _ in range(4):
        sh("uiautomator","dump","/sdcard/u.xml"); x=sh("cat","/sdcard/u.xml")
        r=[]
        for t in re.findall(r"<node [^>]*>",x):
            g=lambda k:(re.search(k+r'="([^"]*)"',t) or [0,""])[1]
            b=list(map(int,re.findall(r"\d+",g("bounds"))))
            r.append((g("text"),g("content-desc"),b,g("package")))
        if r: return r
        time.sleep(1)
    return []
def testi(): return [n[0] for n in nodi() if n[0]]
def trova(s,da=None):
    for n in (da or nodi()):
        if s in (n[0],n[1]): return n[2]
def mezzo(b): return (b[0]+b[2])//2,(b[1]+b[3])//2
def tocca(s):
    b=trova(s)
    if not b: print("NON TROVATO",s,testi()); return False
    x,y=mezzo(b); sh("input","tap",str(x),str(y)); time.sleep(1); return True
def ev(k,x,y): sh("input","motionevent",k,str(int(x)),str(int(y)))
def avvia(apk):
    sh("settings","put","global","hide_error_dialogs","1"); time.sleep(20)
    adb("install","-r","finta.apk"); adb("install","-r",apk)
    sh("cmd","package","set-home-activity","it.iv3hga.puro/.HomeActivity")
    sh("am","start","-n","it.iv3hga.puro/.HomeActivity"); time.sleep(8)
    for _ in range(5):
        if trova("Rubrica alfabetica"): break
        tocca("Close app"); sh("am","start","-n","it.iv3hga.puro/.HomeActivity"); time.sleep(4)
def crash():
    c=subprocess.run(["adb","logcat","-d","-b","crash"],capture_output=True,text=True).stdout
    print("CRASH:",c[-2500:] if "it.iv3hga.puro" in c else "nessuno")
