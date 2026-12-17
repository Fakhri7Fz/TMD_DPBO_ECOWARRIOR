# ECO WARRIOR

Game desktop untuk Tugas Masa Depan (TMD) Desain dan Pemrograman Berorientasi Objek (DPBO).

## Ringkasan proyek

Pemain mengarahkan tembakan Eco Warrior untuk menghentikan Destroyer dan memadamkan api sebelum arena dipenuhi titik api. Proyek menggunakan **Java 21, Java Swing, Java Sound, serta MySQL/MariaDB melalui JDBC** untuk menerapkan OOP dan MVP pada aplikasi dengan simulasi kontinu dan penyimpanan di luar thread antarmuka.

## Fitur dan gameplay

- **Unit dan respawn.** Eco Warrior berpatroli otomatis. Destroyer mencari petak rumput yang bisa dijangkau untuk dibakar dan berpatroli jika tidak ada target. Bunker dapat mengisi kembali slot unit setelah jeda **3 detik**, hingga **5 unit per kubu**, jika tersedia petak spawn yang valid.
- **Proyektil air.** Klik petak untuk membidik. Eco Warrior hidup terdekat akan menembak jika syarat serangan terpenuhi. Proyektil bergerak lurus, mengalahkan Destroyer yang terkena, atau memadamkan titik api.
- **Api dan regenerasi tanah.** Destroyer menyulut petak rumput dari petak di sebelahnya. Api baru muncul dari pembakaran oleh Destroyer, **bukan dari api yang merambat otomatis** ke petak tetangga. Eco Warrior mati jika menginjak petak terbakar. Setelah api dipadamkan, petak menjadi hangus, lalu memasuki fase pemulihan dan kembali hijau. Rumput baru dapat tumbuh secara berkala pada petak yang memenuhi syarat.
- **Achievement dan leaderboard.** Mengalahkan Destroyer memberi **20 poin** dan memadamkan api memberi **10 poin**. Hasil sesi ditambahkan ke total pemain; leaderboard diurutkan berdasarkan achievement tertinggi.
- **Akhir sesi.** Game Over terjadi saat waktu **90 detik** habis atau ada **15 titik api aktif**. **Play Again** memulai sesi baru dengan username yang sama setelah hasil tersimpan. **Main Menu** memuat ulang leaderboard. Saat masih bermain, **Space** menyimpan hasil sesi dan kembali ke menu tanpa layar Game Over. **F11** beralih ke atau dari layar penuh.

## Arsitektur MVP: Passive View untuk Java Swing

Pemisahan utama bukan berdasarkan jumlah kelas, melainkan **siapa yang boleh mengambil keputusan**. Model menentukan apa yang terjadi, Presenter menentukan kapan operasi dan transisi dijalankan, dan View menentukan bagaimana data ditampilkan.

| Lapisan | Tanggung jawab dan alasan pemisahan |
| --- | --- |
| **Model** | Mengelola aturan gerak, collision, proyektil, terrain, api, respawn, timer, Game Over, dan skor sesi. Model database membaca leaderboard dan mengakumulasi hasil. Model tidak bergantung pada Swing, View, atau Presenter. |
| **View** | Menyusun komponen Swing, menampilkan leaderboard dan HUD, serta menggambar arena, sprite, dan proyektil dari DTO atau snapshot. View meneruskan input tanpa menjalankan SQL, mengakses Model secara langsung, atau menentukan aturan permainan. |
| **Presenter** | Menerima aksi View, memvalidasi input, mengoordinasikan sesi dan layanan pendukung, memanggil operasi Model, serta mengirim data ke View. Presenter tidak menggambar arena atau mengelola komponen Swing. |

Passive View di sini **disesuaikan untuk Swing**, bukan salinan contoh PHP/HTML di modul. Mengisi `JTable`, mengiterasi snapshot, memilih frame sprite, dan memetakan klik ke petak adalah pekerjaan tampilan. Aturan tembakan, benturan, dan skor tetap di Model. Snapshot dan DTO tidak memberi View akses ke objek simulasi yang bisa diubah.

[`Main`](src/ecowarrior/Main.java) menjadi *composition root*. Paket tema dimuat sebelum UI dijadwalkan di *Event Dispatch Thread* (EDT). Di EDT, `Main` merakit implementasi konkret dan membuka jendela. Panel tidak perlu membuat Presenter sendiri, dan Presenter menerima Model serta View sebagai dependensi.

### Kontrak antarkomponen

