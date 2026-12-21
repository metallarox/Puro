package it.iv3hga.puro;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;

/** Piccoli mattoni grafici condivisi. */
final class Ui {
    static final int PIENO = -1, CONTENUTO = -2;

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static Typeface carattere(Modello m) {
        String s = m.str("carattere");
        if (s.equals("Leggero")) return Typeface.create("sans-serif-light", Typeface.NORMAL);
        if (s.equals("Medio")) return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        if (s.equals("Condensato")) return Typeface.create("sans-serif-condensed", Typeface.NORMAL);
        if (s.equals("Monospazio")) return Typeface.MONOSPACE;
        if (s.equals("Con grazie")) return Typeface.SERIF;
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    static TextView testo(Context c, Modello m, String s, float sp, int colore) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(colore);
        t.setTypeface(carattere(m));
        return t;
    }

    static TextView unaRiga(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    static GradientDrawable tondo(Context c, int colore, float raggioDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(colore);
        g.setCornerRadius(dp(c, raggioDp));
        return g;
    }

    static int alfa(int colore, int a) { return (colore & 0xFFFFFF) | (a << 24); }
    static int opaco(int colore) { return colore | 0xFF000000; }

    /** Sfondo con effetto al tocco. */
    static Drawable tocco(Context c, Modello m, int fondo, float raggio) {
        return new RippleDrawable(ColorStateList.valueOf(alfa(m.num("accento"), 70)),
                tondo(c, fondo, raggio), tondo(c, 0xFFFFFFFF, raggio));
    }

    static TextView pulsante(Context c, Modello m, String s, boolean pieno, View.OnClickListener l) {
        int acc = m.num("accento");
        TextView t = testo(c, m, s, 15, pieno ? (Modello.chiaro(acc) ? 0xFF000000 : 0xFFFFFFFF) : m.num("testo"));
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setMinHeight(dp(c, 44));
        t.setBackground(tocco(c, m, pieno ? acc : m.num("indiceSfondo"), m.num("raggio")));
        t.setOnClickListener(l);
        return t;
    }

    static void grigia(ImageView v, boolean si) {
        if (!si) { v.setColorFilter(null); return; }
        ColorMatrix k = new ColorMatrix();
        k.setSaturation(0);
        v.setColorFilter(new ColorMatrixColorFilter(k));
    }

    static LinearLayout.LayoutParams lp(int w, int h, float peso) { return new LinearLayout.LayoutParams(w, h, peso); }

    static AlertDialog.Builder dialogo(Context c) {
        boolean chiaro = Modello.chiaro(Conf.get(c).num("menuSfondo"));
        return new AlertDialog.Builder(c, chiaro ? android.R.style.Theme_Material_Light_Dialog_Alert
                : android.R.style.Theme_Material_Dialog_Alert) {
            @Override public AlertDialog create() {
                AlertDialog d = super.create();
                ultimo = new WeakReference<AlertDialog>(d);
                return d;
            }
        };
    }

    private static WeakReference<AlertDialog> ultimo;

    /** Il tasto Home chiude anche la finestra eventualmente aperta. */
    static void chiudiDialogo() {
        AlertDialog d = ultimo == null ? null : ultimo.get();
        if (d != null && d.isShowing()) d.cancel();
        ultimo = null;
    }

    static EditText campo(Context dialogo, String testo, String aiuto) {
        EditText e = new EditText(dialogo);
        e.setSingleLine(true);
        e.setText(testo);
        e.setHint(aiuto);
        e.setSelection(e.getText().length());
        return e;
    }

    static View margini(Context c, View v) {
        LinearLayout l = new LinearLayout(c);
        l.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), 0);
        l.addView(v, lp(PIENO, CONTENUTO, 0));
        return l;
    }

    static void avviso(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); }

    /** Colori delle barre di sistema coerenti con il tema. */
    static void barreSistema(Activity a, Modello m, boolean conSfondo) {
        Window w = a.getWindow();
        int f = conSfondo ? opaco(m.num("sfondo")) : m.num("sfondo");
        w.setStatusBarColor(f);
        w.setNavigationBarColor(f);
        if (conSfondo) w.setBackgroundDrawable(new ColorDrawable(f));
        int flag = 0;
        // con sfondo quasi trasparente conta lo sfondo Android: si guarda il colore del testo
        boolean scure = (f >>> 24) > 128 ? Modello.chiaro(f) : !Modello.chiaro(m.num("testo"));
        if (scure) flag |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10; // 0x10 = LIGHT_NAVIGATION_BAR
        w.getDecorView().setSystemUiVisibility(flag);
    }

    abstract static class Scritto implements TextWatcher {
        abstract void nuovo(String s);
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable e) { nuovo(e.toString()); }
    }
}
