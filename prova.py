from comune import *
avvia("puro.apk"); foto("home")
b=trova("Rubrica alfabetica"); print("indice",b); x=mezzo(b)[0]; h=b[3]-b[1]
def y(c): return b[1]+(ord(c)-64+.5)*h/27
sh("logcat","-c")
ev("DOWN",x,y("D")); time.sleep(1); ev("MOVE",x,y("M")); time.sleep(1); ev("MOVE",x,y("S")); time.sleep(1); ev("UP",x,y("S")); time.sleep(1)
print("LOG1"); print(sh("logcat","-d","-s","TRACCIA:I"))
sh("input","keyevent","HOME"); time.sleep(1.5)
def lungo(s):
    b=trova(s); a,c=mezzo(b); sh("input","swipe",str(a),str(c),str(a),str(c),"900"); time.sleep(1)
def trascina(s,X,Y):
    b=trova(s); a,c=mezzo(b); ev("DOWN",a,c); time.sleep(.3)
    for k in range(1,9): ev("MOVE",a+(X-a)*k/8,c+(Y-c)*k/8)
    ev("UP",X,Y); time.sleep(1)
def dove(s): print("DOVE",s,trova(s))
tocca("Scegli un'app per la barra"); tocca("Aepp A1"); dove("Aepp A1"); foto("barra1")
sh("logcat","-c"); lungo("Aepp A1"); foto("azioni"); tocca("Sposta la barra"); time.sleep(1); dove("Aepp A1"); foto("libera")
trascina("Aepp A1",300,1900); dove("Aepp A1"); foto("spostata")
print("LOG2"); print(sh("logcat","-d","-s","TRACCIA:I"))
crash()
