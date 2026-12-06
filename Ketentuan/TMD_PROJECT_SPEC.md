# GAME DESIGN DOCUMENT (GDD)

## ECO WARRIOR — TMD DPBO

**Versi:** 1.0  
**Status:** Rancangan gameplay sementara yang disepakati  
**Platform:** Desktop  
**Bahasa:** Java  
**GUI Framework:** Java Swing  
**Arsitektur:** Model–View–Presenter (MVP), Strict Passive View  
**Genre:** 2D Real-Time Tactical Defense  
**Visual:** Pixel Art, Top-Down, Grid-Based

---

## 1. Konsep Game

ECO WARRIOR adalah game 2D bertema perlindungan hutan dari ancaman Destroyer.

Terdapat dua bunker yang menghasilkan unit secara otomatis:

- **Bunker Eco Warrior:** Menghasilkan unit Warrior yang bertugas memadamkan api dan melumpuhkan Destroyer menggunakan serangan air.
- **Bunker Destroyer:** Menghasilkan unit Destroyer yang bertugas membakar hutan dan menghasilkan titik api.

Pemain tidak mengendalikan pergerakan unit secara langsung. Warrior dan Destroyer bergerak otomatis di arena. Pemain berperan menentukan prioritas target dengan mengklik Destroyer atau titik api.

Permainan berakhir ketika jumlah api aktif mencapai batas maksimum atau waktu permainan habis.

## 2. Tujuan Permainan

Pemain berusaha mendapatkan achievement sebanyak mungkin dengan:

1. Melumpuhkan Destroyer.
2. Memadamkan titik api.
3. Mencegah jumlah api aktif mencapai batas Game Over.
4. Bertahan sampai waktu permainan berakhir.

Hasil setiap sesi akan disimpan ke database dan diakumulasikan berdasarkan username.

## 3. Menu Awal

Ketika aplikasi dijalankan, sistem menampilkan menu utama.

### Komponen menu

- Judul ECO WARRIOR.
- Input username.
- Tombol Play.
- Tombol Quit.
- Tabel leaderboard yang dapat di-scroll.

### Leaderboard

Leaderboard menampilkan seluruh data dari tabel `tachievement` dengan kolom:

| Kolom       | Keterangan                                |
| ----------- | ----------------------------------------- |
| Username    | Identitas pemain                          |
| Achievement | Total skor pemain                         |
| Destroyer   | Total Destroyer yang berhasil dilumpuhkan |
| Fire        | Total titik api yang berhasil dipadamkan  |

Data diurutkan berdasarkan achievement tertinggi.

### Alur tombol Play

1. Pemain memasukkan username.
2. Pemain menekan Play.
3. Sistem memvalidasi username.
4. Jika username belum tersedia, sistem membuat record baru dengan nilai awal nol.
5. Jika username sudah tersedia, sistem menggunakan record yang sudah ada.
6. Permainan dimulai.

Username tidak boleh disimpan apabila pemain belum menekan Play.

### Alur tombol Quit

Menutup aplikasi.

## 4. Arena Permainan

### Tampilan

- Menggunakan tampilan 2D pixel art top-down.
- Arena berbasis grid persegi.
- Setiap unit menempati posisi pada grid.
- Terdapat dua bunker yang berada pada sisi berlawanan arena.
- Arena berisi tile lingkungan, unit, titik api, dan proyektil air.

### Komponen arena

1. Bunker Eco Warrior.
2. Bunker Destroyer.
3. Eco Warrior.
4. Destroyer.
5. Tile rumput/tanah.
6. Titik api.
7. Proyektil air.
8. HUD.

### HUD

Menampilkan:

- Achievement sesi saat ini.
- Jumlah Destroyer yang dilumpuhkan pada sesi saat ini.
- Jumlah Fire yang dipadamkan pada sesi saat ini.
- Waktu permainan.
- Jumlah titik api aktif.

Counter sesi tidak sama dengan nilai akumulatif yang tersimpan di database.

## 5. Aturan Unit

### 5.1 Eco Warrior

Eco Warrior adalah unit yang dihasilkan Bunker Eco Warrior.

Aturan:

- Maksimum 5 unit hidup pada satu waktu.
- Bergerak otomatis di arena.
- Pergerakan utama horizontal dan vertikal.
- Tidak dapat dikendalikan langsung oleh pemain.
- Dapat menerima perintah menyerang melalui klik mouse.
- Dapat menyerang Destroyer dan Fire menggunakan proyektil air.
- Mati apabila menginjak tile yang sedang terbakar.
- Memiliki satu hit point.
- Jika mati, bunker akan menghasilkan pengganti setelah jeda respawn.

### 5.2 Destroyer

