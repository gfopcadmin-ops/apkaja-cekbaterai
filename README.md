# Cek Baterai — APK Aja

Aplikasi Android offline buatan [APK Aja](https://apkaja.com/apk/cek-baterai/). Arus dan estimasi waktu bergantung pada sensor baterai tiap perangkat; angka adalah perkiraan, bukan hasil ukur laboratorium. Aplikasi tidak bisa mengganti atau “menyembuhkan” baterai. Tanpa iklan, tanpa pelacakan.

## Fitur

- **Lihat kondisi baterai secara langsung**: persentase, status pengisian (mengisi/penuh/tidak mengisi), jenis pengisian (AC/USB/Nirkabel), serta kesehatan baterai (baik, terlalu panas, dingin, rusak).
- **Arus (mA), tegangan (V), suhu (°C), dan daya pengisian (W)** dibaca dari sensor baterai Android — tanpa izin apa pun.
- **Estimasi waktu sampai penuh** dihitung dari kapasitas baterai yang bisa kamu ubah (default 5.000 mAh) dan arus pengisian saat ini.
- **Grafik riwayat arus** yang berjalan real-time selama aplikasi terbuka, plus tabel beberapa sampel terakhir (waktu, %, mA, V, suhu).
- **Tips kesehatan baterai** berbahasa Indonesia (jaga 20–80%, hindari panas, pengisian lambat saat malam) dan **tanpa iklan, tanpa izin, tanpa internet**.

## Patokan perhitungan

| Bagian | Patokan |
|---|---|
| Sumber data | Broadcast ACTION_BATTERY_CHANGED (sticky) + BatteryManager.getIntProperty() |
| Arus | BATTERY_PROPERTY_CURRENT_NOW atau EXTRA_CURRENT_NOW (mikroampere) ÷ 1.000 = mA; tanda diselaraskan dengan status mengisi/mengosongkan |
| Daya | tegangan (V) × arus (A) = watt (W) |
| Estimasi penuh | sisa mAh = kapasitas × persen ÷ 100; waktu = sisa mAh ÷ arus mA (jam) |
| Kesehatan | nilai EXTRA_HEALTH Android: 2 baik, 3 terlalu panas, 4 mati, 5 tegangan lebih, 6 rusak, 7 dingin |
| Batas | Arus hanya tersedia di perangkat yang sensornya mendukung; bila tidak ada, tampil “tidak tersedia”, bukan angka karangan |

## Unduh

APK resmi hanya dirilis lewat **GitHub Releases** repositori ini:

- [Rilis terbaru](../../releases/latest) — `apkaja-cekbaterai-1.0.0.apk` + `.sha256`
- Halaman informasi & tautan: https://apkaja.com/apk/cek-baterai/

Verifikasi file setelah diunduh:

```bash
sha256sum apkaja-cekbaterai-1.0.0.apk
```

Bandingkan dengan isi `apkaja-cekbaterai-1.0.0.apk.sha256` di halaman rilis.

## Kompatibilitas

| | |
|---|---|
| Paket | `com.apkaja.cekbaterai` |
| Versi | 1.0.0 (versionCode 1) |
| Android minimal | 7.0 (API 24) |
| Target SDK | 35 (Android 15) |
| Lisensi | MIT |
| Izin | tidak ada |
| Ukuran APK | lihat aset rilis |

## Privasi

Semua data baterai dibaca langsung dari sistem Android di HP-mu dan hanya disimpan sementara di memori/tampilan. Tidak ada izin, tidak ada internet, tidak ada data yang dikirim keluar.

## Struktur proyek

```
AndroidManifest.xml          manifest
app.json                     metadata build (versionCode/versionName/minSdk/targetSdk)
res/values/strings.xml       nama aplikasi
res/mipmap-*/ic_launcher.png ikon peluncur
src/com/apkaja/cekbaterai/
```

Aplikasi ini ditulis dengan **Java 8 murni + Android framework** (tanpa AndroidX, tanpa Gradle) agar mudah diaudit dan APK-nya kecil. UI disusun programatik di `MainActivity.java`.

## Cara build

Prasyarat: JDK 17, Android SDK build-tools 35.0.0 + platform `android-35`. Skrip yang dipakai APK Aja ada di `tools/build_apk.py` (aapt2 → javac → d8 → zipalign → apksigner):

```bash
python build_apk.py path/ke/proyek-ini
# hasil: dist/cekbaterai-1.0.0.apk + dist/cekbaterai-1.0.0.apk.sha256
```

APK publik ditandatangani dengan kunci rilis APK Aja (bukan kunci debug). Jika kamu build sendiri, tanda tangan akan berbeda sehingga harus uninstall dulu sebelum memasang build lain.

## English

**Cek Baterai** — offline battery monitor for Android: level, status, charging type, current (mA), voltage, temperature, charging power (W), battery health and technology, full-charge time estimate from an adjustable capacity, live current chart and recent samples. No ads, no permissions, no internet. MIT.

## Lisensi

[MIT](LICENSE) © 2026 APK Aja (apkaja.com)
