package it.iv3hga.puro;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.MediaStore;
import android.util.AtomicFile;
import android.util.Log;
import android.util.LruCache;
import android.widget.ImageView;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** App installate: elenco in memoria, copia su disco per l'avvio immediato, icone in cache. */
final class Elenco {
    static final class App {
        String chiave, originale, pkg, cls;
        long utente;
        // calcolati in base ai nomi personalizzati
        String nome, normale;
        char lettera;
    }

    interface Ascolto { void appCambiate(); }

    private static Elenco unico;
    private final Context ctx;
    private final LauncherApps la;
    private final UserManager um;
    private final long mio;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService lavoro = Executors.newSingleThreadExecutor();
    private final ExecutorService lavoroIcone = Executors.newFixedThreadPool(2);
    private final LruCache<String, Bitmap> icone = new LruCache<String, Bitmap>(12 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return Math.max(1, b.getByteCount() / 1024); }
    };
    private final AtomicFile copia;
    private List<App> tutte = new ArrayList<App>();
    private Map<String, App> perChiave = new HashMap<String, App>();
    private final List<Ascolto> ascolti = new ArrayList<Ascolto>();
    boolean caricato;

    static Elenco get(Context c) {
        if (unico == null) unico = new Elenco(c.getApplicationContext());
        return unico;
    }

    private Elenco(Context c) {
        ctx = c;
        la = (LauncherApps) c.getSystemService(Context.LAUNCHER_APPS_SERVICE);
        um = (UserManager) c.getSystemService(Context.USER_SERVICE);
        mio = um.getSerialNumberForUser(Process.myUserHandle());
        copia = new AtomicFile(new File(c.getFilesDir(), "app.json"));
        leggiCopia();
        la.registerCallback(new LauncherApps.Callback() {
            @Override public void onPackageRemoved(String p, UserHandle u) { cambiato(); }
            @Override public void onPackageAdded(String p, UserHandle u) { cambiato(); }
            @Override public void onPackageChanged(String p, UserHandle u) { cambiato(); }
            @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { cambiato(); }
            @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { cambiato(); }
        }, ui);
        ricarica();
    }

    private void cambiato() { icone.evictAll(); ricarica(); }

    void ascolta(Ascolto a) { if (!ascolti.contains(a)) ascolti.add(a); }
    void ignora(Ascolto a) { ascolti.remove(a); }

    private void leggiCopia() {
        if (!copia.getBaseFile().exists()) return;
        try {
            JSONArray j = new JSONArray(new String(copia.readFully(), "UTF-8"));
            List<App> l = new ArrayList<App>();
            for (int i = 0; i < j.length(); i++) {
                JSONArray r = j.getJSONArray(i);
                l.add(nuova(r.getString(0), r.getString(1), r.getLong(2), r.getString(3)));
            }
            pubblica(l);
        } catch (Exception e) {
            Log.w("Puro", "copia elenco non valida", e);
        }
    }

    private App nuova(String pkg, String cls, long utente, String nome) {
        App a = new App();
        a.pkg = pkg; a.cls = cls; a.utente = utente; a.originale = nome;
        a.chiave = pkg + "/" + cls + (utente == mio ? "" : "#" + utente);
        return a;
    }

    void ricarica() {
        lavoro.execute(new Runnable() {
            @Override public void run() {
                final List<App> l = new ArrayList<App>();
                boolean errore = false;
                for (UserHandle u : um.getUserProfiles()) {
                    try {
                        long s = um.getSerialNumberForUser(u);
                        for (LauncherActivityInfo i : la.getActivityList(null, u)) {
                            ComponentName n = i.getComponentName();
                            if (n.getPackageName().equals(ctx.getPackageName())) continue;
                            String et = String.valueOf(i.getLabel()).trim();
                            l.add(nuova(n.getPackageName(), n.getClassName(), s, et.length() == 0 ? n.getPackageName() : et));
                        }
                    } catch (RuntimeException e) {
                        Log.w("Puro", "profilo non leggibile", e);
                        errore = true;
                    }
                }
                if (l.isEmpty() && errore) return; // tiene l'elenco precedente
                // prima la copia su disco: dopo pubblica() la lista appartiene al thread della UI
                FileOutputStream o = null;
                try {
                    JSONArray j = new JSONArray();
                    for (App a : l) j.put(new JSONArray().put(a.pkg).put(a.cls).put(a.utente).put(a.originale));
                    o = copia.startWrite();
                    o.write(j.toString().getBytes("UTF-8"));
                    copia.finishWrite(o);
                } catch (Exception e) {
                    if (o != null) copia.failWrite(o);
                    Log.w("Puro", "copia elenco non salvata", e);
                }
                ui.post(new Runnable() {
                    @Override public void run() {
                        caricato = true;
                        pubblica(l);
                        for (Ascolto a : new ArrayList<Ascolto>(ascolti)) a.appCambiate();
                    }
                });
            }
        });
    }

    private void pubblica(List<App> l) {
        tutte = l;
        Map<String, App> m = new HashMap<String, App>();
        for (App a : l) m.put(a.chiave, a);
        perChiave = m;
        rinomina();
    }

    /** Ricalcola nomi e ordine dopo una modifica ai nomi personalizzati. */
    void rinomina() {
        Map<String, String> nomi = Conf.get(ctx).nomi;
        for (App a : tutte) {
            String n = nomi.get(a.chiave);
            a.nome = n != null ? n : a.originale;
            a.normale = Cerca.normale(a.nome);
            a.lettera = Cerca.lettera(a.normale);
        }
        final Collator c = Collator.getInstance(Locale.getDefault());
        Collections.sort(tutte, new Comparator<App>() {
            @Override public int compare(App x, App y) {
                int d = Cerca.ordine(x.lettera) - Cerca.ordine(y.lettera);
                if (d == 0) d = c.compare(x.nome, y.nome);
                return d != 0 ? d : x.chiave.compareTo(y.chiave);
            }
        });
    }

    List<App> tutte() { return tutte; }
    App trova(String chiave) { return perChiave.get(chiave); }

    List<App> visibili() {
        List<App> r = new ArrayList<App>();
        for (App a : tutte) if (!Conf.get(ctx).nascoste.contains(a.chiave)) r.add(a);
        return r;
    }

    private UserHandle utente(App a) {
        UserHandle u = um.getUserForSerialNumber(a.utente);
        return u != null ? u : Process.myUserHandle();
    }

    boolean avvia(App a) {
        try {
            la.startMainActivity(new ComponentName(a.pkg, a.cls), utente(a), null, null);
            return true;
        } catch (RuntimeException e) {
            Log.w("Puro", "avvio non riuscito: " + a.chiave, e);
            ricarica();
            return false;
        }
    }

    void dettagli(App a) {
        try {
            la.startAppDetailsActivity(new ComponentName(a.pkg, a.cls), utente(a), null, null);
        } catch (RuntimeException e) {
            Log.w("Puro", "dettagli non disponibili", e);
        }
    }

    Intent disinstalla(App a) {
        Intent i = new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", a.pkg, null));
        i.putExtra(Intent.EXTRA_USER, utente(a));
        return i;
    }

    /** Mostra l'icona appena pronta, senza bloccare lo scorrimento. */
    void icona(final App a, final ImageView v, final int px) {
        final String k = a.chiave + "@" + px;
        v.setTag(k);
        Bitmap b = icone.get(k);
        v.setImageBitmap(b);
        if (b != null) return;
        lavoroIcone.execute(new Runnable() {
            @Override public void run() {
                if (!k.equals(v.getTag())) return; // riga già riciclata
                final Bitmap n = disegna(a, px);
                if (n == null) return;
                ui.post(new Runnable() {
                    @Override public void run() {
                        icone.put(k, n);
                        if (k.equals(v.getTag())) v.setImageBitmap(n);
                    }
                });
            }
        });
    }

    private Bitmap disegna(App a, int px) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(a.pkg, a.cls));
            LauncherActivityInfo info = la.resolveActivity(i, utente(a));
            if (info == null) return null;
            Drawable d = info.getBadgedIcon(0);
            Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, px, px);
            d.draw(new Canvas(b));
            return b;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Primo avvio: Spotify nella barra e le app di base sulla home. */
    boolean primoAvvio(Modello m) {
        if (m.avviato || !caricato || tutte.isEmpty()) return false;
        m.avviato = true;
        App sp = delPacchetto("com.spotify.music");
        if (sp != null && m.barra.isEmpty()) m.barra.add(sp.chiave);
        Intent[] base = {
                new Intent(Intent.ACTION_DIAL),
                new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com")),
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)};
        List<App> scelte = new ArrayList<App>();
        for (Intent i : base) {
            ResolveInfo r = ctx.getPackageManager().resolveActivity(i, 0);
            App a = r == null || r.activityInfo == null ? null : delPacchetto(r.activityInfo.packageName);
            if (a != null && !scelte.contains(a)) scelte.add(a);
        }
        float y = 0.58f;
        for (App a : scelte) {
            Modello.Elemento e = new Modello.Elemento("app", 0.06f, y, 24);
            e.app = a.chiave;
            e.testo = a.nome;
            m.home.add(e);
            y += 0.1f;
        }
        return true;
    }

    private App delPacchetto(String p) {
        for (App a : tutte) if (a.pkg.equals(p) && a.utente == mio) return a;
        return null;
    }
}
