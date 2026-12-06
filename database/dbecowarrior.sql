-- Inisialisasi database dan tabel untuk game ECO WARRIOR (TMD DPBO)
--
-- Ketentuan resmi dosen:
--   - Nama database : dbecowarrior
--   - Nama tabel    : tachievement
--   - Kolom wajib   : username, destroyer, fire, achievement
--   - Dilarang menambah/menghapus tabel maupun kolom.
--
-- Catatan: Tipe data dan constraint di bawah ini merupakan keputusan desain
-- implementasi mahasiswa (bukan ketentuan eksplisit dari file SQL dosen).

CREATE DATABASE IF NOT EXISTS dbecowarrior
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE dbecowarrior;

CREATE TABLE IF NOT EXISTS tachievement (
    username VARCHAR(50) NOT NULL PRIMARY KEY,
    destroyer INT NOT NULL DEFAULT 0,
    fire INT NOT NULL DEFAULT 0,
    achievement INT NOT NULL DEFAULT 0
);
