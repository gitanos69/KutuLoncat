# KUTU LONCAT · v0.0.1
PROPERTY OF MC CIBITUNG — asr_why v.0.0.1

Proyek Android Java untuk simulasi GPS berizin melalui test provider Android. Status mock tetap terlihat. Tidak ada login, iklan, server akun, penyembunyian mock, ataupun bypass pemeriksaan aplikasi lain. Android 6+ (minSdk 23), target 34. Belum diuji pada perangkat nyata atau dikompilasi di lingkungan pembuat file.

## Build lewat GitHub Actions
1. Buat repository baru, sebaiknya private. Ekstrak ZIP, upload **isi** folder proyek ke root repository termasuk `.github/workflows/build.yml`. Jangan upload ZIP saja. Di HP, bila upload folder tersembunyi tidak tersedia, buat file workflow dari menu Add file → Create new file dengan nama path `.github/workflows/build.yml`, lalu salin isinya.
2. Untuk Google Maps asli, buka https://console.cloud.google.com/ → buat project, aktifkan billing dan Maps SDK for Android. Buat API key, batasi penggunaan API ke Maps SDK for Android. Lihat https://developers.google.com/maps/documentation/android-sdk/get-api-key . Jangan menempel API key ke chat atau commit publik.
3. Di GitHub repo: Settings → Secrets and variables → Actions → New repository secret → `MAPS_API_KEY`. Masukkan nilai key. Tanpa key, build tetap dapat berjalan namun aplikasi menampilkan pesan peta belum dikonfigurasi.
4. Buka Actions → Build APK → Run workflow. Jika sukses, unduh artifact `KutuLoncat-v0.0.1`, ekstrak `KutuLoncat-v0.0.1.apk`.
5. File `signing-fingerprint.txt` berisi SHA1/SHA256 debug signing. Batasi API key Android application ke package `id.mccibitung.kutuloncat` dan SHA1 APK yang digunakan. Runner baru dapat menghasilkan debug key berbeda; untuk update rutin gunakan signing key tetap dan lindungi keystore. Build debug berbeda tanda tangan mungkin tidak dapat diinstal menimpa build sebelumnya. Jangan mengaktifkan key tanpa pembatasan aplikasi untuk distribusi.

## Build Android Studio
Buka folder proyek; gunakan Gradle 8.9, JDK 17 dan SDK 35. Masukkan `MAPS_API_KEY=...` di `local.properties` (diabaikan git). Build APK debug dengan `gradle :app:assembleDebug`. Proyek tidak menyertakan Gradle wrapper karena distribusi dan wrapper belum tersedia di lingkungan pembuat.

## Fitur dan batasan
- Google Maps SDK native, peta normal/satelit/hybrid, pin tap/tekan lama/geser.
- Satu kolom latitude,longitude; PASTE mengganti isi hanya jika format valid. Contoh `-6.24213,107.13759`.
- Search alamat/nama tempat melalui Android Geocoder (hasil bervariasi menurut HP, bukan Google Places autocomplete); input koordinat juga bisa melalui search.
- Menu tiga titik, favorit, riwayat, import CSV berisi pasangan koordinat per baris (maks 300), pengaturan, panduan dan donasi placeholder.
- Tombol LONCAT/STOP, notifikasi foreground untuk simulasi, test provider GPS standar. Tidak semua aplikasi menggunakan provider GPS atau menerima mock location.
- Lokasi asli memakai lokasi terakhir dari Android; tidak meminta lokasi baru secara aktif.
- Donasi belum terhubung pembayaran, karena nomor DANA/QRIS/link belum diberikan.
- Tampilan menggunakan komponen Android native dan panel overlay, bukan pixel-perfect salinan mockup.
- Google Maps memerlukan billing/API key; gratis bagi pengguna bukan jaminan biaya API bagi pemilik.

## Checklist uji
- Jalankan build CI; cek error Gradle/SDK, SHA1 dan otorisasi peta.
- Pastikan map tampil, logo Google tidak tertutup, tombol menu dan panel bekerja pada layar kecil.
- Paste koordinat valid lalu invalid; pilih titik manual; search; switch jenis peta.
- Aktifkan Opsi pengembang → Pilih aplikasi lokasi tiruan → KUTU LONCAT. Tes hanya di lingkungan yang Anda berhak uji, periksa notifikasi simulasi, tombol STOP dan pemulihan GPS asli.
- Cek favorit/riwayat dan CSV, tutup-buka aplikasi, cek tampilan donasi placeholder.
