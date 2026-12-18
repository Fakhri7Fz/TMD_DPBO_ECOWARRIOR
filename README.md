# ECO WARRIOR

Game desktop untuk Tugas Masa Depan (TMD) Desain dan Pemrograman Berorientasi Objek (DPBO).

### Janji

> Saya Fakhri Fauzan dengan NIM 2501536 sebagai manusia yang berTuhan, saya mengerjakan
> evaluasi Tugas Masa Depan dalam mata kuliah Desain dan Pemrograman Berorientasi Objek
> untuk keberkahanNya maka saya tidak melakukan kecurangan seperti yang telah dispesifikasikan.
> Aamiin.

## Tentang Game

Arahkan tembakan air Eco Warrior untuk menghalau Destroyer dan memadamkan api sebelum arena dipenuhi titik api. Kedua kubu bergerak sendiri, jadi tantangannya bukan mengendalikan unit satu per satu, melainkan menentukan kapan dan ke mana harus menembak.

Setiap sesi memilih salah satu dari tiga tema arena: **Tropical Island**, **Deep Forest**, atau **Palm Oil & Mining**. Medan dan penghalangnya berbeda, tetapi tujuan dan aturan skor tetap sama.

## Pratinjau Visual

![Latar menu ECO WARRIOR dengan ilustrasi hutan](eco_warrior_assets/assets/backgrounds/main_menu_bg.png)

*Ilustrasi latar yang digunakan pada menu utama, bukan tangkapan layar aplikasi.*

## Karakter dan Gameplay

- **Eco Warrior** berpatroli otomatis. Saat pemain membidik, Warrior hidup terdekat dapat menembakkan proyektil air. Warrior mati jika menginjak petak yang sedang terbakar.
- **Destroyer** mencari petak rumput yang bisa dijangkau, lalu menyulutnya dari petak di sebelahnya. Jika tidak menemukan target, Destroyer berpatroli. Api tidak merambat sendiri ke petak lain.
- **Bunker** kedua kubu dapat menghasilkan unit pengganti setelah jeda **3 detik**, hingga **5 unit per kubu**, jika ada petak yang aman.

Isi username dan tekan **Play** untuk mulai. Username baru disimpan saat Play, bukan saat diketik; username yang sudah terdaftar digunakan kembali. Sesi berakhir ketika **90 detik** habis atau ada **15 titik api aktif**.

| Kontrol | Fungsi |
| --- | --- |
| Klik petak di arena | Bidik Destroyer atau titik api. Tembakan hanya diluncurkan jika syarat serangan terpenuhi. |
| `Space` | Akhiri sesi aktif, simpan hasil, lalu kembali ke menu tanpa layar Game Over. |
| `F11` | Masuk atau keluar dari mode layar penuh. |

## Fitur Utama

- **Tembakan air.** Proyektil melaju lurus ke petak bidikan, jadi tembakan bisa meleset jika Destroyer bergerak. Air juga bisa memadamkan api.
- **Terrain yang berubah.** Petak yang apinya dipadamkan menjadi hangus, pulih bertahap, lalu kembali hijau. Rumput baru dapat tumbuh di petak yang memenuhi syarat.
- **Achievement dan leaderboard.** Setiap Destroyer yang dikalahkan memberi **20 poin**, dan setiap api yang dipadamkan memberi **10 poin**. HUD menampilkan progres sesi; leaderboard menampilkan total lintas sesi, diurutkan berdasarkan achievement tertinggi.
- **Layar hasil.** Game Over menampilkan statistik sesi dan status penyimpanan. **Play Again** memakai username yang sama setelah hasil berhasil disimpan; **Main Menu** memuat ulang leaderboard.
- **Musik dan efek suara.** Menu dan gameplay memakai musik berbeda. Tembakan dan pemadaman punya efek suara, sementara Game Over memutar dua efek tanpa musik latar.

## Arsitektur Program

ECO WARRIOR menggunakan **Model–View–Presenter (MVP) dengan pendekatan Passive View** untuk Java Swing. Model menentukan aturan permainan, View menentukan cara menampilkannya, dan Presenter mengoordinasikan keduanya. Dengan pembagian ini, perubahan tampilan tidak perlu mengubah simulasi, dan aturan permainan tidak bergantung pada komponen Swing.

### Pembagian tanggung jawab

