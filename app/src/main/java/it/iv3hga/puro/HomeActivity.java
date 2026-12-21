package it.iv3hga.puro;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Schermata principale: barra fissa, home, rubrica laterale e menu delle app. */
public class HomeActivity extends Activity
        implements Elenco.Ascolto, HomeCanvas.Ascolto, MenuApp.Ascolto, IndiceView.Ascolto {

    private Modello m;
    private Elenco elenco;
    private HomeCanvas home;
    private MenuApp menu;
    private IndiceView indice;
    private LinearLayout barra, barraModifica;
    private FrameLayout palco;
    private TextView bolla;
    private Player player;
    private int revisione;
    private boolean menuAperto, sicura, registrato;
    /** Com'è costruita questa schermata: Android può tenerne più d'una, e le altre si aggiornano dopo. */
    private boolean barraLibera;
    private String primaDiModificare;
    private final Handler ui = new Handler();

    private final BroadcastReceiver orologio = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (home != null) home.aggiornaDinamici(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(null);
        if (((PuroApp) getApplication()).instabile()) { modalitaSicura(); return; }
        m = Conf.get(this);
        elenco = Elenco.get(this);
        elenco.ascolta(this);
        player = new Player(this, new Runnable() {
            @Override public void run() { if (home != null) home.aggiornaPlayer(); }
        });
        costruisci();
        // dieci secondi senza errori: l'avvio è riuscito
        ui.postDelayed(new Runnable() {
            @Override public void run() { ((PuroApp) getApplication()).azzeraErrori(); }
        }, 10000);
    }

    /** Tasto Home premuto: si torna sempre alla home pulita, senza creare nuove schermate. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (sicura) return;
        Ui.chiudiDialogo();
        fineModifica(true);
        chiudiMenu(false);
    }

    @Override public void onBackPressed() {
        // un launcher non si chiude mai con "indietro"
        if (sicura) return;
        if (home.inModifica()) fineModifica(true);
        else if (menuAperto) chiudiMenu(true);
    }

    @Override protected void onStart() {
        super.onStart();
        if (sicura) return;
        IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(orologio, f);
        registrato = true;
        player.avvia();
        home.aggiornaPlayer();
    }

    @Override protected void onResume() {
        super.onResume();
        if (sicura) return;
        if (revisione != Conf.revisione) costruisci();
        else home.aggiornaDinamici();
    }

    @Override protected void onStop() {
        super.onStop();
        if (registrato) { unregisterReceiver(orologio); registrato = false; }
        if (sicura) return;
        player.ferma();
        chiudiMenu(false);
    }

    @Override protected void onDestroy() {
        Ui.chiudiDialogo();
        ui.removeCallbacksAndMessages(null);
        if (elenco != null) elenco.ignora(this);
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (!sicura) costruisci();
    }

    // --- costruzione ---
    private void costruisci() {
        if (home != null && home.inModifica()) fineModifica(true);
        revisione = Conf.revisione;
        menuAperto = false;
        Ui.barreSistema(this, m, false);
        if (m.si("statoMostra")) getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(m.num("sfondo"));

        barra = new LinearLayout(this);
        barra.setGravity(Gravity.CENTER_VERTICAL);
        int s = Ui.dp(this, 6);
        barra.setPadding(s, 0, s, 0);
        barra.setBackground(Ui.tondo(this, m.num("barraSfondo"), m.num("raggio")));
        LinearLayout.LayoutParams lb = Ui.lp(Ui.PIENO, Ui.dp(this, m.num("barraAltezza")), 0);
        lb.setMargins(s, s, s, s);

        barraLibera = m.barraLibera();
        if (barraLibera) m.elementoBarra();
        LinearLayout riga = new LinearLayout(this);
        palco = new FrameLayout(this);
        home = new HomeCanvas(this, m, this);
        palco.addView(home);
        menu = new MenuApp(this, m, this);
        menu.setVisibility(View.GONE);
        palco.addView(menu);
        bolla = Ui.testo(this, m, "", 54, Modello.chiaro(m.num("accento")) ? 0xFF000000 : 0xFFFFFFFF);
        bolla.setGravity(Gravity.CENTER);
        bolla.setIncludeFontPadding(false);
        bolla.setBackground(Ui.tondo(this, m.num("accento"), 24));
        bolla.setVisibility(View.GONE);
        boolean sin = m.str("indiceLato").equals("Sinistra");
        FrameLayout.LayoutParams lbo = new FrameLayout.LayoutParams(Ui.dp(this, 92), Ui.dp(this, 92),
                Gravity.TOP | (sin ? Gravity.LEFT : Gravity.RIGHT));
        lbo.leftMargin = lbo.rightMargin = Ui.dp(this, 18);
        palco.addView(bolla, lbo);

        indice = new IndiceView(this, m, this);
        LinearLayout.LayoutParams li = Ui.lp(Ui.dp(this, m.num("indiceLarghezza")), Ui.PIENO, 0);
        if (sin) li.leftMargin = Ui.dp(this, m.num("indiceMargine"));
        else li.rightMargin = Ui.dp(this, m.num("indiceMargine"));
        indice.setVisibility(m.si("indiceHome") ? View.VISIBLE : View.GONE);
        if (sin) riga.addView(indice, li);
        riga.addView(palco, Ui.lp(0, Ui.PIENO, 1));
        if (!sin) riga.addView(indice, li);

        barraModifica = new LinearLayout(this);
        barraModifica.setPadding(s, s, s, s);
        barraModifica.setVisibility(View.GONE);
        aggiungiPulsante("Aggiungi", false, new View.OnClickListener() {
            @Override public void onClick(View v) { aggiungi(); }
        });
        aggiungiPulsante("Annulla", false, new View.OnClickListener() {
            @Override public void onClick(View v) { fineModifica(false); }
        });
        aggiungiPulsante("Fine", true, new View.OnClickListener() {
            @Override public void onClick(View v) { fineModifica(true); }
        });

        boolean mostra = m.si("barraMostra") && !barraLibera, alto = m.str("barraPosizione").equals("In alto");
        if (mostra && alto) col.addView(barra, lb);
        col.addView(riga, Ui.lp(Ui.PIENO, 0, 1));
        col.addView(barraModifica);
        if (mostra && !alto) col.addView(barra, lb);
        setContentView(col);
        riempiBarra();
        aggiornaApp();
    }

    private void aggiungiPulsante(String t, boolean pieno, View.OnClickListener l) {
        LinearLayout.LayoutParams p = Ui.lp(0, Ui.CONTENUTO, 1);
        p.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        barraModifica.addView(Ui.pulsante(this, m, t, pieno, l), p);
    }

    private void aggiornaApp() {
        List<Elenco.App> v = elenco.visibili();
        menu.app(v);
        List<Character> l = new ArrayList<Character>();
        for (Elenco.App a : v) if (!l.contains(a.lettera)) l.add(a.lettera);
        indice.presenti(l);
    }

    @Override public void appCambiate() {
        if (elenco.primoAvvio(m)) { Conf.salva(this); revisione = Conf.revisione; }
        if (!home.inModifica()) home.ricostruisci();
        riempiBarra();
        aggiornaApp();
    }

    private void salvaTutto() {
        Conf.salva(this);
        revisione = Conf.revisione; // già applicato a mano, non serve ricostruire
    }

    // --- barra fissa ---
    private void riempiBarra() {
        barra.removeAllViews();
        int icona = Ui.dp(this, Math.min(m.num("barraIcona"), m.num("barraAltezza") - 10));
        boolean conIcone = m.si("barraIcone") || !m.si("barraNomi");
        for (int i = 0; i < m.barra.size(); i++) {
            final int posto = i;
            final Elenco.App a = elenco.trova(m.barra.get(i));
            LinearLayout l = new LinearLayout(this);
            l.setGravity(Gravity.CENTER);
            l.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            l.setBackground(Ui.tocco(this, m, 0, m.num("raggio")));
            if (a != null && conIcone) {
                ImageView v = new ImageView(this);
                l.addView(v, Ui.lp(icona, icona, 0));
                Ui.grigia(v, m.si("iconeGrigie"));
                elenco.icona(a, v, icona);
            }
            if (m.si("barraNomi") || a == null) {
                TextView t = Ui.unaRiga(Ui.testo(this, m, a == null ? "Non installata" : a.nome, m.num("barraTesto"),
                        m.num(a == null ? "tenue" : "testo")));
                t.setPadding(Ui.dp(this, 8), 0, 0, 0);
                l.addView(t);
            }
            l.setContentDescription(a == null ? "App non installata" : a.nome);
            l.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { if (a != null) avvia(a); else postoBarra(posto); }
            });
            l.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { postoBarra(posto); return true; }
            });
            barra.addView(l, Ui.lp(0, Ui.PIENO, 1));
        }
        if (m.barra.isEmpty()) {
            TextView t = Ui.unaRiga(Ui.testo(this, m, "Scegli un'app per la barra", 16, m.num("tenue")));
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.setBackground(Ui.tocco(this, m, 0, m.num("raggio")));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { scegliBarra(-1); }
            });
            barra.addView(t, Ui.lp(0, Ui.PIENO, 1));
        }
        if (home.inModifica() && !barraLibera && m.barra.size() < Modello.MAX_BARRA) {
            barra.addView(new Simbolo(this, m, Simbolo.PIU, m.num("accento"), "Aggiungi app alla barra",
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { scegliBarra(-1); }
                    }), Ui.lp(Ui.dp(this, 44), Ui.PIENO, 0));
        } else if (m.si("barraMedia")) {
            media(Simbolo.PRECEDENTE, "Brano precedente", -1);
            media(Simbolo.PLAY, "Riproduci o pausa", 0);
            media(Simbolo.SUCCESSIVO, "Brano successivo", 1);
        }
    }

    private void media(int simbolo, String nome, final int comando) {
        barra.addView(new Simbolo(this, m, simbolo, m.num("testo"), nome, new View.OnClickListener() {
            @Override public void onClick(View v) { player.comando(comando); }
        }), Ui.lp(Ui.dp(this, 42), Ui.PIENO, 0));
    }

    private void scegliBarra(final int posto) {
        Scelte.app(this, "App nella barra", new Scelte.SuApp() {
            @Override public void scelta(Elenco.App a) {
                if (posto >= 0 && posto < m.barra.size()) {
                    if (!m.barra.contains(a.chiave)) m.barra.set(posto, a.chiave);
                } else aggiungiBarra(a);
                salvaTutto();
                riempiBarra();
            }
        });
    }

    private void aggiungiBarra(Elenco.App a) {
        if (m.barra.contains(a.chiave)) return;
        if (m.barra.size() >= Modello.MAX_BARRA) {
            Ui.avviso(this, "La barra è piena: massimo " + Modello.MAX_BARRA + " app");
            return;
        }
        m.barra.add(a.chiave);
    }

    private void postoBarra(final int posto) {
        if (posto >= m.barra.size()) return;
        final String k = m.barra.get(posto);
        final List<String> v = new ArrayList<String>();
        v.add("Cambia app");
        if (elenco.trova(k) != null) v.add("Sposta l'app sulla home");
        if (!m.barraLibera()) { v.add("Sposta la barra"); v.add("Dimensioni della barra"); }
        if (m.barra.size() < Modello.MAX_BARRA) v.add("Aggiungi un'altra app");
        if (posto > 0) v.add("Sposta a sinistra");
        v.add("Togli dalla barra");
        elencoAzioni("Barra", v.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String s = v.get(w);
                if (s.equals("Sposta la barra")) { posizioneBarra("Libera"); return; }
                if (s.equals("Dimensioni della barra")) { dimensioneBarra(null); return; }
                if (s.equals("Aggiungi un'altra app")) { scegliBarra(-1); return; }
                int p = m.barra.indexOf(k); // può essere cambiata mentre la finestra era aperta
                if (p < 0) return;
                if (s.equals("Cambia app")) { scegliBarra(p); return; }
                if (s.equals("Sposta l'app sulla home")) { dallaBarraAllaHome(k); return; }
                m.barra.remove(p);
                if (s.equals("Sposta a sinistra")) m.barra.add(Math.max(0, p - 1), k);
                salvaTutto();
                riempiBarra();
            }
        });
    }

    @Override public View barra() { return barraLibera ? barra : null; }

    /** Fissa in alto o in basso, oppure libera sulla home. */
    private void posizioneBarra(String dove) {
        fineModifica(true);
        m.metti("barraPosizione", dove);
        salvaTutto();
        costruisci();
        if (!m.barraLibera()) return;
        iniziaModifica();
        Ui.avviso(this, "Trascina la barra dove vuoi, poi tocca Fine");
    }

    /** Toglie l'app dalla barra e la mette sulla home come riquadro da spostare e ridimensionare. */
    private void dallaBarraAllaHome(String chiave) {
        Elenco.App a = elenco.trova(chiave);
        if (a == null) return;
        iniziaModifica(); // prima: così Annulla riporta l'app nella barra
        m.barra.remove(chiave);
        Modello.Elemento e = new Modello.Elemento("app", .5f, .4f, m.num("barraTesto"));
        e.app = a.chiave;
        e.testo = a.nome;
        e.larghezza = 100;
        e.altezza = m.num("barraAltezza");
        nuovo(e);
        riempiBarra();
        Ui.avviso(this, "Trascina l'app dove vuoi. Toccala per cambiarne le dimensioni");
    }

    private void modificaBarra(final Modello.Elemento e) {
        final List<String> v = new ArrayList<String>();
        v.add("Dimensioni");
        for (String k : m.barra) {
            Elenco.App a = elenco.trova(k);
            v.add("App: " + (a == null ? "non installata" : a.nome));
        }
        if (m.barra.size() < Modello.MAX_BARRA) v.add("Aggiungi un'app");
        v.add("Fissa in alto");
        v.add("Fissa in basso");
        elencoAzioni("Barra", v.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String s = v.get(w);
                if (w == 0) dimensioneBarra(e);
                else if (w <= m.barra.size()) postoBarra(w - 1);
                else if (s.equals("Aggiungi un'app")) scegliBarra(-1);
                else posizioneBarra(s.equals("Fissa in alto") ? "In alto" : "In basso");
            }
        });
    }

    // --- menu e rubrica ---
    private void apriMenu(boolean conTastiera) {
        if (home.inModifica()) fineModifica(true);
        indice.setVisibility(View.VISIBLE);
        if (!menuAperto) {
            menuAperto = true;
            menu.animate().cancel();
            menu.setVisibility(View.VISIBLE);
            if (m.si("animazioni")) {
                menu.setAlpha(0f);
                menu.animate().alpha(1f).setDuration(90).start();
            } else menu.setAlpha(1f);
            menu.requestFocus();
        }
        if (conTastiera) menu.tastiera(true);
    }

    private void chiudiMenu(boolean animato) {
        bolla.setVisibility(View.GONE);
        indice.attiva((char) 0);
        if (!menuAperto) return;
        menuAperto = false;
        menu.animate().cancel();
        menu.setVisibility(View.GONE);
        menu.azzera();
        indice.setVisibility(m.si("indiceHome") ? View.VISIBLE : View.GONE);
        if (animato && m.si("animazioni")) {
            home.setAlpha(.3f);
            home.animate().alpha(1f).setDuration(110).start();
        }
    }

    @Override public void lettera(char c, float y) {
        apriMenu(false);
        menu.centra(c, palco.getHeight());
        if (!m.si("indiceBolla")) return;
        bolla.setText(String.valueOf(c));
        bolla.setVisibility(View.VISIBLE);
        int h = Ui.dp(this, 92);
        bolla.setTranslationY(Math.max(0, Math.min(palco.getHeight() - h, y - h / 2f)));
    }

    @Override public void fine() {
        bolla.setVisibility(View.GONE);
        menu.fineScelta();
    }

    @Override public void letteraInVista(char c) { indice.attiva(c); }

    @Override public void avvia(Elenco.App a) {
        menu.tastiera(false);
        if (!elenco.avvia(a)) Ui.avviso(this, "Non riesco ad aprire " + a.nome);
    }

    @Override public void impostazioni() { startActivity(new Intent(this, ImpostazioniActivity.class)); }

    @Override public void opzioni(final Elenco.App a) {
        menu.tastiera(false);
        elencoAzioni(a.nome, new String[]{"Aggiungi alla home", "Metti nella barra", "Rinomina", "Nascondi dal menu",
                "Informazioni app", "Disinstalla"}, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                switch (w) {
                    case 0:
                        aggiungiApp(a);
                        chiudiMenu(true);
                        iniziaModifica();
                        break;
                    case 1:
                        aggiungiBarra(a);
                        salvaTutto();
                        riempiBarra();
                        break;
                    case 2:
                        rinomina(a);
                        break;
                    case 3:
                        m.nascoste.add(a.chiave);
                        salvaTutto();
                        aggiornaApp();
                        Ui.avviso(HomeActivity.this, "Per mostrarla di nuovo: Impostazioni, App nascoste");
                        break;
                    case 4:
                        elenco.dettagli(a);
                        break;
                    default:
                        apri(elenco.disinstalla(a));
                }
            }
        });
    }

    private void rinomina(final Elenco.App a) {
        Scelte.testo(this, "Nome (vuoto = originale)", a.nome, new Scelte.SuTesto() {
            @Override public void scritto(String s) {
                if (s.length() == 0 || s.equals(a.originale)) m.nomi.remove(a.chiave);
                else m.nomi.put(a.chiave, s);
                elenco.rinomina();
                salvaTutto();
                home.ricostruisci();
                riempiBarra();
                aggiornaApp();
            }
        });
    }

    // --- home ---
    @Override public void avvia(Modello.Elemento e) {
        if (e.tipo.equals("app")) {
            Elenco.App a = elenco.trova(e.app);
            if (a != null) avvia(a);
            else Ui.avviso(this, "App non installata. Tieni premuto per modificarla");
        } else if (e.tipo.equals("ora")) apri(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        else if (e.tipo.equals("data")) apri(new Intent(Intent.ACTION_VIEW,
                CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                        .appendPath(String.valueOf(System.currentTimeMillis())).build()));
        else apri(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY));
    }

    private void apri(Intent i) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            Ui.avviso(this, "Nessuna app può farlo su questo telefono");
        }
    }

    @Override public Player player() { return player; }

    /** Tocco sul titolo: autorizzazione se manca, altrimenti apre l'app che suona. */
    @Override public void toccaPlayer() {
        if (player.daAutorizzare()) { apri(Player.autorizza()); return; }
        String p = player.pacchetto();
        for (Elenco.App a : elenco.tutte()) if (a.pkg.equals(p)) { avvia(a); return; }
    }

    @Override public void gesto(String parametro) {
        String a = m.str(parametro);
        if (a.equals("Menu")) apriMenu(m.si("tastieraSubito"));
        else if (a.equals("Cerca")) apriMenu(true);
        else if (a.equals("Impostazioni")) impostazioni();
        else if (a.equals("Notifiche")) try {
            Object s = getSystemService("statusbar");
            s.getClass().getMethod("expandNotificationsPanel").invoke(s);
        } catch (Exception e) {
            Ui.avviso(this, "Questo telefono non permette di aprire le notifiche da qui");
        }
    }

    @Override public void menuHome() {
        elencoAzioni(null, new String[]{"Modifica la home", "Aggiungi un elemento", "Cambia sfondo Android", "Impostazioni di Puro"},
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (w == 0) iniziaModifica();
                        else if (w == 1) { iniziaModifica(); aggiungi(); }
                        else if (w == 2) apri(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Sfondo"));
                        else impostazioni();
                    }
                });
    }

    @Override public void iniziaModifica() {
        if (home.inModifica()) return;
        primaDiModificare = m.esporta(false);
        home.modifica(true);
        barraModifica.setVisibility(View.VISIBLE);
        riempiBarra();
    }

    private void fineModifica(boolean tieni) {
        if (home == null || !home.inModifica()) return;
        home.modifica(false);
        barraModifica.setVisibility(View.GONE);
        if (!tieni && primaDiModificare != null) {
            m.importa(primaDiModificare);
            home.ricostruisci();
        }
        primaDiModificare = null;
        salvaTutto();
        riempiBarra();
    }

    @Override public void spostato() { salvaTutto(); }

    private void aggiungi() {
        elencoAzioni("Aggiungi", new String[]{"App", "Ora", "Data", "Batteria", "Nota", "Player musicale"}, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (w == 0) Scelte.app(HomeActivity.this, "App sulla home", new Scelte.SuApp() {
                    @Override public void scelta(Elenco.App a) { aggiungiApp(a); }
                });
                else if (w == 4) Scelte.testo(HomeActivity.this, "Nota", "", new Scelte.SuTesto() {
                    @Override public void scritto(String s) {
                        if (s.length() == 0) return;
                        Modello.Elemento e = new Modello.Elemento("nota", .5f, .5f, 18);
                        e.testo = s;
                        nuovo(e);
                    }
                });
                else if (w == 5) nuovo(new Modello.Elemento("player", .5f, .5f, 16));
                else nuovo(new Modello.Elemento(new String[]{"", "ora", "data", "batteria"}[w], .5f, .5f,
                        new int[]{0, 64, 17, 14}[w]));
            }
        });
    }

    private void aggiungiApp(Elenco.App a) {
        // stesso allineamento dell'ultima app, una riga più sotto se c'è spazio
        float x = .06f, y = .5f;
        for (Modello.Elemento e : m.home) if (e.tipo.equals("app")) { x = e.x; y = e.y + .1f; }
        Modello.Elemento e = new Modello.Elemento("app", x, y > 1 ? .5f : y, 24);
        e.app = a.chiave;
        e.testo = a.nome;
        nuovo(e);
    }

    private void nuovo(Modello.Elemento e) {
        m.home.add(e);
        salvaTutto();
        home.ricostruisci();
    }

    @Override public void modifica(final Modello.Elemento e) {
        if (e.tipo.equals("barra")) { modificaBarra(e); return; }
        final boolean app = e.tipo.equals("app"), nota = e.tipo.equals("nota");
        final List<String> v = new ArrayList<String>();
        v.add("Dimensioni");
        if (app && e.larghezza < 100) v.add("Tutta la riga");
        v.add("Colore");
        if (e.colore != null) v.add("Usa il colore del tema");
        if (app) v.add("Cambia app");
        if (nota) v.add("Modifica testo");
        v.add("Elimina");
        elencoAzioni("Elemento", v.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String s = v.get(w);
                if (s.equals("Dimensioni")) dimensione(e);
                else if (s.equals("Tutta la riga")) { e.larghezza = 100; applicato(); }
                else if (s.equals("Colore")) Scelte.colore(HomeActivity.this, "Colore",
                        e.colore != null ? e.colore : m.num("testo"), new Scelte.SuColore() {
                            @Override public void scelto(int c) { e.colore = c; applicato(); }
                        });
                else if (s.equals("Cambia app")) Scelte.app(HomeActivity.this, "Cambia app", new Scelte.SuApp() {
                    @Override public void scelta(Elenco.App a) { e.app = a.chiave; e.testo = a.nome; applicato(); }
                });
                else if (s.equals("Modifica testo")) Scelte.testo(HomeActivity.this, "Nota", e.testo, new Scelte.SuTesto() {
                    @Override public void scritto(String t) { e.testo = t; applicato(); }
                });
                else {
                    if (s.equals("Elimina")) m.home.remove(e); else e.colore = null;
                    applicato();
                }
            }
        });
    }

    private void applicato() { salvaTutto(); home.ricostruisci(); }

    private interface Regola { void valore(int v); }

    private void dimensione(final Modello.Elemento e) {
        final int[] prima = {e.misura, e.larghezza, e.altezza};
        boolean pl = e.tipo.equals("player"), app = e.tipo.equals("app");
        LinearLayout l = colonna();
        final Runnable vedi = new Runnable() {
            @Override public void run() { home.ricostruisci(); }
        };
        cursore(l, "Testo", "sp", 8, pl ? 32 : 160, e.misura, vedi, new Regola() {
            @Override public void valore(int v) { e.misura = v; }
        });
        if (pl || app) {
            cursore(l, "Larghezza", "%", pl ? 45 : Modello.MIN_RIQUADRO - 1, 100, e.larghezza, vedi, new Regola() {
                @Override public void valore(int v) { e.larghezza = v; e.limita(); }
            });
            cursore(l, app ? "Altezza e icona" : "Altezza", "dp", pl ? 90 : 40, pl ? 240 : 160, e.altezza, vedi, new Regola() {
                @Override public void valore(int v) {
                    e.altezza = v;
                    if (e.tipo.equals("app") && e.larghezza == 0) e.larghezza = 50; // l'altezza vale solo per il riquadro
                }
            });
        }
        regola(l, new Runnable() {
            @Override public void run() { e.misura = prima[0]; e.larghezza = prima[1]; e.altezza = prima[2]; }
        }, vedi);
    }

    /** e = posto sulla home, oppure null se la barra è fissa e occupa già tutta la riga. */
    private void dimensioneBarra(final Modello.Elemento e) {
        final String[] k = {"barraAltezza", "barraIcona", "barraTesto"};
        final int[] prima = {m.num(k[0]), m.num(k[1]), m.num(k[2]), e == null ? 0 : e.larghezza};
        final Runnable vedi = new Runnable() {
            @Override public void run() {
                riempiBarra();
                if (e == null) barra.getLayoutParams().height = Ui.dp(HomeActivity.this, m.num("barraAltezza"));
                barra.requestLayout();
            }
        };
        LinearLayout l = colonna();
        if (e != null) cursore(l, "Larghezza", "%", 30, 100, e.larghezza, vedi, new Regola() {
            @Override public void valore(int v) { e.larghezza = v; }
        });
        for (final String q : k) for (Modello.Param p : Modello.PARAMS) if (p.chiave.equals(q))
            cursore(l, p.nome, p.unita, p.min, p.max, m.num(q), vedi, new Regola() {
                @Override public void valore(int v) {
                    m.metti(q, v);
                    // un'icona più grande fa crescere anche la barra
                    if (q.equals("barraIcona") && v + 10 > m.num("barraAltezza")) m.metti("barraAltezza", v + 10);
                }
            });
        regola(l, new Runnable() {
            @Override public void run() {
                for (int i = 0; i < 3; i++) m.metti(k[i], prima[i]);
                if (e != null) e.larghezza = prima[3];
            }
        }, vedi);
    }

    private LinearLayout colonna() {
        LinearLayout l = new LinearLayout(Ui.dialogo(this).getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Finestra con i cursori: OK salva, Annulla torna ai valori di prima. */
    private void regola(LinearLayout l, final Runnable ripristina, final Runnable vedi) {
        AlertDialog d = Ui.dialogo(this).setTitle("Dimensioni").setView(Ui.margini(l.getContext(), l))
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface x, int w) { salvaTutto(); vedi.run(); }
                })
                .setNegativeButton("Annulla", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface x, int w) { x.cancel(); }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override public void onCancel(DialogInterface x) { ripristina.run(); salvaTutto(); vedi.run(); }
                }).create();
        d.getWindow().setGravity(Gravity.BOTTOM); // la home resta visibile mentre si regola
        d.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        d.show();
    }

    private void cursore(LinearLayout l, final String nome, final String unita, final int min, int max, int valore,
                         final Runnable vedi, final Regola r) {
        final TextView t = new TextView(l.getContext());
        t.setText(etichetta(nome, valore, unita));
        l.addView(t);
        android.widget.SeekBar s = new android.widget.SeekBar(l.getContext());
        s.setMax(max - min);
        s.setProgress(Math.max(0, valore - min));
        s.setContentDescription(nome);
        s.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar x, int v, boolean u) {
                t.setText(etichetta(nome, v + min, unita));
                r.valore(v + min);
                vedi.run();
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar x) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar x) {}
        });
        l.addView(s, Ui.lp(Ui.PIENO, Ui.dp(this, 48), 0));
    }

    private static String etichetta(String nome, int v, String unita) {
        if (unita.equals("%") && v == 100) return nome + ": tutta la riga";
        if (unita.equals("%") && v < Modello.MIN_RIQUADRO) return nome + ": quanto il nome";
        return nome + ": " + v + " " + unita;
    }

    private void elencoAzioni(String titolo, String[] voci, DialogInterface.OnClickListener l) {
        Ui.dialogo(this).setTitle(titolo).setItems(voci, l).show();
    }

    // --- modalità sicura ---
    /** Usa solo componenti Android di base: il telefono resta utilizzabile anche con una configurazione rotta. */
    private void modalitaSicura() {
        sicura = true;
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0xFF101010));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        l.setPadding(p, p, p, p);
        TextView t = new TextView(this);
        t.setTextSize(16);
        t.setText("Modalità sicura\n\nPuro si è chiuso due volte di seguito. Le tue app sono qui sotto.");
        l.addView(t);
        semplice(l, "Riprova", new View.OnClickListener() {
            @Override public void onClick(View v) { ((PuroApp) getApplication()).azzeraErrori(); recreate(); }
        });
        semplice(l, "Ripristina le impostazioni e riprova", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Conf.get(HomeActivity.this).ripristina();
                Conf.salva(HomeActivity.this);
                ((PuroApp) getApplication()).azzeraErrori();
                recreate();
            }
        });
        semplice(l, "Condividi il testo dell'errore", new View.OnClickListener() {
            @Override public void onClick(View v) {
                apri(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, ((PuroApp) getApplication()).ultimoErrore()), "Errore di Puro"));
            }
        });
        PackageManager pm = getPackageManager();
        List<ResolveInfo> app = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        java.util.Collections.sort(app, new ResolveInfo.DisplayNameComparator(pm));
        for (final ResolveInfo r : app) {
            TextView a = new TextView(this);
            a.setText(r.loadLabel(pm));
            a.setTextSize(18);
            a.setPadding(0, p / 2, 0, p / 2);
            a.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    apri(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            .setComponent(new ComponentName(r.activityInfo.packageName, r.activityInfo.name)));
                }
            });
            l.addView(a);
        }
        ScrollView s = new ScrollView(this);
        s.addView(l);
        setContentView(s);
    }

    private void semplice(LinearLayout l, String t, View.OnClickListener c) {
        android.widget.Button b = new android.widget.Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setOnClickListener(c);
        l.addView(b);
    }
}
