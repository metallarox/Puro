package it.iv3hga.puro;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.BatteryManager;
import android.text.format.DateFormat;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Date;

/** La home: elementi liberi, trascinabili in modalità modifica. */
final class HomeCanvas extends ViewGroup {
    interface Ascolto {
        void avvia(Modello.Elemento e);
        void modifica(Modello.Elemento e);
        void menuHome();
        void gesto(String parametro);
        void iniziaModifica();
        void spostato();
        Player player();
        void toccaPlayer();
        /** La barra delle app se è libera sulla home, altrimenti null. */
        View barra();
    }

    private final Modello m;
    private final Ascolto ascolto;
    private final Paint penna = new Paint();
    private final GestureDetector gesti;
    private boolean modifica;
    private View preso, premuto;
    private float presaX, presaY;
    private boolean mosso;

    HomeCanvas(Context c, Modello m, Ascolto a) {
        super(c);
        this.m = m;
        ascolto = a;
        setWillNotDraw(false);
        gesti = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }

            @Override public boolean onSingleTapUp(MotionEvent e) {
                if (modifica) return false;
                View v = sotto(e);
                if (v != null && !comandoPlayer(v, e) && !comandoBarra(v, e)) tocca((Modello.Elemento) v.getTag());
                return true;
            }

            @Override public boolean onDoubleTap(MotionEvent e) {
                if (!modifica && sotto(e) == null) ascolto.gesto("gestoDoppio");
                return true;
            }