#### View dan Presenter

| Kontrak dan arah | Implementasi ← pemakai | Fungsi dan alasan |
| --- | --- | --- |
| [`MenuActions`](src/ecowarrior/presenter/MenuActions.java) · View → Presenter | `MenuPresenter` ← `MenuPanel`, `GameplayPlaceholderPanel` | Meneruskan Play, Quit, dan kembali dari placeholder. Panel tidak perlu mengetahui validasi atau cara menyiapkan sesi. |
| [`GameActions`](src/ecowarrior/presenter/GameActions.java) · View → Presenter | `GamePresenter` ← `GamePanel`, `GameOverPanel`, `MainFrame` | Meneruskan klik petak, Space, Play Again, Main Menu, dan penutupan jendela. Klik dikirim sebagai kolom dan baris, bukan sebagai objek Swing. |
| [`AppViewContract`](src/ecowarrior/view/AppViewContract.java) · Presenter → View | `MainFrame` ← `MenuPresenter`, `GamePresenter` | Menyediakan operasi navigasi, pembaruan tema dan snapshot, leaderboard, hasil dan status simpan, pesan kesalahan, serta penutupan UI. Presenter tidak perlu tahu cara `CardLayout` mengganti panel. |

#### Presenter dan operasi aplikasi

| Kontrak dan arah | Implementasi ← pemakai | Fungsi dan alasan |
| --- | --- | --- |
| [`GameSessionControl`](src/ecowarrior/presenter/GameSessionControl.java) · antarpresenter | `GamePresenter` ← `MenuPresenter` | Hanya `startGame` dan `onQuitClicked`. Presenter menu tidak perlu akses ke tembakan, Space, atau Play Again. |
| [`AchievementStore`](src/ecowarrior/model/AchievementStore.java) · Presenter → Model | `AchievementModel` ← `MenuPresenter`, `GamePresenter` | Membaca leaderboard, memeriksa dan membuat username, serta mengakumulasi hasil. Query dan koneksi tetap menjadi detail Model database. |
| [`GameSimulation`](src/ecowarrior/model/GameSimulation.java) · Presenter/loop → Model | `GameWorld` ← `GamePresenter`, `GameLoop` | Reset memakai `ArenaRules`, update, perintah tembakan, pembacaan snapshot dan status Game Over, pengambilan event, serta jumlah api aktif. Pemanggil tidak perlu mengetahui koleksi entitas atau algoritma simulasi. |

Interface dibuat pada batas komunikasi yang membutuhkan kontrak. Entitas seperti `Fire` dan helper seperti `UnitMovement` tidak perlu memiliki interface tersendiri.

### Alur komunikasi

#### 1. Main Menu dan mulai sesi

Menu tampil sebelum query leaderboard selesai. `MenuPresenter` membaca data pada worker dan memperbarui tabel di EDT. Saat Play ditekan, spasi di awal dan akhir username dibuang. Username yang kosong atau melebihi 50 karakter ditolak. Username baru dibuat dengan statistik nol; username yang sudah ada dipakai kembali.

```mermaid
sequenceDiagram
    actor U as Pemain
    participant V as MenuPanel
    participant M as MenuPresenter
    participant D as AchievementModel (AchievementStore)
    participant P as GamePresenter
    participant S as GameWorld (GameSimulation)
    participant W as MainFrame (AppViewContract)
    participant L as GameLoop
    U->>V: Isi username dan tekan Play
    V->>M: MenuActions.onPlayClicked
    M->>M: Validasi username pada EDT
    alt Username valid
        M->>D: isUsernameExists pada worker database
        opt Username belum terdaftar
            M->>D: createPlayer pada worker yang sama
        end
        alt Persiapan database berhasil
            M->>P: GameSessionControl.startGame (EDT)
            P->>P: Undi tema untuk sesi baru
            P->>S: Reset dengan ArenaRules tema dan ambil snapshot awal
            P->>W: Pasang tema, username, dan snapshot awal
            P->>W: showGame
            P->>L: startLoop
        else Persiapan database gagal
            M->>W: Tampilkan pesan error di EDT
        end
    else Username tidak valid
        M->>W: Tampilkan pesan validasi
    end
```

#### 2. Input dan pembaruan gameplay

Klik di luar arena tidak diteruskan. Klik dalam arena dipetakan ke petak; Model menentukan Warrior yang menembak dan memeriksa cooldown. **Space tidak dikirim sebagai operasi simulasi**: Presenter mengakhiri sesi, menyimpan hasil, lalu memuat ulang leaderboard tanpa menampilkan layar Game Over.

