---
version: alpha
name: Nido — Nice Downloader
description: Material You yang ramah untuk downloader Android berbahasa Indonesia; preset simpel di permukaan, mode lanjutan tersembunyi.
colors:
  primary: "#006B5E"
  on-primary: "#FFFFFF"
  primary-container: "#A7F0DD"
  on-primary-container: "#00201A"
  secondary: "#FF7A59"
  on-secondary: "#FFFFFF"
  secondary-container: "#FFDBD1"
  on-secondary-container: "#3A0B00"
  tertiary: "#3D6373"
  surface: "#F7FAF8"
  surface-container: "#FFFFFF"
  surface-container-high: "#EAF2EE"
  on-surface: "#161D1B"
  on-surface-variant: "#3F4946"
  outline: "#BFC9C5"
  error: "#BA1A1A"
  on-error: "#FFFFFF"
  success: "#1B7A43"
  dark-primary: "#7AD8C3"
  dark-on-primary: "#00382F"
  dark-surface: "#0F1513"
  dark-surface-container: "#1A211E"
  dark-on-surface: "#DEE4E1"
  dark-on-surface-variant: "#BFC9C5"
typography:
  display:
    fontFamily: Plus Jakarta Sans
    fontSize: 32px
    fontWeight: 800
    lineHeight: 1.15
  headline:
    fontFamily: Plus Jakarta Sans
    fontSize: 24px
    fontWeight: 700
    lineHeight: 1.25
  title:
    fontFamily: Plus Jakarta Sans
    fontSize: 18px
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: Plus Jakarta Sans
    fontSize: 16px
    fontWeight: 400
    lineHeight: 1.5
  body-small:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: 400
    lineHeight: 1.45
  label:
    fontFamily: Plus Jakarta Sans
    fontSize: 14px
    fontWeight: 600
    lineHeight: 1.3
  caption:
    fontFamily: Plus Jakarta Sans
    fontSize: 12px
    fontWeight: 500
    lineHeight: 1.35
rounded:
  small: 12px
  medium: 16px
  large: 24px
  extra-large: 28px
  full: 999px
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  lg: 20px
  xl: 24px
  xxl: 32px
  touch-target: 48px
motion:
  feedback: 100ms
  enter: 250ms
  exit: 150ms
---

# DESIGN.md — Nido (Nice Downloader)

> Arah desain dipilih ujang pada 28 Des 2026: **Material You ramah**.
> Fondasi: Material Design 3 / Material You (Android, Jetpack Compose), dengan kehangatan UI membulat ala aplikasi consumer.
> Satuan: 1px dalam file ini = 1dp di Android. File ini adalah sumber kebenaran visual; baca sebelum membuat/mengubah UI apa pun.

## Overview

Nido terasa seperti teman yang beresin urusan download: hangat, membulat, lega, dan berbahasa Indonesia. Satu aksi utama per layar, selalu dalam jangkauan jempol. Pengguna awam hanya melihat preset manusiawi (Video Terbaik, Hemat Kuota, Audio MP3, Tanpa Watermark); kompleksitas teknis (resolusi, codec, cookies) hidup di Mode Lanjutan yang tersembunyi di balik satu tombol.

Kepribadian: ramah, bukan norak. Warna segar, thumbnail besar, teks besar dan jelas, tanpa elemen yang menyerupai iklan atau tombol download palsu — justru hal yang membuat pengguna lari dari situs downloader.

## Colors

| Token | Nilai | Peran |
|---|---|---|
| primary | #006B5E | Tombol Download, tab aktif, aksi utama |
| primary-container | #A7F0DD | Kartu preset terpilih, banner clipboard |
| secondary | #FF7A59 | Aksen hangat: badge "Tanpa Watermark", sorotan kecil. Bukan untuk aksi utama |
| surface | #F7FAF8 | Latar layar terang |
| surface-container | #FFFFFF | Kartu di atas surface |
| surface-container-high | #EAF2EE | Isian field, chip tidak terpilih |
| on-surface | #161D1B | Teks utama |
| on-surface-variant | #3F4946 | Teks pendukung, metadata |
| error | #BA1A1A | Error dan aksi hapus |
| success | #1B7A43 | Status selesai |

