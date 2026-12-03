# Deteksi Merokok (Android, Kotlin, Compose)

Aplikasi klasifikasi gambar utuh (bukan object detection) untuk smoking detection, 100% on-device.
Model diturunkan dari notebook Kaggle abdallahwagih/smoking-detection-acc-89-6.

## Menjalankan
1. Buka folder ini di Android Studio (versi terbaru), tunggu Gradle sync. Jika Android Studio menawarkan
   upgrade AGP/Gradle/dependency, terima saja. Versi di `gradle/libs.versions.toml` adalah titik awal.
2. Jalankan di perangkat atau emulator (minSdk 26). Kamera paling baik dicoba di perangkat asli.
3. Selama file `.tflite` belum ada, aplikasi memakai `FakeClassifier` dan Beranda menampilkan chip "Mode Demo".

## Mengganti dengan model asli
Letakkan file di `app/src/main/assets/models/`:
- `mobilenetv3large.tflite` (model modifikasi)
- `efficientnetb3.tflite` (baseline)

Kontrak (semua ada di `ModelConfig.kt`):
- Input float32 `[1, 224, 224, 3]`, RGB, nilai piksel mentah 0..255. Tanpa normalisasi di aplikasi.
- Resize langsung ke 224x224 (tanpa crop, tanpa menjaga rasio), sama dengan `flow_from_dataframe` saat training.
- Output float32 `[1, 2]` softmax, urutan `[not_smoking, smoking]`. Jika urutan model berbeda, ubah `IDX_SMOKING`.
- Minta tim model mengekspor TFLite float32 (hindari kuantisasi dulu agar kontrak input tidak berubah).

Tidak perlu ubah kode lain. `ClassifierProvider` otomatis memakai model asli jika file ada.

## Placeholder yang harus diperbarui setelah model modifikasi selesai
- `assets/models/*.json`: akurasi, ukuran file, median latensi, versi. Hapus `"placeholder": true`.
- `res/values/strings.xml`: tabel perbandingan (`row_*`) dan keterbatasan (`limit_*`), bertanda TODO.
- Kredit notebook ATM (`credit_atm`) jika nama berkas berubah.

## Keputusan yang diambil sendiri
- GPU delegate tidak dipakai (hanya CPU 4 thread) agar sederhana.
- Font memakai SansSerif dan Monospace sistem. Untuk Space Grotesk/Lato/Space Mono, taruh di `res/font`
  lalu ubah `Heading` dan `Mono` di `ui/Theme.kt`.
- Ikon peluncur masih default sistem.
- `classify(bitmap, still)` punya parameter `still` agar `FakeClassifier` deterministik untuk galeri.
- Warna diperkirakan dari gambar desain. Sesuaikan di `ui/Theme.kt` jika perlu.
- Tampilan "Tidak merokok", tema gelap, dan layar izin kamera dirancang sendiri karena tidak ada di desain.
