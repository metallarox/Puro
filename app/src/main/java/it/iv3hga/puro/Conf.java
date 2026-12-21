package it.iv3hga.puro;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Configurazione unica in memoria, salvata su file in modo atomico. */
final class Conf {
    private static Modello modello;
    private static AtomicFile file;
    /** Cresce a ogni modifica: la home si ridisegna solo se è cambiata. */
    static int revisione = 1;

    private Conf() {}

    static Modello get(Context c) {
        if (modello == null) {
            file = new AtomicFile(new File(c.getApplicationContext().getFilesDir(), "puro.json"));
            modello = new Modello();
            if (file.getBaseFile().exists()) {
                try {
                    modello.importa(new String(file.readFully(), "UTF-8"));
                } catch (IOException e) {
                    Log.w("Puro", "configurazione non leggibile", e);
                } catch (IllegalArgumentException e) {
                    Log.w("Puro", "configurazione non valida", e);
                }
            }
        }
        return modello;
    }

    static void salva(Context c) {
        Modello m = get(c);
        revisione++;
        FileOutputStream o = null;
        try {
            o = file.startWrite();
            o.write(m.esporta(false).getBytes("UTF-8"));
            file.finishWrite(o);
        } catch (IOException e) {
            if (o != null) file.failWrite(o);
            Log.e("Puro", "salvataggio non riuscito", e);
        }
    }
}
