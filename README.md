# Kucek.in

**Aplikasi Pengelolaan Laundry dan Pelacakan Pesanan Berbasis Desktop**

Kucek.in adalah aplikasi desktop yang dirancang untuk membantu operasional usaha laundry dalam mengelola pelanggan, layanan, transaksi pesanan, pembayaran, dan laporan. Aplikasi ini dibuat menggunakan **Java** dengan **Java Swing** sebagai antarmuka pengguna serta **MySQL** sebagai basis data.

Aplikasi menyediakan dua jenis pengguna, yaitu **Admin** dan **Kasir**. Setiap peran memiliki hak akses yang disesuaikan dengan tanggung jawabnya. Dengan pengelolaan data yang terpusat, proses pencatatan transaksi dan pemantauan status laundry dapat dilakukan dengan lebih teratur.

## Anggota Kelompok

| No. | Nama Anggota | NIM |
|---|---|---|
| 1 | **[Alif Taftazani Sanjaya]** | F1D02410001 |
| 2 | **[Gusti Ayu Marsha Widyaswari]** | F1D0241007 |
| 3 | **[Lalu Gede Janarung Ginawang Arkan]** | F1D02410065 |
| 4 | **[Mohanad R.M. Abumattar]** | F1D02411002 |

## Deskripsi

Pengelolaan usaha laundry melibatkan beberapa proses yang saling berkaitan, mulai dari pencatatan pelanggan, pemilihan layanan, perhitungan biaya, pemantauan pengerjaan, hingga pembayaran dan pembuatan laporan. Jika proses tersebut dicatat secara terpisah, pengelola dapat mengalami kesulitan dalam mencari data dan memantau pesanan.

## Fitur Aplikasi

- **Login berdasarkan peran:** Admin dan Kasir memiliki hak akses yang berbeda.
- **Dashboard:** menampilkan ringkasan jumlah pelanggan, pesanan berjalan, status laundry, dan pendapatan.
- **Pengelolaan pelanggan:** menambah, melihat, mengubah, dan menonaktifkan data pelanggan.
- **Pengelolaan layanan:** Admin dapat mengatur jenis layanan, satuan kg/item, harga, biaya tambahan, dan estimasi waktu.
- **Pembuatan pesanan:** sistem menghitung biaya pesanan secara otomatis berdasarkan layanan dan data transaksi.
- **Pelacakan pesanan:** status pesanan dapat dipantau melalui tahap Antrean, Dicuci, Disetrika, Siap Diambil, dan Sudah Diambil.
- **Pembayaran:** pencatatan pembayaran melalui Tunai, Transfer, atau QRIS.
- **Cetak struk:** mencetak bukti transaksi menggunakan printer yang tersedia di komputer.
- **Laporan:** Admin dapat melihat laporan pendapatan berdasarkan tanggal dan ringkasan status pesanan.
- **Manajemen akun Kasir:** Admin dapat mengelola akun Kasir.

### Tahapan transaksi

1. Pengguna menjalankan aplikasi dan masuk menggunakan akun Admin atau Kasir.
2. Sistem memeriksa username, password, dan peran pengguna.
3. Kasir memilih data pelanggan yang sudah terdaftar atau menambahkan pelanggan baru.
4. Kasir membuat pesanan dengan memilih layanan dan memasukkan jumlah atau berat sesuai satuan layanan.
5. Sistem menghitung biaya berdasarkan harga layanan dan biaya tambahan yang berlaku.
6. Pesanan disimpan dan memiliki status awal **Antrean**.
7. Selama proses pengerjaan, status pesanan diperbarui secara berurutan menjadi **Dicuci**, **Disetrika**, dan **Siap Diambil**.
8. Pembayaran dicatat menggunakan metode Tunai, Transfer, atau QRIS. Setelah pembayaran lunas, pesanan dapat ditandai **Sudah Diambil**.
9. Struk dapat dicetak sebagai bukti transaksi. Admin dapat memantau ringkasan transaksi melalui halaman laporan.

