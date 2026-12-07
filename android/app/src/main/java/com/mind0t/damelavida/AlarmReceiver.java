package com.mind0t.damelavida;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** La alarma del siguiente aviso. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (Avisos.ACCION.equals(i.getAction())) Avisos.sonar(c);
    }
}
