# RvxMusic: cara build dari HP

## Sekali doang (setup)
1. Di github.com (pakai browser), bikin repo baru, **pilih Public** (biar cek update jalan), centang "Add a README".
2. Add file > Create new file. Nama: `.github/workflows/build.yml`, paste isi `build.yml`, commit.
3. Ulangi buat `.github/workflows/buat-kunci.yml`.
4. Bikin kunci dari Codespaces, jangan lewat workflow "Buat Kunci" (workflow itu cuma jalan di repo private).
5. Settings > Secrets and variables > Actions > New repository secret:
   - `KEYSTORE_B64` = isi KEYSTORE_B64.txt
   - `KEYSTORE_PASSWORD` = isi KEYSTORE_PASSWORD.txt
6. Simpan dua file itu di tempat aman. Kalau ilang, APK baru ga bisa nimpa yang lama.

## Tiap mau build
Add file > Upload files, di kolom nama folder harus `drop/` (buka folder drop, atau pertama kali: bikin file `drop/.keep` dulu),
upload zip, commit. Selesai. APK muncul di tab **Releases**.
Pakai `arm64-v8a`; kalau ga bisa diinstall, pakai `universal`.
Batas upload lewat browser 25 MB per file.

## Biar semua fitur jalan
| Fitur | Yang perlu kamu lakuin |
|---|---|
| Putar musik, cari, download, offline | Langsung jalan |
| Playlist/library YouTube Music | Login Google di dalam app |
| Spotify Canvas / lirik Spotify | Settings > login Spotify |
| Lirik | Pilih sumber di Settings (LRCLIB, dll) |
| Terjemahan lirik AI | Masukin API key provider AI sendiri di Settings |
| Last.fm scrobble | Bikin API account di last.fm/api/account/create, callback `wordbyword://lastfm-auth`, lalu isi secret `LASTFM_API_KEY` dan `LASTFM_SECRET`, build ulang |
| ListenBrainz | Paste token dari akun ListenBrainz |
| Discord Rich Presence | Login Discord di Settings (opsional secret `DISCORD_CLIENT_ID`) |
| Listen Together | Butuh server (default server komunitas pihak ketiga) |
| Cast ke TV | HP ada Google Play Services, satu Wi-Fi sama TV |
| Kenali lagu | Izinin mikrofon |
| Login/library sync ke desktop | Izinin kamera (scan QR), satu jaringan |
| Notif pemutaran | Izinin notifikasi |
| Ga mati sendiri di background | Setelan baterai HP > RvxMusic > "Tanpa batasan" |

## Data apa yang keluar dari HP
Udah dicabut: Sentry (crash report + statistik pemakaian), iklan/banner remote, notif blog, popup donasi/review,
popup ajakan share lirik, cek update ke repo asli, cek "APK resmi".

Masih ada karena itu fiturnya (server dapet IP kamu + yang diminta):
- YouTube/Google: streaming, pencarian, login
- Penyedia lirik (LRCLIB, SimpMusic Lyrics, dll): judul/ID lagu
- SponsorBlock dan Return YouTube Dislike: ID video (kalau aktif)
- GitHub raw: config pemutar, daftar blokir artis AI, secret Spotify
- Apple Music, Tidal, Kugou, chart.simpmusic.org: artwork, lirik, dan tangga lagu
- Shazam: sidik audio, cuma pas kamu pakai kenali lagu
- Spotify, Last.fm, ListenBrainz, Discord (+ server gambar kizzy), AI, Listen Together, Google Cast: cuma kalau kamu pakai
- Sync desktop: nama/model HP, cuma ke komputer kamu lewat Wi-Fi

Jangan nyalain "bantu bangun database lirik" kalau ga mau ngirim lirik + nama kontributor.

## Lisensi
RvxMusic turunan SimpMusic oleh maxrave-dev, lisensi GPL-3.0. Kalau APK-nya kamu bagiin ke orang,
source-nya wajib ikut dibagiin dan file LICENSE jangan dihapus.
