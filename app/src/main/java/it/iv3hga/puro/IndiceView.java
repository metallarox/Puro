package it.iv3hga.puro;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bordo a linguette, come le vecchie rubriche telefoniche: si tocca o si scorre col dito. */
final class IndiceView extends View {
    interface Ascolto {
        void lettera(char c, float y);
        void fine();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path forma = new Path();
    private final Modello m;
    private final Ascolto ascolto;
    private final boolean sinistra, linguette;
    private List<Character> lettere = new ArrayList<Character>();
    private List<Character> presenti = new ArrayList<Character>();
    private char attiva;
    private boolean giu;

    IndiceView(Context c, Modello m, Ascolto a) {
        super(c);
        this.m = m;
        ascolto = a;
        sinistra = m.str("indiceLato").equals("Sinistra");
        linguette = m.str("indiceStile").equals("Linguette");
        p.setTextAlign(Paint.Align.CENTER);
        setContentDescription("Rubrica alfabetica");
    }

    void presenti(List<Character> l) {
        presenti = l;
        lettere = new ArrayList<Character>();
        if (m.si("indiceUsate")) lettere.addAll(l);
        else {
            lettere.add('#');
            for (char c = 'A'; c <= 'Z'; c++) lettere.add(c);
        }
        invalidate();
    }

    void attiva(char c) {
        if (c != attiva) { attiva = c; invalidate(); }
    }

    /** Area occupata dalle lettere, centrata in verticale. */
    private float alto() { return getHeight() * m.num("indiceAltezza") / 100f; }
    private float cima() { return (getHeight() - alto()) / 2; }

    @Override protected void onDraw(Canvas c) {
        int n = lettere.size();
        if (n == 0) return;
        float w = getWidth(), cella = alto() / n, gap = Math.min(Ui.dp(getContext(), 1.5f), cella * .1f);
        float base = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, m.num("indiceMisura"), getResources().getDisplayMetrics());
        float ts = Math.min(base, cella * .82f);
        float raggio = Math.min(Ui.dp(getContext(), m.num("raggio")), cella / 2);
        for (int i = 0; i < n; i++) {
            char l = lettere.get(i);
            boolean on = l == attiva, c_e = presenti.contains(l);
            float rientro = on ? 0 : w * .2f;
            if (linguette || on) {
                float y = cima() + i * cella;
                r.set(sinistra ? 0 : rientro, y + gap, sinistra ? w - rientro : w, y + cella - gap);
                float a = sinistra ? 0 : raggio, b = sinistra ? raggio : 0;
                forma.reset();
                forma.addRoundRect(r, new float[]{a, a, b, b, b, b, a, a}, Path.Direction.CW);
                p.setColor(m.num(on ? "accento" : "indiceSfondo"));
                c.drawPath(forma, p);
            }
            int col = on ? (Modello.chiaro(m.num("accento")) ? 0xFF000000 : 0xFFFFFFFF) : m.num("indiceTesto");
            p.setColor(c_e || on ? col : Ui.alfa(col, 80));
            p.setTypeface(Ui.carattere(m));
            p.setFakeBoldText(on);
            p.setTextSize(on ? Math.min(base * 1.2f, cella * .95f) : ts);
            float cx = linguette ? (sinistra ? (w - rientro) / 2 : rientro + (w - rientro) / 2) : w / 2;
            c.drawText(String.valueOf(l), cx, cima() + (i + .5f) * cella - (p.ascent() + p.descent()) / 2, p);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (e.getY() < cima() || e.getY() > cima() + alto()) return false;
                giu = true;
                getParent().requestDisallowInterceptTouchEvent(true);
                attiva = 0;
                scegli(e.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                scegli(e.getY());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (giu) { giu = false; ascolto.fine(); }
                return true;
            default:
                return true;
        }
    }

    private void scegli(float y) {
        if (lettere.isEmpty() || getHeight() == 0) return;
        int i = Math.max(0, Math.min(lettere.size() - 1, (int) ((y - cima()) * lettere.size() / alto())));
        char l = lettere.get(i);
        if (l == attiva) return;
        attiva = l;
        if (m.si("vibrazione")) performHapticFeedback(4); // CLOCK_TICK
        invalidate();
        ascolto.lettera(l, Math.max(0, Math.min(getHeight(), y)));
    }

    /** Evita che il gesto "indietro" di Android rubi il tocco sul bordo (Android 10+). */
    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
        super.onLayout(ch, l, t, r, b);
        if (android.os.Build.VERSION.SDK_INT < 29) return;
        try {
            View.class.getMethod("setSystemGestureExclusionRects", List.class)
                    .invoke(this, Collections.singletonList(new Rect(0, (int) cima(), r - l, (int) (cima() + alto()))));
        } catch (Exception ignorata) { /* resta il parametro "Distanza dal bordo" */ }
    }
}
