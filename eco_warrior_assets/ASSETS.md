# ECO WARRIOR - Dokumentasi Aset Final

Sumber data mesin: `assets/themes/props_manifest.json` (mencakup SEMUA aset, path relatif terhadap `assets/`).
`new: false` = aset lama yang dipertahankan byte demi byte. `new: true` = tambahan final.

## 1. Struktur
```
assets/characters, buildings, effects, environment, backgrounds   aset inti lama
assets/themes/<forest|tropical|mining>/ground     ground utama, variasi, material, sheet transisi
assets/themes/<tema>/burnable                     GRASS: patch (opaque) + overlay (transparan)
assets/themes/<tema>/props | decals | pads | backdrop
assets/themes/shared/burn                         SCORCHED / REGROWING tambahan
assets/themes/layouts/<tema>_layout.json          komposisi arena 16x12 yang direkomendasikan
preview/    tools/
```

## 2. Identitas tema
| Tema | Ciri | Medan khas | Landmark |
|---|---|---|---|
| Deep Forest | hijau sedang-gelap, tajuk rapat di tepi | clearing tanah, hamparan lumut | pohon besar, pakis, log, jamur |
| Tropical Island | pasir terang, pantai di sisi kiri-bawah, rumput di kanan atas | air dangkal, pasir basah, rumput tropis | kelapa, pandan, karang, kerang |
| Palm Oil & Mining | tanah cokelat/laterit, kebun sawit di kanan atas, tambang di kiri bawah | jalan tanah, tanah kebun, galian, kerikil | sawit, ekskavator, lori di rel, batubara |

## 3. Ground
- `<tema>_ground_main` : GREEN_TERRAIN. `<tema>_ground_b..f` : variasi, tepi 2 px identik dengan main sehingga aman dicampur. Disarankan 15-25% sel.
- Material seamless: forest_dirt, forest_moss, tropical_wetsand, tropical_grass, tropical_water, mining_laterite, mining_plantation_soil, mining_gravel, mining_road, mining_pit.

### Transisi (autotile)
Tiap material punya `_edges` (128x128, 16 tile) dan `_inner` (128x32, 4 tile). Digambar DI ATAS ground.
```
index = N*1 + E*2 + S*4 + W*8        (1 bila tetangga itu material yang sama; di luar arena dianggap sama)
col = index % 4 ; row = index / 4
bila index == 15 dan satu diagonal kosong: pakai _inner, col = NE 0, SE 1, SW 2, NW 3
```
Keterbatasan: satu sel hanya menangani satu sudut dalam. Hindari bentuk selebar 1 sel dengan banyak cabang diagonal.

## 4. Sistem bakar
| State | Aset |
|---|---|
| GREEN_TERRAIN | ground sesuai tema |
| GRASS | `<tema>_grass_overlay_a/b/c` (disarankan) atau `<tema>_grass_patch_a/b/c` |
| BURNING | `effects/fire.png` (4 frame 32x32, sekitar 120 ms) di atas tile GRASS |
| SCORCHED | `environment/scorched_terrain.png` (a), `scorched_b`, `scorched_c` |
| REGROWING | `environment/regrowing_terrain.png` (a), `regrowing_b`, `regrowing_c` |

- Pilih varian dari posisi sel, misalnya `(col*7 + row*13) % 3`, supaya tidak berkedip antar frame. Simpan pilihan itu selama state sel tidak berubah.
- Varian regrowing a/b/c hanya visual. Tidak ada state atau timer baru.
- Opsional: `shared/burn/scorched_edges|inner` dan `regrowing_edges|inner` untuk tepi halus (aturan index sama).

## 5. Bunker pad (tidak diubah)
Bunker 64x64 = 2x2 sel. Pad 4x4 sel dengan kiri-atas di (sel bunker - 1, - 1): 2x2 tengah tile C, ring memakai N, S, W, E (diulang 2x) dan 4 sudut.
`<tema>_bunker_pad_set.png` = 9-slice 3x3, slice di `(col*32,row*32)`. `_4x4.png` = siap pakai. `_bunker_pad.png` = tile tengah.
Pad hanya untuk Eco Bunker. Pad Destroyer Bunker tidak dibuat.

## 6. Urutan gambar
1. ground  2. terrain (autotile)  3. decals  4. state sel (scorched/regrowing/grass)  5. pad  6. props  7. bunker  8. unit  9. fire  10. proyektil/UI

Semua props dan decals murni dekorasi: tanpa collision dan tanpa efek pathfinding.
**Aturan wajib:** jangan gambar prop/decal yang bbox-nya mengenai sel dengan state selain GREEN_TERRAIN, atau sel bunker.

## 7. Layout JSON
`ground[row][col]` = key manifest; `terrain[]` = `{key, tile:[col,row], cell:[col,row]}`; `decals/pads/props[]` = `{key, x, y}` (piksel kiri-atas pada arena 512x384).
Objek boleh melewati tepi arena (dipotong). Untuk render tile 40 px, kalikan semua koordinat dan ukuran dengan 1,25 memakai nearest-neighbor, atau render di 512x384 lalu skala sekali ke 640x480.
`bunkers_assumed` (Eco (1,1), Destroyer (13,9)) mengikuti preview Batch 0; sesuaikan dengan posisi di kode. `sample_grass_cells` hanya contoh preview, BUKAN data gameplay.

Saran komposisi: tengah arena (kolom 3-12, baris 2-9) dibiarkan kosong kecuali decal tipis; objek besar di sel tepi; satu landmark besar per map.

## 8. Cara pakai kategori
ground / ground_variant / ground_material: tile lantai. terrain_autotile / burn_autotile: sheet transisi. decal: lantai transparan (rel dan jejak ban sengaja menyentuh tepi agar tersambung).
prop: objek dekoratif, anchor = tengah kanvas. burnable / burnable_overlay: state GRASS. backdrop: area di luar arena bila jendela lebih besar dari arena.

## 9. Aset lama yang tetap dipakai
Karakter (sheet + 24 frame), dua bunker, fire, terrain lama di `environment/`, `backgrounds/main_menu_bg.png`, 3 ground utama, 9 file pad, 37 props.
Frame karakter: baris 0 DOWN, 1 LEFT, 2 RIGHT, 3 UP; kolom 0 idle, 1-2 langkah; siklus 1-0-2-0.
Beberapa props lama berukuran 48x48, 48x32, atau 64x32 (bukan hanya 32/64); ukuran sebenarnya ada di manifest.

## 10. Membangun ulang
`python3 tools/generate_final.py && python3 tools/build_layouts_previews.py` (butuh Pillow). Generator menolak menimpa aset lama. `python3 tools/audit.py` untuk pemeriksaan.
