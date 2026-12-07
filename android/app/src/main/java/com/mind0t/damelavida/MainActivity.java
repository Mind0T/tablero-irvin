package com.mind0t.damelavida;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.InputType;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** El tablero (la misma página de Vercel) dentro de la app, con un puente para los avisos nativos. */
public class MainActivity extends Activity {
    static final String EXTRA_VISTA = "vista";
    private static final String PREFS = "app";
    private static final String K_URL = "url";
    private static final int REQ_ARCHIVO = 10;
    private static final int REQ_NOTIF = 11;

    private WebView web;
    private ValueCallback<Uri[]> archivoCb;
    private AlertDialog dialogoError;
    private volatile String host = "";
    private volatile String urlActual = "";
    private String vistaPendiente;
    private boolean cargada;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifs.canales(this);

        // Pantalla completa de borde a borde; el margen de la barra de estado y del teclado se pone a mano.
        getWindow().setDecorFitsSystemWindows(false);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF0A0A0A);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0A0A0A);
        raiz.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        raiz.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(raiz);

        configurarWeb();
        vistaPendiente = getIntent().getStringExtra(EXTRA_VISTA);

        String url = prefs().getString(K_URL, "");
        if (url.isEmpty()) pedirDireccion(true);
        else abrir(url);
        pedirPermisoNotificaciones();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void configurarWeb() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " DameLaVidaApp/" + version());
        CookieManager.getInstance().setAcceptCookie(true);
        web.addJavascriptInterface(new Puente(), "AndroidApp");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String esquema = u.getScheme() == null ? "" : u.getScheme();
                if ((esquema.equals("https") || esquema.equals("http")) && host.equalsIgnoreCase(u.getHost())) return false;
                abrirFuera(u);   // WhatsApp, Google Calendar, Drive, links de recursos…
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap icono) {
                urlActual = url;
            }

            @Override
            public void doUpdateVisitedHistory(WebView v, String url, boolean recarga) {
                urlActual = url;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                cargada = true;
                mostrarVistaPendiente();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) errorDeCarga(String.valueOf(e.getDescription()));
            }

            @Override
            public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse resp) {
                if (r.isForMainFrame() && resp.getStatusCode() >= 400) errorDeCarga("El servidor respondió " + resp.getStatusCode() + ".");
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (archivoCb != null) archivoCb.onReceiveValue(null);
                archivoCb = cb;
                try {
                    startActivityForResult(p.createIntent(), REQ_ARCHIVO);
                } catch (ActivityNotFoundException e) {
                    archivoCb = null;
                    return false;
                }
                return true;
            }
        });

        web.setDownloadListener((url, ua, disp, mime, largo) -> {
            if (url != null && url.startsWith("http")) abrirFuera(Uri.parse(url));
        });
    }

    private void abrir(String url) {
        Uri u = Uri.parse(url);
        host = u.getHost() == null ? "" : u.getHost();
        cargada = false;
        web.loadUrl(url);
    }

    private void abrirFuera(Uri u) {
        try {
            Intent i;
            if ("intent".equals(u.getScheme())) {
                i = Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.setComponent(null);
                i.setSelector(null);
            } else {
                i = new Intent(Intent.ACTION_VIEW, u);
            }
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "No hay una app para abrir ese enlace.", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- dirección del tablero ----------

    private void pedirDireccion(boolean primeraVez) {
        EditText campo = new EditText(this);
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        campo.setHint("https://tu-tablero.vercel.app");
        campo.setSingleLine(true);
        campo.setText(prefs().getString(K_URL, ""));
        FrameLayout caja = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        caja.setPadding(pad, pad / 2, pad, 0);
        caja.addView(campo);

        AlertDialog.Builder d = new AlertDialog.Builder(this)
                .setTitle("Dirección del tablero")
                .setMessage("La misma que abres en el navegador.")
                .setView(caja)
                .setCancelable(!primeraVez)
                .setPositiveButton("Abrir", null);
        if (!primeraVez) d.setNegativeButton("Cancelar", null);
        AlertDialog dlg = d.create();
        dlg.setOnShowListener(x -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String url = campo.getText().toString().trim();
            if (!url.isEmpty() && !url.matches("(?i)^https?://.*")) url = "https://" + url;
            Uri u = Uri.parse(url);
            if (u.getHost() == null || u.getHost().isEmpty() || !u.getHost().contains(".")) {
                campo.setError("Escribe una dirección como https://tu-tablero.vercel.app");
                return;
            }
            prefs().edit().putString(K_URL, url).apply();
            dlg.dismiss();
            abrir(url);
        }));
        dlg.show();
    }

    private void errorDeCarga(String motivo) {
        if (isFinishing() || (dialogoError != null && dialogoError.isShowing())) return;
        dialogoError = new AlertDialog.Builder(this)
                .setTitle("No se pudo abrir el tablero")
                .setMessage(motivo)
                .setPositiveButton("Reintentar", (d, w) -> web.reload())
                .setNeutralButton("Cambiar dirección", (d, w) -> pedirDireccion(false))
                .setNegativeButton("Ajustes", (d, w) -> ajustes())
                .show();
    }

    // ---------- ajustes del celular ----------

    private void ajustes() {
        String[] op = {
                "Probar aviso de enfoque 🍅",
                "Probar aviso de descanso ☕",
                "Notificaciones de la app",
                "Batería sin restricciones",
                "Alarmas y recordatorios",
                "Cambiar la dirección del tablero",
                "Recargar el tablero"
        };
        new AlertDialog.Builder(this)
                .setTitle("Ajustes del celular")
                .setItems(op, (d, w) -> {
                    switch (w) {
                        case 0: probar("focus"); break;
                        case 1: probar("break"); break;
                        case 2: abrirAjustesNotificaciones(); break;
                        case 3: bateria(); break;
                        case 4: alarmasExactas(); break;
                        case 5: pedirDireccion(false); break;
                        default: web.reload();
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void probar(String tipo) {
        if (!getSystemService(NotificationManager.class).areNotificationsEnabled()) {
            Toast.makeText(this, "Activa las notificaciones de la app.", Toast.LENGTH_LONG).show();
            abrirAjustesNotificaciones();
            return;
        }
        boolean fuerte = getSharedPreferences("avisos", MODE_PRIVATE).getBoolean("fuerte", false);
        if ("focus".equals(tipo))
            Notifs.mostrar(this, "focus", "🍅 Enfócate · Prueba", "Así suena el inicio de cada pomodoro.", System.currentTimeMillis(), fuerte);
        else
            Notifs.mostrar(this, "break", "☕ Descanso · 5 min", "Así suena el descanso.", System.currentTimeMillis(), fuerte);
    }

    private void abrirAjustesNotificaciones() {
        Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        try { startActivity(i); } catch (ActivityNotFoundException e) { detallesApp(); }
    }

    private void bateria() {
        PowerManager pm = getSystemService(PowerManager.class);
        if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
            Toast.makeText(this, "La batería ya está sin restricciones.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            detallesApp();
        }
    }

    private void alarmasExactas() {
        AlarmManager am = getSystemService(AlarmManager.class);
        if (am != null && am.canScheduleExactAlarms()) {
            Toast.makeText(this, "Las alarmas exactas ya están permitidas.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            detallesApp();
        }
    }

    private void detallesApp() {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException ignored) { }
    }

    private void pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] permisos, int[] res) {
        super.onRequestPermissionsResult(req, permisos, res);
        if (req == REQ_NOTIF) avisarAlTablero();
    }

    // ---------- ciclo de vida ----------

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        vistaPendiente = i.getStringExtra(EXTRA_VISTA);
        if (cargada) mostrarVistaPendiente();
    }

    private void mostrarVistaPendiente() {
        if (vistaPendiente == null) return;
        String v = vistaPendiente.replaceAll("[^a-z]", "");
        vistaPendiente = null;
        web.evaluateJavascript("(function(){var b=document.querySelector('#viewSwitch [data-view=\"" + v + "\"]');if(b)b.click();})()", null);
    }

    private void avisarAlTablero() {
        if (cargada) web.evaluateJavascript("window.__appResume&&window.__appResume()", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        avisarAlTablero();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else moveTaskToBack(true);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent datos) {
        super.onActivityResult(req, res, datos);
        if (req == REQ_ARCHIVO && archivoCb != null) {
            archivoCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, datos));
            archivoCb = null;
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1";
        }
    }

    // ---------- puente con la página: window.AndroidApp ----------

    private final class Puente {
        /** Solo la página del tablero puede usar el puente. */
        private boolean permitido() {
            try {
                return !host.isEmpty() && host.equalsIgnoreCase(Uri.parse(urlActual).getHost());
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String version() {
            return MainActivity.this.version();
        }

        @JavascriptInterface
        public String setSchedule(String json) {
            if (!permitido()) return "null";
            return Avisos.guardar(getApplicationContext(), json);
        }

        @JavascriptInterface
        public boolean notificationsEnabled() {
            NotificationManager nm = getSystemService(NotificationManager.class);
            return nm != null && nm.areNotificationsEnabled();
        }

        @JavascriptInterface
        public void test(String tipo) {
            if (permitido()) runOnUiThread(() -> probar("break".equals(tipo) ? "break" : "focus"));
        }

        @JavascriptInterface
        public void openSettings() {
            if (permitido()) runOnUiThread(MainActivity.this::ajustes);
        }

        /** Guarda un archivo de texto (el .ics de una asignación) en Descargas y lo abre. */
        @JavascriptInterface
        public boolean saveFile(String nombre, String mime, String texto) {
            if (!permitido()) return false;
            try {
                String limpio = nombre == null ? "archivo" : nombre.replaceAll("[^A-Za-z0-9._-]", "_");
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, limpio);
                cv.put(MediaStore.Downloads.MIME_TYPE, mime);
                ContentResolver cr = getContentResolver();
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) return false;
                try (OutputStream os = cr.openOutputStream(uri)) {
                    if (os == null) return false;
                    os.write(texto.getBytes(StandardCharsets.UTF_8));
                }
                Intent ver = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                runOnUiThread(() -> {
                    try { startActivity(ver); } catch (ActivityNotFoundException ignored) { }
                });
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
