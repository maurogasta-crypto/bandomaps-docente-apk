package com.maurogasta.bandomaps;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * BandoMaps dentro de un WebView (una APK para el alumno y otra para el profesor y el administrador: sólo cambia BuildConfig.TIPO).
 * Abre la página PUBLICADA: cada cambio del sitio llega sin reinstalar. La APK sólo cambia cuando hace falta tocar la parte de Android
 * (permisos de micrófono y cámara para la escucha del bandoneón y el chat, selector de archivos).
 */
public class MainActivity extends Activity {
    private static final String HOST = BuildConfig.HOST;       // de app.properties
    private static final String BASE = BuildConfig.INICIO;      // de app.properties (termina en /)
    private static final int ARCHIVO = 7, PERMISOS = 8;
    private WebView web;
    private ValueCallback<Uri[]> alElegir;
    private PermissionRequest pendiente;                       // un pedido de micrófono o cámara que espera la respuesta del teléfono

    private static boolean esNuestra(Uri u) {
        if (u == null || !"https".equals(u.getScheme())) return false;
        String h = u.getHost();
        return h != null && (h.equals(HOST) || h.equals("www." + HOST));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        web.addJavascriptInterface(new Puente(), "BandoNativa");
        Actualizador.buscar(this, false);   // actualización: a lo sumo cada 6 h (PROTOCOLO-APK)
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (esNuestra(u)) return false;
                // Lo de afuera (WhatsApp, teléfono, otros sitios) se abre con la app del teléfono, no adentro.
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); }
                catch (ActivityNotFoundException e) { Toast.makeText(MainActivity.this, Textos.t(MainActivity.this, "No hay con qué abrir ese enlace", "No app can open that link"), Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    v.loadDataWithBaseURL(null, "<html><body style='font-family:sans-serif;text-align:center;padding:48px 24px'>"
                        + Textos.t(MainActivity.this, "<h2>Sin conexión</h2><p>No se pudo abrir BandoMaps. Revisá la señal.</p>", "<h2>No connection</h2><p>BandoMaps couldn't be opened. Check your signal.</p>")
                        + "<p><a href='" + BASE + "'>" + Textos.t(MainActivity.this, "Reintentar", "Try again") + "</a></p></body></html>", "text/html", "utf-8", null);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            // Un <input type="file"> no hace nada dentro de un WebView: se abre el selector del teléfono (galería, archivos, sonidos).
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (alElegir != null) alElegir.onReceiveValue(null);
                alElegir = cb;
                try { startActivityForResult(p.createIntent(), ARCHIVO); }
                catch (ActivityNotFoundException e) { alElegir = null; cb.onReceiveValue(null); return false; }
                return true;
            }

            // El micrófono (escucha del bandoneón, notas de voz) y la cámara: sólo para esta página, y sólo si la persona lo permite en el teléfono.
            @Override public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(new Runnable() { @Override public void run() { atender(r); } });
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest r) { if (pendiente == r) pendiente = null; }
        });
        if (b != null) web.restoreState(b);
        Entrada.abrir(this, web, BASE, b != null);   // con la sesión que registró Timón, si hay
    }

    /** Volver a tocar el ícono: la página sigue donde estaba, salvo que Timón tenga una sesión nueva. */
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); Entrada.abrir(this, web, BASE, true); }

    private void atender(PermissionRequest r) {
        if (!esNuestra(r.getOrigin())) { r.deny(); return; }
        List<String> faltan = new ArrayList<String>();
        for (String x : r.getResources()) {
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x) && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) faltan.add(Manifest.permission.RECORD_AUDIO);
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(x) && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) faltan.add(Manifest.permission.CAMERA);
        }
        if (faltan.isEmpty()) { r.grant(permitidos(r)); return; }
        if (pendiente != null) pendiente.deny();
        pendiente = r;
        requestPermissions(faltan.toArray(new String[0]), PERMISOS);
    }

    private String[] permitidos(PermissionRequest r) {
        List<String> ok = new ArrayList<String>();
        for (String x : r.getResources()) {
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x) || PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(x)) ok.add(x);
        }
        return ok.toArray(new String[0]);
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req != PERMISOS || pendiente == null) return;
        PermissionRequest r = pendiente; pendiente = null;
        boolean todo = res.length > 0;
        for (int v : res) if (v != PackageManager.PERMISSION_GRANTED) todo = false;
        if (todo) r.grant(permitidos(r)); else r.deny();
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == ARCHIVO && alElegir != null) {
            alElegir.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            alElegir = null;
        }
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    /** Lo que la página puede preguntarle a la app. Sólo se abre una dirección propia. */
    private class Puente {
        /** La página sabe que está dentro de la APK. */
        @JavascriptInterface public String version() { return "1.0"; }
        /** «alumno» o «docente» (profesor y administrador): qué APK es esta. */
        @JavascriptInterface public String tipo() { return BuildConfig.TIPO; }
        /** Número de compilación instalado (sube con cada APK nueva). */
        @JavascriptInterface public int compilacion() { return BuildConfig.VERSION_CODE; }
        /** La página avisa el idioma elegido («es» o «en»): los avisos propios de la APK lo siguen. */
        @JavascriptInterface public void idioma(String l) { Textos.guardar(MainActivity.this, l); }
        /** Botón «Buscar actualización» de la página: avisa si hay APK nueva o dice que ya está al día. */
        @JavascriptInterface public void buscarActualizacion() { Actualizador.buscar(MainActivity.this, true); }
    }
}
