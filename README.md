# LakuBekas - Platform Marketplace Barang Bekas

LakuBekas adalah aplikasi Android native berbasis Kotlin & Jetpack Compose untuk jual-beli barang bekas. Aplikasi ini mendukung fitur katalog produk, negosiasi harga, transaksi transfer bank, pembuatan draf iklan luring, pencetakan kuitansi PDF, hingga manajemen panel admin.

---

## 4. Progress Mingguan (Weekly Progress)

Berikut adalah linimasa pengembangan proyek LakuBekas yang direkonstruksi secara riil berdasarkan riwayat git commit:

### 📅 Minggu 1 (3 Desember 2026 - 23 Desember 2026)

* **Inisialisasi & Setup Lingkungan** ( `7f4765f` , `98dcf95` , `4886c15` , `8a288c3` , `c1dc5fd` ): Initial commit, pembersihan file IDE, konfigurasi Gradle build, AndroidManifest, izin aplikasi, dan integrasi dependensi utama.
* **Tampilan & Tema Global** ( `e4edbcc` , `dcb27c0` , `c992609` ): Penambahan palet warna, tipografi Urbanist, Material3 Theme, aset string/drawable, ikon vektor, serta konfigurasi `.gitignore` dan ProGuard.
* **Pondasi Kode & Utilities** ( `1b48aa6` , `b22923b` ): Implementasi pengkapsulan UI State (`UiText`, `UiEvent`), utilitas format tanggal `DateFormats`, dan format mata uang Rupiah `Formatters`.

### 📅 Minggu 2 (24 Desember 2026 - 25 Desember 2026)

* **Utilitas Validasi & Keamanan Sesi** ( `f4f453c` , `29fba2a` , `ad481f2` , `38d0b0b` , `ba4c5ce` ): Validasi input formulir produk (`Validators`), pembantu `Labels` & `ImageUrl`, kompresi foto & pembacaan EXIF (`ImageCompressor`), enkripsi token `TokenCipher`, dan manajemen sesi pengguna (`SessionManager`).
* **Lapisan Jaringan (Network Layer)** ( `973e772` , `4b3ecc8` , `cddfca1` , `3eff8c7` , `f0dbf62` , `00530e2` ): Pembungkus response `ApiEnvelope` & `ApiResult`, penanganan error `SafeApiCall`, `AuthInterceptor` (JWT Bearer Token), `TokenAuthenticator` (auto refresh token), dan antarmuka Retrofit `AuthApi`, `MarketApis`, serta `TradeApis`.
* **Model Data & Penyimpanan Lokal** ( `c322011` , `3f1b9d8` , `fdc7a8d` , `70275e5` , `0bfe6d8` , `7e70aa2` ): Data model User, Product, Category, Trade, dan Transaction, `WilayahRepository` data lokasi, `DraftRepository` draf luring, dan `ReceiptRepository` pencetakan PDF kuitansi transaksi.
* **Repositori Data & Injeksi Dependensi** ( `59ff03c` , `85e6892` , `648deb3` , `7886ca2` , `e6e6306` , `9149ede` ): Penanganan gambar multipart `RepositoryUtils`, `AuthRepository`, `ProductRepository`, `CatalogRepositories`, `UserRepository`, `TradeRepositories`, `CommunityRepositories`, dan service locator `AppContainer`.
* **Sistem Komponen UI Reusable** ( `b9e7599` , `c5b25b2` , `08c945a` , `f8f7d35` , `137f2d9` , `e6d748b` , `136b79a` , `e26ff19` ): Pengembangan komponen UI modular seperti `LbTopBar`, `Avatar`, `Buttons`, `Chips`, `TextFields`, `ProductCard`, `PhotoPicker` (Kamera/Galeri), `BottomSheet` dialog, dan `StateViews`.

### 📅 Minggu 3 (26 Desember 2026 - 28 Desember 2026)

* **Arsitektur UI & Navigasi Aplikasi** ( `526944b` , `c11da64` , `0236d6f` , `4b01db5` , `90b3ad0` , `b267ee4` , `d0e4a38` , `baeb38f` ): Base ViewModel (`BaseViewModel`), helper paginasi `PagedList`, `RegionPicker` dialog, `StatusStyle`, definisi rute `Routes`, `BottomBar`, `LakuBekasNavHost`, dan `SplashScreen`.
* **Sistem Autentikasi & Onboarding** ( `29bf9e5` , `2bcfd08` , `7068248` , `4bb5ede` ): Halaman panduan `OnboardingScreen`, alur login `LoginScreen` & `LoginViewModel`, serta pendaftaran pengguna `RegisterScreen` & `RegisterViewModel`.
* **Beranda, Pencarian & Manajemen Produk** ( `b2f58d4` , `4b16c89` , `f3fd28c` , `f77a0d6` , `ff96459` , `1994000` , `5f39730` , `e47aa48` , `3458f1e` , `c325f4f` , `10096cf` ): Halaman `HomeScreen` (banner & kategori), `SearchScreen` dengan filter, `ProductDetailScreen` (carousel foto), `ProductFormScreen` (pemasangan iklan & draf luring), `MyProductsScreen`, `SellerProfileScreen`, dan `FavoritesScreen`.
* **Sistem Transaksi, Negosiasi & Alamat** ( `e06dbb4` , `3ef0939` , `a92b417` , `4027561` , `5c45473` , `3907dbc` ): Fitur negosiasi `OffersScreen`, alur pembelian `CheckoutScreen`, riwayat transaksi `TransactionsScreen`, `TransactionDetailScreen` (unggah bukti bayar), pengeditan profil `ProfileScreen`, dan pengelolaan alamat `AddressScreens`.
* **Dasbor Administrasi (Admin Panel)** ( `4b61c73` ): Modul admin untuk manajemen pengguna (`AdminUsersScreen`), manajemen kategori (`AdminCategoriesScreen`), dan ringkasan dasbor (`AdminDashboardScreen`).

### 📅 Minggu 4 (30 Desember 2026)

* **Penilaian, Notifikasi, Pengaduan & Dokumen** ( `10d9bad` , `de21587` , `57d87e8` ): Sistem ulasan & rating (`ReviewScreens`), pusat pemberitahuan (`NotificationsScreen`), fitur pengaduan barang terlarang (`MyReportsScreen` & `AdminReportsScreen`), serta halaman ketentuan & tips keamanan (`DocumentScreens` & `SafetyTipsScreen`).
* **Pengujian Unit & Pengoptimalan Akhir** ( `a7bdb30` ): Pengujian unit untuk logika validasi input `ValidatorsTest` dan pengbatasan formulir iklan `ListingValidatorsTest`.