```mermaid
sequenceDiagram
    actor U as Pemain
    participant V as GamePanel
    participant P as GamePresenter
    participant L as GameLoop (worker)
    participant S as GameWorld (GameSimulation)
    participant W as MainFrame (AppViewContract)
    par Input pada EDT
        alt Klik dalam arena
            U->>V: Klik petak
            V->>P: GameActions.onArenaCellClicked
            P->>S: commandAttackAt
            S-->>P: Tembakan diterima atau ditolak
        else Tombol Space
            U->>V: Tekan Space
            V->>P: GameActions.onSpacePressed
            P->>L: stopLoop saat menyelesaikan sesi
        end
    and Pembaruan simulasi pada worker
        loop Selama sesi aktif
            L->>S: update dengan deltaTime
            L->>P: Callback setelah update
            P->>S: drainEvents dan getActiveFireCount
            opt Belum ada pembaruan yang menunggu EDT
                P->>S: createSnapshot
                P->>P: Jadwalkan pembaruan lewat SwingUtilities.invokeLater
                opt Di EDT, sesi masih aktif dan belum Game Over
                    P->>W: renderGame dengan snapshot
                    W->>V: renderSnapshot
                end
            end
        end
    end
```

`GameLoop` menargetkan sekitar **30 tick/detik**. Selisih waktu antartick (`deltaTime`) diukur dengan `System.nanoTime()` dan dibatasi hingga **0,1 detik** agar simulasi tidak melompat setelah jeda. Presenter membaca event audio di worker dan menjadwalkan paling banyak satu pembaruan snapshot per sesi ke EDT. Di EDT, Presenter memeriksa apakah snapshot masih berasal dari sesi aktif sebelum merender atau memproses Game Over.

#### 3. Game Over, penyimpanan, dan navigasi

```mermaid
sequenceDiagram
    actor U as Pemain
    participant S as GameWorld (GameSimulation)
    participant P as GamePresenter
    participant L as GameLoop
    participant D as AchievementModel (AchievementStore)
    participant W as MainFrame (AppViewContract)
    participant V as GameOverPanel
    participant M as MenuPresenter
    P->>S: createSnapshot pada callback loop
    S-->>P: Snapshot menandai Game Over
    P->>P: EDT mengubah fase PLAYING menjadi SAVING
    P->>L: Minta loop berhenti
    Note over P,L: Worker simpan menunggu loop selesai, bukan EDT
    P->>S: Ambil snapshot hasil akhir
    P->>W: Jadwalkan layar hasil di EDT dengan status menyimpan
    W->>V: showResult dengan snapshot akhir dan gambar arena
    P->>D: accumulateResult pada worker simpan
    D-->>P: Simpan berhasil atau gagal
    P->>W: EDT menetapkan RESULTS dan memperbarui status simpan
    W->>V: completeSave
    alt Play Again, jika simpan berhasil
        U->>V: Tekan Play Again
        V->>P: GameActions.onPlayAgainClicked
        P->>S: Reset untuk sesi baru dengan tema yang diundi lagi
    else Main Menu
        U->>V: Tekan Main Menu
        V->>P: GameActions.onMainMenuClicked
        P->>M: Muat ulang leaderboard melalui callback
        M->>D: Baca leaderboard pada worker
        M->>W: displayLeaderboard di EDT
        M-->>P: Jalankan callback setelah tabel diperbarui
        P->>W: showMenu
    end
```

Hanya transisi **`PLAYING` → `SAVING`** yang membuat worker simpan. Space, Game Over, dan permintaan tutup yang berdekatan tidak meluncurkan penyimpanan ganda. Layar hasil dijadwalkan setelah loop berhenti tanpa menunggu query selesai; tombolnya baru diperbarui setelah hasil simpan diketahui.

**Play Again** memakai username lama dan tidak menyimpan ulang hasil. **Quit** dari menu dan tombol **X** diteruskan ke Presenter sesi melalui aksi yang berbeda. Jika penyimpanan sedang berlangsung, penutupan menunggu proses yang sama.

## Kelas utama

### `model/`

