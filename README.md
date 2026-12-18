# Kucek.in

**Aplikasi Pengelolaan Laundry dan Pelacakan Pesanan Berbasis Desktop**

Kucek.in adalah aplikasi desktop yang dirancang untuk membantu operasional usaha laundry dalam mengelola pelanggan, layanan, transaksi pesanan, pembayaran, dan laporan. Aplikasi ini dibuat menggunakan **Java** dengan **Java Swing** sebagai antarmuka pengguna serta **MySQL** sebagai basis data.

Aplikasi menyediakan dua jenis pengguna, yaitu **Admin** dan **Kasir**. Setiap peran memiliki hak akses yang disesuaikan dengan tanggung jawabnya. Dengan pengelolaan data yang terpusat, proses pencatatan transaksi dan pemantauan status laundry dapat dilakukan dengan lebih teratur.

## Anggota Kelompok

| No. | Nama Anggota | NIM |
|---|---|---|
| 1 | **Alif Taftazani Sanjaya** | F1D02410001 |
| 2 | **Gusti Ayu Marsha Widyaswari** | F1D02410007 |
| 3 | **Lalu Gede Janarung Ginawang Arkan** | F1D02410065 |
| 4 | **Mohanad R.M. Abumattar** | F1D02411002 |

## Deskripsi

Pengelolaan usaha laundry melibatkan beberapa proses yang saling berkaitan, mulai dari pencatatan pelanggan, pemilihan layanan, perhitungan biaya, pemantauan pengerjaan, hingga pembayaran dan pembuatan laporan. Jika proses tersebut dicatat secara terpisah, pengelola dapat mengalami kesulitan dalam mencari data dan memantau pesanan.

## Fitur Aplikasi

- **Login berdasarkan peran:** Admin dan Kasir memiliki hak akses yang berbeda.
- **Dashboard:** menampilkan ringkasan jumlah pelanggan, pesanan berjalan, status laundry, dan pendapatan.
- **Pengelolaan pelanggan:** menambah, melihat, mengubah, dan menonaktifkan data pelanggan.
- **Pengelolaan layanan:** Admin dapat mengatur jenis layanan, satuan kg/item, harga, biaya tambahan, dan estimasi waktu.
- **Pembuatan pesanan:** sistem menghitung biaya secara otomatis dengan aturan harga berbeda untuk layanan Reguler, Express, dan Dry Cleaning, lalu memberikan kode pesanan berurutan per hari (misalnya `KCK-20261218-0001`).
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
5. Sistem menghitung biaya berdasarkan aturan polimorfik jenis layanan (lihat bagian aturan harga), bukan satu rumus yang sama untuk semua layanan.
6. Pesanan disimpan dan memiliki status awal **Antrean**.
7. Selama proses pengerjaan, status pesanan diperbarui secara berurutan menjadi **Dicuci**, **Disetrika**, dan **Siap Diambil**.
8. Pembayaran dicatat menggunakan metode Tunai, Transfer, atau QRIS. Setelah pembayaran lunas, pesanan dapat ditandai **Sudah Diambil**.
9. Struk dapat dicetak sebagai bukti transaksi. Admin dapat memantau ringkasan transaksi melalui halaman laporan.

## Penjelasan Alur Kode

Kode program disusun dengan pemisahan tanggung jawab agar antarmuka, proses pengolahan data, dan akses database tidak tercampur dalam satu bagian.

### 1. Titik awal aplikasi (`Main.java`)

`Main.java` merupakan titik awal program. Ketika aplikasi dijalankan, bagian ini memulai proses aplikasi dan membuka tampilan awal, yaitu halaman login.

### 2. Konfigurasi dan inisialisasi database (`config/`)

- `DatabaseConnection.java` menangani pembuatan koneksi antara aplikasi Java dan MySQL berdasarkan `config/db.properties`.
- `DatabaseInitializer.java` menyiapkan database dan tabel yang dibutuhkan, serta data awal seperti akun demo dan layanan awal.
- **Satu-satunya sumber skema adalah `database/kucekin.sql`.** Maven mengemas file yang sama sebagai resource `/db/kucekin.sql`, dan `DatabaseInitializer` membacanya saat aplikasi pertama kali dijalankan. Jangan menyalin definisi tabel ke Java; ubah file SQL tersebut saja. File yang sama juga dapat dijalankan manual di MySQL.

### 3. Model data (`model/`)

Package `model` berisi class yang merepresentasikan objek dan data dalam sistem, misalnya `User`, `Customer`, `LaundryService`, `Order`, `OrderDetail`, dan `Payment`.

Class pendukung seperti `UserRole`, `ServiceType`, `OrderStatus`, `PaymentStatus`, `PaymentMethod`, dan `PricingUnit` digunakan untuk merepresentasikan pilihan atau status yang memiliki nilai tertentu. `ServiceType` adalah enum (`REGULAR`, `EXPRESS`, `DRY_CLEANING`) yang membuat subclass `LaundryService` yang tepat dari nilai database. `OrderStatus.next()` dan `OrderStatus.canMoveTo(...)` memastikan status hanya maju satu tahap dan `Sudah Diambil` adalah status akhir.

Hak akses dinyatakan secara polimorfik pada `User`: `canManageUsers()`, `canViewReports()`, `canDeleteCustomer()`, dan `canManageServices()`. `Administrator` mengizinkan semuanya, sedangkan `Staff` (Kasir) tidak; UI dan service memakai method tersebut, bukan memeriksa role secara tersebar.

#### Aturan harga layanan