Destroyer adalah unit yang dihasilkan Bunker Destroyer.

Aturan:

- Maksimum 5 unit hidup pada satu waktu.
- Bergerak otomatis di arena.
- Pergerakan utama horizontal dan vertikal.
- Memiliki satu hit point.
- Dapat membakar tile arena.
- Ketika akan membakar, Destroyer berhenti sejenak untuk menyalakan api.
- Proses pembakaran membutuhkan waktu sekitar 1–2 detik.
- Jika terkena proyektil air sebelum proses pembakaran selesai, Destroyer mati dan proses pembakaran dibatalkan.
- Jika mati, bunker menghasilkan pengganti setelah jeda respawn.

**Batasan versi pertama:** Destroyer belum memiliki kemampuan menyerang Warrior secara langsung.

## 6. Sistem Pergerakan

Warrior dan Destroyer bergerak otomatis.

Aturan dasar:

1. Gerakan menggunakan empat arah: atas, bawah, kiri, dan kanan.
2. Unit tidak boleh keluar dari batas arena.
3. Unit tidak boleh menempati bunker atau posisi unit lain secara bersamaan.
4. Pergerakan dilakukan berdasarkan koordinat grid.
5. Unit tidak membutuhkan kendali langsung dari pemain.

Pergerakan diagonal belum termasuk fitur versi pertama.

## 7. Sistem Pembakaran Destroyer

Pada versi pertama, Destroyer membakar tile tempatnya berhenti.

Siklus perilaku:

1. Destroyer bergerak otomatis.
2. Destroyer menunggu cooldown pembakaran.
3. Ketika cooldown selesai dan lokasi memungkinkan, Destroyer berhenti.
4. Destroyer memulai animasi/proses menyalakan api.
5. Setelah sekitar 1–2 detik, titik api dibuat.
6. Counter api aktif bertambah.
7. Destroyer kembali bergerak otomatis dan menunggu cooldown berikutnya.

Jika Destroyer mati ketika sedang menyalakan api, proses pembakaran dibatalkan.

**Pengembangan yang ditunda:**

- Destroyer mencari rumput terdekat sebagai target pembakaran.
- Rumput berubah menjadi tanah bekas terbakar.
- Rumput tumbuh kembali secara otomatis.

## 8. Sistem Target dan Serangan Warrior

### 8.1 Pemilihan Target

Pemain dapat mengklik:

- Destroyer.
- Titik api.

Sistem memilih satu Warrior hidup yang memiliki jarak paling dekat terhadap lokasi target.

Hanya satu Warrior yang menerima perintah dari satu klik.

Jika Warrior terdekat sedang memiliki target lain, target sebelumnya dapat diganti.

### 8.2 Mekanisme Serangan

- Warrior langsung menembakkan proyektil air setelah menerima perintah.
- Serangan hanya dilakukan ketika pemain mengklik target.
- Warrior tidak menembak secara otomatis tanpa perintah pemain.
- Proyektil bergerak menuju posisi target.
- Proyektil tidak mengejar target secara otomatis.
- Jika target berpindah sebelum proyektil mengenai posisinya, serangan dapat meleset.
- Jika target terkena proyektil, target langsung dihancurkan atau dipadamkan.

### 8.3 Cooldown Serangan Manual

- Tembakan pertama dapat dilakukan segera setelah pemain mengklik target.
- Terdapat cooldown manual sekitar 1–2 detik untuk membatasi spam klik.
- Klik selama cooldown manual berlangsung diabaikan.
- Perintah yang diabaikan tidak dimasukkan ke antrean.

**Catatan:** Pada versi pertama tidak digunakan auto-attack cooldown 5 detik. Serangan sepenuhnya bergantung pada perintah pemain dan cooldown manual.

## 9. Sistem Kematian dan Respawn

| Unit/Objek | Kondisi                            |
| ---------- | ---------------------------------- |
| Warrior    | Mati ketika menginjak tile api     |
| Destroyer  | Mati ketika terkena proyektil air  |
| Fire       | Padam ketika terkena proyektil air |

Aturan:

- Setiap unit hanya memiliki satu hit point.
- Unit yang mati dihapus dari arena.
- Bunker menghasilkan unit pengganti secara otomatis.
- Respawn tidak terjadi secara instan, tetapi memiliki jeda waktu.

## 10. Sistem Achievement

Achievement dihitung berdasarkan jumlah Destroyer yang berhasil dilumpuhkan dan Fire yang berhasil dipadamkan.

Formula skor sementara:

`Achievement = (Destroyer × PoinDestroyer) + (Fire × PoinFire)`

Nilai poin per Destroyer dan Fire masih perlu ditentukan.

Sistem memiliki dua jenis data:

