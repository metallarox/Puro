package it.iv3hga.puro;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Finestre di scelta: app, colore, testo. */
final class Scelte {
    interface SuApp { void scelta(Elenco.App a); }
    interface SuColore { void scelto(int c); }
    interface SuTesto { void scritto(String s); }

    private Scelte() {}

    static void app(Context c, String titolo, final SuApp f) {
        final List<Elenco.App> tutte = Elenco.get(c).tutte();
        final List<Elenco.App> viste = new ArrayList<Elenco.App>(tutte);
        AlertDialog.Builder b = Ui.dialogo(c).setTitle(titolo).setNegativeButton("Annulla", null);
        final Context dc = b.getContext();
        LinearLayout l = new LinearLayout(dc);
        l.setOrientation(LinearLayout.VERTICAL);
        final EditText q = Ui.campo(dc, "", "Cerca");
        l.addView(Ui.margini(dc, q));
        ListView lv = new ListView(dc);
        final ArrayAdapter<Elenco.App> ad = new ArrayAdapter<Elenco.App>(dc, android.R.layout.simple_list_item_1, viste) {
            @Override public View getView(int p, View v, ViewGroup g) {
                TextView t = (TextView) super.getView(p, v, g);
                t.setText(getItem(p).nome);
                return t;
            }
        };
        lv.setAdapter(ad);
        l.addView(lv, Ui.lp(Ui.PIENO, 0, 1));
        final AlertDialog d = b.setView(l).create();
        q.addTextChangedListener(new Ui.Scritto() {
            @Override void nuovo(String s) {
                String n = Cerca.normale(s);
                List<Elenco.App> r = new ArrayList<Elenco.App>();
                for (Elenco.App a : tutte) if (Cerca.punteggio(a.normale, n) >= 0) r.add(a);
                ad.clear();
                ad.addAll(r);
            }
        });
        lv.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> g, View v, int p, long id) {
                Elenco.App a = ad.getItem(p);
                d.dismiss();
                f.scelta(a);
            }
        });
        d.show();
    }

    static void testo(Context c, String titolo, String iniziale, final SuTesto f) {
        AlertDialog.Builder b = Ui.dialogo(c).setTitle(titolo).setNegativeButton("Annulla", null);
        final EditText e = Ui.campo(b.getContext(), iniziale, "");
        b.setView(Ui.margini(b.getContext(), e)).setPositiveButton("OK", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { f.scritto(e.getText().toString().trim()); }
        }).show();
    }

    /** Colore con tonalità, saturazione, luminosità e opacità, oppure codice esadecimale. */
    static void colore(Context c, String titolo, int iniziale, final SuColore f) {
        AlertDialog.Builder b = Ui.dialogo(c).setTitle(titolo).setNegativeButton("Annulla", null);
        final Context dc = b.getContext();
        LinearLayout l = new LinearLayout(dc);
        l.setOrientation(LinearLayout.VERTICAL);
        int m = Ui.dp(dc, 20);
        l.setPadding(m, m / 2, m, 0);
        final View prova = new View(dc);
        l.addView(prova, Ui.lp(Ui.PIENO, Ui.dp(dc, 48), 0));
        final EditText hex = Ui.campo(dc, Modello.scriviColore(iniziale), "#AARRGGBB");
        l.addView(hex, Ui.lp(Ui.PIENO, Ui.CONTENUTO, 0));

        final int[] col = {iniziale};
        final boolean[] interno = {false};
        final SeekBar[] s = new SeekBar[4];
        String[] nomi = {"Tonalità", "Saturazione", "Luminosità", "Opacità"};
        int[] max = {360, 100, 100, 255};
        final Runnable aCursori = new Runnable() {
            @Override public void run() {
                float[] h = new float[3];
                Color.colorToHSV(col[0], h);
                s[0].setProgress(Math.round(h[0]));
                s[1].setProgress(Math.round(h[1] * 100));
                s[2].setProgress(Math.round(h[2] * 100));
                s[3].setProgress(col[0] >>> 24);
                prova.setBackground(Ui.tondo(dc, col[0], 8));
            }
        };
        SeekBar.OnSeekBarChangeListener sl = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar x, int v, boolean utente) {
                if (!utente) return;
                col[0] = Color.HSVToColor(s[3].getProgress(), new float[]{
                        s[0].getProgress(), s[1].getProgress() / 100f, s[2].getProgress() / 100f});
                prova.setBackground(Ui.tondo(dc, col[0], 8));
                interno[0] = true;
                hex.setText(Modello.scriviColore(col[0]));
                interno[0] = false;
            }
            @Override public void onStartTrackingTouch(SeekBar x) {}
            @Override public void onStopTrackingTouch(SeekBar x) {}
        };
        for (int i = 0; i < 4; i++) {
            TextView t = new TextView(dc);
            t.setText(nomi[i]);
            t.setPadding(0, m / 2, 0, 0);
            l.addView(t);
            s[i] = new SeekBar(dc);
            s[i].setMax(max[i]);
            s[i].setContentDescription(nomi[i]);
            s[i].setOnSeekBarChangeListener(sl);
            l.addView(s[i], Ui.lp(Ui.PIENO, Ui.dp(dc, 36), 0));
        }
        aCursori.run();
        hex.addTextChangedListener(new Ui.Scritto() {
            @Override void nuovo(String x) {
                if (interno[0]) return;
                Integer v = Modello.leggiColore(x);
                if (v == null) { hex.setError("Es. #12BDB0"); return; }
                hex.setError(null);
                col[0] = v;
                aCursori.run();
            }
        });
        android.widget.ScrollView sc = new android.widget.ScrollView(dc);
        sc.addView(l);
        b.setView(sc).setPositiveButton("OK", new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { f.scelto(col[0]); }
        }).show();
    }
}