Aturan:
- **Dynamic Color (Material You) aktif secara default** di Android 12+: skema warna mengikuti wallpaper pengguna, dengan warna di atas sebagai seed/fallback brand Nido. Pengguna bisa mematikan Dynamic Color di Pengaturan untuk memakai warna brand tetap.
- Mode gelap mengikuti sistem, memakai token `dark-*`. Bukan hitam pekat; permukaan gelap kehijauan lembut (#0F1513).
- Satu warna aksi per layar: primary. Secondary hanya aksen kecil, tidak pernah bersaing dengan tombol Download.
- Status tidak pernah disampaikan hanya dengan warna: selalu ada ikon + teks ("Selesai", "Gagal", "Menunggu").
- Kontras teks minimal WCAG AA (4.5:1).

## Typography

Font: **Plus Jakarta Sans** (font Indonesia, ramah dan modern), fallback Roboto/sistem. Ukuran mengikuti pengaturan font sistem Android; jangan dikunci.

- Display 32/800 — sapaan layar utama ("Mau download apa hari ini?")
- Headline 24/700 — judul layar dan judul media di pratinjau
- Title 18/700 — judul kartu dan preset
- Body 16/400 — teks utama; tidak pernah di bawah 14 untuk konten
- Label 14/600 — tombol, chip, tab
- Caption 12/500 — metadata: durasi, ukuran file, platform

Bahasa antarmuka: Bahasa Indonesia santai tapi jelas. Contoh: "Tempel link di sini", "Download", "Hemat Kuota", "Video ini privat, jadi tidak bisa diunduh." Istilah teknis (codec, bitrate, extractor) dilarang muncul di permukaan; hanya boleh di Mode Lanjutan dan log.

## Layout

- Margin sisi 20dp, jarak antar elemen kelipatan 4dp (skala spacing di token).
- Semua target sentuh minimal 48×48dp.
- **Bottom navigation** 3 tab: **Unduh, Antrean, Riwayat** (ikon + label). Pengaturan di ikon roda gigi di app bar, bukan tab keempat.
- Layar Unduh: sapaan → field tempel link besar → banner clipboard (bila ada link terdeteksi) → pratinjau media → kartu preset → tombol Download besar menempel di bawah (dalam jangkauan jempol, di atas bottom nav).
- Edge-to-edge dengan safe area: konten tidak tertutup status bar / gesture bar.
- Tablet/layar lebar: konten dibatasi lebar maksimum 640dp dan ditengahkan; tidak meregang penuh.

## Elevation & Depth

- Nido itu datar dan lembut: kedalaman datang dari perbedaan warna permukaan (surface → surface-container → surface-container-high), bukan bayangan keras.
- Bayangan hanya untuk elemen melayang: bottom sheet Mode Lanjutan, dialog, dan tombol Download yang menempel.
- Kartu preset terpilih dibedakan dengan primary-container + garis tepi primary 2dp + ikon centang, bukan bayangan.

## Shapes

- Kartu media & preset: radius 24dp (large)
- Field tempel link & tombol: radius penuh (pill) untuk tombol utama, 16dp untuk field
- Chip platform/preset kecil: pill
- Bottom sheet: radius atas 28dp
- Thumbnail: radius 16dp, rasio 16:9 untuk video, 1:1 untuk audio/cover

## Components

- **Field tempel link:** besar (min. tinggi 56dp), ikon rantai di kiri, tombol "Tempel" di kanan bila clipboard berisi URL. Placeholder: "Tempel link YouTube, TikTok, IG…"
- **Banner clipboard:** kartu primary-container, teks "Ada link di clipboard kamu" + judul domain + tombol "Pakai link ini". Bisa ditutup, tidak muncul lagi untuk link yang sama.
- **Kartu pratinjau:** thumbnail 16:9 besar, badge durasi di pojok thumbnail, judul 2 baris maks., baris metadata (platform • uploader • perkiraan ukuran).
- **Kartu preset:** grid 2 kolom, tiap kartu ikon + nama preset + keterangan satu baris ("Kualitas paling bagus", "Lebih kecil, tetap jernih", "Suara saja", "Tanpa tanda air"). Terpilih = primary-container + centang.
- **Tombol Download:** pill primary, teks putih, ikon unduh, tinggi 56dp, label dinamis: "Download Video" / "Download MP3". Satu-satunya tombol primary di layar.
- **Tombol Lanjutan:** teks kecil dengan ikon tune di bawah preset, membuka bottom sheet Mode Lanjutan (resolusi manual, subtitle, cookies). Tidak pernah lebih menonjol dari preset.
- **Item antrean:** thumbnail kecil 64dp, judul 1 baris, progress bar primary dengan persen + kecepatan + sisa waktu, tombol jeda/batal 48dp. Status dengan ikon + teks.
- **Item riwayat:** thumbnail, judul, metadata (platform • tanggal • ukuran), aksi buka/bagikan/unduh ulang/hapus lewat menu titik tiga.
- **Keadaan kosong:** ilustrasi/ikon besar lembut + satu kalimat ramah + satu aksi. Contoh Antrean kosong: "Belum ada antrean. Tempel link pertamamu, yuk."
- **Error:** kartu error-container lembut, pesan Bahasa Indonesia yang menjelaskan sebab + tombol "Coba lagi" dan, bila relevan, "Perbarui engine". Detail teknis hanya di log.
- **Snackbar:** konfirmasi singkat ("Tersimpan di Download/Nido") dengan aksi "Buka" bila relevan.

## Motion & Micro-interaction

- Umpan balik sentuh (ripple Material) dalam 100ms.
- Elemen masuk 250ms, keluar 150ms, easing Material standar. Tidak ada animasi memantul berlebihan.
- Progress unduhan bergerak halus, tidak melompat kasar.
- Hormati pengaturan "Hapus animasi" sistem.
- Haptic ringan saat unduhan selesai dan saat preset dipilih.

## Do's and Don'ts

**Do**
- Satu aksi utama per layar, besar dan dalam jangkauan jempol.
- Bahasa Indonesia santai di semua teks permukaan dan error.
- Thumbnail besar; media adalah bintangnya, bukan chrome UI.
- Dynamic Color + mode gelap mengikuti sistem.
- Status selalu ikon + teks, tidak hanya warna.

**Don't**
- Jangan tampilkan istilah teknis (codec, bitrate, format ID) di luar Mode Lanjutan.
- Jangan buat elemen yang menyerupai iklan, pop-up, atau tombol download palsu.
- Jangan pakai warna brand platform lain (merah YouTube, hitam TikTok) sebagai warna UI; logo platform hanya sebagai penanda kecil di metadata.
- Jangan kunci ukuran font; ikuti pengaturan sistem.
- Jangan taruh aksi penting di pojok atas yang jauh dari jempol.
- Jangan pakai bayangan keras atau gradasi mencolok; Nido itu lembut dan datar.

## Referensi

- Format mengikuti spesifikasi DESIGN.md (Google Stitch): token YAML + prosa.
- Pola mobile (touch target 48dp, bottom nav, safe area) mengacu pada praktik Material Design 3.
- Karakter visual adalah milik Nido sendiri; referensi eksternal hanya dipakai untuk struktur dan pola, bukan identitas brand.
