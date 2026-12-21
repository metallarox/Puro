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
crash()
