package it.iv3hga.puro;

import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

/** Registra gli errori: dopo due arresti ravvicinati la home parte in modalità sicura. */
public class PuroApp extends Application {
    private static final long FINESTRA = 60000;

    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler sistema = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    SharedPreferences p = getSharedPreferences("errori", MODE_PRIVATE);
                    long ora = System.currentTimeMillis();
                    int n = ora - p.getLong("quando", 0) < FINESTRA ? p.getInt("n", 0) + 1 : 1;
                    p.edit().putInt("n", n).putLong("quando", ora)
                            .putString("testo", Log.getStackTraceString(e)).commit();
                } catch (Throwable ignorato) { /* si chiude comunque */ }
                if (sistema != null) sistema.uncaughtException(t, e);
            }
        });
    }

    boolean instabile() {
        SharedPreferences p = getSharedPreferences("errori", MODE_PRIVATE);
        return p.getInt("n", 0) >= 2 && System.currentTimeMillis() - p.getLong("quando", 0) < FINESTRA;
    }
    String ultimoErrore() { return getSharedPreferences("errori", MODE_PRIVATE).getString("testo", ""); }
    void azzeraErrori() { getSharedPreferences("errori", MODE_PRIVATE).edit().putInt("n", 0).apply(); }
}