## Penjelasan Alur Kode

Kode program disusun dengan pemisahan tanggung jawab agar antarmuka, proses pengolahan data, dan akses database tidak tercampur dalam satu bagian.

### 1. Titik awal aplikasi (`Main.java`)

`Main.java` merupakan titik awal program. Ketika aplikasi dijalankan, bagian ini memulai proses aplikasi dan membuka tampilan awal, yaitu halaman login.

### 2. Konfigurasi dan inisialisasi database (`config/`)

- `DatabaseConnection.java` menangani pembuatan koneksi antara aplikasi Java dan MySQL berdasarkan konfigurasi database.
- `DatabaseInitializer.java` menyiapkan database dan tabel yang dibutuhkan, serta data awal seperti akun demo dan layanan awal.

### 3. Model data (`model/`)

Package `model` berisi class yang merepresentasikan objek dan data dalam sistem, misalnya `User`, `Customer`, `LaundryService`, `Order`, `OrderDetail`, dan `Payment`.

Class pendukung seperti `UserRole`, `OrderStatus`, `PaymentStatus`, `PaymentMethod`, dan `PricingUnit` digunakan untuk merepresentasikan pilihan atau status yang memiliki nilai tertentu. Model menjadi representasi data yang digunakan oleh bagian antarmuka dan akses database.

### 4. Akses database (`dao/`)

DAO (*Data Access Object*) menjadi penghubung antara proses aplikasi dan database. Setiap DAO menangani kelompok data tertentu:

- `UserDAO.java`: data pengguna dan autentikasi.
- `CustomerDAO.java`: data pelanggan.
- `ServiceDAO.java`: data layanan laundry.
- `OrderDAO.java`: data pesanan dan detail pesanan.
- `PaymentDAO.java`: data pembayaran.
- `ReportDAO.java`: pengambilan data untuk laporan.

Dengan pemisahan ini, perintah untuk mengambil, menambah, mengubah, atau menonaktifkan data dikelola pada bagian DAO, bukan ditulis langsung di komponen tampilan.

### 5. Logika pendukung (`service/`)

`PasswordUtil.java` menyediakan fungsi pendukung untuk proses pengolahan password, termasuk hashing yang digunakan pada proyek ini.

### 6. Antarmuka pengguna (`ui/`)

Package `ui` berisi tampilan yang berinteraksi langsung dengan pengguna:

- `LoginFrame.java`: halaman login.
- `MainFrame.java`: kerangka utama aplikasi setelah pengguna berhasil login.
- `DashboardPanel.java`: ringkasan informasi pada dashboard.
- `CustomerPanel.java`: pengelolaan pelanggan.
- `ServicePanel.java`: pengelolaan layanan.
- `OrderPanel.java`: pembuatan dan pengelolaan pesanan.
- `PaymentPanel.java`: pencatatan pembayaran.
- `ReportPanel.java`: tampilan laporan.
- `UserManagementPanel.java`: pengelolaan akun Kasir oleh Admin.

Komponen UI menerima tindakan pengguna, memanggil proses yang diperlukan, lalu menampilkan hasilnya.

### 7. Utilitas tampilan dan struk (`util/`)

- `UIUtils.java` memusatkan pengaturan warna, gaya komponen, dan elemen visual agar tampilan aplikasi konsisten.
- `Printable.java` menyediakan kontrak untuk objek atau bagian yang dapat dicetak.
- `ReceiptPrinter.java` menangani proses pencetakan struk.

## Akun Login Demo

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Kasir | `kasir` | `kasir123` |

Ubah password akun demo sebelum aplikasi digunakan untuk data sungguhan. Hash SHA-256 pada proyek ini hanya untuk kebutuhan demonstrasi perkuliahan, belum merupakan rancangan autentikasi produksi.

## Struktur Source Code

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