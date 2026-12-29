package com.apkaja.cekbaterai;

import java.util.Locale;

/** Logika pembacaan baterai (murni Java, tanpa Android) untuk Cek Baterai. */
public class BatteryLogic {

    public static final int UNKNOWN = 1;
    public static final int GOOD = 2;
    public static final int OVERHEAT = 3;
    public static final int DEAD = 4;
    public static final int OVER_VOLTAGE = 5;
    public static final int FAILURE = 6;
    public static final int COLD = 7;

    public static String healthName(int h) {
        switch (h) {
            case GOOD: return "Baik";
            case OVERHEAT: return "Terlalu panas";
            case DEAD: return "Mati";
            case OVER_VOLTAGE: return "Tegangan berlebih";
            case FAILURE: return "Rusak";
            case COLD: return "Terlalu dingin";
            default: return "Tidak diketahui";
        }
    }

    public static String plugName(int p) {
        switch (p) {
            case 0: return "Tidak terhubung ke listrik";
            case 1: return "Adaptor AC";
            case 2: return "USB";
            case 3: return "Nirkabel (Qi)";
            case 4: return "Dock";
            default: return "Lainnya";
        }
    }

    public static String statusName(int s) {
        switch (s) {
            case 2: return "Mengisi";
            case 3: return "Mengosongkan";
            case 4: return "Tidak mengisi";
            case 5: return "Penuh";
            default: return "Tidak diketahui";
        }
    }

    public static boolean charging(int status) { return status == 2 || status == 5; }

    /** Arus yang masuk ke HP biasanya dilaporkan bertanda negatif saat mengisi; selaraskan agar mudah dibaca. */
    public static double displayCurrentMa(int rawMicroA, int status) {
        double ma = rawMicroA / 1000.0;
        if (status == 2 || status == 5) {
            if (ma < 0) ma = -ma;
        } else {
            if (ma > 0) ma = -ma;
        }
        return ma;
    }

    public static boolean hasCurrent(int rawMicroA) {
        if (rawMicroA == Integer.MIN_VALUE) return false;
        long abs = Math.abs((long) rawMicroA);
        return abs <= 20000000L; // di atas 20 A mustahil untuk HP
    }

    public static double powerW(double volt, double ma) { return volt * ma / 1000.0; }

    public static double remainingMah(double capacityMah, int level) {
        if (capacityMah <= 0) return 0;
        return capacityMah * Math.max(0, Math.min(100, level)) / 100.0;
    }

    /** menit sampai penuh; -1 kalau arus tidak positif (tidak mengisi) */
    public static int fullMinutes(double remainingMah, double chargeMa) {
        if (chargeMa <= 0.5 || remainingMah <= 0) return -1;
        return (int) Math.round(remainingMah / chargeMa * 60.0);
    }

    public static String fmtDuration(int minutes) {
        if (minutes < 0) return "\u2014";
        int h = minutes / 60, m = minutes % 60;
        if (h > 0) return h + " jam " + m + " mnt";
        return m + " mnt";
    }

    public static String num(double v, int decimals) {
        return String.format(new Locale("id", "ID"), "%." + decimals + "f", v);
    }
}