| Kelas | Tanggung jawab |
| --- | --- |
| [`GameWorld`](src/ecowarrior/model/GameWorld.java) | Menjalankan aturan sesi dan menghasilkan snapshot serta event. |
| `Bunker`, `Warrior`, `Destroyer`, `Fire`, `Projectile` | Entitas dan state simulasi yang dikelola `GameWorld`. |
| `UnitMovement`, `GrassTargeting`, `TerrainGrid`, `ArenaRules` | Gerak kontinu dan reservasi petak, pencarian rute ke sisi target, pemulihan terrain, dan pembatas statis layout. |
| [`GameSnapshot`](src/ecowarrior/model/GameSnapshot.java), `GameEvent`, `AchievementRecord` | Salinan kondisi sesi untuk UI, kejadian simulasi untuk Presenter, dan DTO baris leaderboard. |
| [`AchievementModel`](src/ecowarrior/model/AchievementModel.java), [`DatabaseConnection`](src/ecowarrior/model/DatabaseConnection.java) | Operasi penyimpanan achievement dan penyedia koneksi JDBC. |

### `presenter/`

| Kelas | Tanggung jawab |
| --- | --- |
| [`MenuPresenter`](src/ecowarrior/presenter/MenuPresenter.java) | Menyiapkan pemain dan leaderboard sebelum menyerahkan awal sesi ke Presenter game. |
| [`GamePresenter`](src/ecowarrior/presenter/GamePresenter.java) | Mengoordinasikan sesi, aksi, loop, audio, penyimpanan, dan perpindahan layar. |
| [`GameLoop`](src/ecowarrior/presenter/GameLoop.java) | Memajukan simulasi sebagai `Runnable` pada worker. Tidak merender atau menjalankan SQL. |

### `view/`

| Kelas | Tanggung jawab |
| --- | --- |
| [`MainFrame`](src/ecowarrior/view/MainFrame.java) | Menjadi implementasi `AppViewContract`, memilih layar lewat `CardLayout`, memasang aksi, dan mengelola fullscreen. |
| [`MenuPanel`](src/ecowarrior/view/MenuPanel.java), [`GameplayPlaceholderPanel`](src/ecowarrior/view/GameplayPlaceholderPanel.java) | Menampilkan form dan leaderboard, serta layar cadangan bila Presenter sesi belum terhubung. |
| [`GamePanel`](src/ecowarrior/view/GamePanel.java), [`ArenaViewport`](src/ecowarrior/view/ArenaViewport.java) | Merender HUD dan arena logis **512×384**, mempertahankan rasio **4:3**, dan memetakan klik dengan memperhitungkan letterbox. |
| [`GameOverPanel`](src/ecowarrior/view/GameOverPanel.java) | Menampilkan statistik sesi, gambar arena terakhir, status penyimpanan, dan aksi yang tersedia. |

### Paket pendukung dan titik masuk

| Bagian | Kelas | Tanggung jawab |
| --- | --- | --- |
| `audio/` | [`AudioManager`](src/ecowarrior/audio/AudioManager.java) | Memutar musik dan efek melalui Java Sound. |
| `map/` | [`ArenaTheme`](src/ecowarrior/map/ArenaTheme.java), [`ThemeAssets`](src/ecowarrior/map/ThemeAssets.java), [`AssetJson`](src/ecowarrior/map/AssetJson.java) | Mendefinisikan tema, memuat gambar dan aturan layout, serta membaca JSON lokal. |
| Main | [`Main`](src/ecowarrior/Main.java) | Merakit objek konkret, memasang kontrak dan callback, lalu membuka aplikasi. |

**Audio bukan lapisan keempat MVP.** `Main` memulai musik menu. Setelah itu, Presenter meminta BGM dan SFX berdasarkan fase sesi atau `GameEvent`. `AudioManager` mengelola pemutaran dan pelepasan `Clip` pada worker sendiri, tanpa mengatur gameplay. Pada Game Over, musik aktif dihentikan dan dua efek diputar tanpa musik menu. Model hanya menghasilkan event; View tidak memutar audio.

**Map menyediakan konfigurasi, bukan algoritma simulasi.** `ArenaTheme` mendefinisikan **Tropical Island**, **Deep Forest**, dan **Palm Oil & Mining**. Presenter mengundi tema sekali per sesi baru, termasuk Play Again. `ThemeAssets` membaca manifest dan layout melalui `AssetJson`, lalu menyediakan gambar bagi View dan `ArenaRules` bagi Model. Tampilan, letak penghalang, dan lokasi tanam dapat berbeda, tetapi algoritma simulasi dan aturan skor tetap sama di `GameWorld`. Tidak ada kelas terpisah bernama `GameMap`, `ForestMap`, `TropicalMap`, `MiningMap`, atau `RandomMapSelector`.

