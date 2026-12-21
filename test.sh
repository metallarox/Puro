#!/bin/bash
# richiede: sudo apt install libandroid-json-java
set -e; cd "$(dirname "$0")"; mkdir -p out/test
C=/usr/share/java/com.android.json.jar; S=app/src/main/java/it/iv3hga/puro
javac -encoding UTF-8 -cp $C -d out/test $S/Modello.java $S/Cerca.java test/it/iv3hga/puro/Prova.java
java -cp $C:out/test it.iv3hga.puro.Prova