| Komponen | Penerapan di ECO WARRIOR |
| --- | --- |
| **Model** (`model/`) | [GameWorld](src/ecowarrior/model/GameWorld.java) menyimpan kondisi arena dan menjalankan gerak, benturan, terrain, serta skor sesi. [AchievementModel](src/ecowarrior/model/AchievementModel.java) menangani leaderboard dan akumulasi hasil melalui JDBC. |
| **View** (`view/`) | [MainFrame](src/ecowarrior/view/MainFrame.java) menampilkan panel menu, arena, dan hasil. View boleh merender sprite, mengisi tabel, dan memetakan koordinat mouse ke petak. View tidak boleh mengubah state simulasi, menentukan apakah tembakan sah, atau menjalankan SQL. |
| **Presenter** (`presenter/`) | [MenuPresenter](src/ecowarrior/presenter/MenuPresenter.java) memvalidasi username dan menyiapkan leaderboard serta data pemain. [GamePresenter](src/ecowarrior/presenter/GamePresenter.java) menangani input arena, mengatur siklus sesi, dan meneruskan snapshot serta hasil ke View. |
| **Kontrak** (interface di paket terkait) | Menentukan operasi yang boleh dipanggil antarbagian, sehingga panel tidak bergantung pada Presenter konkret dan Presenter tidak perlu mengetahui implementasi internal Model atau View. |

[Main.java](src/ecowarrior/Main.java) menjadi titik perakitan: ia membuat implementasi konkret dan menghubungkannya melalui kontrak. Panel tidak membuat Model atau Presenter sendiri.

### Kontrak dan arah komunikasi

| Arah | Kontrak dan fungsinya |
| --- | --- |
| **View → Presenter** | [MenuActions](src/ecowarrior/presenter/MenuActions.java) untuk aksi menu; [GameActions](src/ecowarrior/presenter/GameActions.java) untuk klik petak, Space, aksi layar hasil, dan penutupan jendela. |
| **Presenter → View** | [AppViewContract](src/ecowarrior/view/AppViewContract.java) untuk mengganti layar atau memperbarui leaderboard, arena, dan hasil tanpa mengatur komponen Swing satu per satu. |
| **Presenter → Model** | [GameSimulation](src/ecowarrior/model/GameSimulation.java) untuk perintah dan pembacaan kondisi simulasi, juga digunakan oleh game loop; [AchievementStore](src/ecowarrior/model/AchievementStore.java) untuk operasi data pemain dan hasil sesi. |
| **Antar-Presenter** | [GameSessionControl](src/ecowarrior/presenter/GameSessionControl.java) membatasi akses Presenter menu ke operasi mulai sesi dan keluar. |

### Contoh alur: satu klik di arena

```mermaid
sequenceDiagram
    actor Pemain
    participant V as View
    participant P as GamePresenter
    participant M as GameWorld
    participant L as GameLoop (worker)
    Pemain->>V: Klik petak arena
    V->>P: GameActions: kirim kolom dan baris
    P->>M: GameSimulation: minta tembakan
    M-->>P: Tembakan diterima atau ditolak
    Note over M,L: Pada tick berikutnya
    L->>M: Majukan simulasi dan cek benturan
    L->>P: Callback setelah tick
    P->>M: Ambil GameSnapshot jika tidak ada render yang mengantre
    M-->>P: Salinan kondisi sesi
    P->>V: AppViewContract: tampilkan snapshot di EDT
```

Saat klik, Model baru memvalidasi perintah dan membuat proyektil jika syarat terpenuhi. Akibat tembakannya, seperti Destroyer terkena atau api padam, ditentukan saat simulasi maju. [GameSnapshot](src/ecowarrior/model/GameSnapshot.java) membawa kondisi arena dan statistik agar View bisa menggambar tanpa mengakses atau mengubah `GameWorld` secara langsung.

### Simulasi, penyimpanan, dan layanan pendukung

- **Game loop dan Swing.** [GameLoop](src/ecowarrior/presenter/GameLoop.java) memajukan simulasi pada worker dengan sasaran sekitar 30 tick per detik. Selang antartick dibatasi hingga 0,1 detik agar simulasi tidak melonjak setelah jeda. Presenter membatasi pembaruan tampilan yang menunggu dan menjadwalkannya di *Event Dispatch Thread* (EDT), tempat Swing memperbarui antarmuka.
- **Penyimpanan sesi.** Presenter menghentikan loop sebelum mengambil snapshot akhir. Worker penyimpanan menambahkan hasil ke total pemain melalui `AchievementStore`, lalu status simpan diteruskan ke View di EDT. Dengan demikian, query database tidak menahan thread antarmuka.
- **Audio dan tema.** [AudioManager](src/ecowarrior/audio/AudioManager.java) memutar musik dan efek sesuai permintaan Presenter, termasuk efek dari kejadian simulasi. [ThemeAssets](src/ecowarrior/map/ThemeAssets.java) menyediakan gambar bagi View dan aturan petak bagi Model. Keduanya komponen pendukung, bukan lapisan MVP baru; aturan gameplay tetap di Model.

