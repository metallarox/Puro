from comune import *
avvia("puro.apk"); foto("home")
b=trova("Rubrica alfabetica"); print("indice",b); x=mezzo(b)[0]; h=b[3]-b[1]
def y(c): return b[1]+(ord(c)-64+.5)*h/27
for modo in ("da home","menu gia aperto"):
    print("==",modo)
    ev("DOWN",x,y("D")); time.sleep(1); print("D",testi()[:14]); foto(modo[:2]+"D")
    for c in "EFGHIKLM": ev("MOVE",x,y(c))
    time.sleep(1); print("M",testi()[:14]); foto(modo[:2]+"M")
    for c in "NPRST": ev("MOVE",x,y(c))
    time.sleep(1); print("T",testi()[:14])
    ev("UP",x,y("T")); time.sleep(1); print("su",testi()[:14]); foto(modo[:2]+"su")
sh("input","swipe","400","1500","400","700","200"); time.sleep(1.5); print("scorso",testi()[:14])
sh("input","tap",str(x),str(int(y("B")))); time.sleep(1); print("tap B",testi()[:14]); foto("tapB")

# secondo giro: menu chiuso e riaperto dalla rubrica
sh("input","keyevent","HOME"); time.sleep(1.5)
sh("input","tap",str(x),str(int(y("S")))); time.sleep(1); print("riaperto S",testi()[:14])
sh("input","tap",str(x),str(int(y("Z")))); time.sleep(1); print("Z",testi()[:14]); foto("Z")
tocca("Cerca un'app"); sh("input","text","g"); time.sleep(1.5); print("cerca g",testi()[:8]); foto("cerca")
sh("input","keyevent","HOME"); time.sleep(1.5); sh("input","keyevent","HOME"); time.sleep(1)
def lungo(s):
    b=trova(s); a,c=mezzo(b); sh("input","swipe",str(a),str(c),str(a),str(c),"900"); time.sleep(1)
def trascina(s,X,Y):
    b=trova(s); a,c=mezzo(b); ev("DOWN",a,c); time.sleep(.3)
    for k in range(1,9): ev("MOVE",a+(X-a)*k/8,c+(Y-c)*k/8)
    ev("UP",X,Y); time.sleep(1)
def dove(s): print("DOVE",s,trova(s))
tocca("Scegli un'app per la barra"); tocca("Aepp A1"); dove("Aepp A1"); foto("barra1")
lungo("Aepp A1"); foto("azioni"); tocca("Sposta la barra"); time.sleep(1); dove("Aepp A1"); foto("libera")
trascina("Aepp A1",300,1900); dove("Aepp A1"); foto("spostata")
tocca("Aepp A1"); print("menu barra",testi()); tocca("Dimensioni"); foto("dimensioni")
for n,f in (("Dimensione icone",.45),("Larghezza",.6)):
    b=trova(n,[z for z in nodi() if z[1]==n]); print(n,b)
    if b: sh("input","tap",str(int(b[0]+(b[2]-b[0])*f)),str(mezzo(b)[1])); time.sleep(1)
foto("dimensioni2"); tocca("OK"); tocca("Fine"); dove("Aepp A1"); foto("fine")
sh("am","force-stop","it.iv3hga.puro"); sh("am","start","-n","it.iv3hga.puro/.HomeActivity"); time.sleep(4); print("dopo riavvio"); dove("Aepp A1")
lungo("Aepp A1"); tocca("Aepp A1"); tocca("App: Aepp A1"); print("azioni app",testi()); tocca("Sposta l'app sulla home"); time.sleep(3); dove("Aepp A1"); foto("riquadro")
tocca("Annulla"); print("annullato"); dove("Aepp A1"); foto("annullato")
lungo("Aepp A1"); tocca("Aepp A1"); tocca("App: Aepp A1"); tocca("Sposta l'app sulla home"); time.sleep(3)
trascina("Aepp A1",540,1500); tocca("Fine"); dove("Aepp A1"); foto("riquadro2")
crash()
