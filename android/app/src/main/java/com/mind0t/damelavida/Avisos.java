package com.mind0t.damelavida;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lista de avisos que manda el tablero (index.html) y la alarma que la recorre.
 * Solo se programa UNA alarma a la vez (la del siguiente aviso); al sonar, muestra lo que toca
 * y programa la siguiente. Así no hay límite de alarmas y la lista sobrevive a reinicios.
 */
final class Avisos {
    private static final String PREFS = "avisos";
    private static final String K_LISTA = "lista";
    private static final String K_HASTA = "mostradosHasta";
    private static final String K_FUERTE = "fuerte";
    private static final long MARGEN = 30_000L;            // se muestra lo que cae en los próximos 30 s
    private static final long TARDE = 10 * 60_000L;        // lo que se pasó por más de 10 min ya no se muestra
    static final String ACCION = "com.mind0t.damelavida.AVISO";

    private Avisos() {}

    static final class Aviso {
        final long at; final String tipo, titulo, cuerpo;
        Aviso(long at, String tipo, String titulo, String cuerpo) { this.at = at; this.tipo = tipo; this.titulo = titulo; this.cuerpo = cuerpo; }
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Recibe {events:[{at,kind,title,body}], loud} y devuelve {count, next, exact}. */
    static synchronized String guardar(Context c, String json) {
        long ahora = System.currentTimeMillis();
        JSONArray limpia = new JSONArray();
        boolean fuerte = false;
        try {
            JSONObject o = new JSONObject(json);
            fuerte = o.optBoolean("loud", false);
            JSONArray ev = o.optJSONArray("events");
            List<Aviso> lista = new ArrayList<>();
            if (ev != null) for (int i = 0; i < ev.length() && lista.size() < 3000; i++) {
                JSONObject e = ev.optJSONObject(i);
                if (e == null) continue;
                long at = e.optLong("at", 0);
                if (at <= ahora) continue;
                lista.add(new Aviso(at, e.optString("kind", "aviso"), e.optString("title", ""), e.optString("body", "")));
            }
            Collections.sort(lista, (a, b) -> Long.compare(a.at, b.at));
            for (Aviso a : lista) limpia.put(aJson(a));
        } catch (Exception ignored) {
            // JSON inválido: se queda la lista vacía.
        }
        prefs(c).edit()
                .putString(K_LISTA, limpia.toString())
                .putBoolean(K_FUERTE, fuerte)
                .putLong(K_HASTA, ahora)
                .apply();
        long sig = programar(c);
        JSONObject r = new JSONObject();
        try {
            r.put("count", limpia.length());
            r.put("next", sig);
            r.put("exact", puedeExacta(c));
        } catch (Exception ignored) { }
        return r.toString();
    }

    /** Lo llama la alarma (y el arranque del cel): muestra lo que toca y programa lo siguiente. */
    static synchronized void sonar(Context c) {
        long ahora = System.currentTimeMillis();
        SharedPreferences p = prefs(c);
        long hasta = p.getLong(K_HASTA, 0);
        boolean fuerte = p.getBoolean(K_FUERTE, false);
        List<Aviso> lista = leer(c);
        long nuevoHasta = hasta;
        Aviso ultimoPomo = null;
        for (Aviso a : lista) {
            if (a.at <= hasta) continue;
            if (a.at > ahora + MARGEN) break;
            nuevoHasta = Math.max(nuevoHasta, a.at);
            if (a.at < ahora - TARDE) continue;
            if (Notifs.esPomodoro(a.tipo)) ultimoPomo = a;   // si se juntaron varios, solo el más reciente
            else Notifs.mostrar(c, a.tipo, a.titulo, a.cuerpo, a.at, fuerte);
        }
        if (ultimoPomo != null) Notifs.mostrar(c, ultimoPomo.tipo, ultimoPomo.titulo, ultimoPomo.cuerpo, ultimoPomo.at, fuerte);

        // Se tira lo viejo para que la lista no crezca.
        JSONArray resto = new JSONArray();
        for (Aviso a : lista) if (a.at > ahora - TARDE) resto.put(aJson(a));
        p.edit().putLong(K_HASTA, nuevoHasta).putString(K_LISTA, resto.toString()).apply();
        programar(c);
    }

    /** Programa la alarma del siguiente aviso pendiente. Devuelve su hora (0 si no hay). */
    static synchronized long programar(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return 0;
        PendingIntent pi = PendingIntent.getBroadcast(c, 0,
                new Intent(c, AlarmReceiver.class).setAction(ACCION),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);

        long hasta = prefs(c).getLong(K_HASTA, 0);
        Aviso sig = null;
        for (Aviso a : leer(c)) if (a.at > hasta) { sig = a; break; }
        if (sig == null) return 0;

        long at = Math.max(sig.at, System.currentTimeMillis() + 1000);
        try {
            if (puedeExacta(c)) {
                if (Notifs.esPomodoro(sig.tipo)) {
                    // Alarma tipo despertador: suena a la hora exacta aunque el cel esté en reposo profundo.
                    PendingIntent ver = PendingIntent.getActivity(c, 3,
                            new Intent(c, MainActivity.class).putExtra(MainActivity.EXTRA_VISTA, "pomo"),
                            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                    am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, ver), pi);
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                }
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
        return sig.at;
    }

    static boolean puedeExacta(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    private static List<Aviso> leer(Context c) {
        List<Aviso> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString(K_LISTA, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject e = a.getJSONObject(i);
                out.add(new Aviso(e.getLong("at"), e.optString("kind"), e.optString("title"), e.optString("body")));
            }
        } catch (Exception ignored) { }
        return out;
    }

    private static JSONObject aJson(Aviso a) {
        JSONObject o = new JSONObject();
        try {
            o.put("at", a.at);
            o.put("kind", a.tipo);
            o.put("title", a.titulo);
            o.put("body", a.cuerpo);
        } catch (Exception ignored) { }
        return o;
    }
}
