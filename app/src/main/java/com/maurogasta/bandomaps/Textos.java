package com.maurogasta.bandomaps;

import android.content.Context;

/**
 * Los pocos textos que muestra la APK y no la página (versión nueva, sin conexión), en castellano y en inglés.
 * El idioma es el que la persona eligió en la página: ella lo avisa con BandoNativa.idioma("en"); hasta entonces, castellano.
 */
final class Textos {
    private Textos() {}

    static void guardar(Context c, String idioma) {
        c.getSharedPreferences("idioma", Context.MODE_PRIVATE).edit().putString("elegido", "en".equals(idioma) ? "en" : "es").apply();
    }

    static String t(Context c, String es, String en) {
        return "en".equals(c.getSharedPreferences("idioma", Context.MODE_PRIVATE).getString("elegido", "es")) ? en : es;
    }
}
