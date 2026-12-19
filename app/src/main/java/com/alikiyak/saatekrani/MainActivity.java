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
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {

    // Mamak / Ankara
    private static final double LAT = 39.93, LON = 32.92;
    static final String[] AYLAR = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"};
    private static final String[] GUNLER = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};

    // Gece modu: 0 kapalı, 1 otomatik (saat aralığı), 2 hep açık
    private static final int GECE_KAPALI = 0, GECE_OTO = 1, GECE_HEP = 2;

    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView saat, saniye, tarih, disDeger, disAlt, icDeger, icAlt, imza, ayarDugme;
    private TextView disBaslik, icBaslik, pilYazi;
    private boolean geceRenk = false;
    private LinearLayout disKutu, icKutu;
    private TakvimView takvim;
    private LinearLayout kok;
    private SharedPreferences ayar;
    private long sonHava = 0;
    private int kaydir = 0;

    private SensorManager sm;
    private Sensor isikSensoru;
    private float lux = -1, hedefParlaklik = 0.7f, simdikiParlaklik = -1;
    private int gunDogumu = 7 * 60, gunBatimi = 17 * 60; // dakika
    private Boolean geceAktif = null;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        ayar = getSharedPreferences("ayar", MODE_PRIVATE);
        gunDogumu = ayar.getInt("gunDogumu", gunDogumu);
        gunBatimi = ayar.getInt("gunBatimi", gunBatimi);
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sm != null) isikSensoru = sm.getDefaultSensor(Sensor.TYPE_LIGHT);

        float d = dp(1);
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
        saat = yazi(110, true);
        saniye = yazi(34, false);
        saniye.setPadding((int) (6 * d), 0, 0, (int) (18 * d));
        saatSatir.addView(saat);
        saatSatir.addView(saniye);
        sol.addView(saatSatir);

        tarih = yazi(24, false);
        sol.addView(tarih);

        LinearLayout sicak = new LinearLayout(this);
        sicak.setPadding(0, (int) (22 * d), 0, 0);
        disKutu = kutu();
        disBaslik = yazi(13, false);
        disBaslik.setText("DIŞARI");
        disDeger = yazi(52, true);
        disAlt = yazi(15, false);
        disKutu.addView(disBaslik);
        disKutu.addView(disDeger);
        disKutu.addView(disAlt);
        icKutu = kutu();
        icBaslik = yazi(13, false);
        icBaslik.setText("İÇERİ");
        icDeger = yazi(52, true);
        icAlt = yazi(15, false);
        icKutu.addView(icBaslik);
        icKutu.addView(icDeger);
        icKutu.addView(icAlt);
        disBaslik.setLetterSpacing(0.15f);
        icBaslik.setLetterSpacing(0.15f);
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, -2, 1f);
        kp.setMargins((int) (6 * d), 0, (int) (6 * d), 0);
        sicak.addView(disKutu, kp);
        sicak.addView(icKutu, new LinearLayout.LayoutParams(kp));
        sol.addView(sicak, new LinearLayout.LayoutParams(-1, -2));
        icKutu.setOnClickListener(v -> icAyarla());
        disKutu.setOnClickListener(v -> { sonHava = 0; havaGetir(); });

        LinearLayout alt = new LinearLayout(this);
        alt.setGravity(Gravity.CENTER_VERTICAL);
        alt.setPadding(0, (int) (12 * d), 0, 0);
        imza = yazi(11, false);
        imza.setText("Design: Ali Kıyak");
        ayarDugme = yazi(14, false);
        ayarDugme.setText("⚙ Ayarlar");
        ayarDugme.setPadding((int) (24 * d), (int) (6 * d), (int) (6 * d), (int) (6 * d));
        ayarDugme.setOnClickListener(v -> ayarlariAc());
        pilYazi = yazi(14, false);
        pilYazi.setPadding(0, 0, (int) (24 * d), 0);
        alt.addView(pilYazi);
        alt.addView(imza);
        alt.addView(ayarDugme);
        sol.addView(alt);

        // SAĞ: takvim
        takvim = new TakvimView(this);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -1, 1f);
        tp.setMargins((int) (14 * d), 0, 0, 0);
        kok.addView(takvim, tp);
        takvim.setOnLongClickListener(v -> { ayarlariAc(); return true; });

        setContentView(kok);
        tamEkran();
        geceKontrol(true);
        h.post(tik);
    }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    private TextView yazi(float sp, boolean ince) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create(ince ? "sans-serif-light" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    private LinearLayout kutu() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, (int) dp(10), 0, (int) dp(10));
        return l;
    }

    private void kutuArka(LinearLayout l, int renk) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(renk);
        g.setCornerRadius(dp(16));
        l.setBackgroundDrawable(g);
    }

    // ---- RENKLER (gündüz / gece modu) ----
    private void renkleriUygula(boolean gece) {
        geceRenk = gece;
        if (!gece) {
            saat.setTextColor(Color.WHITE);
            saniye.setTextColor(0xFF8A8A8A);
            tarih.setTextColor(0xFFCFCFCF);
            disDeger.setTextColor(0xFF6FC3FF);
            icDeger.setTextColor(0xFFFFB86B);
            int gri = 0xFF9A9A9A;
            disAlt.setTextColor(gri);
            icAlt.setTextColor(gri);
            disBaslik.setTextColor(0xFF777777);
            icBaslik.setTextColor(0xFF777777);
            imza.setTextColor(0xFF555555);
            ayarDugme.setTextColor(0xFF777777);
            kutuArka(disKutu, 0xFF111111);
            kutuArka(icKutu, 0xFF111111);
        } else {
            // Gece: göz yormayan koyu kırmızı tonlar
            int ana = 0xFFB3362B, orta = 0xFF7A241D, sonuk = 0xFF4A1612;
            saat.setTextColor(ana);
            saniye.setTextColor(orta);
            tarih.setTextColor(orta);
            disDeger.setTextColor(ana);
            icDeger.setTextColor(ana);
            disAlt.setTextColor(sonuk);
            icAlt.setTextColor(sonuk);
            disBaslik.setTextColor(sonuk);
            icBaslik.setTextColor(sonuk);
            imza.setTextColor(0xFF2E0E0B);
            ayarDugme.setTextColor(sonuk);
            kutuArka(disKutu, 0xFF0A0303);
            kutuArka(icKutu, 0xFF0A0303);
        }
        takvim.gece = gece;
        takvim.invalidate();
        pilGuncelle();
    }

    // ---- PİL: yüzde + şarj oluyor işareti ----
    private void pilGuncelle() {
        if (pilYazi == null) return;
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) { pilYazi.setText(""); return; }
        int seviye = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int olcek = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int durum = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (seviye < 0 || olcek <= 0) { pilYazi.setText(""); return; }
        int yuzde = Math.round(seviye * 100f / olcek);
        boolean sarj = durum == BatteryManager.BATTERY_STATUS_CHARGING;
        boolean dolu = durum == BatteryManager.BATTERY_STATUS_FULL;
        pilYazi.setText("🔋 %" + yuzde + (sarj ? " ⚡" : dolu ? " ✓" : ""));
        int renk;
        if (geceRenk) renk = yuzde <= 20 && !sarj ? 0xFFB3362B : 0xFF4A1612;
        else if (yuzde <= 20 && !sarj) renk = 0xFFFF453A;      // düşük pil: kırmızı
        else if (sarj || dolu) renk = 0xFF30D158;               // şarjda: yeşil
        else renk = 0xFF9A9A9A;
        pilYazi.setTextColor(renk);
    }

    private boolean geceSaatiMi() {
        int mod = ayar.getInt("geceModu", GECE_OTO);
        if (mod == GECE_KAPALI) return false;
        if (mod == GECE_HEP) return true;
        int bas = ayar.getInt("geceBas", 23), bit = ayar.getInt("geceBit", 7);
        int s = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (bas == bit) return false;
        return bas < bit ? (s >= bas && s < bit) : (s >= bas || s < bit);
    }

    private void geceKontrol(boolean zorla) {
        boolean g = geceSaatiMi();
        if (zorla || geceAktif == null || geceAktif != g) {
            geceAktif = g;
            renkleriUygula(g);
            parlaklikHesapla();
        }
    }

    // ---- PARLAKLIK ----
    private void parlaklikHesapla() {
        float b;
        if (Boolean.TRUE.equals(geceAktif)) {
            b = ayar.getInt("geceParlaklik", 3) / 100f;
        } else if (ayar.getBoolean("otoParlaklik", true)) {
            if (isikSensoru != null && lux >= 0) {
                // ışık sensörü: karanlık oda ~0 lux, aydınlık oda ~300, güneş 10000+
                b = (float) (Math.log10(lux + 1) / 3.3);
            } else {
                // sensör yoksa: gün doğumu / batımına göre
                Calendar c = Calendar.getInstance();
                int dk = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
                if (dk >= gunDogumu + 60 && dk <= gunBatimi - 60) b = 0.85f;
                else if (dk >= gunDogumu && dk <= gunBatimi + 60) b = 0.5f;
                else b = 0.2f;
            }
            b = Math.max(0.05f, Math.min(1f, b));
        } else {
            b = ayar.getInt("elleParlaklik", 70) / 100f;
        }
        hedefParlaklik = Math.max(0.01f, Math.min(1f, b));
        if (simdikiParlaklik < 0) parlaklikYaz(hedefParlaklik);
    }

    private void parlaklikYaz(float v) {
        simdikiParlaklik = v;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = v;
        getWindow().setAttributes(lp);
    }

    // parlaklık ani zıplamasın, yavaşça hedefe gelsin
    private void parlaklikYumusat() {
        if (simdikiParlaklik < 0) { parlaklikYaz(hedefParlaklik); return; }
        float fark = hedefParlaklik - simdikiParlaklik;
        if (Math.abs(fark) < 0.01f) {
            if (fark != 0) parlaklikYaz(hedefParlaklik);
            return;
        }
        parlaklikYaz(simdikiParlaklik + fark * 0.25f);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        lux = e.values[0];
        parlaklikHesapla();
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) { }

    @Override
    protected void onResume() {
        super.onResume();
        if (isikSensoru != null) sm.registerListener(this, isikSensoru, SensorManager.SENSOR_DELAY_NORMAL);
        geceKontrol(true);
    }

    @Override
    protected void onPause() {
        if (isikSensoru != null) sm.unregisterListener(this);
        super.onPause();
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
                geceKontrol(false);
                parlaklikHesapla();
                // AMOLED ekranda iz kalmasın diye her dakika birkaç piksel kaydır
                kaydir = (kaydir + 1) % 4;
                kok.setTranslationX(dp(kaydir == 1 ? 3 : kaydir == 3 ? -3 : 0));
                kok.setTranslationY(dp(kaydir == 2 ? 3 : kaydir == 0 ? -3 : 0));
            }
            parlaklikYumusat();
            if (c.get(Calendar.SECOND) % 30 == 0 || icDeger.getText().length() == 0) { icGuncelle(); pilGuncelle(); }
            if (System.currentTimeMillis() - sonHava > 15 * 60 * 1000) havaGetir();
            h.postDelayed(this, 1000 - (System.currentTimeMillis() % 1000));
        }
    };

    // ---- AYARLAR ----
    private void ayarlariAc() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = (int) dp(20);
        l.setPadding(p, (int) dp(8), p, 0);

        l.addView(baslik("Parlaklık"));
        final CheckBox oto = new CheckBox(this);
        oto.setText("Otomatik parlaklık");
        oto.setChecked(ayar.getBoolean("otoParlaklik", true));
        l.addView(oto);
        TextView bilgi = new TextView(this);
        bilgi.setTextSize(12);
        bilgi.setText(isikSensoru != null
                ? "Telefonun ışık sensörüne göre ayarlanır."
                : "Bu telefonda ışık sensörü yok; gün doğumu ve batımına göre ayarlanır.");
        l.addView(bilgi);
        final TextView elleYazi = new TextView(this);
        l.addView(elleYazi);
        final SeekBar elle = new SeekBar(this);
        elle.setMax(95);
        elle.setProgress(ayar.getInt("elleParlaklik", 70) - 5);
        l.addView(elle);
        Runnable elleGuncelle = () -> {
            elleYazi.setText("Elle parlaklık: %" + (elle.getProgress() + 5));
            elle.setEnabled(!oto.isChecked());
            elleYazi.setAlpha(oto.isChecked() ? 0.4f : 1f);
        };
        elleGuncelle.run();
        oto.setOnCheckedChangeListener((v, c) -> elleGuncelle.run());
        elle.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean u) { elleGuncelle.run(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });

        l.addView(baslik("Gece modu"));
        final RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.HORIZONTAL);
        String[] secenek = {"Kapalı", "Saatlere göre", "Hep açık"};
        for (int i = 0; i < 3; i++) {
            RadioButton r = new RadioButton(this);
            r.setText(secenek[i]);
            r.setId(100 + i);
            rg.addView(r);
        }
        rg.check(100 + ayar.getInt("geceModu", GECE_OTO));
        l.addView(rg);

        LinearLayout saatler = new LinearLayout(this);
        saatler.setGravity(Gravity.CENTER_VERTICAL);
        final NumberPicker bas = saatSecici(ayar.getInt("geceBas", 23));
        final NumberPicker bit = saatSecici(ayar.getInt("geceBit", 7));
        TextView t1 = new TextView(this); t1.setText("Başlangıç ");
        TextView t2 = new TextView(this); t2.setText("   Bitiş ");
        saatler.addView(t1); saatler.addView(bas); saatler.addView(t2); saatler.addView(bit);
        l.addView(saatler);

        final TextView geceYazi = new TextView(this);
        l.addView(geceYazi);
        final SeekBar geceP = new SeekBar(this);
        geceP.setMax(29);
        geceP.setProgress(ayar.getInt("geceParlaklik", 3) - 1);
        l.addView(geceP);
        Runnable geceGuncelle = () -> {
            geceYazi.setText("Gece parlaklığı: %" + (geceP.getProgress() + 1));
            boolean saatAktif = rg.getCheckedRadioButtonId() == 101;
            bas.setEnabled(saatAktif);
            bit.setEnabled(saatAktif);
        };
        geceGuncelle.run();
        rg.setOnCheckedChangeListener((g, id) -> geceGuncelle.run());
        geceP.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean u) { geceGuncelle.run(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });

        l.addView(baslik("Takvim"));
        final CheckBox resmi = new CheckBox(this);
        resmi.setText("Resmi tatilleri göster");
        resmi.setChecked(ayar.getBoolean("resmi", true));
        final CheckBox dini = new CheckBox(this);
        dini.setText("Dini bayramları göster");
        dini.setChecked(ayar.getBoolean("dini", true));
        l.addView(resmi);
        l.addView(dini);

        ScrollView sv = new ScrollView(this);
        sv.addView(l);

        new AlertDialog.Builder(this)
                .setTitle("Ayarlar")
                .setView(sv)
                .setPositiveButton("Kaydet", (dl, w) -> {
                    ayar.edit()
                            .putBoolean("otoParlaklik", oto.isChecked())
                            .putInt("elleParlaklik", elle.getProgress() + 5)
                            .putInt("geceModu", rg.getCheckedRadioButtonId() - 100)
                            .putInt("geceBas", bas.getValue())
                            .putInt("geceBit", bit.getValue())
                            .putInt("geceParlaklik", geceP.getProgress() + 1)
                            .putBoolean("resmi", resmi.isChecked())
                            .putBoolean("dini", dini.isChecked())
                            .apply();
                    takvim.resmi = resmi.isChecked();
                    takvim.dini = dini.isChecked();
                    geceKontrol(true);
                })
                .setNegativeButton("Vazgeç", null)
                .setOnDismissListener(dl -> tamEkran())
                .show();
    }

    private TextView baslik(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(16);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, (int) dp(14), 0, (int) dp(4));
        return t;
    }

    private NumberPicker saatSecici(int deger) {
        NumberPicker n = new NumberPicker(this);
        n.setMinValue(0);
        n.setMaxValue(23);
        String[] s = new String[24];
        for (int i = 0; i < 24; i++) s[i] = String.format(Locale.US, "%02d:00", i);
        n.setDisplayedValues(s);
        n.setValue(deger);
        n.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        return n;
    }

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
                    + "&current=temperature_2m,weather_code"
                    + "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset"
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
                    gunDogumu = dakika(dly.getJSONArray("sunrise").getString(0), gunDogumu);
                    gunBatimi = dakika(dly.getJSONArray("sunset").getString(0), gunBatimi);
                    ayar.edit().putInt("gunDogumu", gunDogumu).putInt("gunBatimi", gunBatimi).apply();
                    parlaklikHesapla();
                } catch (Exception ex) {
                    disAlt.setText("veri okunamadı");
                }
            });
        }).start();
    }

    // "2026-12-19T07:12" -> 432
    private int dakika(String iso, int varsayilan) {
        try {
            String s = iso.substring(iso.indexOf('T') + 1);
            return Integer.parseInt(s.substring(0, 2)) * 60 + Integer.parseInt(s.substring(3, 5));
        } catch (Exception e) {
            return varsayilan;
        }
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
    class TakvimView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String[] KISA = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};
        boolean gece = false;
        boolean resmi, dini;

        TakvimView(Context c) {
            super(c);
            resmi = ayar.getBoolean("resmi", true);
            dini = ayar.getBoolean("dini", true);
        }

        private int renk(int gunduz, int geceRenk) { return gece ? geceRenk : gunduz; }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), hh = getHeight();
            Calendar c = Calendar.getInstance();
            int bugun = c.get(Calendar.DAY_OF_MONTH);
            int ay = c.get(Calendar.MONTH), yil = c.get(Calendar.YEAR);
            Calendar ilk = Calendar.getInstance();
            ilk.clear();
            ilk.set(yil, ay, 1);
            int bas = (ilk.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Pazartesi = 0
            int gunSay = ilk.getActualMaximum(Calendar.DAY_OF_MONTH);
            int satir = (bas + gunSay + 6) / 7;

            boolean tatilVar = resmi || dini;
            float baslikH = hh * 0.13f, gunH = hh * 0.08f, altH = tatilVar ? hh * 0.15f : 0;
            float hucW = w / 7f, hucH = (hh - baslikH - gunH - altH) / satir;

            int kirmizi = renk(0xFFFF7A7A, 0xFF7A241D);
            int resmiRenk = renk(0xFFFF453A, 0xFF8E2A22);
            int diniRenk = renk(0xFF30D158, 0xFF5C3A1A);

            p.setTextAlign(Paint.Align.CENTER);
            p.setStyle(Paint.Style.FILL);
            p.setColor(renk(Color.WHITE, 0xFFB3362B));
            p.setTextSize(baslikH * 0.5f);
            p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            cv.drawText(AYLAR[ay] + " " + yil, w / 2, baslikH * 0.65f, p);

            p.setTextSize(gunH * 0.5f);
            p.setTypeface(Typeface.DEFAULT);
            for (int i = 0; i < 7; i++) {
                p.setColor(i >= 5 ? kirmizi : renk(0xFF888888, 0xFF5A1A15));
                cv.drawText(KISA[i], hucW * i + hucW / 2, baslikH + gunH * 0.65f, p);
            }

            float yaricap = Math.min(hucH, hucW) * 0.40f;
            float yazB = Math.min(hucH, hucW) * 0.42f;
            for (int g = 1; g <= gunSay; g++) {
                int idx = bas + g - 1, sut = idx % 7, sat = idx / 7;
                float cx = hucW * sut + hucW / 2;
                float cy = baslikH + gunH + hucH * sat + hucH / 2;
                Tatiller.Tatil t = tatilVar ? Tatiller.bul(yil, ay + 1, g, resmi, dini) : null;
                int tRenk = t == null ? 0 : (t.tur == Tatiller.RESMI ? resmiRenk : diniRenk);

                int yaziRenk = sut >= 5 ? kirmizi : renk(0xFFE0E0E0, 0xFF8E2A22);
                if (t != null) {
                    p.setColor(tRenk);
                    if (t.yarim) {
                        // yarım gün: sadece çerçeve
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(dp(1.5f));
                        cv.drawCircle(cx, cy, yaricap * 0.92f, p);
                        p.setStyle(Paint.Style.FILL);
                    } else {
                        p.setAlpha(gece ? 110 : 70);
                        cv.drawCircle(cx, cy, yaricap, p);
                        p.setAlpha(255);
                    }
                    yaziRenk = tRenk;
                }
                p.setTextSize(yazB);
                if (g == bugun) {
                    p.setColor(renk(0xFFFF9F0A, 0xFF8E2A22));
                    cv.drawCircle(cx, cy, yaricap, p);
                    p.setColor(Color.BLACK);
                    p.setFakeBoldText(true);
                } else {
                    p.setColor(yaziRenk);
                    p.setFakeBoldText(false);
                }
                cv.drawText(String.valueOf(g), cx, cy + yazB * 0.35f, p);
                // bugün tatilse turuncu dairenin altına küçük renkli çizgi
                if (g == bugun && t != null) {
                    p.setColor(tRenk);
                    cv.drawRect(cx - yaricap * 0.5f, cy + yaricap + dp(2), cx + yaricap * 0.5f, cy + yaricap + dp(4), p);
                }
            }
            p.setFakeBoldText(false);

            if (!tatilVar) return;
            // ALT: bugünün / sıradaki tatilin adı + renk açıklaması
            float y1 = hh - altH + altH * 0.42f;
            p.setTextSize(altH * 0.26f);
            Tatiller.Tatil bt = Tatiller.bul(yil, ay + 1, bugun, resmi, dini);
            String bilgi;
            if (bt != null) {
                bilgi = "Bugün: " + bt.ad;
                p.setColor(bt.tur == Tatiller.RESMI ? resmiRenk : diniRenk);
            } else {
                Object[] s = Tatiller.siradaki(resmi, dini);
                if (s != null) {
                    Tatiller.Tatil st = (Tatiller.Tatil) s[1];
                    int gun = (Integer) s[0];
                    bilgi = "Sıradaki: " + st.ad + " • " + (gun == 1 ? "yarın" : gun + " gün sonra");
                } else bilgi = "";
                p.setColor(renk(0xFFAAAAAA, 0xFF5A1A15));
            }
            // uzun yazı sığmazsa küçült
            while (p.measureText(bilgi) > w * 0.98f && p.getTextSize() > 8) p.setTextSize(p.getTextSize() - 1);
            cv.drawText(bilgi, w / 2, y1, p);

            float y2 = hh - altH * 0.12f;
            p.setTextSize(altH * 0.2f);
            float r = altH * 0.08f;
            String[] etiket = {"Resmi tatil", "Dini bayram", "Yarım gün"};
            int[] renkler = {resmiRenk, diniRenk, renk(0xFF888888, 0xFF5A1A15)};
            float parca = w / 3f;
            p.setTextAlign(Paint.Align.LEFT);
            for (int i = 0; i < 3; i++) {
                if ((i == 0 && !resmi) || (i == 1 && !dini)) continue;
                float x = parca * i + parca / 2 - (p.measureText(etiket[i]) + r * 3) / 2;
                p.setColor(renkler[i]);
                if (i == 2) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.2f));
                    cv.drawCircle(x + r, y2 - r * 0.9f, r, p);
                    p.setStyle(Paint.Style.FILL);
                } else {
                    cv.drawCircle(x + r, y2 - r * 0.9f, r, p);
                }
                p.setColor(renk(0xFF888888, 0xFF5A1A15));
                cv.drawText(etiket[i], x + r * 3, y2, p);
            }
            p.setTextAlign(Paint.Align.CENTER);
        }
    }
}
