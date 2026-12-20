# Kucek.in

**Aplikasi Pengelolaan Laundry dan Pelacakan Pesanan Berbasis Desktop**

Kucek.in adalah aplikasi desktop untuk membantu operasional usaha laundry: mengelola pelanggan, layanan, pesanan, pembayaran, struk, dan laporan. Dibuat dengan **Java** dan **Java Swing** untuk antarmuka, serta **MySQL** sebagai basis data.

Aplikasi memiliki dua peran pengguna, yaitu **Admin** dan **Kasir**, dengan hak akses dan menu yang berbeda.

## Anggota Kelompok

| No. | Nama Anggota | NIM |
|---|---|---|
| 1 | **Alif Taftazani Sanjaya** | F1D02410001 |
| 2 | **Gusti Ayu Marsha Widyaswari** | F1D02410007 |
| 3 | **Lalu Gede Janarung Ginawang Arkan** | F1D02410065 |
| 4 | **Mohanad R.M. Abumattar** | F1D02411002 |

## Fitur Aplikasi

- **Login berdasarkan peran:** menu yang tampil mengikuti peran pengguna.
- **Dashboard:** jumlah pelanggan aktif, pesanan berjalan, pesanan selesai, total pendapatan, dan jumlah pesanan per tahap (Antrean, Dicuci, Disetrika, Siap Diambil).
- **Pelanggan:** tambah, ubah, cari (nama/telepon/alamat), nonaktifkan, dan aktifkan kembali pelanggan. Pelanggan yang dinonaktifkan tidak dihapus sehingga riwayat pesanannya tetap utuh.
- **Layanan (Admin):** atur nama, jenis (Reguler, Express, Dry Cleaning), satuan (kg/item), harga, biaya tambahan, estimasi hari, dan status aktif.
- **Pesanan (Kasir):** buat pesanan dengan harga yang dihitung otomatis, cari dan filter pesanan, ubah status, lihat detail, dan cetak struk.
- **Pembayaran (Kasir):** dicatat dari dialog *Detail Pesanan dan Pembayaran* di tab Pesanan, dengan metode Tunai (uang diterima dan kembalian dihitung otomatis), Transfer, atau QRIS.
- **Cetak struk:** struk lebar 42 karakter yang dicetak lewat printer di komputer, tersedia untuk pesanan yang sudah lunas.
- **Laporan (Admin):** total pendapatan dibayar dan jumlah pesanan per status untuk periode tanggal tertentu.
- **Manajemen akun Kasir (Admin):** tambah akun Kasir, reset password, dan nonaktifkan akun.

### Hak akses

| Menu / aksi | Admin | Kasir |
|---|:---:|:---:|
| Dashboard | ✔ | ✔ |
| Pelanggan (tambah, ubah, nonaktifkan) | ✔ | ✔ |
| Layanan | ✔ | – |
| Pesanan dan pembayaran | – | ✔ |
| Laporan | ✔ | – |
| Pengguna (akun Kasir) | ✔ | – |

Hak akses ditentukan secara polimorfik oleh class `User`: `canManageUsers()`, `canViewReports()`, `canDeleteCustomer()`, dan `canManageServices()`. `Administrator` dan `Staff` (Kasir) mengimplementasikannya berbeda. UI dan service memanggil method tersebut, tidak memeriksa role secara tersebar. Tab **Pesanan** ditampilkan untuk peran Kasir.

### Tahapan transaksi

1. Pengguna membuka aplikasi dan masuk dengan akun Admin atau Kasir.
2. Sistem memeriksa username, password, dan status aktif akun.
3. Kasir memilih pelanggan yang sudah terdaftar, atau menambahkannya lebih dulu di tab Pelanggan.
4. Kasir memilih layanan dan mengisi jumlah (kg atau item), serta catatan bila perlu.
5. Sistem menghitung harga sesuai aturan jenis layanan (lihat *Aturan harga*) dan memberi kode pesanan berurutan per hari, misalnya `KCK-20261218-0001`.
6. Pesanan tersimpan dengan status awal **Antrean**.
7. Status diperbarui satu tahap demi satu: **Dicuci**, **Disetrika**, lalu **Siap Diambil**.
8. Kasir mencatat pembayaran dari *Detail Pesanan dan Pembayaran*. Pesanan baru boleh ditandai **Sudah Diambil** setelah lunas.
9. Struk dapat dicetak dari kolom *Cetak Struk*. Admin memantau ringkasan lewat Dashboard dan Laporan.

### Aturan harga

`additionalFee` ditambahkan setelah aturan masing-masing layanan.

