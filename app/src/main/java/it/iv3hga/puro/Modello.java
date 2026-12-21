package it.iv3hga.puro;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tutta la configurazione del launcher. Nessuna dipendenza da Android: solo org.json.
 * Per aggiungere un parametro basta una riga in PARAMS: la schermata impostazioni,
 * il salvataggio e l'import/export lo gestiscono da soli.
 */
public final class Modello {
    public static final int VERSIONE = 1;
    public static final int MAX_BARRA = 6;
    /** Sotto questa larghezza (%) un'app sulla home torna semplice testo. */
    public static final int MIN_RIQUADRO = 15;

    public enum Tipo { BOOL, INT, COLORE, SCELTA }

    public static final class Param {
        public final String chiave, nome, sezione, unita;
        public final Tipo tipo;
        public final Object def;
        public final int min, max;
        public final String[] scelte;
        public final boolean tema;

        Param(String sezione, boolean tema, String chiave, String nome, Tipo tipo, Object def,
              int min, int max, String unita, String[] scelte) {
            this.sezione = sezione; this.tema = tema; this.chiave = chiave; this.nome = nome;
            this.tipo = tipo; this.def = def; this.min = min; this.max = max;
            this.unita = unita; this.scelte = scelte;
        }

        /** Riporta un valore letto da JSON entro i limiti; null se non valido. */
        Object valida(Object v) {
            switch (tipo) {
                case BOOL: return v instanceof Boolean ? v : null;
                case INT:
                    if (!(v instanceof Number)) return null;
                    double d = ((Number) v).doubleValue();
                    if (Double.isNaN(d)) return null;
                    return (int) Math.max(min, Math.min(max, Math.round(d)));
                case COLORE: return v instanceof String ? leggiColore((String) v) : null;
                default:
                    for (String s : scelte) if (s.equals(v)) return s;
                    return null;
            }
        }
    }

    /** Un oggetto posizionabile sulla home. x e y sono frazioni 0..1 dello spazio libero. */
    public static final class Elemento {
        public String tipo;           // ora, data, batteria, app, nota, player, barra
        public float x, y;
        public int misura;            // sp
        public Integer colore;        // null = colore del tema
        public int larghezza;         // player, barra e app, % della home; app: 0 = quanto il nome
        public int altezza;           // player e app a riquadro, dp
        public String app = "";       // chiave app
        public String testo = "";     // nota, oppure nome dell'app di riserva

        public Elemento(String tipo, float x, float y, int misura) {
            this.tipo = tipo; this.x = x; this.y = y; this.misura = misura;
            larghezza = tipo.equals("player") ? 90 : tipo.equals("barra") ? 100 : 0;
            altezza = tipo.equals("player") ? 124 : 56;
        }

        /** App con sfondo e icona, larga quanto si vuole. */
        public boolean riquadro() { return tipo.equals("app") && larghezza > 0; }

        /** Riporta le dimensioni entro i limiti del tipo. */
        void limita() {
            if (tipo.equals("app")) {
                larghezza = larghezza < MIN_RIQUADRO ? 0 : Math.min(100, larghezza);
                altezza = Math.max(40, Math.min(160, altezza));
            } else {
                larghezza = Math.max(tipo.equals("barra") ? 30 : 45, Math.min(100, larghezza));
                // l'altezza della barra è un parametro: vale anche quando è fissa
                if (tipo.equals("player")) altezza = Math.max(90, Math.min(240, altezza));
            }
        }
    }

    public static final String[] TIPI = {"ora", "data", "batteria", "app", "nota", "player", "barra"};
    static final String[] AZIONI = {"Nessuna", "Menu", "Cerca", "Notifiche", "Impostazioni"};
    public static final List<Param> PARAMS;
    private static final Map<String, Param> INDICE = new HashMap<String, Param>();
    public static final Map<String, Object[]> TEMI = new LinkedHashMap<String, Object[]>();

    private static List<Param> costruendo = new ArrayList<Param>();

    private static void b(String s, boolean t, String k, String n, boolean d) {
        costruendo.add(new Param(s, t, k, n, Tipo.BOOL, d, 0, 1, "", null));
    }
    private static void i(String s, boolean t, String k, String n, int d, int min, int max, String u) {
        costruendo.add(new Param(s, t, k, n, Tipo.INT, d, min, max, u, null));
    }
    private static void c(String k, String n, String d) {
        costruendo.add(new Param("Tema", true, k, n, Tipo.COLORE, leggiColore(d), 0, 0, "", null));
    }
    private static void s(String s, boolean t, String k, String n, String d, String... scelte) {
        costruendo.add(new Param(s, t, k, n, Tipo.SCELTA, d, 0, 0, "", scelte));
    }

