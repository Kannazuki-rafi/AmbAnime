# AmbAnime Perfected (with Gemini CLI)
Tidak untuk tugas kuliah karena generative ai

## Deskripsi Program
**AMBANIME (Versi Perfected)** adalah aplikasi desktop **Java Swing** dengan 2 menu utama:
1. **Menu 1 — Daftar Anime (Online / Offline)**:
   - Mengambil daftar anime terbaru dan hasil pencarian secara **online terlebih dahulu** melalui **Jikan REST API v4** (`api.jikan.moe`) dengan fallback otomatis ke **AniList GraphQL API** (`graphql.anilist.co`).
   - Jika tidak ada koneksi internet, menampilkan pesan `"anda sedang offline, berikut adalah daftar offline"` dan memuat katalog lokal dari `offline_anime_catalog.csv`.
   - Anime yang dipilih dapat langsung dipindahkan ke form **My List** dengan 1 klik, atau user dapat memilih **Tambah Manual** jika judul tidak ada di daftar.
2. **Menu 2 — Tambah & Kelola Anime (My List)**:
   - CRUD lengkap (`Tambah`, `Perbarui`, `Hapus`, `Reset Form`) dengan `JTable` dan penyimpanan ke `my_anime_list.csv`.
   - Pencarian judul *real-time*, filter status, **Auto-Status Update** (`watched == total` → `Completed`), dan statistik ringkas (`Total Anime`, `Completed`, `Mean Score`).

## Cara Menjalankan Program

```powershell
javac -encoding UTF-8 -d bin src\animelist\*.java
java -cp bin animelist.Main
```

## Screenshot GUI