## Struktur ZIP submission

```text
TMD_DPBO_ECOWARRIOR/
├── src/
│   └── ecowarrior/               Seluruh source Java
├── eco_warrior_assets/
│   └── assets/                   Gambar, audio, manifest, dan layout runtime
├── lib/
│   └── mysql-connector-j.jar      Driver JDBC
├── config/
│   └── db.properties.example     Contoh konfigurasi, bukan kredensial pribadi
├── database/
│   └── dbecowarrior.sql           Referensi skema untuk pengujian lokal
└── README.md
```

**Isi paket:**

- Sertakan seluruh file Java di `src/`, JAR Connector/J, contoh konfigurasi, referensi SQL lokal, dan README. SQL lokal tidak dijalankan oleh aplikasi dan tidak perlu diimpor ke database dosen.
- Pertahankan struktur relatif di dalam `eco_warrior_assets/assets/`: gambar menu dan arena, sprite, efek, WAV BGM/SFX, manifest tema, serta ketiga layout JSON. Loader juga mengambil gambar melalui kunci manifest dan layout, termasuk variasi terrain dan gambar cadangan. Jangan meratakan atau mengganti nama path.

**Tidak masuk ZIP:** `build/`, `out/`, file `*.class`, `.git/`, `.idea/`, `.vscode/`, file `*.iml`, log, cache, file sementara, `Ketentuan/`, serta `config/db.properties` pribadi. Folder `preview/` dan `tools/` dalam paket aset, dua OGG sumber, dan dokumentasi pengembangan bukan dependensi runtime. Tautan ke `ASSETS.md` pada bagian kredit adalah referensi repositori, bukan file yang harus ada di ZIP.

ZIP membawa **source Java, bukan hasil kompilasi**. Dosen mengompilasi source dengan JDK 21; folder `build/` akan dibuat pada saat mengikuti panduan di bawah.

## Database

Skema yang digunakan adalah database **`dbecowarrior`**, tabel **`tachievement`**, dengan kolom **`username`**, **`destroyer`**, **`fire`**, dan **`achievement`**. Pada [skema lokal](database/dbecowarrior.sql), `username` adalah `VARCHAR(50)` sekaligus primary key; tiga kolom lainnya bertipe integer. `AchievementModel` mengakses database melalui **JDBC dengan MySQL Connector/J** dan memakai `PreparedStatement`. Saat sesi selesai, query menambahkan jumlah Destroyer, Fire, dan poin sesi ke nilai lama, lalu memeriksa bahwa tepat satu baris diperbarui.

### Konfigurasi koneksi

[`DatabaseConnection`](src/ecowarrior/model/DatabaseConnection.java) memilih nilai **per pengaturan** dengan urutan: **environment variable nonkosong → `config/db.properties` → default lokal**.

| Pengaturan | Environment variable | Kunci pada file properti | Default lokal |
| --- | --- | --- | --- |
| URL JDBC | `ECOWARRIOR_DB_URL` | `db.url` | `jdbc:mysql://localhost:3306/dbecowarrior?useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true` |
| Username | `ECOWARRIOR_DB_USER` | `db.user` | `root` |
| Password | `ECOWARRIOR_DB_PASSWORD` | `db.password` | Kosong |

File `config/db.properties` **opsional**. Jika koneksi berbeda dari default lokal, isi environment variable atau salin [contoh konfigurasi](config/db.properties.example) menjadi `config/db.properties` pada mesin sendiri. Default `root` dengan password kosong hanya untuk konfigurasi lokal yang sesuai, bukan asumsi tentang akun dosen.

Untuk database yang disediakan dosen, sesuaikan alamat server dan akun melalui konfigurasi, **tanpa mengubah source code atau skema**. Tetap gunakan `dbecowarrior.tachievement` dengan empat kolom di atas. Jangan impor skrip database lokal ke server dosen. Aplikasi tidak menginstal server database; skrip SQL hanya untuk menyiapkan database uji sendiri. Jangan sertakan konfigurasi yang berisi kredensial pribadi.

## Compile dan jalankan di Windows PowerShell

Prasyarat: **JDK 21** (`javac` dan `java` tersedia di PATH), [MySQL Connector/J](lib/mysql-connector-j.jar), serta server MySQL/MariaDB yang dapat diakses. Setelah ZIP diekstrak, buka PowerShell di **folder `TMD_DPBO_ECOWARRIOR/` yang berisi `src/`, `lib/`, dan `eco_warrior_assets/`**. Jalankan kedua perintah dari sana agar classpath, aset, dan konfigurasi relatif dapat ditemukan. IntelliJ IDEA tidak diperlukan.

