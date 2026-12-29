package com.apkaja.cekbaterai;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Cek Baterai - APK Aja (com.apkaja.cekbaterai)
 * Membaca status baterai dari broadcast ACTION_BATTERY_CHANGED + BatteryManager (tanpa izin):
 * persen, arus mA, tegangan, suhu, daya, kesehatan, teknologi, estimasi waktu penuh, grafik riwayat.
 */
public class MainActivity extends Activity {

    private static final int BG = 0xFF07140E;
    private static final int CARD = 0xFF0F261B;
    private static final int ACCENT = 0xFF4ADE80;
    private static final int GOLD = 0xFFF5CD69;
    private static final int TEXT = 0xFFF2FAF5;
    private static final int MUTED = 0xFF8FB3A0;
    private static final int ROW_BG = 0xFF0A1F15;

    private SharedPreferences prefs;
    private BatteryManager bm;
    private TextView tvPct, tvStatus, tvPlug, tvCurrent, tvVolt, tvTemp, tvPower, tvHealth, tvTech, tvCap, tvFull, tvCounter, tvHistory, tvMeasured;
    private EditText etCapacity;
    private ChartView chart;
    private final List<Float> samples = new ArrayList<Float>();
    private final List<String> history = new ArrayList<String>();
    private long lastSampleAt = 0L;
    private final SimpleDateFormat hms = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private boolean registered = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean updating = false;