`additionalFee` ditambahkan setelah aturan masing-masing layanan:

| Jenis | Aturan |
|---|---|
| Reguler (`RegularWash`) | Jumlah dibulatkan ke atas ke kelipatan 0,5 dengan minimum 2 satuan tertagih, lalu dikali harga satuan. |
| Express (`ExpressWash`) | Jumlah × harga satuan × 1,25 (tambahan prioritas 25%), tanpa minimum. |
| Dry Cleaning (`DryCleaning`) | Jumlah dibulatkan ke atas menjadi item utuh, lalu subtotal item ditambah 10% biaya penanganan khusus. |

Contoh harga satuan Rp10.000, biaya tambahan Rp1.000, jumlah 2,2: Reguler Rp26.000, Express Rp28.500, dan Dry Cleaning Rp34.000. Selisih aturan tersebut ditampilkan pada struk sebagai **Penyesuaian layanan** agar total dapat ditelusuri.

### 4. Akses database (`dao/`)

DAO (*Data Access Object*) menjadi penghubung antara proses aplikasi dan database. Setiap DAO menangani kelompok data tertentu:

- `UserDAO.java`: data pengguna dan autentikasi.
- `CustomerDAO.java`: data pelanggan.
- `ServiceDAO.java`: data layanan laundry.
- `OrderDAO.java`: data pesanan dan detail pesanan.
- `PaymentDAO.java`: data pembayaran.
- `ReportDAO.java`: pengambilan data untuk laporan.

Dengan pemisahan ini, perintah untuk mengambil, menambah, mengubah, atau menonaktifkan data dikelola pada bagian DAO, bukan ditulis langsung di komponen tampilan.

### 5. Service layer (`service/` dan `exception/`)

- `AuthService.java`: login dan pengelolaan akun Kasir, termasuk pemeriksaan hak akses.
- `OrderService.java`: pembuatan pesanan, perpindahan status berurutan, syarat lunas sebelum diambil, dan pencatatan pembayaran.
- `CustomerService.java` dan `CatalogService.java`: perubahan pelanggan/layanan beserta pemeriksaan hak aksesnya.
- `InputValidator.java`: satu tempat validasi dan normalisasi input pelanggan, layanan, pesanan, pembayaran, login, akun, jumlah, dan periode laporan. UI memanggil validator/service ini, bukan menyalin aturannya.
- `OrderCodeGenerator.java`: format kode `KCK-yyyyMMdd-0001`. Nomor urut harian direservasi di dalam transaksi pembuatan pesanan melalui tabel `order_code_sequences`, sehingga pembuatan pesanan bersamaan tidak memakai cara rawan bentrok seperti `MAX(...)+1`. Kode lama yang sudah memakai format baru ikut dihitung saat skema dijalankan.
- `PasswordUtil.java`: hashing password untuk demonstrasi perkuliahan.
- Package `exception` berisi `KucekException` dan turunannya (`ValidationException`, `AuthenticationException`, `PermissionDeniedException`, `InvalidOrderStatusException`) agar kegagalan bisnis memiliki pesan yang jelas bagi pengguna.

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

Komponen UI menerima tindakan pengguna, memanggil service layer, lalu menampilkan hasilnya. Tab Layanan, Laporan, dan Pengguna hanya ditampilkan bila method hak akses polimorfik pengguna mengizinkannya.

### 7. Utilitas tampilan dan struk (`util/`)

- `UIUtils.java` memusatkan pengaturan warna, gaya komponen, dan elemen visual agar tampilan aplikasi konsisten.
- `ReceiptPrintable.java` adalah kontrak khusus pencetakan struk pesanan.
- `ReceiptPrinter.java` memformat struk lebar 42 karakter (dapat diuji tanpa printer fisik melalui `formatReceipt(...)`), membungkus teks panjang, menangani nilai kosong, menampilkan penyesuaian layanan, lalu mencetak melalui dialog printer.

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
│   ├── PricingUnit.java, ServiceType.java
│   ├── Order.java, OrderDetail.java, OrderStatus.java
│   └── Payment.java, PaymentStatus.java, PaymentMethod.java
├── exception/
│   ├── KucekException.java, ValidationException.java
│   ├── AuthenticationException.java, PermissionDeniedException.java
│   └── InvalidOrderStatusException.java
├── service/
│   ├── AuthService.java, OrderService.java
│   ├── CustomerService.java, CatalogService.java
│   ├── InputValidator.java, OrderCodeGenerator.java
│   └── PasswordUtil.java
├── ui/
│   ├── LoginFrame.java, MainFrame.java, DashboardPanel.java
│   ├── CustomerPanel.java, ServicePanel.java, OrderPanel.java
│   └── PaymentPanel.java, ReportPanel.java, UserManagementPanel.java
└── util/
    ├── UIUtils.java
    ├── ReceiptPrintable.java
    └── ReceiptPrinter.java
```

`database/kucekin.sql` adalah satu-satunya sumber skema. Inisialisasi otomatis membacanya (sebagai resource `/db/kucekin.sql` pada hasil build Maven), dan file yang sama dapat dijalankan manual di MySQL bila diperlukan.

## Menjalankan Test

Unit test JUnit 5 berada di `src/test/java` dan tidak membutuhkan MySQL, GUI, atau printer fisik:

```bash
mvn test
```

Test mencakup aturan harga polimorfik, hak akses, transisi status, validasi dan exception khusus, pemetaan `ServiceType`, format kode pesanan, format struk, `AuthService`/`OrderService` dengan store palsu, serta pemisahan statement pada skema kanonis.
