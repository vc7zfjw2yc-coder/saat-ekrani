package com.alikiyak.saatekrani;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {

    // Mamak / Ankara
    private static final double LAT = 39.93, LON = 32.92;
    private static final String[] AYLAR = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"};
    private static final String[] GUNLER = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};

    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView saat, saniye, tarih, disDeger, disAlt, icDeger, icAlt;
    private TakvimView takvim;
    private LinearLayout kok;
    private SharedPreferences ayar;
    private long sonHava = 0;
    private int kaydir = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        float d = getResources().getDisplayMetrics().density;

        kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.HORIZONTAL);
        kok.setBackgroundColor(Color.BLACK);
        int p = (int) (16 * d);
        kok.setPadding(p, p, p, p);

        // SOL: saat + tarih + sıcaklıklar
        LinearLayout sol = new LinearLayout(this);
        sol.setOrientation(LinearLayout.VERTICAL);
        sol.setGravity(Gravity.CENTER);
        kok.addView(sol, new LinearLayout.LayoutParams(0, -1, 1.15f));

        LinearLayout saatSatir = new LinearLayout(this);
        saatSatir.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        saat = yazi(110, Color.WHITE, true);
        saniye = yazi(34, 0xFF8A8A8A, false);
        saniye.setPadding((int) (6 * d), 0, 0, (int) (18 * d));
        saatSatir.addView(saat);
        saatSatir.addView(saniye);
        sol.addView(saatSatir);

        tarih = yazi(24, 0xFFCFCFCF, false);
        sol.addView(tarih);

        LinearLayout sicak = new LinearLayout(this);
        sicak.setPadding(0, (int) (22 * d), 0, 0);
        LinearLayout dis = kutu("DIŞARI");
        disDeger = yazi(52, 0xFF6FC3FF, true);
        disAlt = yazi(15, 0xFF9A9A9A, false);
        dis.addView(disDeger);
        dis.addView(disAlt);
        LinearLayout ic = kutu("İÇERİ");
        icDeger = yazi(52, 0xFFFFB86B, true);
        icAlt = yazi(15, 0xFF9A9A9A, false);
        ic.addView(icDeger);
        ic.addView(icAlt);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, -2, 1f);
        kp.setMargins((int) (6 * d), 0, (int) (6 * d), 0);
        sicak.addView(dis, kp);
        sicak.addView(ic, new LinearLayout.LayoutParams(kp));
        sol.addView(sicak, new LinearLayout.LayoutParams(-1, -2));
        ic.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { icAyarla(); }
        });
        dis.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { sonHava = 0; havaGetir(); }
        });

        TextView imza = yazi(11, 0xFF555555, false);
        imza.setText("Design: Ali Kıyak");
        imza.setPadding(0, (int) (14 * d), 0, 0);
        sol.addView(imza);

        // SAĞ: takvim
        takvim = new TakvimView(this);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -1, 1f);
        tp.setMargins((int) (14 * d), 0, 0, 0);
        kok.addView(takvim, tp);

        setContentView(kok);
        tamEkran();
        h.post(tik);
    }

    private TextView yazi(float sp, int renk, boolean kalin) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(renk);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(kalin ? "sans-serif-light" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private LinearLayout kutu(String baslik) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        float d = getResources().getDisplayMetrics().density;
        l.setPadding(0, (int) (10 * d), 0, (int) (10 * d));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0xFF111111);
        g.setCornerRadius(16 * d);
        l.setBackgroundDrawable(g);
        TextView t = yazi(13, 0xFF777777, false);
        t.setText(baslik);
        t.setLetterSpacing(0.15f);
        l.addView(t);
        return l;
    }

    private void tamEkran() {
        int f = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        if (Build.VERSION.SDK_INT >= 19) f |= View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        getWindow().getDecorView().setSystemUiVisibility(f);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) tamEkran();
    }

    private final Runnable tik = new Runnable() {
        public void run() {
            Calendar c = Calendar.getInstance();
            saat.setText(String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
            saniye.setText(String.format(Locale.US, "%02d", c.get(Calendar.SECOND)));
            tarih.setText(c.get(Calendar.DAY_OF_MONTH) + " " + AYLAR[c.get(Calendar.MONTH)] + " "
                    + c.get(Calendar.YEAR) + ", " + GUNLER[c.get(Calendar.DAY_OF_WEEK) - 1]);
            if (c.get(Calendar.SECOND) == 0) {
                takvim.invalidate();
                // AMOLED ekranda iz kalmasın diye her dakika birkaç piksel kaydır
                kaydir = (kaydir + 1) % 4;
                float d = getResources().getDisplayMetrics().density;
                int dx = (int) (((kaydir == 1) ? 3 : (kaydir == 3) ? -3 : 0) * d);
                int dy = (int) (((kaydir == 2) ? 3 : (kaydir == 0) ? -3 : 0) * d);
                kok.setTranslationX(dx);
                kok.setTranslationY(dy);
            }
            if (c.get(Calendar.SECOND) % 30 == 0 || icDeger.getText().length() == 0) icGuncelle();
            if (System.currentTimeMillis() - sonHava > 15 * 60 * 1000) havaGetir();
            h.postDelayed(this, 1000 - (System.currentTimeMillis() % 1000));
        }
    };

    // ---- İÇ SICAKLIK: telefonun pil sensörü + masa saatine göre düzeltme ----
    private float pilSicakligi() {
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return Float.NaN;
        return i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1000) / 10f;
    }

    private void icGuncelle() {
        float pil = pilSicakligi();
        if (Float.isNaN(pil) || pil < -50) { icDeger.setText("--°"); return; }
        float duz = ayar.getFloat("duzeltme", 0f);
        icDeger.setText(String.format(Locale.US, "%.1f°", pil + duz));
        icAlt.setText(ayar.contains("duzeltme") ? "ayarlı • dokun: düzelt" : "dokun: masa saatine göre ayarla");
    }

    private void icAyarla() {
        final float pil = pilSicakligi();
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        e.setHint("örn. 22.5");
        new AlertDialog.Builder(this)
                .setTitle("İç sıcaklığı ayarla")
                .setMessage("Masa saatinde şu an kaç derece görünüyor?")
                .setView(e)
                .setPositiveButton("Kaydet", (dl, w) -> {
                    try {
                        float gercek = Float.parseFloat(e.getText().toString().replace(',', '.'));
                        ayar.edit().putFloat("duzeltme", gercek - pil).apply();
                    } catch (Exception ignored) { }
                    icGuncelle();
                })
                .setNeutralButton("Sıfırla", (dl, w) -> { ayar.edit().remove("duzeltme").apply(); icGuncelle(); })
                .setNegativeButton("Vazgeç", null)
                .setOnDismissListener(dl -> tamEkran())
                .show();
    }

    // ---- DIŞ SICAKLIK: Open-Meteo (anahtarsız, ücretsiz) ----
    private void havaGetir() {
        sonHava = System.currentTimeMillis();
        new Thread(() -> {
            String q = "://api.open-meteo.com/v1/forecast?latitude=" + LAT + "&longitude=" + LON
                    + "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min"
                    + "&timezone=Europe%2FIstanbul&forecast_days=1";
            String json = indir("https" + q);
            if (json == null) json = indir("http" + q); // eski Android'de sertifika sorunu olursa
            final String js = json;
            h.post(() -> {
                if (js == null) {
                    disAlt.setText("bağlantı yok • dokun: yenile");
                    sonHava = System.currentTimeMillis() - 13 * 60 * 1000; // 2 dk sonra tekrar dene
                    return;
                }
                try {
                    JSONObject o = new JSONObject(js);
                    JSONObject cur = o.getJSONObject("current");
                    JSONObject dly = o.getJSONObject("daily");
                    double t = cur.getDouble("temperature_2m");
                    int kod = cur.getInt("weather_code");
                    double mx = dly.getJSONArray("temperature_2m_max").getDouble(0);
                    double mn = dly.getJSONArray("temperature_2m_min").getDouble(0);
                    disDeger.setText(Math.round(t) + "°");
                    disAlt.setText(durum(kod) + "  ↑" + Math.round(mx) + "° ↓" + Math.round(mn) + "°");
                } catch (Exception ex) {
                    disAlt.setText("veri okunamadı");
                }
            });
        }).start();
    }

    private String indir(String adres) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(adres).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String s;
            while ((s = r.readLine()) != null) sb.append(s);
            r.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String durum(int k) {
        if (k == 0) return "Açık";
        if (k <= 2) return "Parçalı bulutlu";
        if (k == 3) return "Kapalı";
        if (k == 45 || k == 48) return "Sisli";
        if (k >= 51 && k <= 57) return "Çisenti";
        if (k >= 61 && k <= 67) return "Yağmurlu";
        if (k >= 71 && k <= 77) return "Karlı";
        if (k >= 80 && k <= 82) return "Sağanak";
        if (k == 85 || k == 86) return "Kar sağanağı";
        if (k >= 95) return "Gök gürültülü";
        return "";
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---- TAKVİM ----
    static class TakvimView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private static final String[] KISA = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};

        TakvimView(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), hh = getHeight();
            Calendar c = Calendar.getInstance();
            int bugun = c.get(Calendar.DAY_OF_MONTH);
            int ay = c.get(Calendar.MONTH), yil = c.get(Calendar.YEAR);
            Calendar ilk = Calendar.getInstance();
            ilk.set(yil, ay, 1);
            int bas = (ilk.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Pazartesi = 0
            int gunSay = ilk.getActualMaximum(Calendar.DAY_OF_MONTH);
            int satir = (bas + gunSay + 6) / 7;

            float baslikH = hh * 0.14f, gunH = hh * 0.09f;
            float hucW = w / 7f, hucH = (hh - baslikH - gunH) / satir;

            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Color.WHITE);
            p.setTextSize(baslikH * 0.5f);
            p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            cv.drawText(AYLAR[ay] + " " + yil, w / 2, baslikH * 0.65f, p);

            p.setTextSize(gunH * 0.5f);
            p.setTypeface(Typeface.DEFAULT);
            for (int i = 0; i < 7; i++) {
                p.setColor(i >= 5 ? 0xFFFF7A7A : 0xFF888888);
                cv.drawText(KISA[i], hucW * i + hucW / 2, baslikH + gunH * 0.65f, p);
            }

            float yazB = Math.min(hucH, hucW) * 0.42f;
            p.setTextSize(yazB);
            for (int g = 1; g <= gunSay; g++) {
                int idx = bas + g - 1, sut = idx % 7, sat = idx / 7;
                float cx = hucW * sut + hucW / 2;
                float cy = baslikH + gunH + hucH * sat + hucH / 2;
                if (g == bugun) {
                    p.setColor(0xFFFF9F0A);
                    cv.drawCircle(cx, cy, Math.min(hucH, hucW) * 0.40f, p);
                    p.setColor(Color.BLACK);
                    p.setFakeBoldText(true);
                } else {
                    p.setColor(sut >= 5 ? 0xFFFF7A7A : 0xFFE0E0E0);
                    p.setFakeBoldText(false);
                }
                cv.drawText(String.valueOf(g), cx, cy + yazB * 0.35f, p);
            }
            p.setFakeBoldText(false);
        }
    }
}