```powershell
New-Item -ItemType Directory -Force -Path 'build' | Out-Null

$sources = @(Get-ChildItem -LiteralPath 'src' -Recurse -Filter '*.java' -File |
    Sort-Object FullName | ForEach-Object FullName)

javac --release 21 -encoding UTF-8 -cp 'lib/mysql-connector-j.jar' -d 'build' @sources
if ($LASTEXITCODE -ne 0) { throw 'Kompilasi gagal.' }

java -cp 'build;lib/mysql-connector-j.jar' ecowarrior.Main
```

Perintah pertama membuat `build/` jika belum ada. `Get-ChildItem` mengumpulkan seluruh source Java. `javac` mengompilasinya ke `build/`, lalu `java` menjalankan `ecowarrior.Main`. Pertahankan JAR JDBC di classpath kedua perintah dan tambahkan `build/` pada classpath saat menjalankan aplikasi.

## Kredit aset

Struktur aset dan format layout dijelaskan di [ASSETS.md](eco_warrior_assets/ASSETS.md).

Aset audio berikut berasal dari kreator masing-masing dan bukan karya orisinal ECO WARRIOR.

| Aset / penggunaan dalam game | Judul aset asli | Kreator | Sumber | Lisensi |
| --- | --- | --- | --- | --- |
| `menu_bgm.wav` — musik Main Menu | Town Theme RPG | [cynicmusic](https://cynicmusic.com/) / [Pixelsphere](https://pixelsphere.org/) | [OpenGameArt](https://opengameart.org/node/20593) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| `battle_bgm.wav` — musik gameplay | Battle Theme A | [cynicmusic](https://cynicmusic.com/) / [Pixelsphere](https://pixelsphere.org/) | [OpenGameArt](https://opengameart.org/content/battle-theme-a) | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| `warrior_shoot.wav` — tembakan air | Laser Fire | dklon | [OpenGameArt](https://opengameart.org/content/laser-fire) | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| `button_click.wav`, `warrior_death.wav`, `destroyer_death.wav` — klik dan kematian unit | 8-Bit Sound Effects Library (efek pilihan) | [Little Robot Sound Factory](https://opengameart.org/users/little-robot-sound-factory) | [OpenGameArt](https://opengameart.org/content/8-bit-sound-effects-library) | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| `destroyer_ignite.wav` — awal penyalaan | Lighter | yuliana-yurukova | [Pixabay](https://pixabay.com/sound-effects/lighter-272042/) | [Pixabay Content License](https://pixabay.com/service/license-summary/) |
| `fire_extinguishing.wav` — api padam | Fire Extinguishing | MUSICHOLDER | [Pixabay](https://pixabay.com/sound-effects/film-special-effects-fire-extinguishing-212651/) | [Pixabay Content License](https://pixabay.com/service/license-summary/) |
| `fire_burning.wav` — suara latar api aktif | Belum diketahui | Belum dikonfirmasi | Dua kandidat: [Fire loop](https://pixabay.com/id/sound-effects/film-efek-khusus-fire-loop-97268/) oleh -Patrick- dan [Lit Fireplace](https://pixabay.com/sound-effects/household-lit-fireplace-6307/) oleh lurpsis | **Sumber dan lisensi file lokal belum terkonfirmasi** |
| `gameover_main.wav` — efek Game Over utama | FX- GAME OVER | Mori_sound | [Pixabay](https://pixabay.com/sound-effects/technology-fx-game-over-497165/) | [Pixabay Content License](https://pixabay.com/service/license-summary/) |
| `gameover_meme.wav` — lapisan meme Game Over | Hey Antek Antek Asing Prabowo | Pemegang hak belum terverifikasi | [MyInstants](https://www.myinstants.com/en/instant/hey-antek-antek-asing-prabowo-50390/) | **IZIN BELUM TERKONFIRMASI** — [ketentuan situs](https://www.myinstants.com/en/terms_of_use.html) tidak mengonfirmasi izin distribusi klip dalam game |

Dua musik OGG asli tetap ada di repositori. Game menggunakan salinan WAV PCM 16-bit yang dikonversi dengan FFmpeg; pemutaran dilakukan oleh Java Sound tanpa memerlukan FFmpeg saat runtime.