    static {
        c("sfondo", "Sfondo", "#FF05070D");
        c("testo", "Testo", "#FFFFFFFF");
        c("tenue", "Testo secondario", "#FF8A93A3");
        c("accento", "Accento", "#FF12BDB0");
        c("barraSfondo", "Sfondo barra", "#FF10141D");
        c("menuSfondo", "Sfondo menu", "#FF05070D");
        c("indiceSfondo", "Linguette rubrica", "#FF161C28");
        c("indiceTesto", "Lettere rubrica", "#FFB9C2D0");
        s("Tema", true, "carattere", "Carattere", "Normale",
                "Normale", "Leggero", "Medio", "Condensato", "Monospazio", "Con grazie");
        i("Tema", true, "raggio", "Angoli arrotondati", 14, 0, 32, "dp");

        b("Barra fissa", false, "barraMostra", "Mostra la barra", true);
        s("Barra fissa", false, "barraPosizione", "Posizione", "In alto", "In alto", "In basso", "Libera");
        i("Barra fissa", true, "barraAltezza", "Altezza", 56, 40, 160, "dp");
        i("Barra fissa", true, "barraIcona", "Dimensione icone", 36, 18, 144, "dp");
        i("Barra fissa", true, "barraTesto", "Dimensione nomi", 16, 10, 34, "sp");
        b("Barra fissa", false, "barraIcone", "Icone delle app", true);
        b("Barra fissa", false, "barraNomi", "Nomi delle app", true);
        b("Barra fissa", false, "barraMedia", "Comandi musica", true);

        b("Home", false, "homeIcone", "Icone accanto alle app", false);
        b("Home", false, "griglia", "Aggancia alla griglia", true);
        i("Home", false, "passo", "Passo della griglia", 16, 4, 48, "dp");
        b("Home", false, "blocca", "Blocca gli elementi", false);
        b("Home", false, "statoMostra", "Mostra barra di stato Android", true);

        i("Menu app", true, "rigaAltezza", "Altezza righe", 54, 36, 96, "dp");
        i("Menu app", true, "menuTesto", "Dimensione testo", 19, 12, 34, "sp");
        b("Menu app", true, "menuIcone", "Mostra le icone", true);
        i("Menu app", true, "iconaMisura", "Dimensione icone", 34, 18, 60, "dp");
        b("Menu app", true, "iconeGrigie", "Icone in bianco e nero", false);
        b("Menu app", false, "intestazioni", "Titoli delle lettere", true);
        s("Menu app", false, "cercaPosizione", "Campo di ricerca", "In basso", "In alto", "In basso", "Nascosto");
        b("Menu app", false, "tastieraSubito", "Apri subito la tastiera", false);
        b("Menu app", false, "avvioUnico", "Avvia se resta un solo risultato", false);
        b("Menu app", false, "animazioni", "Animazioni", true);

        s("Rubrica", false, "indiceLato", "Lato", "Destra", "Destra", "Sinistra");
        s("Rubrica", true, "indiceStile", "Stile", "Linguette", "Linguette", "Semplice");
        i("Rubrica", true, "indiceLarghezza", "Larghezza", 38, 20, 72, "dp");
        i("Rubrica", true, "indiceMisura", "Dimensione lettere", 14, 8, 26, "sp");
        i("Rubrica", true, "indiceAltezza", "Altezza", 100, 35, 100, "%");
        i("Rubrica", false, "indiceMargine", "Distanza dal bordo", 0, 0, 40, "dp");
        b("Rubrica", false, "indiceHome", "Visibile anche sulla home", true);
        b("Rubrica", false, "indiceUsate", "Solo lettere con app", false);
        b("Rubrica", false, "indiceBolla", "Lettera grande durante la scelta", true);
        b("Rubrica", false, "vibrazione", "Vibrazione a ogni lettera", true);

        s("Gesti sulla home", false, "gestoSu", "Scorri in su", "Menu", AZIONI);
        s("Gesti sulla home", false, "gestoGiu", "Scorri in giù", "Notifiche", AZIONI);
        s("Gesti sulla home", false, "gestoSinistra", "Scorri a sinistra", "Menu", AZIONI);
        s("Gesti sulla home", false, "gestoDestra", "Scorri a destra", "Cerca", AZIONI);
        s("Gesti sulla home", false, "gestoDoppio", "Doppio tocco", "Cerca", AZIONI);

        PARAMS = Collections.unmodifiableList(costruendo);
        for (Param p : PARAMS) INDICE.put(p.chiave, p);

        // sfondo, testo, tenue, accento, barra, menu, linguette, lettere, carattere, raggio
        tema("Puro", "#FF05070D", "#FFFFFFFF", "#FF8A93A3", "#FF12BDB0", "#FF10141D", "#FF05070D", "#FF161C28", "#FFB9C2D0", "Normale", 14);
        tema("Puro chiaro", "#FFF6F8FA", "#FF0B0F17", "#FF5E6878", "#FF067F76", "#FFE6EAEF", "#FFF6F8FA", "#FFDCE2E9", "#FF3A4454", "Normale", 14);
        tema("Nero OLED", "#FF000000", "#FFE8E8E8", "#FF808080", "#FFFFFFFF", "#FF000000", "#FF000000", "#FF000000", "#FF9A9A9A", "Leggero", 0);
        tema("Rubrica", "#FFF3EBDA", "#FF2B2620", "#FF756955", "#FFA8321F", "#FFE4D7BD", "#FFF8F2E5", "#FFDCCBA8", "#FF4A3F2F", "Con grazie", 6);
        tema("Oscilloscopio", "#FF04110A", "#FF8CFFB4", "#FF4FA673", "#FFFFC247", "#FF0A1F13", "#FF04110A", "#FF0D2818", "#FF6FD896", "Monospazio", 2);
        tema("Trasparente", "#59000000", "#FFFFFFFF", "#FFD0D5DD", "#FF3FE0D3", "#80000000", "#D905070D", "#66000000", "#FFFFFFFF", "Medio", 18);
    }

