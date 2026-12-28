# Nido — Nice Downloader

Aplikasi downloader media Android **gratis & open-source (GPL-3.0)** berbahasa Indonesia, dengan desain **Material You** yang ramah dan proses unduhan **100% langsung di perangkat** memakai engine **yt-dlp**, **FFmpeg**, dan **aria2c**.

## Fitur Utama (MVP)
- **Unduh dalam ≤3 ketukan:** Bagikan (Share) link dari YouTube, TikTok, Instagram, X, Facebook, atau situs lain langsung ke Nido.
- **4 Preset manusiawi:** *Video Terbaik*, *Hemat Kuota* (≤720p), *Audio MP3*, dan *Tanpa Watermark* (bila didukung platform).
- **Mode Lanjutan tersembunyi:** Resolusi/format manual, subtitle otomatis, akselerasi multi-koneksi (`aria2c`), dan impor `cookies.txt` lokal.
- **Antrean & Riwayat rapi:** Unduh banyak link sekaligus (berurutan bawaan atau paralel maks. 3), jeda/lanjut/batal/ulang, pencarian riwayat, buka/bagikan/hapus.
- **Privasi penuh:** Tanpa akun, tanpa server perantara, tanpa iklan, dan tanpa SDK tracker.
- **Engine selalu mutakhir & terverifikasi:** Perbarui `yt-dlp` langsung dari menu Pengaturan tanpa update APK (terverifikasi tanda tangan OpenPGP resmi + SHA-256).

## Struktur Dokumentasi
- [PRD](.agents/1-PRD.md)
- [Tech Spec](.agents/2-TECH-SPEC.md)
- [Task List](.agents/3-TASKS.md)
- [Design System](DESIGN.md)

## Menjalankan & Build Lokal
Prasyarat: JDK 17+, Android SDK (`compileSdk 35`, `minSdk 26`), Gradle 8.8+.

```bash
# Jalankan unit test
gradle testDebugUnitTest

# Build APK Debug
gradle assembleDebug

# Jalankan Android Lint
gradle lintDebug

# Build APK Release (split arm64-v8a + universal)
gradle assembleRelease
```

## Lisensi & Disclaimer
Didistribusikan di bawah lisensi **GNU GPL-3.0** (lihat [LICENSE](LICENSE) dan [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)). Nido hanya alat bantu unduh; pengguna bertanggung jawab atas hak cipta dan izin konten yang diunduh.