    private final Runnable ticker = new Runnable() {
        public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) { refresh(); }
    };

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable round(int fill, int stroke, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(dp(1.2f), stroke);
        return g;
    }

    private TextView label(String s, int color, float size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 0, 22));
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    private TextView row(LinearLayout card, String key) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(round(ROW_BG, 0, 10));
        r.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        card.addView(r, lp);
        TextView k = label(key, MUTED, 13.5f, false);
        r.addView(k, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView v = label("\u2014", TEXT, 14.5f, true);
        v.setGravity(Gravity.END);
        r.addView(v);
        return v;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("cekbaterai", MODE_PRIVATE);
        bm = (BatteryManager) getSystemService(BATTERY_SERVICE);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(26), dp(16), dp(24));
        sv.addView(root);

        root.addView(label("Cek Baterai", GOLD, 23, true));
        root.addView(label("mA \u2022 Volt \u2022 Suhu \u2022 Kesehatan \u2022 estimasi waktu penuh \u2014 offline, tanpa izin", MUTED, 12, false));

        // Kartu utama: persen
        LinearLayout c0 = card();
        root.addView(c0);
        tvPct = label("--%", ACCENT, 54, true);
        tvPct.setGravity(Gravity.CENTER);
        c0.addView(tvPct, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvStatus = label("Menunggu data baterai\u2026", TEXT, 17, true);
        tvStatus.setGravity(Gravity.CENTER);
        c0.addView(tvStatus, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvPlug = label("", MUTED, 13, false);
        tvPlug.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.topMargin = dp(4);
        c0.addView(tvPlug, plp);

        // Kartu detail
        LinearLayout c1 = card();
        root.addView(c1);
        c1.addView(label("Detail baterai", GOLD, 15, true));
        tvCurrent = row(c1, "Arus baterai");
        tvVolt = row(c1, "Tegangan");
        tvTemp = row(c1, "Suhu");
        tvPower = row(c1, "Daya (V \u00D7 A)");
        tvHealth = row(c1, "Kesehatan baterai");
        tvTech = row(c1, "Teknologi");
        tvCounter = row(c1, "Muatan tercatat (charge counter)");
        tvMeasured = row(c1, "Kapasitas terukur dari data sistem");

        // Kapasitas + estimasi
        LinearLayout c2 = card();
        root.addView(c2);
        c2.addView(label("Estimasi waktu penuh", GOLD, 15, true));
        LinearLayout capRow = new LinearLayout(this);
        capRow.setOrientation(LinearLayout.HORIZONTAL);
        capRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crlp.topMargin = dp(8);
        c2.addView(capRow, crlp);
        TextView capLabel = label("Kapasitas baterai (mAh)", MUTED, 13.5f, false);
        capRow.addView(capLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        etCapacity = new EditText(this);
        etCapacity.setTextColor(TEXT);
        etCapacity.setTextSize(15);
        etCapacity.setInputType(InputType.TYPE_CLASS_NUMBER);
        etCapacity.setGravity(Gravity.END);
        etCapacity.setBackground(round(ROW_BG, 0xFF2E5A44, 10));
        etCapacity.setPadding(dp(10), dp(8), dp(10), dp(8));
        etCapacity.setSingleLine(true);
        etCapacity.setText(prefs.getString("cap", "5000"));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(dp(100), ViewGroup.LayoutParams.WRAP_CONTENT);
        capRow.addView(etCapacity, elp);
        etCapacity.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable s) {
                if (updating) return;
                prefs.edit().putString("cap", s.toString()).apply();
                refresh();
            }
        });
        tvCap = row(c2, "Sisa kapasitas saat ini");
        tvFull = row(c2, "Perkiraan penuh");
        TextView capNote = label("Estimasi memakai arus saat ini dan kapasitas yang kamu isi; hasilnya perkiraan kasar karena arus pengisian bisa naik-turun.", MUTED, 11.5f, false);
        capNote.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams cnlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cnlp.topMargin = dp(8);
        c2.addView(capNote, cnlp);

        // Grafik
        LinearLayout c3 = card();
        root.addView(c3);
        c3.addView(label("Grafik riwayat arus (mA)", GOLD, 15, true));
        chart = new ChartView();
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150));
        chlp.topMargin = dp(8);
        c3.addView(chart, chlp);
        TextView chNote = label("Grafik diisi selama aplikasi terbuka (1 sampel tiap 3 detik, maks. 120 sampel). Positif = masuk ke baterai (mengisi), negatif = keluar (mengosongkan).", MUTED, 11.5f, false);
        chNote.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams chnlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chnlp.topMargin = dp(6);
        c3.addView(chNote, chnlp);

        // Riwayat
        LinearLayout c4 = card();
        root.addView(c4);
        c4.addView(label("Sampel terakhir", GOLD, 15, true));
        tvHistory = label("Belum ada sampel.", MUTED, 11.5f, false);
        tvHistory.setTypeface(Typeface.MONOSPACE);
        tvHistory.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(8);
        c4.addView(tvHistory, hlp);

        // Tips
        LinearLayout c5 = card();
        root.addView(c5);
        c5.addView(label("Cara membaca hasil & tips baterai", GOLD, 15, true));
        TextView tips = label("\u2022 Arus: saat mengisi, angka positif menunjukkan berapa mA yang masuk ke baterai (pengisian cepat biasanya 1.500\u20133.000 mA; pengisian lambat 500\u20131.000 mA). Saat dipakai, angka negatif menunjukkan konsumsi.\n"
                + "\u2022 Tegangan: baterai Li-ion normal sekitar 3,6\u20134,4 V; tegangan naik saat hampir penuh.\n"
                + "\u2022 Suhu: normal 25\u201335 \u00B0C. Jika di atas 40 \u00B0C saat mengisi, lepas charger atau jauhkan dari panas \u2014 panas adalah musuh utama baterai.\n"
                + "\u2022 Kesehatan: Android melaporkan kondisi umum (baik, terlalu panas, dingin, rusak). \u201cBaik\u201d di sini bukan jaminan kapasitas 100% \u2014 pemakaian bertahun-tahun tetap menurunkan kapasitas.\n"
                + "\u2022 Tips: jaga agar tidak sering drop di bawah 20% atau ngecas sampai 100% terus-menerus; menghindari panas, dan pakai charger sesuai spesifikasi. Fitur \u201cfast charging\u201d boleh, asal suhu terkendali.",
                MUTED, 12.5f, false);
        tips.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = dp(6);
        c5.addView(tips, tlp);

        TextView footer = label("APK Aja \u2022 apkaja.com \u2022 v1.0.0", 0xFF4F7A65, 11, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = dp(18);
        root.addView(footer, flp);

        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!registered) {
            registerReceiver(receiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            registered = true;
        }
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        if (registered) {
            try { unregisterReceiver(receiver); } catch (Exception ignore) {}
            registered = false;
        }
    }

    private int prop(int which) {
        try {
            return bm == null ? Integer.MIN_VALUE : bm.getIntProperty(which);
        } catch (Exception e) {
            return Integer.MIN_VALUE;
        }
    }

    private void refresh() {
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plug = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        int health = i.getIntExtra(BatteryManager.EXTRA_HEALTH, 1);
        int voltMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        int tempTenth = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        String tech = i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);

        int pct = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : prop(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        if (pct < 0) pct = 0;

        tvPct.setText(pct + "%");
        boolean chg = BatteryLogic.charging(status);
        tvPct.setTextColor(chg ? ACCENT : (pct <= 20 ? 0xFFFF7A7A : TEXT));
        tvStatus.setText(BatteryLogic.statusName(status));
        tvPlug.setText("Jenis pengisian: " + BatteryLogic.plugName(plug));

        double volt = voltMv > 0 ? voltMv / 1000.0 : -1;

        int rawCurrent = prop(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        if (!BatteryLogic.hasCurrent(rawCurrent)) {
            int ex = i.getIntExtra("current_now", Integer.MIN_VALUE);
            if (BatteryLogic.hasCurrent(ex)) rawCurrent = ex;
        }
        boolean curOk = BatteryLogic.hasCurrent(rawCurrent);
        double curMa = curOk ? BatteryLogic.displayCurrentMa(rawCurrent, status) : Double.NaN;

        if (curOk) {
            tvCurrent.setText((curMa >= 0 ? "+" : "\u2212") + BatteryLogic.num(Math.abs(curMa), 0) + " mA" + (chg ? " (masuk)" : " (keluar)"));
        } else {
            tvCurrent.setText("Tidak tersedia di perangkat ini");
        }
        tvVolt.setText(volt > 0 ? BatteryLogic.num(volt, 3) + " V" : "Tidak tersedia");
        if (tempTenth != Integer.MIN_VALUE) {
            double temp = tempTenth / 10.0;
            tvTemp.setText(BatteryLogic.num(temp, 1) + " \u00B0C" + (temp >= 40 ? "  (panas!)" : (temp <= 15 ? "  (dingin)" : "")));
            tvTemp.setTextColor(temp >= 40 ? 0xFFFF7A7A : TEXT);
        } else {
            tvTemp.setText("Tidak tersedia");
        }
        if (curOk && volt > 0) {
            double w = BatteryLogic.powerW(volt, Math.abs(curMa));
            tvPower.setText(BatteryLogic.num(w, 2) + " W");
        } else {
            tvPower.setText("Tidak tersedia");
        }
        tvHealth.setText(BatteryLogic.healthName(health) + " (" + health + ")");
        tvTech.setText(tech == null || tech.length() == 0 ? "Tidak diketahui" : tech);

        int counterUah = prop(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        double counterMah = counterUah == Integer.MIN_VALUE ? -1 : counterUah / 1000.0;
        tvCounter.setText(counterMah >= 0 ? BatteryLogic.num(counterMah, 0) + " mAh" : "Tidak tersedia");
        if (counterMah > 0 && pct > 5) {
            tvMeasured.setText("~" + BatteryLogic.num(counterMah * 100.0 / pct, 0) + " mAh (dari charge counter)");
        } else {
            tvMeasured.setText("Tidak tersedia");
        }

        double cap = parseCap();
        double remain = BatteryLogic.remainingMah(cap, pct);
        tvCap.setText(cap > 0 ? BatteryLogic.num(remain, 0) + " mAh dari " + BatteryLogic.num(cap, 0) + " mAh" : "Isi kapasitas");
        if (chg && curOk && curMa > 0.5) {
            int mins = BatteryLogic.fullMinutes(remain, curMa);
            tvFull.setText(BatteryLogic.fmtDuration(mins) + " lagi (pada " + BatteryLogic.num(curMa, 0) + " mA)");
        } else if (chg) {
            tvFull.setText("Menunggu arus pengisian\u2026");
        } else {
            tvFull.setText("Tidak sedang mengisi");
        }

        // sampel grafik & tabel tiap 3 detik
        long now = System.currentTimeMillis();
        if (now - lastSampleAt >= 3000) {
            lastSampleAt = now;
            if (curOk) {
                samples.add((float) curMa);
                if (samples.size() > 120) samples.remove(0);
                String line = hms.format(new Date(now)) + "  " + String.format(Locale.US, "%3d%%", pct)
                        + "  " + String.format(Locale.US, "%+6.0f mA", curMa)
                        + (volt > 0 ? "  " + String.format(Locale.US, "%.2f V", volt) : "")
                        + (tempTenth != Integer.MIN_VALUE ? "  " + String.format(Locale.US, "%.1f C", tempTenth / 10.0) : "");
                history.add(0, line);
                if (history.size() > 10) history.remove(history.size() - 1);
                StringBuilder sb = new StringBuilder();
                for (String h : history) sb.append(h).append("\n");
                tvHistory.setText(sb.length() == 0 ? "Belum ada sampel." : sb.toString());
                chart.invalidate();
            } else if (samples.isEmpty()) {
                tvHistory.setText("Arus tidak tersedia di perangkat ini, jadi grafik dan sampel tidak bisa diisi.");
            }
        }
    }

    private double parseCap() {
        try {
            String s = etCapacity.getText().toString().trim();
            if (s.length() == 0) return 0;
            double v = Double.parseDouble(s);
            if (v > 30000) v = 30000;
            if (v < 0) v = 0;
            return v;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Grafik garis sederhana: sumbu nol di tengah, mA positif di atas. */
    private class ChartView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);

        ChartView() {
            super(MainActivity.this);
            t.setTypeface(Typeface.DEFAULT);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(ROW_BG);
            c.drawRoundRect(new android.graphics.RectF(0, 0, w, h), dp(10), dp(10), p);
            if (samples.isEmpty()) {
                t.setColor(MUTED);
                t.setTextSize(dp(12));
                t.setTextAlign(Paint.Align.CENTER);
                c.drawText("Belum ada data arus", w / 2, h / 2, t);
                return;
            }
            float maxAbs = 300f;
            for (float s : samples) maxAbs = Math.max(maxAbs, Math.abs(s));
            maxAbs = (float) Math.ceil(maxAbs / 500f) * 500f;
            float pad = dp(8);
            float top = pad + dp(4), bot = h - pad - dp(4);
            float mid = (top + bot) / 2;
            float half = (bot - top) / 2;
            // garis nol & grid
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(0xFF2A5540);
            c.drawLine(pad, mid, w - pad, mid, p);
            p.setColor(0x332A5540);
            c.drawLine(pad, top, w - pad, top, p);
            c.drawLine(pad, bot, w - pad, bot, p);
            // label
            t.setColor(MUTED);
            t.setTextSize(dp(10));
            t.setTextAlign(Paint.Align.LEFT);
            c.drawText("+" + (int) maxAbs + " mA", pad + dp(4), top + dp(11), t);
            c.drawText("0", pad + dp(4), mid - dp(3), t);
            c.drawText("\u2212" + (int) maxAbs + " mA", pad + dp(4), bot - dp(2), t);

            // garis data
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2.2f));
            p.setColor(ACCENT);
            int n = samples.size();
            float stepX = n > 1 ? (w - 2 * pad) / (n - 1) : 0;
            float lastX = pad, lastY = mid;
            for (int i = 0; i < n; i++) {
                float v = samples.get(i);
                float x = pad + stepX * i;
                float y = mid - (v / maxAbs) * half * 0.92f;
                if (i > 0) c.drawLine(lastX, lastY, x, y, p);
                lastX = x; lastY = y;
            }
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(lastX, lastY, dp(3.5f), p);
        }
    }
}