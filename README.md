# Pomodoro Focus (Android)

Aplikasi timer Pomodoro native untuk Android yang dibangun dengan **Kotlin + Jetpack Compose (Material 3)** dan dikonfigurasi agar proses build APK berjalan otomatis di **GitHub Actions** (tanpa perlu Android SDK/Gradle di homelab).

## Fitur

- **Timer Pomodoro Lengkap**: Mode Fokus (25 menit), Istirahat Pendek (5 menit), dan Istirahat Panjang (15 menit) dengan kustomisasi durasi serta interval istirahat panjang.
- **Daftar Tugas (To-Do) Terintegrasi**: Tambah tugas dengan estimasi jumlah sesi Pomodoro, pilih tugas aktif, dan progres sesi otomatis bertambah setiap sesi fokus selesai.
- **Notifikasi, Alarm, & Getar**: Berjalan di latar belakang menggunakan Android `ForegroundService` agar hitung mundur tetap akurat saat layar mati atau berpindah aplikasi, lengkap dengan notifikasi interaktif (Jeda/Lanjut/Reset), suara alarm, dan getar.
- **Tema Gelap / Terang / Ikuti Sistem**: Dukungan Dark Mode, Light Mode, dan System Default dengan tombol ganti tema cepat di bar atas.
- **Build Otomatis di GitHub Actions**: Setiap `push` ke branch `main` (atau pemicu manual via `workflow_dispatch`) akan menjalankan unit test dan menghasilkan file `app-debug.apk` siap install di Android.

## Cara Build & Unduh APK di GitHub

1. Buat repository baru di GitHub (misalnya `pomodoro-app`).
2. Hubungkan dan push proyek ini dari homelab:
   ```bash
   git remote add origin https://github.com/<username>/pomodoro-app.git
   git branch -M main
   git push -u origin main
   ```
3. Buka tab **Actions** di repository GitHub Anda, tunggu workflow **Build Android APK** selesai (biasanya ~2–4 menit).
4. Buka hasil run tersebut lalu unduh artifact **`pomodoro-focus-debug-apk`** (berisi `app-debug.apk`) dan install di HP Android Anda.
5. *(Opsional)* Untuk membuat GitHub Release otomatis berisi file APK:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
