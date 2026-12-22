package com.maurogasta.bandomaps;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Actualizar la APK con un botón (igual que Timón y Gestos). La app mira el release «ultimo» de su repo, a lo sumo cada 6 horas: su título dice
 * «BandoMaps · corrida N» y N es el versionCode que le pone el workflow. Si es MÁS nuevo que el instalado, MainActivity muestra una barra con
 * «Actualizar»; al tocarla se baja la APK y Android la instala ENCIMA (misma firma: no se pierde nada). Android siempre pide un toque para
 * confirmar: no se puede saltear. No manda ningún dato: sólo pregunta por GitHub y baja el archivo. Un hilo nunca tira.
 */
final class Actualizar {
    private static final String REPO = BuildConfig.REPO;
    static final String RELEASE = "https://api.github.com/repos/" + REPO + "/releases/tags/ultimo";
    static final String APK = "https://github.com/" + REPO + "/releases/download/ultimo/" + BuildConfig.APK;
    private static final long CADA = 6L * 3600_000L;

    interface Oyente { void listo(boolean hayNueva); }
    interface Decir { void dice(String texto); }

    private Actualizar() { }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("actualizar", Context.MODE_PRIVATE); }

    /** La corrida que dice el título del release («BandoMaps · corrida 100» → 100), o -1. */
    static long corridaDelTitulo(String t) {
        if (t == null) return -1;
        Matcher m = Pattern.compile("corrida (\\d+)").matcher(t);
        try { return m.find() ? Long.parseLong(m.group(1)) : -1; } catch (NumberFormatException e) { return -1; }
    }

    /** Hay que actualizar sólo si lo publicado es MÁS nuevo (una APK armada a mano con un número más alto no se pisa). */
    static boolean hayVersionNueva(long instalada, long publicada) { return publicada > 0 && publicada > instalada; }

    static long instalada(Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        } catch (Throwable e) { return Long.MAX_VALUE; }   // si no se sabe, no se ofrece nada
    }

    static boolean hayNueva(Context c) { return hayVersionNueva(instalada(c), prefs(c).getLong("nueva", 0)); }

    /** Mira el release (a lo sumo cada 6 h salvo `ya`) y avisa en el hilo principal si hay una versión nueva. */
    static void revisar(final Activity a, final boolean ya, final Oyente o) {
        final SharedPreferences p = prefs(a);
        final long ahora = System.currentTimeMillis();
        if (!ya && ahora - p.getLong("mirado", 0) < CADA) { o.listo(hayNueva(a)); return; }
        new Thread(new Runnable() { @Override public void run() {
            try {
                HttpURLConnection con = (HttpURLConnection) new URL(RELEASE).openConnection();
                con.setConnectTimeout(10_000); con.setReadTimeout(15_000);
                con.setRequestProperty("Accept", "application/vnd.github+json");
                con.setRequestProperty("User-Agent", "bandomaps-android");
                String cuerpo = leer(con.getInputStream());
                long n = corridaDelTitulo(new JSONObject(cuerpo).optString("name"));
                p.edit().putLong("mirado", ahora).putLong("nueva", Math.max(n, 0)).apply();
            } catch (Throwable e) { /* sin señal: se vuelve a mirar la próxima vez */ }
            final boolean h = hayNueva(a);
            try { a.runOnUiThread(new Runnable() { @Override public void run() { o.listo(h); } }); } catch (Throwable e) { }
        } }).start();
    }

    private static String leer(InputStream in) throws Exception {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        StringBuilder sb = new StringBuilder(); String l;
        while ((l = r.readLine()) != null) sb.append(l);
        r.close();
        return sb.toString();
    }

    /** Baja la APK nueva y le pide a Android que la instale encima. */
    static void instalar(final Activity a, final Decir d) {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            d.dice("Permití «Instalar apps desconocidas» para " + a.getString(R.string.app_name) + " y volvé a tocar Actualizar.");
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); } catch (Throwable e) { }
            return;
        }
        d.dice("Bajando la versión nueva…");
        new Thread(new Runnable() { @Override public void run() {
            try {
                PackageInstaller pi = a.getPackageManager().getPackageInstaller();
                int id = pi.createSession(new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL));
                PackageInstaller.Session s = pi.openSession(id);
                HttpURLConnection con = (HttpURLConnection) new URL(APK).openConnection();
                con.setInstanceFollowRedirects(true); con.setConnectTimeout(15_000); con.setReadTimeout(60_000);
                con.setRequestProperty("User-Agent", "bandomaps-android");
                InputStream in = con.getInputStream();
                OutputStream out = s.openWrite("bandomaps.apk", 0, -1);
                byte[] buf = new byte[16384]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                s.fsync(out); out.close(); in.close();
                int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                s.commit(PendingIntent.getBroadcast(a, id, new Intent(a, InstalarReceiver.class), flags).getIntentSender());
                s.close();
                a.runOnUiThread(new Runnable() { @Override public void run() { d.dice("Listo: confirmá «Actualizar» en la pantalla de Android."); } });
            } catch (Throwable e) {
                a.runOnUiThread(new Runnable() { @Override public void run() {
                    d.dice("No se pudo bajar desde la app; la abro en el navegador.");
                    try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(APK))); } catch (Throwable x) { }
                } });
            }
        } }).start();
    }
}