- **Session Result:** hasil permainan yang sedang berlangsung.
- **Accumulated Result:** hasil total pemain yang tersimpan di database.

Hasil sesi ditambahkan ke hasil akumulatif pemain ketika permainan berakhir.

## 11. Kondisi Game Over

Game Over terjadi jika salah satu kondisi berikut terpenuhi:

1. Jumlah titik api aktif mencapai batas maksimum.
2. Waktu permainan habis.

Setelah Game Over:

1. Pergerakan dan aktivitas gameplay dihentikan.
2. Hasil sesi dihitung.
3. Hasil sesi disimpan dan diakumulasikan ke database.
4. Tampilan hasil permainan ditampilkan.
5. Pemain dapat kembali ke menu utama.

Tombol Space juga dapat digunakan untuk menghentikan sesi dan kembali ke menu utama sesuai ketentuan dosen.

## 12. Database

Nama database wajib:

`dbecowarrior`

Nama tabel wajib:

`tachievement`

Kolom yang wajib tersedia:

| Kolom       | Fungsi                           |
| ----------- | -------------------------------- |
| username    | Identitas pemain                 |
| destroyer   | Total Destroyer yang dilumpuhkan |
| fire        | Total Fire yang dipadamkan       |
| achievement | Total skor achievement           |

Batasan:

- Tidak boleh mengubah nama database.
- Tidak boleh mengubah nama tabel.
- Tidak boleh mengganti atau menambah kolom.
- Tidak boleh menambah tabel lain.
- Username harus unik secara logis.
- Hasil sesi harus diakumulasikan, bukan menimpa hasil sebelumnya.

Detail tipe data dan constraint akan ditentukan pada desain database karena dosen tidak memberikan file SQL terpisah.

## 13. Kontrol Pemain

| Input       | Fungsi                                                                         |
| ----------- | ------------------------------------------------------------------------------ |
| Mouse click | Memilih Destroyer atau Fire dan memerintahkan Warrior terdekat untuk menyerang |
| Space       | Menghentikan permainan dan kembali ke menu awal                                |

## 14. Prioritas Pengembangan

### Tahap 1 — Core Gameplay

Fitur yang harus diselesaikan terlebih dahulu:

1. Menu utama dan leaderboard.
2. Input username dan Play.
3. Koneksi database dan akumulasi hasil.
4. Arena grid.
5. Bunker dan unit.
6. Pergerakan otomatis.
7. Mekanisme pembakaran.
8. Klik target dan serangan proyektil air.
9. Kematian dan respawn.
10. HUD.
11. Game Over.
12. Penyimpanan hasil sesi.

### Tahap 2 — Pengembangan Tambahan

Dikerjakan hanya jika fitur inti telah berjalan:

- Destroyer mencari rumput terdekat.
- Rumput tumbuh kembali.
- Variasi animasi unit.
- Efek visual pembakaran dan pemadaman.
- Efek suara dan musik.
- Pemanfaatan achievement untuk keuntungan permainan berikutnya.

## 15. Prinsip Implementasi

- Menggunakan Java dan Java Swing.
- Menggunakan arsitektur MVP dengan pendekatan Strict Passive View sebagai keputusan desain sementara.
- View hanya menangani tampilan dan meneruskan input kepada Presenter.
- Presenter mengoordinasikan interaksi View dan Model.
- Model mengelola data serta aturan bisnis yang sesuai tanggung jawabnya.
- GameLoop menjadi komponen terpisah secara tanggung jawab untuk mengatur siklus gameplay.
- Logika gameplay dipisahkan dari rendering.
- Pembaruan komponen Swing harus memperhatikan Event Dispatch Thread (EDT).
- Skema database wajib dipertahankan sesuai ketentuan dosen.
- Kode harus dapat dijelaskan dan dipahami mahasiswa.

---

## 16. Hal yang Masih Perlu Ditentukan

1. Ukuran final arena dan ukuran tile.
2. Posisi final kedua bunker.
3. Jumlah dan distribusi tile rumput.
4. Pola pergerakan otomatis unit.
5. Aturan pemilihan tile yang boleh dibakar.
6. Cooldown pembakaran Destroyer.
7. Jeda respawn unit.
8. Cooldown manual serangan Warrior.
9. Kecepatan proyektil air.
10. Batas jumlah api aktif dan durasi permainan.
11. Formula final achievement.
12. Detail tipe data dan constraint database.
13. Mekanisme teknis GameLoop dan pembaruan UI.

Nilai numerik yang belum ditentukan harus diperlakukan sebagai parameter desain sementara, bukan requirement tetap.

**Prinsip utama:** Selesaikan seluruh fitur wajib TMD terlebih dahulu. Fitur tambahan tidak boleh menghambat penyelesaian core gameplay.
