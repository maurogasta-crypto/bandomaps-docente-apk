package com.maurogasta.bandomaps;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

/** Lo que contesta Android al instalar la versión nueva: si pide la confirmación de la persona, se la muestra. */
public class InstalarReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        try {
            if (i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                @SuppressWarnings("deprecation") Intent confirmar = (Intent) i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirmar != null) c.startActivity(confirmar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        } catch (Throwable e) { /* un receptor nunca tira */ }
    }
}
