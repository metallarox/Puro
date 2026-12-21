package it.iv3hga.puro;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Ricerca e indice alfabetico. Senza dipendenze da Android. */
public final class Cerca {
    private Cerca() {}

    /** Minuscolo e senza accenti. */
    public static String normale(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder b = new StringBuilder(n.length());
        for (int i = 0; i < n.length(); i++)
            if (Character.getType(n.charAt(i)) != Character.NON_SPACING_MARK) b.append(n.charAt(i));
        return b.toString().toLowerCase(Locale.ROOT).trim();
    }

    /** Lettera della rubrica: A-Z, oppure # per tutto il resto. */
    public static char lettera(String normale) {
        if (normale.length() == 0) return '#';
        char c = Character.toUpperCase(normale.charAt(0));
        return c >= 'A' && c <= 'Z' ? c : '#';
    }

    /** 0 = inizia così, 1 = una parola inizia così, 2 = iniziali, 3 = contiene, -1 = no. */
    public static int punteggio(String nome, String q) {
        if (nome.startsWith(q)) return 0;
        StringBuilder iniziali = new StringBuilder();
        boolean parola = false;
        for (int i = 0; i < nome.length(); i++) {
            if (Character.isLetterOrDigit(nome.charAt(i))
                    && (i == 0 || !Character.isLetterOrDigit(nome.charAt(i - 1)))) {
                iniziali.append(nome.charAt(i));
                if (nome.startsWith(q, i)) parola = true;
            }
        }
        if (parola) return 1;
        if (q.length() > 1 && iniziali.toString().startsWith(q)) return 2;
        return nome.contains(q) ? 3 : -1;
    }

    /** Posizione della lettera, o della più vicina presente; -1 se la lista è vuota. */
    public static int piuVicina(List<Character> presenti, char c) {
        int migliore = -1, dist = 1000;
        for (int i = 0; i < presenti.size(); i++) {
            int d = Math.abs(ordine(presenti.get(i)) - ordine(c));
            if (d < dist) { dist = d; migliore = i; }
        }
        return migliore;
    }

    static int ordine(char c) { return c == '#' ? 0 : c - 'A' + 1; }
}
