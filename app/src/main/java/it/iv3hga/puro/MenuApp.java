package it.iv3hga.puro;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Menu di tutte le app, con titoli per lettera e ricerca immediata. */
final class MenuApp extends LinearLayout {
    interface Ascolto {
        void avvia(Elenco.App a);
        void opzioni(Elenco.App a);
        void impostazioni();
        void letteraInVista(char c);
    }

    private final Modello m;
    private final Ascolto ascolto;
    private final ListView lista;
    private EditText cerca;
    private final TextView vuoto;
    private List<Elenco.App> app = new ArrayList<Elenco.App>();
    /** Character = titolo di sezione, Elenco.App = riga. */
    private List<Object> righe = new ArrayList<Object>();
    private char evidenza;
    private boolean scorrimentoUtente;
    private final Adattatore ad = new Adattatore();

    MenuApp(Context c, Modello m, Ascolto a) {
        super(c);
        this.m = m;
        ascolto = a;
        setOrientation(VERTICAL);
        setBackgroundColor(m.num("menuSfondo"));
        setClickable(true); // i tocchi non passano alla home sottostante
        setFocusableInTouchMode(true);
        setDescendantFocusability(FOCUS_BEFORE_DESCENDANTS);

        android.widget.FrameLayout centro = new android.widget.FrameLayout(c);
        lista = new ListView(c);
        lista.setDivider(null);
        lista.setVerticalScrollBarEnabled(false);
        lista.setClipToPadding(false);
        lista.setSelector(Ui.tocco(c, m, 0, m.num("raggio")));
        lista.setAdapter(ad);
        centro.addView(lista);
        vuoto = Ui.testo(c, m, "", 16, m.num("tenue"));
        vuoto.setGravity(Gravity.CENTER);
        centro.addView(vuoto);
        lista.setEmptyView(vuoto);

        String pos = m.str("cercaPosizione");
        View riga = pos.equals("Nascosto") ? null : rigaCerca(c);
        if (riga != null && pos.equals("In alto")) addView(riga);
        addView(centro, Ui.lp(Ui.PIENO, 0, 1));
        if (riga != null && pos.equals("In basso")) addView(riga);

        lista.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> g, View v, int p, long id) {
                if (righe.get(p) instanceof Elenco.App) ascolto.avvia((Elenco.App) righe.get(p));
            }
        });
        lista.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> g, View v, int p, long id) {
                if (!(righe.get(p) instanceof Elenco.App)) return false;
                ascolto.opzioni((Elenco.App) righe.get(p));
                return true;
            }
        });
        lista.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int s) {
                scorrimentoUtente = s != SCROLL_STATE_IDLE;
                if (s == SCROLL_STATE_TOUCH_SCROLL) tastiera(false);
            }
            @Override public void onScroll(AbsListView v, int primo, int n, int tot) {
                if (scorrimentoUtente && primo < righe.size()) ascolto.letteraInVista(letteraDi(righe.get(primo)));
            }
        });
    }

    private View rigaCerca(Context c) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int s = Ui.dp(c, 8);
        r.setPadding(s * 2, s, s, s);
        cerca = new EditText(c);
        cerca.setSingleLine(true);
        cerca.setHint("Cerca un'app");
        cerca.setTextSize(16);
        cerca.setTextColor(m.num("testo"));
        cerca.setHintTextColor(m.num("tenue"));
        cerca.setTypeface(Ui.carattere(m));
        cerca.setBackground(Ui.tondo(c, m.num("indiceSfondo"), m.num("raggio")));
        cerca.setPadding(s * 2, s, s * 2, s);
        cerca.setMinHeight(Ui.dp(c, 46));
        cerca.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        cerca.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        cerca.addTextChangedListener(new Ui.Scritto() {
            @Override void nuovo(String t) { filtra(true); }
        });
        cerca.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                for (Object o : righe) if (o instanceof Elenco.App) { ascolto.avvia((Elenco.App) o); break; }
                return true;
            }
        });
        r.addView(cerca, Ui.lp(0, Ui.CONTENUTO, 1));
        r.addView(new Simbolo(c, m, Simbolo.INGRANAGGIO, m.num("tenue"), "Impostazioni", new OnClickListener() {
            @Override public void onClick(View v) { ascolto.impostazioni(); }
        }), Ui.lp(Ui.dp(c, 46), Ui.dp(c, 46), 0));
        return r;
    }

    void app(List<Elenco.App> l) {
        app = l;
        filtra(false);
    }

    private String query() { return cerca == null ? "" : Cerca.normale(cerca.getText().toString()); }

    private void filtra(boolean daUtente) {
        String q = query();
        List<Object> r = new ArrayList<Object>();
        if (q.length() == 0) {
            char prec = 0;
            for (Elenco.App a : app) {
                if (m.si("intestazioni") && a.lettera != prec) r.add(prec = a.lettera);
                r.add(a);
            }
        } else {
            for (int p = 0; p <= 3; p++)
                for (Elenco.App a : app) if (Cerca.punteggio(a.normale, q) == p) r.add(a);
        }
        righe = r;
        evidenza = 0;
        vuoto.setText(q.length() > 0 ? "Nessuna app trovata" : "Carico le app…");
        // un elenco nuovo o nascosto riparte dall'alto; se è in vista resta dov'è
        if (daUtente || !isShown()) lista.setAdapter(ad);
        else ad.notifyDataSetChanged();
        if (daUtente) {
            if (q.length() > 0 && r.size() == 1 && m.si("avvioUnico")) ascolto.avvia((Elenco.App) r.get(0));
        }
    }

    void azzera() {
        if (cerca != null && cerca.length() > 0) cerca.setText("");
        tastiera(false);
        evidenza = 0;
        scorrimentoUtente = false;
        lista.setPadding(0, 0, 0, 0);
        lista.setAdapter(ad); // riparte dall'alto
    }

    /** Porta la lettera al centro della lista ed evidenzia le sue app. */
    void centra(char c, int altezza) {
        if (cerca != null && cerca.length() > 0) cerca.setText("");
        lista.setPadding(0, 0, 0, altezza / 2); // anche le ultime lettere arrivano al centro
        List<Character> l = new ArrayList<Character>();
        for (Object o : righe) l.add(letteraDi(o));
        int p = Cerca.piuVicina(l, c);
        if (p < 0) return;
        evidenza = l.get(p);
        // con le righe già presenti ListView ignora la nuova posizione (provato su Android 14):
        // ripartendo da vuota si sposta sempre, e sono solo le poche righe visibili
        lista.setAdapter(ad);
        lista.setSelectionFromTop(p, altezza / 3);
    }

    void fineScelta() {
        evidenza = 0;
        for (int i = 0; i < lista.getChildCount(); i++) lista.getChildAt(i).setAlpha(1f);
    }

    void tastiera(boolean si) {
        if (cerca == null) return;
        final InputMethodManager k = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (si) {
            cerca.requestFocus();
            cerca.post(new Runnable() {
                @Override public void run() { k.showSoftInput(cerca, 0); }
            });
        } else {
            k.hideSoftInputFromWindow(getWindowToken(), 0);
            requestFocus();
        }
    }

    private static char letteraDi(Object o) {
        return o instanceof Character ? (Character) o : ((Elenco.App) o).lettera;
    }

    private final class Adattatore extends BaseAdapter {
        @Override public int getCount() { return righe.size(); }
        @Override public Object getItem(int p) { return righe.get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int p) { return righe.get(p) instanceof Character ? 0 : 1; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int p) { return getItemViewType(p) == 1; }

        @Override public View getView(int p, View v, ViewGroup g) {
            Context c = getContext();
            Object o = righe.get(p);
            int s = Ui.dp(c, 20);
            if (o instanceof Character) {
                if (v == null) {
                    TextView t = Ui.testo(c, m, "", 14, m.num("accento"));
                    t.setPadding(s, Ui.dp(c, 14), s, Ui.dp(c, 4));
                    v = t;
                }
                ((TextView) v).setText(String.valueOf(o));
            } else {
                if (v == null) {
                    LinearLayout l = new LinearLayout(c);
                    l.setGravity(Gravity.CENTER_VERTICAL);
                    l.setPadding(s, 0, s / 2, 0);
                    l.setMinimumHeight(Ui.dp(c, m.num("rigaAltezza")));
                    if (m.si("menuIcone")) {
                        ImageView i = new ImageView(c);
                        i.setId(android.R.id.icon);
                        Ui.grigia(i, m.si("iconeGrigie"));
                        int px = Ui.dp(c, m.num("iconaMisura"));
                        LinearLayout.LayoutParams lp = Ui.lp(px, px, 0);
                        lp.rightMargin = Ui.dp(c, 16);
                        l.addView(i, lp);
                    }
                    TextView t = Ui.unaRiga(Ui.testo(c, m, "", m.num("menuTesto"), m.num("testo")));
                    t.setId(android.R.id.text1);
                    l.addView(t, Ui.lp(0, Ui.CONTENUTO, 1));
                    v = l;
                }
                Elenco.App a = (Elenco.App) o;
                ((TextView) v.findViewById(android.R.id.text1)).setText(a.nome);
                ImageView i = (ImageView) v.findViewById(android.R.id.icon);
                if (i != null) Elenco.get(c).icona(a, i, Ui.dp(c, m.num("iconaMisura")));
            }
            v.setAlpha(evidenza == 0 || evidenza == letteraDi(o) ? 1f : .28f);
            return v;
        }
    }
}
