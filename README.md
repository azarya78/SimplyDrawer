# SimplyDrawer (Android)

Aplikasi app drawer mandiri untuk Android yang ringan, minimalis, dan cepat dengan gaya **Dark Frosted Glass + Accent Lighting**, bar tab kategori (*horizontal scroll*) tepat di atas keyboard abjad, serta filter abjad global `# a–z`.

## Fitur v1
- **Panel *Bottom-Anchored* Translucent + Native Blur:** Menempel di bawah dengan tinggi dinamis mengikuti jumlah aplikasi, area atas transparan (ketuk wallpaper untuk menutup), dan *real wallpaper blur* di Android 12+.
- **Tab Kategori Kustom (1 Aplikasi = 1 Tab):** Default 6 tab (*Banking*, *Work*, *Social*, *Shopping*, *Tools*, *Media*), bisa ditambah, dihapus, di-*rename*, dan diubah urutannya. Mendukung *swipe* kiri/kanan pada grid dan urutan otomatis **A–Z**.
- **Keyboard Alfabetis Global (`#`, `a–z`):** Satu ketukan huruf langsung memfilter seluruh aplikasi terinstal. Huruf tanpa aplikasi otomatis diredupkan (*dimmed*).
- **Search & Recent:** Tombol *Search* di pojok kanan bawah (tekan *Enter* langsung buka hasil teratas) dan *Recent* lokal tanpa izin *Usage Access*.
- **Smart Back:** Menekan *Back* dari mode huruf/Recent/Search kembali ke tab terakhir dulu; tekan *Back* lagi untuk menutup drawer.
- **Menu *Long-Press* Gelap:** Pindahkan ke Tab, Sembunyikan (*Hide*), App Info, View on Play Store, dan Uninstall.
- **Auto-Sync & Backup JSON:** Otomatis sinkron saat install/uninstall aplikasi, plus *Export/Import JSON* lewat pemilih file sistem (*Storage Access Framework*).

## Cara Otomatisasi Build APK (GitHub Actions)
1. Ekstrak arsip ini lalu push ke repository GitHub baru (branch `main`).
2. Workflow `.github/workflows/build-apk.yml` otomatis berjalan di tab **Actions** (menjalankan unit test + build APK).
3. Setelah selesai, unduh **SimplyDrawer-debug-apk** di bagian **Artifacts** dan langsung install di HP Android (`minSdk 26` / Android 8.0+).

## Build Lokal (Opsional)
Buka folder `SimplyDrawer` di Android Studio (JDK 17) lalu jalankan:
```bash
gradle assembleDebug
```
