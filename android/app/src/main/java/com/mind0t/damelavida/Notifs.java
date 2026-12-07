package com.mind0t.damelavida;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.provider.Settings;

/** Canales y notificaciones. Importancia alta = aparece como ventana emergente arriba de la pantalla. */
final class Notifs {
    static final String CH_ENFOQUE = "pomo_enfoque";
    static final String CH_DESCANSO = "pomo_descanso";
    static final String CH_ENFOQUE_FUERTE = "pomo_enfoque_fuerte";
    static final String CH_DESCANSO_FUERTE = "pomo_descanso_fuerte";
    static final String CH_AVISOS = "avisos";

    /** El Pomodoro usa siempre el mismo id: el aviso nuevo reemplaza al anterior. */
    static final int ID_POMODORO = 1;

    private Notifs() {}

    static void canales(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        canal(c, nm, CH_ENFOQUE, "Pomodoro · a enfocarse", R.raw.enfoque, false);
        canal(c, nm, CH_DESCANSO, "Pomodoro · descanso", R.raw.descanso, false);
        canal(c, nm, CH_ENFOQUE_FUERTE, "Pomodoro · a enfocarse (suena en silencio)", R.raw.enfoque, true);
        canal(c, nm, CH_DESCANSO_FUERTE, "Pomodoro · descanso (suena en silencio)", R.raw.descanso, true);

        NotificationChannel av = new NotificationChannel(CH_AVISOS, "Clases, rutina y citas", NotificationManager.IMPORTANCE_HIGH);
        av.setDescription("Avisos antes de clases, actividades fijas y tareas con hora.");
        av.setSound(Settings.System.DEFAULT_NOTIFICATION_URI, new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        av.enableVibration(true);
        nm.createNotificationChannel(av);
    }

    /** fuerte = usa el volumen de alarma, así suena aunque el cel esté en silencio o vibración. */
    private static void canal(Context c, NotificationManager nm, String id, String nombre, int sonido, boolean fuerte) {
        NotificationChannel ch = new NotificationChannel(id, nombre, NotificationManager.IMPORTANCE_HIGH);
        Uri uri = Uri.parse("android.resource://" + c.getPackageName() + "/" + sonido);
        ch.setSound(uri, new AudioAttributes.Builder()
                .setUsage(fuerte ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 250, 150, 250});
        nm.createNotificationChannel(ch);
    }

    static boolean esPomodoro(String tipo) {
        return "focus".equals(tipo) || "break".equals(tipo) || "end".equals(tipo);
    }

    static void mostrar(Context c, String tipo, String titulo, String cuerpo, long cuando, boolean fuerte) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || !nm.areNotificationsEnabled()) return;
        canales(c);
        boolean pomo = esPomodoro(tipo);
        String canal;
        if ("focus".equals(tipo)) canal = fuerte ? CH_ENFOQUE_FUERTE : CH_ENFOQUE;
        else if (pomo) canal = fuerte ? CH_DESCANSO_FUERTE : CH_DESCANSO;
        else canal = CH_AVISOS;

        Intent abrir = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (pomo) abrir.putExtra(MainActivity.EXTRA_VISTA, "pomo");
        PendingIntent pi = PendingIntent.getActivity(c, pomo ? 1 : 2, abrir,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        String primera = cuerpo == null ? "" : cuerpo.split("\n", 2)[0];
        Notification.Builder b = new Notification.Builder(c, canal)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor("focus".equals(tipo) ? 0xFF4ADE80 : pomo ? 0xFFF59E0B : 0xFF60A5FA)
                .setContentTitle(titulo)
                .setContentText(primera)
                .setStyle(new Notification.BigTextStyle().bigText(cuerpo == null ? "" : cuerpo))
                .setWhen(cuando > 0 ? cuando : System.currentTimeMillis())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setCategory(pomo ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PRIVATE);
        if (pomo) b.setTimeoutAfter(35L * 60 * 1000);

        int id = pomo ? ID_POMODORO : (int) ((cuando / 60000L) % 1_000_000_000L) + 10;
        try {
            nm.notify(id, b.build());
        } catch (SecurityException ignored) {
            // Sin permiso de notificaciones: no hay nada que mostrar.
        }
    }
}
