package it.iv3hga.puro;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.util.Log;
import android.view.KeyEvent;

import java.util.List;

/**
 * Musica. I comandi funzionano senza permessi, con i tasti multimediali.
 * Titolo e artista richiedono l'accesso alle notifiche, dichiarato solo nella variante "player".
 */
final class Player {
    /** Servizio vuoto: Android lo richiede per dare accesso alle sessioni multimediali. */
    public static final class Servizio extends NotificationListenerService {}

    private final Context ctx;
    private final Runnable cambiato;
    private final ComponentName servizio;
    private final boolean dichiarato;
    private final MediaSessionManager msm;
    private MediaController attuale;
    private boolean attivo;

    private final MediaController.Callback eventi = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata x) { cambiato.run(); }
        @Override public void onPlaybackStateChanged(PlaybackState s) { cambiato.run(); }
        @Override public void onSessionDestroyed() { scegli(null); }
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener sessioni =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override public void onActiveSessionsChanged(List<MediaController> l) { scegli(l); }
            };

    Player(Context c, Runnable cambiato) {
        ctx = c;
        this.cambiato = cambiato;
        servizio = new ComponentName(c, Servizio.class);
        msm = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
        boolean d;
        try {
            c.getPackageManager().getServiceInfo(servizio, 0);
            d = true;
        } catch (PackageManager.NameNotFoundException e) { d = false; }
        dichiarato = d;
    }

    boolean daAutorizzare() { return dichiarato && !autorizzato(); }

    private boolean autorizzato() {
        String s = Settings.Secure.getString(ctx.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(ctx.getPackageName() + "/");
    }

    void avvia() {
        if (attivo || !dichiarato || !autorizzato()) return;
        try {
            msm.addOnActiveSessionsChangedListener(sessioni, servizio);
            attivo = true;
            scegli(msm.getActiveSessions(servizio));
        } catch (SecurityException e) { // permesso appena revocato
            Log.w("Puro", "sessioni non accessibili", e);
        }
    }

    void ferma() {
        if (attivo) msm.removeOnActiveSessionsChangedListener(sessioni);
        attivo = false;
        if (attuale != null) attuale.unregisterCallback(eventi);
        attuale = null;
    }

    /** Preferisce la sessione in riproduzione, altrimenti la più recente. */
    private void scegli(List<MediaController> l) {
        MediaController n = null;
        if (l != null) for (MediaController c : l) {
            if (n == null) n = c;
            if (suona(c)) { n = c; break; }
        }
        if (attuale != null) attuale.unregisterCallback(eventi);
        attuale = n;
        if (n != null) n.registerCallback(eventi);
        cambiato.run();
    }

    private static boolean suona(MediaController c) {
        PlaybackState s = c.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private String dato(String... chiavi) {
        MediaMetadata x = attuale == null ? null : attuale.getMetadata();
        if (x != null) for (String k : chiavi) {
            CharSequence s = x.getText(k);
            if (s != null && s.length() > 0) return s.toString();
        }
        return null;
    }

    String titolo() {
        String s = dato(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        return s != null ? s : attivo ? "Nessuna riproduzione" : "Musica";
    }

    String artista() {
        String s = dato(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        if (s != null) return s;
        if (daAutorizzare()) return "Tocca qui per mostrare il brano";
        return attivo ? "" : "Comandi dell'ultimo player usato";
    }

    String pacchetto() { return attuale == null ? null : attuale.getPackageName(); }

    static Intent autorizza() { return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS); }

    /** -1 precedente, 0 riproduci o pausa, 1 successivo. */
    void comando(int c) {
        if (attuale != null) {
            MediaController.TransportControls t = attuale.getTransportControls();
            if (c < 0) t.skipToPrevious();
            else if (c > 0) t.skipToNext();
            else if (suona(attuale)) t.pause();
            else t.play();
            return;
        }
        int k = c < 0 ? KeyEvent.KEYCODE_MEDIA_PREVIOUS : c > 0 ? KeyEvent.KEYCODE_MEDIA_NEXT : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        AudioManager a = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        long t = SystemClock.uptimeMillis();
        a.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, k, 0));
        a.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, k, 0));
    }
}