| Jenis | Aturan |
|---|---|
| Reguler (`RegularWash`) | Jumlah dibulatkan ke atas ke kelipatan 0,5 dengan minimum 2 satuan tertagih, lalu dikali harga satuan. |
| Express (`ExpressWash`) | Jumlah × harga satuan × 1,25 (tambahan prioritas 25%), tanpa minimum. |
| Dry Cleaning (`DryCleaning`) | Jumlah dibulatkan ke atas menjadi item utuh, lalu subtotal ditambah 10% biaya penanganan khusus. |

Contoh dengan harga satuan Rp10.000, biaya tambahan Rp1.000, dan jumlah 2,2: Reguler Rp26.000, Express Rp28.500, Dry Cleaning Rp34.000.

### Aturan input

- Jumlah harus lebih dari 0 dan maksimal 1000. Layanan per item harus bilangan bulat. Koma desimal (`2,5`) diterima.
- Nomor telepon berisi 8 sampai 15 digit.
- Username 3 sampai 60 karakter (huruf, angka, titik, garis bawah, tanda hubung). Password minimal 6 karakter.
- Estimasi pengerjaan layanan 1 sampai 30 hari.
- Uang tunai yang diterima tidak boleh kurang dari total pesanan.

## Teknologi dan Prasyarat

| Kebutuhan | Versi |
|---|---|
| JDK | 17 atau lebih baru |
| Apache Maven | terpasang dan masuk `PATH` |
| MySQL Server | berjalan di komputer Anda |
| Driver | `mysql-connector-j` 9.1.0 (diunduh Maven) |
| Test | JUnit 5 (`junit-jupiter` 5.11.4) |

## Menjalankan Aplikasi

1. Pastikan MySQL Server sudah berjalan.
2. Sesuaikan `config/db.properties` dengan MySQL Anda:

   ```properties
   db.host=localhost
   db.port=3306
   db.name=kucekin
   db.username=root
   db.password=
   ```

3. Jalankan salah satu:

   ```bash
   mvn clean compile exec:java     # semua sistem operasi
   run.bat                         # Windows
   ./run.sh                        # Linux / macOS
   ```

Saat pertama kali dijalankan, aplikasi membuat database dan tabel secara otomatis, lalu mengisi akun demo dan tiga layanan awal. Tidak perlu menjalankan SQL secara manual.

## Akun Login Demo

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Kasir | `kasir` | `kasir123` |

Layanan awal: **Cuci Reguler** (Rp7.000/kg, 3 hari), **Cuci Express** (Rp12.000/kg + biaya tambahan Rp3.000, 1 hari), dan **Dry Cleaning** (Rp25.000/item, 3 hari).

Ubah password akun demo sebelum aplikasi dipakai untuk data sungguhan. Hash SHA-256 pada proyek ini hanya untuk kebutuhan demonstrasi perkuliahan, belum merupakan rancangan autentikasi produksi.

## Struktur Folder

Semua kode berada langsung di bawah `src/`, dan nama package sama dengan nama foldernya.

```text
kucekin/
├── Assets/              logo.png, login-illustration.png
├── config/              db.properties (pengaturan koneksi MySQL)
├── database/            kucekin.sql (skema database)
├── src/
│   ├── Main.java        titik awal aplikasi
│   ├── db/              DatabaseConnection, DatabaseInitializer
│   ├── dao/             UserDAO, CustomerDAO, ServiceDAO, OrderDAO, PaymentDAO, ReportDAO
│   ├── model/           User, Administrator, Staff, Customer, LaundryService (+ 3 jenis),
│   │                    Order, OrderDetail, Payment, dan enum
│   ├── exception/       KucekException dan turunannya
│   ├── service/         AuthService, OrderService, CustomerService, CatalogService,
│   │                    InputValidator, OrderCodeGenerator, PasswordUtil
│   ├── ui/              LoginFrame, MainFrame, dan seluruh panel
│   └── util/            UIUtils, ReceiptPrintable, ReceiptPrinter
├── test/                unit test; susunan folder sama dengan src/
├── pom.xml
├── run.bat, run.sh
└── README.md
```

## Penjelasan Alur Kode

Kode dipisah berdasarkan tanggung jawab agar antarmuka, aturan bisnis, dan akses database tidak tercampur.

### 1. Titik awal (`src/Main.java`)

Menerapkan tampilan, menjalankan `DatabaseInitializer`, lalu membuka `LoginFrame`. Bila MySQL tidak dapat dihubungi, ditampilkan pesan *Koneksi Database Gagal*.

### 2. Koneksi dan inisialisasi database (`src/db/`)

