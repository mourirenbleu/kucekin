# Kucek.in

**Aplikasi Pengelolaan Laundry dan Pelacakan Pesanan Berbasis Desktop**

Proyek Java Swing + MySQL ini berisi fitur utama yang sudah dapat dicoba:

- Login Admin dan Kasir dengan hak akses berbeda.
- Dashboard jumlah pelanggan, pesanan berjalan, status laundry, dan pendapatan.
- CRUD data pelanggan.
- Pengelolaan jenis layanan, satuan kg/item, harga, biaya tambahan, serta estimasi waktu (Admin).
- Pembuatan pesanan dengan kalkulasi biaya otomatis.
- Pelacakan tahap Antrean, Dicuci, Disetrika, Siap Diambil, dan Sudah Diambil.
- Pencatatan pembayaran Tunai, Transfer, atau QRIS.
- Cetak struk melalui printer yang tersedia di komputer.
- Laporan pendapatan berdasarkan tanggal dan ringkasan status pesanan (Admin).
- Manajemen akun Kasir (Admin).

## 1. Persiapan

Pastikan komputer memiliki:

1. **JDK 17 atau lebih baru**.
2. **MySQL Server 8 atau lebih baru**, dalam keadaan aktif.
3. **Apache Maven**.

## 2. Konfigurasi database

Buka file `config/db.properties`, kemudian sesuaikan dengan MySQL lokal Anda:

```properties
db.host=localhost
db.port=3306
db.name=kucekin
db.username=root
db.password=
```

Isi `db.password` dengan password MySQL Anda. Aplikasi akan membuat database `kucekin`, tabel, akun demo, dan data layanan awal secara otomatis. Akun MySQL harus memiliki hak untuk membuat database dan tabel.

## 3. Menjalankan aplikasi

Di Windows, klik dua kali `run.bat` atau buka terminal pada folder proyek dan jalankan:

```bash
mvn clean compile exec:java
```

Di Linux/macOS:

```bash
./run.sh
```

Anda juga dapat membuka folder ini sebagai **Maven Project** di IntelliJ IDEA, NetBeans, atau VS Code dengan Java Extension Pack. Tunggu Maven mengunduh MySQL Connector/J, lalu jalankan class `com.kucekin.Main`.

## 4. Akun login demo

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Kasir | `kasir` | `kasir123` |

Ubah password akun demo sebelum aplikasi digunakan untuk data sungguhan. Hash SHA-256 pada proyek ini hanya untuk kebutuhan demonstrasi perkuliahan, belum merupakan rancangan autentikasi produksi.

## 5. Folder Assets

Gambar dummy sudah disediakan pada folder `Assets`:

- `Assets/logo.png`
- `Assets/login-illustration.png`

Ganti kedua file tersebut dengan gambar desain Anda, tetapi pertahankan nama file agar langsung terbaca aplikasi. Folder `Assets` di root proyek akan diprioritaskan. Gambar juga disertakan pada `src/main/resources/Assets` sebagai fallback.

## 6. Palet warna antarmuka

Antarmuka menggunakan palet warna merek berikut agar seluruh halaman memiliki identitas visual yang konsisten:

| Warna | Kode | Penggunaan |
|---|---|---|
| Sky Blue | `#A9DDF2` | Warna dasar workspace dan identitas latar aplikasi |
| Royal Blue | `#477DB8` | Header utama, navigasi aktif, tombol utama, dan ikon |
| Amber | `#FFBD59` | Aksen navigasi, garis penanda, tombol keluar, dan informasi penting |

Tampilan sengaja tidak didominasi putih: halaman menggunakan Sky Blue, kartu memakai turunan biru muda, dan Royal Blue menjadi warna utama navigasi. Putih hanya digunakan seperlunya pada teks kontras dan bidang input agar tetap nyaman dibaca. Header dashboard/login memakai ilustrasi laundry yang tersedia di folder `Assets`. Ikon navigasi dan ringkasan dibuat secara vektor langsung di Java sehingga tidak memerlukan library ikon eksternal. Definisi seluruh warna dan gaya komponen terpusat di `UIUtils.java`.

## 7. Struktur source code

```text
src/main/java/com/kucekin/
├── Main.java
├── config/
│   ├── DatabaseConnection.java
│   └── DatabaseInitializer.java
├── dao/
│   ├── UserDAO.java
│   ├── CustomerDAO.java
│   ├── ServiceDAO.java
│   ├── OrderDAO.java
│   ├── PaymentDAO.java
│   └── ReportDAO.java
├── model/
│   ├── User.java, Administrator.java, Staff.java, UserRole.java
│   ├── Customer.java
│   ├── LaundryService.java, RegularWash.java, ExpressWash.java, DryCleaning.java
│   ├── PricingUnit.java
│   ├── Order.java, OrderDetail.java, OrderStatus.java
│   └── Payment.java, PaymentStatus.java, PaymentMethod.java
├── service/
│   └── PasswordUtil.java
├── ui/
│   ├── LoginFrame.java, MainFrame.java, DashboardPanel.java
│   ├── CustomerPanel.java, ServicePanel.java, OrderPanel.java
│   └── PaymentPanel.java, ReportPanel.java, UserManagementPanel.java
└── util/
    ├── UIUtils.java
    ├── Printable.java
    └── ReceiptPrinter.java
```

`database/kucekin.sql` juga disediakan apabila Anda ingin membuat skema database secara manual. Umumnya file tersebut tidak perlu dijalankan karena inisialisasi otomatis sudah tersedia.

## Catatan penggunaan

- Satu pesanan saat ini memuat satu jenis layanan. Ini menjaga alur transaksi tetap sederhana dan sesuai ruang lingkup proyek awal.
- Status pesanan harus berpindah satu tahap secara berurutan. Pesanan hanya dapat ditandai Sudah Diambil setelah pembayaran lunas.
- Harga layanan disalin ke detail pesanan saat transaksi dibuat agar perubahan harga di kemudian hari tidak mengubah riwayat transaksi.
- Data pelanggan dan layanan yang sudah digunakan tidak dihapus permanen, melainkan dinonaktifkan.
- Operasi database dijalankan menggunakan `SwingWorker` pada proses UI yang sesuai agar tampilan tidak langsung terblokir saat memuat data.

## Jika gagal dijalankan

Pastikan MySQL sudah aktif, port dan kredensial di `config/db.properties` benar, JDK dan Maven sudah masuk ke PATH, serta koneksi MySQL mengizinkan pembuatan database. Pesan error saat startup akan ditampilkan di layar.
