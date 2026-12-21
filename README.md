# Puro

Launcher Android minimale, veloce e personalizzabile. Creato da Elia Parussini.
Java nativo, nessuna libreria esterna, Android 8.0 o successivo.

## Uso

- **Rubrica laterale**: tocca o scorri le lettere; il menu si apre centrato sulla lettera.
- **Barra**: tieni premuta un'app per cambiarla o toglierla (massimo 6). *Sposta la barra* la rende libera sulla home, da trascinare come un widget; *Dimensioni della barra* regola altezza, icone e nomi.
- **App a riquadro**: *Sposta l'app sulla home* trasforma un'app della barra in un riquadro da trascinare, con larghezza (fino a tutta la riga) e altezza a scelta. Vale anche per le app già sulla home: in modifica toccale e scegli *Dimensioni*.
- **Home**: tieni premuto un elemento per spostarlo; tieni premuto uno spazio vuoto per le altre azioni. In modifica, tocca un elemento per dimensione, colore ed eliminazione.
- **Menu**: tieni premuta un'app per aggiungerla alla home o alla barra, rinominarla, nasconderla o disinstallarla.
- **Impostazioni**: temi, ogni parametro, esportazione e importazione in JSON (tutto oppure solo il tema).

## Due varianti

- **base**: nessun permesso sensibile. I comandi musica funzionano, ma non si vedono titolo e artista.
- **player**: dichiara l'accesso alle notifiche per mostrare titolo e artista. Play Protect può bloccarne l'installazione da browser, chat o gestore file.

Hanno lo stesso ID e la stessa firma: si installano una sopra l'altra senza perdere la configurazione.

## Compilare

- Android Studio: apri la cartella e premi Run.
- Ubuntu, senza Android Studio: `./build.sh base` oppure `./build.sh player` (i pacchetti necessari sono indicati nel file).
- Controlli su configurazione e ricerca: `./test.sh`

`firma.keystore` serve per installare gli aggiornamenti sopra la versione presente. Conservalo e non pubblicarlo.

## Versioni

Le novità sono in [CHANGELOG.md](CHANGELOG.md). A ogni versione si aggiornano numero e codice in `app/build.gradle` e `build.sh`.

## Codice

| File | Contenuto |
|---|---|
| `Modello.java` | Parametri, temi, home, import/export. Un nuovo parametro è una riga in `PARAMS` |
| `HomeActivity.java` | Tasto Home, barra, menu, modalità sicura |
| `HomeCanvas.java` | Elementi trascinabili e gesti |
| `IndiceView.java` | Rubrica a linguette |
| `MenuApp.java` | Elenco e ricerca |
| `Player.java` | Comandi musica, titolo e artista |
| `Elenco.java` | App installate e icone |
| `ImpostazioniActivity.java` | Schermata impostazioni, generata dai parametri |