## Persyaratan dan Cara Menjalankan

- **JDK 21**, dengan `javac` dan `java` tersedia di PATH.
- [MySQL Connector/J](lib/mysql-connector-j.jar), sudah disertakan dalam `lib/`.
- Server **MySQL atau MariaDB** yang bisa diakses untuk membaca leaderboard dan menyimpan hasil.

### Database

Skema yang digunakan adalah database **`dbecowarrior`**, tabel **`tachievement`**, dengan kolom **`username`**, **`destroyer`**, **`fire`**, dan **`achievement`**. Pada [skema lokal](database/dbecowarrior.sql), `username` adalah `VARCHAR(50)` sekaligus primary key; tiga kolom lainnya bertipe integer. `AchievementModel` mengakses database melalui **JDBC dengan MySQL Connector/J** dan memakai `PreparedStatement`. Saat sesi selesai, query menambahkan jumlah Destroyer, Fire, dan poin sesi ke nilai lama, lalu memeriksa bahwa tepat satu baris diperbarui.

[`DatabaseConnection`](src/ecowarrior/model/DatabaseConnection.java) memilih nilai **per pengaturan** dengan urutan: **environment variable nonkosong → `config/db.properties` → default lokal**.

| Pengaturan | Environment variable | Kunci pada file properti | Default lokal |
| --- | --- | --- | --- |
| URL JDBC | `ECOWARRIOR_DB_URL` | `db.url` | `jdbc:mysql://localhost:3306/dbecowarrior?useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true` |
| Username | `ECOWARRIOR_DB_USER` | `db.user` | `root` |
| Password | `ECOWARRIOR_DB_PASSWORD` | `db.password` | Kosong |

File `config/db.properties` **opsional**. Jika koneksi berbeda dari default lokal, isi environment variable atau salin [contoh konfigurasi](config/db.properties.example) menjadi `config/db.properties` pada mesin sendiri. Default `root` dengan password kosong hanya untuk konfigurasi lokal yang sesuai, bukan asumsi tentang akun dosen.

Untuk database yang disediakan dosen, sesuaikan alamat server dan akun melalui konfigurasi, **tanpa mengubah source code atau skema**. Tetap gunakan `dbecowarrior.tachievement` dengan empat kolom di atas. Jangan impor skrip database lokal ke server dosen. Aplikasi tidak menginstal server database; skrip SQL hanya untuk menyiapkan database uji sendiri. Jangan sertakan konfigurasi yang berisi kredensial pribadi.

### Compile dan run di Windows PowerShell

Buka PowerShell dari **root proyek**, yaitu folder yang berisi `src/`, `lib/`, dan `eco_warrior_assets/`. Jalankan perintah berikut secara berurutan. Perintah ini telah diuji dengan **JDK 21.0.12** dari kondisi tanpa output kompilasi lama.

```powershell
javac -d bin -sourcepath src -cp "lib/*" src/ecowarrior/Main.java
java -cp "bin;lib/*" ecowarrior.Main
```

Perintah pertama mengompilasi aplikasi dan source yang dibutuhkannya ke `bin/`. Perintah kedua membuka aplikasi dengan hasil kompilasi dan driver JDBC di classpath. Jalankan keduanya dari root agar aset dan konfigurasi relatif bisa ditemukan. IDE tidak diperlukan.

**Isi ZIP submission:** source Java, aset runtime, driver JDBC, konfigurasi contoh, SQL referensi, dan README. Pertahankan struktur folder aslinya. Tidak perlu menyertakan `bin/`, `build/`, `out/`, file `.class`, pengaturan IDE, atau `config/db.properties` pribadi.

## Kredit dan Atribusi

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

Game menggunakan audio WAV PCM 16-bit. Musik OGG sumber dikonversi dengan FFmpeg dan tidak diperlukan saat menjalankan game; pemutaran dilakukan melalui Java Sound.
