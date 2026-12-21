package it.iv3hga.puro;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Impostazioni generate da Modello.PARAMS, più temi, esportazione e importazione. */
public class ImpostazioniActivity extends Activity {
    private static final int ESPORTA_TUTTO = 1, ESPORTA_TEMA = 2, IMPORTA = 3;
    private static final int MAX_FILE = 1024 * 1024;
    private Modello m;
    private ScrollView scorri;
    private final Set<String> aperte = new HashSet<String>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(null);
        m = Conf.get(this);
        aperte.add("Tema");
        costruisci();
    }

    private void salva(boolean ridisegna) {
        Conf.salva(this);
        if (ridisegna) costruisci();
    }

    private void costruisci() {
        final int y = scorri == null ? 0 : scorri.getScrollY();
        Ui.barreSistema(this, m, true);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        l.setPadding(p, p, p, p * 2);

        l.addView(Ui.testo(this, m, "Impostazioni", 28, m.num("testo")));

        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, p, 0, 0);
        pulsante(r, "Esporta", true, new View.OnClickListener() {
            @Override public void onClick(View v) { chiediEsporta(); }
        });
        pulsante(r, "Importa", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                chiedi(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), IMPORTA);
            }
        });
        l.addView(r);

        // temi pronti
        LinearLayout t = new LinearLayout(this);
        t.setPadding(0, p, 0, 0);
        for (final String nome : Modello.TEMI.keySet()) {
            Object[] v = Modello.TEMI.get(nome);
            TextView c = Ui.testo(this, m, nome, 15, (Integer) v[1]);
            c.setGravity(Gravity.CENTER);
            c.setPadding(p, 0, p, 0);
            android.graphics.drawable.GradientDrawable g = Ui.tondo(this, Ui.opaco((Integer) v[0]), 14);
            boolean on = m.temaAttivo(nome);
            g.setStroke(Ui.dp(this, on ? 3 : 1), (Integer) v[on ? 3 : 2]);
            c.setBackground(g);
            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View w) { m.applicaTema(nome); salva(true); }
            });
            LinearLayout.LayoutParams lp = Ui.lp(Ui.CONTENUTO, Ui.dp(this, 56), 0);
            lp.rightMargin = Ui.dp(this, 8);
            t.addView(c, lp);
        }
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        h.addView(t);
        l.addView(h);

        String sezione = "";
        for (Modello.Param q : Modello.PARAMS) {
            if (!q.sezione.equals(sezione)) {
                sezione = q.sezione;
                intestazione(l, sezione);
            }
            if (aperte.contains(sezione)) l.addView(riga(q));
        }

        intestazione(l, "Sistema");
        if (aperte.contains("Sistema")) {
            voce(l, "Launcher predefinito", "Scegli Puro per usare il tasto Home", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); }
                    catch (RuntimeException e) { Ui.avviso(ImpostazioniActivity.this, "Apri Impostazioni Android, App, App predefinite"); }
                }
            });
            voce(l, "App nascoste", m.nascoste.isEmpty() ? "Nessuna" : String.valueOf(m.nascoste.size()), new View.OnClickListener() {
                @Override public void onClick(View v) { nascoste(); }
            });
            voce(l, "Ripristina tutto", "Torna alla configurazione iniziale", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Ui.dialogo(ImpostazioniActivity.this).setTitle("Ripristinare tutto?")
                            .setMessage("Perderai tema, home, barra e nomi personalizzati. Se vuoi conservarli, esportali prima.")
                            .setNegativeButton("Annulla", null)
                            .setPositiveButton("Ripristina", new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    m.ripristina();
                                    Elenco.get(ImpostazioniActivity.this).rinomina();
                                    Elenco.get(ImpostazioniActivity.this).primoAvvio(m);
                                    salva(true);
                                }
                            }).show();
                }
            });
        }
        TextView f = Ui.testo(this, m, "Puro, creato da Elia Parussini", 13, m.num("tenue"));
        f.setPadding(0, p * 2, 0, 0);
        l.addView(f);

        scorri = new ScrollView(this);
        scorri.setBackgroundColor(Ui.opaco(m.num("sfondo")));
        scorri.addView(l);
        setContentView(scorri);
        scorri.post(new Runnable() {
            @Override public void run() { scorri.scrollTo(0, y); }
        });
    }

    private void pulsante(LinearLayout r, String t, boolean pieno, View.OnClickListener c) {
        LinearLayout.LayoutParams lp = Ui.lp(0, Ui.CONTENUTO, 1);
        if (r.getChildCount() > 0) lp.leftMargin = Ui.dp(this, 8);
        r.addView(Ui.pulsante(this, m, t, pieno, c), lp);
    }

    private void intestazione(LinearLayout l, final String s) {
        boolean on = aperte.contains(s);
        TextView t = Ui.testo(this, m, (on ? "–  " : "+  ") + s, 18, m.num("accento"));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(Ui.dp(this, 56));
        t.setContentDescription(s + (on ? ", aperta" : ", chiusa"));
        t.setBackground(Ui.tocco(this, m, 0, 0));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!aperte.remove(s)) aperte.add(s);
                costruisci();
            }
        });
        l.addView(t);
    }

    private void voce(LinearLayout l, String nome, String valore, View.OnClickListener c) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, 56));
        r.setBackground(Ui.tocco(this, m, 0, 0));
        r.addView(Ui.testo(this, m, nome, 16, m.num("testo")));
        r.addView(Ui.testo(this, m, valore, 14, m.num("tenue")));
        r.setOnClickListener(c);
        l.addView(r);
    }

    private View riga(final Modello.Param q) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(this, 52));
        TextView nome = Ui.testo(this, m, q.nome, 16, m.num("testo"));
        r.addView(nome, Ui.lp(0, Ui.CONTENUTO, 1));
        switch (q.tipo) {
            case BOOL:
                Switch s = new Switch(this);
                s.setChecked(m.si(q.chiave));
                s.setContentDescription(q.nome);
                s.setThumbTintList(ColorStateList.valueOf(m.num("accento")));
                s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(CompoundButton b, boolean v) { m.metti(q.chiave, v); salva(false); }
                });
                r.addView(s);
                return r;
            case COLORE:
                View c = new View(this);
                android.graphics.drawable.GradientDrawable g = Ui.tondo(this, m.num(q.chiave), 8);
                g.setStroke(Ui.dp(this, 1), m.num("tenue"));
                c.setBackground(g);
                r.addView(c, Ui.lp(Ui.dp(this, 48), Ui.dp(this, 30), 0));
                r.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Scelte.colore(ImpostazioniActivity.this, q.nome, m.num(q.chiave), new Scelte.SuColore() {
                            @Override public void scelto(int x) { m.metti(q.chiave, x); salva(true); }
                        });
                    }
                });
                return r;
            case SCELTA:
                r.addView(Ui.testo(this, m, m.str(q.chiave), 16, m.num("accento")));
                r.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        int k = 0;
                        for (int i = 0; i < q.scelte.length; i++) if (q.scelte[i].equals(m.str(q.chiave))) k = i;
                        Ui.dialogo(ImpostazioniActivity.this).setTitle(q.nome)
                                .setSingleChoiceItems(q.scelte, k, new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) {
                                        d.dismiss();
                                        m.metti(q.chiave, q.scelte[w]);
                                        salva(true);
                                    }
                                }).show();
                    }
                });
                return r;
            default:
                final TextView val = Ui.testo(this, m, m.num(q.chiave) + " " + q.unita, 15, m.num("accento"));
                r.addView(val);
                LinearLayout due = new LinearLayout(this);
                due.setOrientation(LinearLayout.VERTICAL);
                r.setMinimumHeight(Ui.dp(this, 36));
                due.addView(r);
                SeekBar b = new SeekBar(this);
                b.setMax(q.max - q.min);
                b.setProgress(m.num(q.chiave) - q.min);
                b.setContentDescription(q.nome);
                b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(SeekBar x, int v, boolean u) {
                        val.setText((v + q.min) + " " + q.unita);
                        m.metti(q.chiave, v + q.min);
                        if (!x.isPressed()) salva(false); // da tastiera o TalkBack
                    }
                    @Override public void onStartTrackingTouch(SeekBar x) {}
                    @Override public void onStopTrackingTouch(SeekBar x) { salva(false); }
                });
                due.addView(b, Ui.lp(Ui.PIENO, Ui.dp(this, 36), 0));
                return due;
        }
    }

    private void nascoste() {
        if (m.nascoste.isEmpty()) { Ui.avviso(this, "Nel menu, tieni premuta un'app e scegli Nascondi"); return; }
        final List<String> k = new ArrayList<String>(m.nascoste);
        String[] n = new String[k.size()];
        for (int i = 0; i < n.length; i++) {
            Elenco.App a = Elenco.get(this).trova(k.get(i));
            n[i] = a != null ? a.nome : k.get(i);
        }
        Ui.dialogo(this).setTitle("Tocca per mostrare di nuovo").setItems(n, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { m.nascoste.remove(k.get(w)); salva(true); }
        }).setNegativeButton("Chiudi", null).show();
    }

    // --- esporta / importa ---
    private void chiediEsporta() {
        Ui.dialogo(this).setTitle("Cosa esportare?")
                .setItems(new String[]{"Tutto (tema, home, barra, gesti)", "Solo il tema"}, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        chiedi(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json")
                                .putExtra(Intent.EXTRA_TITLE, w == 0 ? "puro-completo.json" : "puro-tema.json"),
                                w == 0 ? ESPORTA_TUTTO : ESPORTA_TEMA);
                    }
                }).show();
    }

    private void chiedi(Intent i, int codice) {
        try { startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE), codice); }
        catch (RuntimeException e) { Ui.avviso(this, "Su questo telefono manca l'app File"); }
    }

    @Override protected void onActivityResult(int cod, int esito, Intent dati) {
        super.onActivityResult(cod, esito, dati);
        if (esito != RESULT_OK || dati == null || dati.getData() == null) return;
        Uri u = dati.getData();
        try {
            if (cod == IMPORTA) {
                String tipo = m.importa(leggi(u));
                Elenco.get(this).rinomina();
                salva(true);
                Ui.avviso(this, tipo.equals("tema") ? "Tema importato" : "Configurazione importata");
            } else {
                // "wt" svuota il file se si sovrascrive un'esportazione più lunga
                try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                    if (o == null) throw new IOException("nessun flusso");
                    o.write(m.esporta(cod == ESPORTA_TEMA).getBytes("UTF-8"));
                }
                Ui.avviso(this, "Esportazione completata");
            }
        } catch (IllegalArgumentException e) {
            Ui.avviso(this, e.getMessage());
        } catch (IOException | RuntimeException e) {
            Log.w("Puro", "file", e);
            Ui.avviso(this, cod == IMPORTA ? "Non riesco a leggere il file" : "Non riesco a scrivere il file");
        }
    }

    private String leggi(Uri u) throws IOException {
        try (InputStream i = getContentResolver().openInputStream(u)) {
            if (i == null) throw new IOException("nessun flusso");
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = i.read(b)) > 0) {
                o.write(b, 0, n);
                if (o.size() > MAX_FILE) throw new IllegalArgumentException("File troppo grande");
            }
            return o.toString("UTF-8");
        }
    }
}