- `DatabaseConnection` membuat koneksi berdasarkan `config/db.properties`.
- `DatabaseInitializer` membuat database, menjalankan skema, menambahkan kolom yang belum ada pada database versi lama, lalu mengisi akun dan layanan awal.
- **Sumber skema adalah `database/kucekin.sql`.** Maven mengemasnya sebagai resource `/db/kucekin.sql` dan `DatabaseInitializer` membacanya. Kolom `cash_received` dan `change_amount` pada tabel `payments` ditambahkan oleh `DatabaseInitializer`, sehingga menjalankan `kucekin.sql` secara manual saja belum memuat kedua kolom itu.

### 3. Model (`src/model/`)

- `User` (abstrak) dengan turunan `Administrator` dan `Staff`; `UserRole` menyatakan peran.
- `Customer`, `Order`, `OrderDetail`, `Payment`.
- `LaundryService` (abstrak) dengan turunan `RegularWash`, `ExpressWash`, dan `DryCleaning`. Masing-masing punya rumus `calculatePrice(...)` sendiri. `ServiceType` membuat subclass yang tepat dari nilai di database.
- Enum `OrderStatus`, `PaymentStatus`, `PaymentMethod`, `PricingUnit`. `OrderStatus.next()` dan `canMoveTo(...)` memastikan status hanya maju satu tahap, dan **Sudah Diambil** adalah status akhir.

### 4. Akses database (`src/dao/`)

| DAO | Tugas |
|---|---|
| `UserDAO` | login dan data akun |
| `CustomerDAO` | data pelanggan (nonaktif = *soft delete*) |
| `ServiceDAO` | data layanan |
| `OrderDAO` | pesanan dan detailnya, perubahan status, reservasi kode pesanan |
| `PaymentDAO` | pencatatan pembayaran |
| `ReportDAO` | data untuk Dashboard dan Laporan |

Pembuatan pesanan dan pembayaran berjalan dalam transaksi database. Nomor urut kode pesanan dipesan di dalam transaksi lewat tabel `order_code_sequences`, sehingga dua kasir yang membuat pesanan bersamaan tidak mendapat kode yang sama.

### 5. Service dan exception (`src/service/`, `src/exception/`)

- `AuthService`: login dan pengelolaan akun Kasir, termasuk pemeriksaan hak akses.
- `OrderService`: membuat pesanan, memindahkan status berurutan, mensyaratkan lunas sebelum diambil, dan mencatat pembayaran (termasuk kembalian untuk tunai).
- `CustomerService` dan `CatalogService`: perubahan pelanggan dan layanan beserta pemeriksaan hak aksesnya.
- `InputValidator`: satu tempat untuk validasi dan normalisasi input.
- `OrderCodeGenerator`: format kode `KCK-yyyyMMdd-0001`.
- `PasswordUtil`: hashing password.
- `KucekException` dan turunannya (`ValidationException`, `AuthenticationException`, `PermissionDeniedException`, `InvalidOrderStatusException`) memberi pesan kesalahan yang jelas kepada pengguna.

### 6. Antarmuka (`src/ui/`)

- `LoginFrame` dan `MainFrame` (kerangka utama dengan tab sesuai peran).
- `DashboardPanel`, `CustomerPanel`, `ServicePanel`, `OrderPanel`, `ReportPanel`, `UserManagementPanel`.

Panel menerima aksi pengguna, memanggil service, lalu menampilkan hasilnya. Operasi database dijalankan di thread latar lewat `UIUtils.runAsync`.

### 7. Utilitas (`src/util/`)

- `UIUtils`: warna, gaya komponen, ikon, dan helper tampilan agar konsisten.
- `ReceiptPrintable` dan `ReceiptPrinter`: memformat struk (dapat diuji tanpa printer lewat `formatReceipt(...)`) dan mencetaknya lewat dialog printer.

## Database

| Tabel | Isi |
|---|---|
| `users` | akun Admin dan Kasir |
| `customers` | data pelanggan |
| `services` | daftar layanan dan harga |
| `orders` | pesanan |
| `order_details` | rincian layanan per pesanan (harga disimpan sebagai snapshot) |
| `payments` | pembayaran, termasuk uang diterima dan kembalian |
| `order_code_sequences` | nomor urut kode pesanan per hari |

## Menjalankan Test

Unit test JUnit 5 berada di `test/` dan tidak membutuhkan MySQL, GUI, atau printer:

```bash
mvn test
```

Cakupan: aturan harga polimorfik, hak akses, transisi status, validasi, pemetaan `ServiceType`, format kode pesanan, format struk, `AuthService` dan `OrderService` dengan store palsu, serta pemisahan statement skema.