package com.alikiyak.saatekrani;

import java.util.Calendar;

/** Türkiye resmi tatilleri ve dini bayramlar. */
public class Tatiller {

    public static final int RESMI = 1, DINI = 2;

    public static class Tatil {
        public final String ad;
        public final int tur;
        public final boolean yarim;
        Tatil(String ad, int tur, boolean yarim) { this.ad = ad; this.tur = tur; this.yarim = yarim; }
    }

    // {yıl, Ramazan Bayramı 1. gün ay, gün, Kurban Bayramı 1. gün ay, gün}
    // 2026 ve 2027: Diyanet dini günler takvimi. 2028-2030: hesaplanmış tahmin,
    // Diyanet takvimi yayımlanınca kontrol edilip güncellenmeli.
    private static final int[][] BAYRAMLAR = {
            {2026, 3, 20, 5, 27},
            {2027, 3, 9, 5, 16},
            {2028, 2, 26, 5, 4},
            {2029, 2, 14, 4, 23},
            {2030, 2, 4, 4, 13},
    };

    public static Tatil bul(int yil, int ay, int gun, boolean resmi, boolean dini) {
        if (resmi) {
            Tatil r = resmiTatil(ay, gun);
            if (r != null) return r;
        }
        if (dini) return diniBayram(yil, ay, gun);
        return null;
    }

    private static Tatil resmiTatil(int ay, int gun) {
        if (ay == 1 && gun == 1) return new Tatil("Yılbaşı", RESMI, false);
        if (ay == 4 && gun == 23) return new Tatil("Ulusal Egemenlik ve Çocuk Bayramı", RESMI, false);
        if (ay == 5 && gun == 1) return new Tatil("Emek ve Dayanışma Günü", RESMI, false);
        if (ay == 5 && gun == 19) return new Tatil("Atatürk'ü Anma, Gençlik ve Spor Bayramı", RESMI, false);
        if (ay == 7 && gun == 15) return new Tatil("Demokrasi ve Milli Birlik Günü", RESMI, false);
        if (ay == 8 && gun == 30) return new Tatil("Zafer Bayramı", RESMI, false);
        if (ay == 10 && gun == 28) return new Tatil("Cumhuriyet Bayramı Arifesi (yarım gün)", RESMI, true);
        if (ay == 10 && gun == 29) return new Tatil("Cumhuriyet Bayramı", RESMI, false);
        return null;
    }

    private static Tatil diniBayram(int yil, int ay, int gun) {
        for (int[] b : BAYRAMLAR) {
            if (b[0] != yil) continue;
            Tatil t = aralik(yil, ay, gun, b[1], b[2], 3, "Ramazan Bayramı");
            if (t != null) return t;
            return aralik(yil, ay, gun, b[3], b[4], 4, "Kurban Bayramı");
        }
        return null;
    }

    private static Tatil aralik(int yil, int ay, int gun, int bAy, int bGun, int sure, String ad) {
        Calendar bas = Calendar.getInstance();
        bas.clear();
        bas.set(yil, bAy - 1, bGun);
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(yil, ay - 1, gun);
        long fark = Math.round((c.getTimeInMillis() - bas.getTimeInMillis()) / 86400000.0);
        if (fark == -1) return new Tatil(ad + " Arifesi (yarım gün)", DINI, true);
        if (fark >= 0 && fark < sure) return new Tatil(ad + " " + (fark + 1) + ". gün", DINI, false);
        return null;
    }

    /** Bugünden sonraki ilk tatil: {gün farkı, Tatil}. Bulamazsa null. */
    public static Object[] siradaki(boolean resmi, boolean dini) {
        Calendar c = Calendar.getInstance();
        for (int i = 1; i <= 400; i++) {
            c.add(Calendar.DAY_OF_MONTH, 1);
            Tatil t = bul(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), resmi, dini);
            if (t != null) return new Object[]{i, t};
        }
        return null;
    }
}
