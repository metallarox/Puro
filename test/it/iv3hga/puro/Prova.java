package it.iv3hga.puro;

import java.util.Arrays;

/** Controlli sulla parte senza Android: ./test.sh */
public class Prova {
    static int n;
    static void ok(boolean b, String s) { n++; if (!b) throw new AssertionError(s); }
    static void rifiuta(Modello m, String s) {
        String prima = m.esporta(false);
        try { m.importa(s); } catch (IllegalArgumentException e) {
            ok(prima.equals(m.esporta(false)), "import fallito ha modificato i dati: " + s); return; }
        throw new AssertionError("accettato: " + s);
    }
    public static void main(String[] a) {
        Modello m = new Modello();
        for (Modello.Param p : Modello.PARAMS) {
            ok(p.def != null, p.chiave);
            if (p.tipo == Modello.Tipo.INT) ok(p.min <= (Integer) p.def && (Integer) p.def <= p.max, p.chiave);
            if (p.tipo == Modello.Tipo.SCELTA) ok(Arrays.asList(p.scelte).contains(p.def), p.chiave);
        }
        ok(m.temaAttivo("Puro"), "predefinito");
        for (String t : Modello.TEMI.keySet()) { m.applicaTema(t); ok(m.temaAttivo(t), t); }
        m.applicaTema("Rubrica");
        m.metti("rigaAltezza", 70); m.metti("indiceLato", "Sinistra"); m.metti("sfondo", 0x80112233);
        m.barra.add("com.spotify.music/.X"); m.nomi.put("a/b", "È \"mia\""); m.nascoste.add("c/d"); m.avviato = true;
        Modello.Elemento e = new Modello.Elemento("app", .25f, 1f, 30); e.app = "a/b#10"; e.colore = 0xFF010203; m.home.add(e);
        Modello.Elemento pl = new Modello.Elemento("player", .5f, .5f, 16); pl.larghezza = 70; pl.altezza = 200; m.home.add(pl);
        String tutto = m.esporta(false);
        Modello k = new Modello();
        ok(k.importa(tutto).equals("completo") && k.esporta(false).equals(tutto), "andata e ritorno");
        ok(k.num("sfondo") == 0x80112233, "alfa del colore");
        // solo tema: home, barra e lato rubrica restano quelli dell'utente
        Modello z = new Modello(); z.barra.add("x/y"); z.avviato = true;
        ok(z.importa(m.esporta(true)).equals("tema"), "tema");
        ok(z.num("rigaAltezza") == 70 && z.str("indiceLato").equals("Destra") && z.barra.size() == 1 && z.home.size() == 3, "tema isolato");
        // file rotti o ostili
        rifiuta(z, ""); rifiuta(z, "ciao"); rifiuta(z, "[]"); rifiuta(z, "{}"); rifiuta(z, "{\"formato\":\"puro\"}");
        rifiuta(z, "{\"formato\":\"puro\",\"versione\":99,\"parametri\":{}}");
        z.importa("{\"formato\":\"puro\",\"versione\":1,\"parametri\":{\"rigaAltezza\":99999,\"sfondo\":\"rosso\",\"carattere\":7,\"griglia\":\"si\"},"
                + "\"home\":[null,5,{\"tipo\":\"boh\"},{\"tipo\":\"ora\",\"x\":9,\"y\":-3,\"misura\":100000}],\"barra\":[\"1\",\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\"]}");
        ok(z.num("rigaAltezza") == 96 && z.temaAttivo("Puro") && z.si("griglia"), "limiti");
        ok(z.home.size() == 1 && z.home.get(0).x == 1 && z.home.get(0).y == 0 && z.home.get(0).misura == 160, "elementi");
        ok(z.barra.size() == 6, "barra");
        ok(Modello.leggiColore("#12bdb0") == 0xFF12BDB0 && Modello.leggiColore("#12") == null, "colori");
        // barra libera e app a riquadro
        Modello l = new Modello();
        ok(!l.barraLibera() && l.home.size() == 3, "barra fissa in partenza");
        l.metti("barraPosizione", "Libera");
        Modello.Elemento eb = l.elementoBarra(); eb.x = .5f; eb.y = .75f; eb.larghezza = 60;
        ok(l.barraLibera() && l.elementoBarra() == eb && l.home.size() == 4, "una sola barra");
        Modello.Elemento r = new Modello.Elemento("app", 0, 0, 16); r.app = "a/b"; r.larghezza = 100; r.altezza = 80; l.home.add(r);
        Modello l2 = new Modello(); l2.importa(l.esporta(false));
        ok(l2.esporta(false).equals(l.esporta(false)) && l2.elementoBarra().larghezza == 60 && l2.barraLibera(), "barra salvata");
        ok(l2.home.get(4).riquadro() && l2.home.get(4).larghezza == 100 && l2.home.get(4).altezza == 80, "riquadro salvato");
        // file della 1.1.0: le app senza larghezza restano testo, il player tiene le sue misure
        l2.importa("{\"formato\":\"puro\",\"versione\":1,\"parametri\":{},\"home\":[{\"tipo\":\"app\",\"app\":\"a/b\"},{\"tipo\":\"player\"},"
                + "{\"tipo\":\"barra\",\"larghezza\":1},{\"tipo\":\"barra\"},{\"tipo\":\"app\",\"larghezza\":900,\"altezza\":900}]}");
        ok(l2.home.size() == 4 && !l2.home.get(0).riquadro() && l2.home.get(1).larghezza == 90 && l2.home.get(1).altezza == 124, "file 1.1.0");
        ok(l2.home.get(2).larghezza == 30 && l2.home.get(3).larghezza == 100 && l2.home.get(3).altezza == 160, "limiti dimensioni");
        // rubrica e ricerca
        ok(Cerca.lettera(Cerca.normale("Èvento")) == 'E' && Cerca.lettera("7zip") == '#' && Cerca.lettera("") == '#', "lettere");
        ok(Cerca.punteggio("google maps", "goo") == 0 && Cerca.punteggio("google maps", "ma") == 1
                && Cerca.punteggio("google maps", "gm") == 2 && Cerca.punteggio("google maps", "ogle") == 3
                && Cerca.punteggio("google maps", "z") == -1 && Cerca.punteggio("qualsiasi", "") == 0, "ricerca");
        ok(Cerca.piuVicina(Arrays.asList('#', 'B', 'F'), 'G') == 2 && Cerca.piuVicina(Arrays.asList('B'), '#') == 0, "vicina");
        System.out.println("OK, " + n + " controlli");
    }
}