    private static final String[] CHIAVI_TEMA = {"sfondo", "testo", "tenue", "accento", "barraSfondo",
            "menuSfondo", "indiceSfondo", "indiceTesto", "carattere", "raggio"};

    private static void tema(String nome, Object... v) {
        for (int k = 0; k < 8; k++) v[k] = leggiColore((String) v[k]);
        TEMI.put(nome, v);
    }

    private final Map<String, Object> valori = new HashMap<String, Object>();
    public final List<Elemento> home = new ArrayList<Elemento>();
    public final List<String> barra = new ArrayList<String>();
    public final Map<String, String> nomi = new LinkedHashMap<String, String>();
    public final Set<String> nascoste = new LinkedHashSet<String>();
    /** Falso finché non sono state scelte le app iniziali (telefono, Spotify, ...). */
    public boolean avviato;

    public Modello() { ripristina(); }

    public void ripristina() {
        valori.clear(); home.clear(); barra.clear(); nomi.clear(); nascoste.clear();
        avviato = false;
        home.add(new Elemento("ora", 0.06f, 0.06f, 64));
        home.add(new Elemento("data", 0.06f, 0.21f, 17));
        home.add(new Elemento("batteria", 0.06f, 0.26f, 14));
    }

    /** Vero se la barra sta sulla home e si sposta come gli altri elementi. */
    public boolean barraLibera() { return si("barraMostra") && str("barraPosizione").equals("Libera"); }

    /** Posto della barra sulla home; lo crea la prima volta. */
    public Elemento elementoBarra() {
        for (Elemento e : home) if (e.tipo.equals("barra")) return e;
        Elemento e = new Elemento("barra", .5f, .4f, 16);
        home.add(e);
        return e;
    }

    // --- accesso ai parametri ---
    public Object val(String k) {
        Object v = valori.get(k);
        return v != null ? v : INDICE.get(k).def;
    }
    public boolean si(String k) { return (Boolean) val(k); }
    public int num(String k) { return (Integer) val(k); }
    public String str(String k) { return (String) val(k); }

    public void metti(String k, Object v) {
        Object ok = INDICE.get(k).tipo == Tipo.COLORE && v instanceof Integer ? v : INDICE.get(k).valida(v);
        if (ok != null) valori.put(k, ok);
    }

    public void applicaTema(String nome) {
        Object[] t = TEMI.get(nome);
        for (int k = 0; k < CHIAVI_TEMA.length; k++) metti(CHIAVI_TEMA[k], t[k]);
    }

    public boolean temaAttivo(String nome) {
        Object[] t = TEMI.get(nome);
        for (int k = 0; k < CHIAVI_TEMA.length; k++) if (!val(CHIAVI_TEMA[k]).equals(t[k])) return false;
        return true;
    }

    // --- colori ---
    public static Integer leggiColore(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (!s.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) return null;
        long v = Long.parseLong(s, 16);
        if (s.length() == 6) v |= 0xFF000000L;
        return (int) v;
    }
    public static String scriviColore(int c) { return String.format("#%08X", c); }

