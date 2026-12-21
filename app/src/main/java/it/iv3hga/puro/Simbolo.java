package it.iv3hga.puro;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Icone disegnate: nessuna immagine da caricare, prendono il colore del tema. */
final class Simbolo extends View {
    static final int PRECEDENTE = 0, PLAY = 1, SUCCESSIVO = 2, PIU = 3, INGRANAGGIO = 4;
    private final int tipo;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Simbolo(Context c, Modello m, int tipo, int colore, String descrizione, OnClickListener l) {
        super(c);
        this.tipo = tipo;
        p.setColor(colore);
        p.setStrokeCap(Paint.Cap.ROUND);
        setContentDescription(descrizione);
        setBackground(Ui.tocco(c, m, 0, m.num("raggio")));
        setOnClickListener(l);
    }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, u = Ui.dp(getContext(), 7);
        p.setStrokeWidth(u * .3f);
        p.setStyle(Paint.Style.FILL);
        Path t = new Path();
        switch (tipo) {
            case PRECEDENTE:
            case SUCCESSIVO:
                float s = tipo == SUCCESSIVO ? 1 : -1;
                t.moveTo(cx - s * u * .8f, cy - u); t.lineTo(cx + s * u * .6f, cy); t.lineTo(cx - s * u * .8f, cy + u); t.close();
                c.drawPath(t, p);
                c.drawLine(cx + s * u, cy - u * .85f, cx + s * u, cy + u * .85f, p);
                break;
            case PLAY: // triangolo + pausa: un solo tasto avvia o sospende
                t.moveTo(cx - u * 1.25f, cy - u); t.lineTo(cx + u * .15f, cy); t.lineTo(cx - u * 1.25f, cy + u); t.close();
                c.drawPath(t, p);
                c.drawLine(cx + u * .6f, cy - u * .85f, cx + u * .6f, cy + u * .85f, p);
                c.drawLine(cx + u * 1.2f, cy - u * .85f, cx + u * 1.2f, cy + u * .85f, p);
                break;
            case PIU:
                c.drawLine(cx - u, cy, cx + u, cy, p);
                c.drawLine(cx, cy - u, cx, cy + u, p);
                break;
            default: // cursori di regolazione
                for (int i = -1; i <= 1; i++) {
                    float y = cy + i * u * .85f, x = cx + (i == 0 ? -.45f : .45f) * u;
                    c.drawLine(cx - u * 1.2f, y, cx + u * 1.2f, y, p);
                    c.drawCircle(x, y, u * .36f, p);
                }
        }
    }
}
