# PRD — Nido (Nice Downloader)

> Status: DRAFT v0.3 — brainstorming, 28 Des 2026. Keputusan: **Android dulu, gratis & open-source, preset simpel + mode lanjutan, desain Material You ramah** (ujang, 28 Des 2026)
> Referensi engine: yt-dlp (https://github.com/yt-dlp/yt-dlp)
> Asumsi yang masih perlu dikonfirmasi ditandai **[?]**.

## 1. Visi & Tujuan

### Visi
Nido adalah aplikasi downloader media paling simpel berbahasa Indonesia: pengguna cukup membagikan (share) atau menempel (paste) satu link dari YouTube, TikTok, Instagram, X, Facebook, dan ribuan situs lain yang didukung yt-dlp, lalu file tersimpan rapi di perangkat — tanpa iklan, tanpa tombol palsu, tanpa ribet memilih format teknis.

### Tujuan Utama
1. **Download dalam ≤3 ketukan** dari aplikasi asal (Share → Nido → Download). Indikator: alur utama selesai tanpa membuka pengaturan.
2. **Berhasil di link populer** — YouTube, TikTok, Instagram Reels, X, Facebook. Indikator: ≥95% link publik dari 5 platform itu berhasil diunduh pada pengujian manual.
3. **Ringan & tanpa iklan** — tidak ada iklan, tracker, atau paywall untuk fitur inti. Indikator: 0 SDK iklan/analytics pihak ketiga.
4. **Selalu mutakhir** — engine yt-dlp bisa diperbarui dari dalam aplikasi tanpa update APK. Indikator: tombol "Perbarui engine" bekerja dan versi engine terlihat di Pengaturan.

### Value Proposition
- **Preset manusiawi, bukan format teknis:** "Video Terbaik", "Hemat Kuota", "Audio MP3", "Tanpa Watermark" (bila tersedia) — bukan daftar codec/resolusi membingungkan.
- **Dua lapis pengalaman:** pengguna awam hanya melihat preset; pengguna mahir membuka mode lanjutan (resolusi manual, subtitle, cookies) lewat satu tombol "Lanjutan". Kompleksitas tidak pernah dipaksakan ke permukaan.
- **Bahasa Indonesia dulu**, tampilan bersih, ramah pengguna non-teknis.
- **Antrean & riwayat rapi:** banyak link sekaligus, bisa jeda/lanjut, riwayat bisa diunduh ulang.
- **Privasi:** proses unduhan terjadi di perangkat pengguna, bukan lewat server perantara.

### Catatan penting soal "fork yt-dlp"
yt-dlp adalah program CLI Python, bukan aplikasi Android. Nido tidak mem-fork yt-dlp menjadi aplikasi; Nido adalah aplikasi baru yang **menanam (embed) engine yt-dlp** di dalamnya (mis. lewat library youtubedl-android seperti yang dipakai Seal, atau Chaquopy), ditambah ffmpeg untuk menggabung video+audio dan aria2c untuk unduhan cepat. Lisensi yt-dlp adalah Unlicense (bebas dipakai), tetapi lisensi komponen pembungkus (mis. youtubedl-android: GPL-3.0) harus dicek sebelum rilis publik.

## 2. User Persona

### Persona 1: Rani, pengguna sosmed biasa
- **Usia/Pekerjaan:** 22, mahasiswa / karyawan muda
- **Level Teknis:** Pemula
- **Tujuan:** Menyimpan video TikTok/Reels/YouTube untuk ditonton offline atau dibagikan ulang.
- **Pain Points:** Situs downloader penuh iklan dan tombol download palsu; aplikasi sejenis berbahasa Inggris dan opsinya membingungkan.
- **Motivasi:** Aplikasi yang sekali ketuk langsung beres, berbahasa Indonesia, tanpa iklan.

### Persona 2: Dimas, kreator / pengarsip konten
- **Usia/Pekerjaan:** 28, kreator konten / editor video
- **Level Teknis:** Menengah–mahir
- **Tujuan:** Mengunduh banyak referensi sekaligus dalam kualitas terbaik, audio saja, atau playlist.
- **Pain Points:** Harus unduh satu-satu; kualitas hasil tidak jelas; file berantakan tidak ada riwayat.
- **Motivasi:** Antrean batch, pilihan kualitas jelas, nama file rapi, riwayat yang bisa dicari.

## 3. User Stories

### Modul 1: Unduh Cepat
- Sebagai pengguna, saya ingin membagikan link dari YouTube/TikTok/IG langsung ke Nido, agar tidak perlu menyalin-tempel manual.
- Sebagai pengguna, saya ingin Nido mendeteksi link di clipboard saat dibuka, agar saya tinggal mengetuk "Unduh".
- Sebagai pengguna, saya ingin memilih preset sederhana (Terbaik / Hemat Kuota / MP3), agar tidak perlu paham codec dan resolusi.
- Sebagai pengguna, saya ingin melihat judul, thumbnail, durasi, dan perkiraan ukuran file sebelum mengunduh, agar tidak salah unduh.

### Modul 2: Antrean & Riwayat
- Sebagai kreator, saya ingin menambahkan banyak link sekaligus ke antrean, agar semuanya terunduh berurutan tanpa saya tunggui.
- Sebagai pengguna, saya ingin menjeda, melanjutkan, dan membatalkan unduhan, agar bisa mengatur kuota dan penyimpanan.
- Sebagai pengguna, saya ingin melihat riwayat unduhan dan mengunduh ulang dari sana, agar tidak perlu mencari link lagi.
- Sebagai pengguna, saya ingin membuka/membagikan file hasil unduhan langsung dari Nido.

### Modul 3: Pengaturan & Keandalan
- Sebagai pengguna, saya ingin memilih folder penyimpanan, agar file masuk ke folder yang saya mau.
- Sebagai pengguna, saya ingin memperbarui engine yt-dlp dari dalam aplikasi, agar link yang tadinya gagal bisa berhasil lagi setelah platform berubah.
- Sebagai pengguna mahir, saya ingin mode lanjutan (pilih resolusi manual, subtitle, cookies untuk konten yang butuh login) yang tersembunyi di balik satu tombol, agar kebutuhan khusus tetap ter-cover tanpa mengganggu pengguna awam.
- Sebagai pengguna, saya ingin pesan error berbahasa Indonesia yang jelas (mis. "Video ini privat"), agar tahu harus apa.

## 4. Functional Requirements

### Modul 1: Unduh Cepat

**FR-01: Terima link via Share & Paste**
- **Input:** URL dari intent Share Android, clipboard, atau ketik manual
- **Proses:** Validasi URL, deteksi platform
- **Output:** Layar pratinjau unduhan
- **Aturan:** URL tidak valid → pesan jelas, bukan crash

**FR-02: Pratinjau media**
- **Input:** URL valid
- **Proses:** Ambil metadata via yt-dlp (judul, thumbnail, durasi, uploader, format tersedia)
- **Output:** Kartu pratinjau + pilihan preset + perkiraan ukuran
- **Aturan:** Metadata gagal diambil → tampilkan error + tombol coba lagi

**FR-03: Preset unduhan**
- **Input:** Pilihan preset: Video Terbaik / Hemat Kuota (≤720p) / Audio MP3 / Tanpa Watermark (bila extractor mendukung)
- **Proses:** Petakan preset ke argumen format yt-dlp; gabung video+audio dengan ffmpeg bila perlu
- **Output:** File media di folder tujuan
- **Aturan:** Preset default bisa diatur di Pengaturan

**FR-04: Progres unduhan**
- **Input:** Unduhan berjalan
- **Proses:** Tampilkan persen, kecepatan, sisa waktu; notifikasi progres
- **Output:** Status real-time di aplikasi dan notifikasi
- **Aturan:** Unduhan tetap jalan saat aplikasi diminimalkan (foreground service)

### Modul 2: Antrean & Riwayat

**FR-05: Antrean batch**
- **Input:** ≥1 URL
- **Proses:** Unduh berurutan (atau paralel terbatas **[?]**), lanjut otomatis ke berikutnya
- **Output:** Semua file tersimpan, status per item jelas
- **Aturan:** Satu item gagal tidak menghentikan antrean

**FR-06: Jeda / Lanjut / Batal / Ulang**
- **Input:** Aksi pengguna pada item antrean
- **Proses:** Hentikan/lanjutkan proses engine; unduh ulang dari riwayat
- **Output:** Status item berubah sesuai aksi
- **Aturan:** File parsial dibersihkan saat dibatalkan

**FR-07: Riwayat**
- **Input:** Unduhan selesai/gagal
- **Proses:** Simpan judul, platform, tanggal, ukuran, lokasi file, URL asal
- **Output:** Daftar riwayat yang bisa dicari, dibuka, dibagikan, dihapus
- **Aturan:** Menghapus riwayat tidak menghapus file, kecuali pengguna memilihnya

### Modul 3: Pengaturan & Keandalan

**FR-08: Folder penyimpanan**
- **Input:** Pilihan folder (Storage Access Framework)
- **Proses:** Simpan preferensi; buat subfolder per platform **[?]**
- **Output:** File hasil masuk ke folder pilihan
- **Aturan:** Default: Download/Nido

**FR-09: Update engine yt-dlp**
- **Input:** Ketuk "Perbarui engine"
- **Proses:** Unduh versi yt-dlp terbaru, ganti engine aktif
- **Output:** Versi engine baru tampil di Pengaturan
- **Aturan:** Gagal update → engine lama tetap dipakai

**FR-10: Penanganan error**
- **Input:** Kegagalan extractor/jaringan/penyimpanan
- **Proses:** Petakan error teknis ke pesan Bahasa Indonesia + saran tindakan
- **Output:** Pesan jelas + tombol "Coba lagi" / "Perbarui engine"
- **Aturan:** Detail teknis tersedia di log untuk debugging

**FR-11: Mode lanjutan (masuk MVP, tersembunyi)**
- **Input:** Resolusi manual, subtitle, cookies dari login pengguna sendiri
- **Proses:** Teruskan sebagai argumen yt-dlp
- **Output:** Unduhan sesuai opsi
- **Aturan:** Cookies hanya dari akun pengguna sendiri, disimpan lokal

## 5. Non-Functional Requirements

### Performa
- Layar utama tampil < 1 detik setelah dibuka
- Pratinjau metadata muncul < 5 detik pada jaringan normal
- Antrean tetap responsif untuk ≥50 item

### Keamanan & Privasi
- Tanpa akun, tanpa login wajib, tanpa tracker/iklan
- Unduhan langsung dari platform ke perangkat (tanpa server perantara)
- Cookies (bila fitur ada) hanya tersimpan lokal di perangkat

### Kompatibilitas
- **Android** (min. Android 8/9 **[?]**), arm64-v8a sebagai target utama; universal APK sebagai cadangan
- Bahasa antarmuka: Bahasa Indonesia (Inggris menyusul)

### Usability
- Alur utama ≤3 ketukan dari Share
- Mode gelap mengikuti sistem
- Semua teks error dan bantuan berbahasa Indonesia
- **Desain: Material You ramah** — fondasi Material 3/Dynamic Color, kartu membulat, preset besar, font Plus Jakarta Sans. Sumber kebenaran visual: `DESIGN.md` di root proyek Nido.

## 6. Out of Scope & Dependensi

### Out of Scope (Tidak di V1)
- iOS, desktop, dan web — menyusul setelah Android stabil, bukan bagian MVP
- Mengunduh konten berbayar/DRM (Netflix, Spotify Premium, dll.) — tidak didukung yt-dlp dan tidak akan diakali
- Akun pengguna, sinkronisasi cloud, server backend sendiri
- Editor video / pemotong klip
- Monetisasi — Nido **gratis dan open-source**; tidak ada iklan, paywall, atau fitur berbayar. Donasi sukarela boleh dipertimbangkan belakangan, di luar MVP.

### Dependensi
- **yt-dlp** — engine extractor & downloader (Unlicense)
- **ffmpeg** — gabung video+audio, konversi MP3
- **aria2c** (opsional) — unduhan multi-koneksi
- **youtubedl-android / Chaquopy** — jembatan menjalankan yt-dlp di Android (cek lisensi)
- **Kotlin + Jetpack Compose** **[?]** — stack aplikasi Android yang direkomendasikan

### Risiko & Catatan Distribusi
- **Google Play:** aplikasi pengunduh YouTube berisiko ditolak/dihapus karena kebijakan Play. Rencana distribusi awal yang realistis: GitHub Releases + F-Droid, bukan Play Store.
- **Lisensi:** karena gratis & open-source dan komponen pembungkus yt-dlp di Android (youtubedl-android) berlisensi GPL-3.0, lisensi Nido yang direkomendasikan adalah **GPL-3.0** (sama seperti Seal). Konfirmasi final saat Tech Spec.
- **Distribusi:** GitHub Releases (APK arm64-v8a + universal) dan F-Droid; update lewat Obtainium/F-Droid untuk pengguna yang mau otomatis.
- **Perubahan platform:** extractor bisa rusak sewaktu-waktu saat YouTube/TikTok/IG berubah; mitigasinya update engine dari dalam aplikasi (FR-09).
- **Hak cipta:** Nido hanya alat; pengguna bertanggung jawab atas konten yang diunduh. Cantumkan disclaimer di aplikasi.

### Asumsi
- Pengguna punya koneksi internet dan ruang penyimpanan cukup
- Target awal: pengguna Indonesia, Android, non-teknis sampai menengah

---

## Pertanyaan Brainstorming (perlu keputusan ujang)

1. ~~Platform MVP~~ — **sudah diputuskan: Android dulu.**
2. ~~Model~~ — **sudah diputuskan: gratis & open-source.**
3. ~~Pembeda utama Nido~~ — **sudah diputuskan: dua-duanya. Permukaan preset simpel berbahasa Indonesia untuk pengguna awam, mode lanjutan tersembunyi untuk pengguna mahir.**
4. ~~Fitur lanjutan~~ — **sudah diputuskan: masuk MVP sebagai mode lanjutan (FR-11), bukan v1.1.**
5. **Nama & identitas:** "Nido — Nice Downloader" sudah final? Tagline?
6. ~~Arah desain~~ — **sudah diputuskan: Material You ramah; `DESIGN.md` custom Nido sudah dibuat.**