    /** Vero se sul colore si legge meglio il testo scuro. */
    public static boolean chiaro(int c) {
        return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) > 150;
    }

    // --- JSON ---
    public String esporta(boolean soloTema) {
        try {
            JSONObject o = new JSONObject();
            o.put("formato", "puro");
            o.put("versione", VERSIONE);
            o.put("tipo", soloTema ? "tema" : "completo");
            JSONObject p = new JSONObject();
            for (Param q : PARAMS) {
                if (soloTema && !q.tema) continue;
                Object v = val(q.chiave);
                p.put(q.chiave, q.tipo == Tipo.COLORE ? scriviColore((Integer) v) : v);
            }
            o.put("parametri", p);
            if (!soloTema) {
                JSONArray h = new JSONArray();
                for (Elemento e : home) {
                    JSONObject j = new JSONObject();
                    j.put("tipo", e.tipo);
                    j.put("x", Math.round(e.x * 10000) / 10000.0);
                    j.put("y", Math.round(e.y * 10000) / 10000.0);
                    j.put("misura", e.misura);
                    if (e.tipo.equals("player") || e.tipo.equals("barra") || e.riquadro()) {
                        j.put("larghezza", e.larghezza);
                        j.put("altezza", e.altezza);
                    }
                    if (e.colore != null) j.put("colore", scriviColore(e.colore));
                    if (e.app.length() > 0) j.put("app", e.app);
                    if (e.testo.length() > 0) j.put("testo", e.testo);
                    h.put(j);
                }
                o.put("home", h);
                JSONArray ba = new JSONArray();
                for (String k : barra) ba.put(k);
                o.put("barra", ba);
                JSONObject n = new JSONObject();
                for (Map.Entry<String, String> e : nomi.entrySet()) n.put(e.getKey(), e.getValue());
                o.put("nomi", n);
                JSONArray na = new JSONArray();
                for (String k : nascoste) na.put(k);
                o.put("nascoste", na);
                o.put("avviato", avviato);
            }
            return o.toString(2);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Applica un file esportato. Se il file non è valido lancia IllegalArgumentException
     * e la configurazione corrente resta intatta. Restituisce "tema" o "completo".
     */
    public String importa(String testo) {
        JSONObject o;
        try {
            o = new JSONObject(testo.startsWith("\uFEFF") ? testo.substring(1) : testo);
        } catch (JSONException e) {
            throw new IllegalArgumentException("Il file non è un JSON valido");
        }
        if (!"puro".equals(o.optString("formato")))
            throw new IllegalArgumentException("Non è un file di Puro");
        if (o.optInt("versione", 0) > VERSIONE)
            throw new IllegalArgumentException("File creato da una versione più recente di Puro");
        JSONObject p = o.optJSONObject("parametri");
        if (p == null) throw new IllegalArgumentException("Nel file mancano i parametri");
        boolean soloTema = "tema".equals(o.optString("tipo"));

        if (!soloTema) valori.clear();
        for (Param q : PARAMS) {
            if (soloTema && !q.tema) continue;
            Object v = q.valida(p.opt(q.chiave));
            if (v != null) valori.put(q.chiave, v);
        }
        if (soloTema) return "tema";

        home.clear(); barra.clear(); nomi.clear(); nascoste.clear();
        avviato = o.optBoolean("avviato", true);
        JSONArray h = o.optJSONArray("home");
        for (int k = 0; h != null && k < h.length() && k < 200; k++) {
            JSONObject j = h.optJSONObject(k);
            if (j == null) continue;
            String tipo = j.optString("tipo");
            boolean noto = false;
            for (String t : TIPI) noto |= t.equals(tipo);
            if (!noto) continue;
            if (tipo.equals("barra")) { // ce n'è una sola
                boolean doppia = false;
                for (Elemento x : home) doppia |= x.tipo.equals("barra");
                if (doppia) continue;
            }
            Elemento e = new Elemento(tipo, frazione(j.optDouble("x", 0)), frazione(j.optDouble("y", 0)),
                    Math.max(8, Math.min(160, j.optInt("misura", 20))));
            e.colore = leggiColore(j.optString("colore", ""));
            e.larghezza = j.optInt("larghezza", e.larghezza);
            e.altezza = j.optInt("altezza", e.altezza);
            e.limita();
            e.app = j.optString("app", "");
            e.testo = j.optString("testo", "");
            home.add(e);
        }
        JSONArray ba = o.optJSONArray("barra");
        for (int k = 0; ba != null && k < ba.length() && barra.size() < MAX_BARRA; k++) {
            String s = ba.optString(k, "");
            if (s.length() > 0 && !barra.contains(s)) barra.add(s);
        }
        JSONObject n = o.optJSONObject("nomi");
        if (n != null) for (Iterator<String> it = n.keys(); it.hasNext(); ) {
            String k = it.next();
            String v = n.optString(k, "").trim();
            if (v.length() > 0) nomi.put(k, v);
        }
        JSONArray na = o.optJSONArray("nascoste");
        for (int k = 0; na != null && k < na.length(); k++) nascoste.add(na.optString(k, ""));
        return "completo";
    }

    static float frazione(double d) {
        return Double.isNaN(d) ? 0f : (float) Math.max(0, Math.min(1, d));
    }
}
