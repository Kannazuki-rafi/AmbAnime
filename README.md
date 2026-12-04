# AMBANIME - Tugas PBO Java Swing

## Identitas Mahasiswa
- **Nama**: `Rafi Akmal`
- **NIM**: `L0125124`
- **Kelas**: `C`

## Deskripsi Program
**AMBANIME** adalah aplikasi desktop berbasis **Java Swing** untuk mencatat dan mengelola daftar tontonan anime secara manual dan lokal tanpa koneksi API eksternal, dengan penyimpanan persisten ke file CSV (`my_anime_list.csv`).

### Fitur Utama
1. **Tampilan Tabel (`JTable` & `DefaultTableModel`)**:
   - Kolom: `ID | Judul Anime | Genre | Episode | Skor (1-10) | Status`
2. **CRUD Data**:
   - **Create**: Menambah entri anime baru melalui form input.
   - **Read**: Memuat seluruh daftar dari `my_anime_list.csv` ke `JTable`, dilengkapi **Search Bar real-time** berdasarkan judul dan **Filter Status**.
   - **Update**: Klik baris pada tabel untuk mengisi form, lalu perbarui episode, skor, atau status.
   - **Delete**: Menghapus anime terpilih dengan dialog konfirmasi.
3. **Nuansa MyAnimeList Lokal**:
   - **Auto-Status Update**: Jika `Episode Ditonton == Total Episode`, status otomatis berubah menjadi `Completed`.
   - **Statistik Ringkas**: Menampilkan `Total Anime`, jumlah `Completed`, dan rata-rata skor (`Mean Score`) di bagian bawah GUI.

### Penerapan Materi PBO
- **Collections**: `ArrayList<Anime>` di `AnimeManager` untuk menyimpan objek `Anime` di memori sebelum dirender ke `DefaultTableModel`.
- **File I/O Operation**: `BufferedWriter` dan `BufferedReader` (UTF-8) untuk menulis dan membaca `my_anime_list.csv`.
- **String Operation**:
  - `.trim()` untuk membersihkan spasi berlebih pada input.
  - `.replace(",", ";")` saat menyimpan ke CSV agar tanda koma pada judul/genre tidak menggeser kolom.
  - `.toLowerCase().contains()` untuk pencarian judul real-time.
  - `.split(",")` saat parsing baris CSV menjadi objek `Anime`.
- **Java Exception**:
  - `NumberFormatException` saat input episode atau skor tidak berupa angka bulat.
  - `IllegalArgumentException` untuk validasi kustom (judul/genre kosong, skor di luar 1–10, episode ditonton > total episode).
  - `IOException` saat terjadi kegagalan baca/tulis file CSV.

## Cara Menjalankan Program
Pastikan **JDK (Java Development Kit)** sudah terpasang, lalu jalankan perintah berikut dari root folder project:

```powershell
javac -encoding UTF-8 -d bin src\animelist\*.java
java -cp bin animelist.Main
```

## Screenshot GUI

### 1. Tambah ke Daftar Anime
![Tambah ke daftar anime](Tambah%20ke%20daftar%20anime.png)

### 2. Update Daftar Anime
![Update daftar anime](Update%20daftar%20anime.png)