            @Override public void onLongPress(MotionEvent e) {
                if (modifica) return;
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                View v = sotto(e);
                if (v == null || HomeCanvas.this.m.si("blocca")) { ascolto.menuHome(); return; }
                // tenendo premuto un elemento lo si può spostare subito
                ascolto.iniziaModifica();
                prendi(v, e);
            }

            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (modifica || Math.max(Math.abs(vx), Math.abs(vy)) < Ui.dp(getContext(), 250)) return false;
                ascolto.gesto(Math.abs(vy) > Math.abs(vx) ? (vy < 0 ? "gestoSu" : "gestoGiu")
                        : (vx < 0 ? "gestoSinistra" : "gestoDestra"));
                return true;
            }
        });
        ricostruisci();
    }

    /** I tasti dentro il player: la home gestisce tutti i tocchi, quindi cerca quello sotto il dito. */
    private boolean comandoPlayer(View v, MotionEvent e) {
        if (!(v instanceof LinearLayout) || !((Modello.Elemento) v.getTag()).tipo.equals("player")) return false;
        ViewGroup tasti = (ViewGroup) ((ViewGroup) v).getChildAt(2);
        float x = e.getX() - v.getLeft() - tasti.getLeft(), y = e.getY() - v.getTop() - tasti.getTop();
        if (y < 0 || y > tasti.getHeight()) return false;
        for (int i = 0; i < tasti.getChildCount(); i++) {
            View t = tasti.getChildAt(i);
            if (x >= t.getLeft() && x < t.getRight()) { t.performClick(); return true; }
        }
        return false;
    }

    /** App o comando della barra sotto il dito. */
    private View figlioBarra(View v, MotionEvent e) {
        if (!((Modello.Elemento) v.getTag()).tipo.equals("barra")) return null;
        float x = e.getX() - v.getLeft();
        for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
            View f = ((ViewGroup) v).getChildAt(i);
            if (x >= f.getLeft() && x < f.getRight()) return f;
        }
        return null;
    }

    private boolean comandoBarra(View v, MotionEvent e) {
        View f = figlioBarra(v, e);
        return f != null && f.performClick();
    }

    private void tocca(Modello.Elemento e) {
        if (e.tipo.equals("player")) { ascolto.toccaPlayer(); return; }
        if (e.tipo.equals("app") || e.tipo.equals("ora") || e.tipo.equals("data") || e.tipo.equals("batteria")) ascolto.avvia(e);
    }

    boolean inModifica() { return modifica; }

    void modifica(boolean si) {
        modifica = si;
        preso = null;
        for (int i = 0; i < getChildCount(); i++) cornice(getChildAt(i));
        invalidate();
    }

    private void cornice(View v) {
        Modello.Elemento e = (Modello.Elemento) v.getTag();
        boolean fondo = e.tipo.equals("player") || e.tipo.equals("barra") || e.riquadro();
        if (!modifica) {
            v.setBackground(fondo ? Ui.tondo(getContext(), m.num("barraSfondo"), m.num("raggio")) : null);
            return;
        }
        android.graphics.drawable.GradientDrawable g = Ui.tondo(getContext(), Ui.alfa(m.num("accento"), 28), m.num("raggio"));
        g.setStroke(Ui.dp(getContext(), 1), m.num("accento"));
        v.setBackground(g);
    }

    void ricostruisci() {
        removeAllViews();
        for (final Modello.Elemento e : m.home) {
            if (e.tipo.equals("barra") && ascolto.barra() == null) continue; // è fissa in alto o in basso
            View v = crea(e);
            v.setTag(e);
            int s = Ui.dp(getContext(), 8);
            if (e.tipo.equals("player")) v.setPadding(s * 2, s, s * 2, s);
            else if (e.tipo.equals("barra")) v.setPadding(s, 0, s, 0);
            else if (e.riquadro()) v.setPadding(s * 3 / 2, 0, s * 3 / 2, 0);
            else v.setPadding(s, s / 2, s, s / 2);
            // i tocchi li gestisce questa vista; il click serve a TalkBack
            v.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View w) { if (modifica) ascolto.modifica(e); else tocca(e); }
            });
            cornice(v);
            addView(v);
        }
        aggiornaDinamici();
        aggiornaPlayer();
    }

    private View crea(Modello.Elemento e) {
        Context c = getContext();
        if (e.tipo.equals("player")) return creaPlayer(e);
        if (e.tipo.equals("barra")) return ascolto.barra();
        int col = e.colore != null ? e.colore
                : m.num(e.tipo.equals("data") || e.tipo.equals("batteria") ? "tenue" : "testo");
        TextView t = Ui.unaRiga(Ui.testo(c, m, "", e.misura, col));
        t.setIncludeFontPadding(false);
        if (e.tipo.equals("nota")) {
            t.setSingleLine(false);
            t.setText(e.testo.length() == 0 ? "Nota" : e.testo);
        }
        if (!e.tipo.equals("app")) return t;

        Elenco.App a = Elenco.get(c).trova(e.app);
        t.setText(a != null ? a.nome : e.testo);
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setMinimumHeight(Ui.dp(c, 44));
        if ((m.si("homeIcone") || e.riquadro()) && a != null) {
            ImageView i = new ImageView(c);
            // nel riquadro l'icona cresce con l'altezza
            int px = e.riquadro() ? Ui.dp(c, e.altezza - 16) : Math.round(t.getTextSize() * 1.35f);
            LinearLayout.LayoutParams lp = Ui.lp(px, px, 0);
            lp.rightMargin = Ui.dp(c, 12);
            l.addView(i, lp);
            Ui.grigia(i, m.si("iconeGrigie"));
            Elenco.get(c).icona(a, i, px);
        }
        if (a == null && Elenco.get(c).caricato) t.setAlpha(.4f); // app non più installata
        l.addView(t);
        l.setContentDescription(t.getText());
        return l;
    }

    private View creaPlayer(Modello.Elemento e) {
        Context c = getContext();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.addView(Ui.unaRiga(Ui.testo(c, m, "", e.misura, e.colore != null ? e.colore : m.num("testo"))));
        l.addView(Ui.unaRiga(Ui.testo(c, m, "", Math.max(10, e.misura * .8f), m.num("tenue"))));
        LinearLayout t = new LinearLayout(c);
        t.setGravity(Gravity.CENTER);
        String[] nomi = {"Brano precedente", "Riproduci o pausa", "Brano successivo"};
        int[] simboli = {Simbolo.PRECEDENTE, Simbolo.PLAY, Simbolo.SUCCESSIVO};
        for (int i = 0; i < 3; i++) {
            final int cmd = i - 1;
            t.addView(new Simbolo(c, m, simboli[i], m.num(i == 1 ? "accento" : "testo"), nomi[i], new OnClickListener() {
                @Override public void onClick(View v) { ascolto.player().comando(cmd); }
            }), Ui.lp(0, Ui.PIENO, 1));
        }
        l.addView(t, Ui.lp(Ui.PIENO, 0, 1));
        return l;
    }

    void aggiornaPlayer() {
        Player p = ascolto.player();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (!((Modello.Elemento) v.getTag()).tipo.equals("player")) continue;
            ((TextView) ((ViewGroup) v).getChildAt(0)).setText(p.titolo());
            ((TextView) ((ViewGroup) v).getChildAt(1)).setText(p.artista());
        }
    }

    /** Ora, data e batteria. */
    void aggiornaDinamici() {
        Context c = getContext();
        Date ora = new Date();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            String t = ((Modello.Elemento) v.getTag()).tipo;
            String s;
            if (t.equals("ora")) s = DateFormat.getTimeFormat(c).format(ora);
            else if (t.equals("data")) s = DateFormat.format("EEEE d MMMM", ora).toString();
            else if (t.equals("batteria")) s = batteria(c);
            else continue;
            TextView tv = (TextView) v;
            if (!s.contentEquals(tv.getText())) tv.setText(s);
        }
    }

    private static String batteria(Context c) {
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return "Batteria";
        int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0), s = Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        return "Batteria " + l * 100 / s + "%" + (b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 ? ", in carica" : "");
    }

    // --- disposizione ---
    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs);
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            Modello.Elemento e = (Modello.Elemento) v.getTag();
            if (e.tipo.equals("player") || e.tipo.equals("barra") || e.riquadro())
                v.measure(MeasureSpec.makeMeasureSpec(w * e.larghezza / 100, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(Math.min(h, Ui.dp(getContext(),
                                e.tipo.equals("barra") ? m.num("barraAltezza") : e.altezza)), MeasureSpec.EXACTLY));
            else v.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.AT_MOST));
        }
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            Modello.Elemento e = (Modello.Elemento) v.getTag();
            int x = Math.round(e.x * Math.max(0, r - l - v.getMeasuredWidth()));
            int y = Math.round(e.y * Math.max(0, b - t - v.getMeasuredHeight()));
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (!modifica) return;
        penna.setColor(Ui.alfa(m.num("tenue"), 45));
        if (m.si("griglia")) {
            float p = Ui.dp(getContext(), Math.max(8, m.num("passo")));
            for (float x = p; x < getWidth(); x += p) c.drawLine(x, 0, x, getHeight(), penna);
            for (float y = p; y < getHeight(); y += p) c.drawLine(0, y, getWidth(), y, penna);
        }
        penna.setColor(Ui.alfa(m.num("accento"), 120));
        c.drawLine(getWidth() / 2f, 0, getWidth() / 2f, getHeight(), penna);
    }

    // --- tocchi ---
    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }

    private View sotto(MotionEvent e) {
        for (int i = getChildCount() - 1; i >= 0; i--) {
            View v = getChildAt(i);
            if (e.getX() >= v.getLeft() && e.getX() < v.getRight() && e.getY() >= v.getTop() && e.getY() < v.getBottom()) return v;
        }
        return null;
    }

    private void prendi(View v, MotionEvent e) {
        preso = v;
        presaX = e.getX() - v.getLeft();
        presaY = e.getY() - v.getTop();
        mosso = false;
    }

    private void rilascia() {
        if (premuto != null) premuto.setAlpha(1f);
        premuto = null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int az = e.getActionMasked();
        if (az == MotionEvent.ACTION_DOWN) {
            View v = sotto(e);
            preso = null;
            if (modifica) { if (v != null) prendi(v, e); }
            else if (v != null) {
                View f = figlioBarra(v, e);
                premuto = f != null ? f : v;
                premuto.setAlpha(.55f);
            }
        }
        if (az == MotionEvent.ACTION_UP || az == MotionEvent.ACTION_CANCEL) rilascia();
        gesti.onTouchEvent(e);

        if (preso != null) {
            if (az == MotionEvent.ACTION_MOVE) trascina(e);
            else if (az == MotionEvent.ACTION_UP || az == MotionEvent.ACTION_CANCEL) {
                Modello.Elemento el = (Modello.Elemento) preso.getTag();
                boolean tap = !mosso && az == MotionEvent.ACTION_UP && e.getEventTime() - e.getDownTime() < 400;
                preso = null;
                if (mosso) ascolto.spostato();
                else if (tap) ascolto.modifica(el);
            }
        }
        return true;
    }

    private void trascina(MotionEvent e) {
        float x = e.getX() - presaX, y = e.getY() - presaY;
        if (!mosso && Math.hypot(x - preso.getLeft(), y - preso.getTop()) < Ui.dp(getContext(), 8)) return;
        mosso = true;
        int lx = Math.max(0, getWidth() - preso.getWidth()), ly = Math.max(0, getHeight() - preso.getHeight());
        if (m.si("griglia")) {
            float p = Ui.dp(getContext(), Math.max(4, m.num("passo")));
            float centro = lx / 2f;
            x = Math.abs(x - centro) < p / 2 ? centro : lx - x < p / 2 ? lx : Math.round(x / p) * p;
            y = ly - y < p / 2 ? ly : Math.round(y / p) * p;
        }
        Modello.Elemento el = (Modello.Elemento) preso.getTag();
        el.x = lx == 0 ? 0 : Modello.frazione(x / lx);
        el.y = ly == 0 ? 0 : Modello.frazione(y / ly);
        requestLayout();
    }
}
