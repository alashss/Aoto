## 2.105.1

- Windows: tombol "Lanjut dengan Google" di layar masuk (membuka browser lalu kembali ke app).

## 2.105.0

- Windows: tampilan dirombak total mengikuti app Android (latar gradien yang mengikuti warna sampul lagu, panel kaca, sidebar berkelompok, pemutar mini melayang, layar masuk baru, halaman Sedang diputar dengan lirik per kata).
- Windows: sampul lagu kini tampil (mendukung WebP) dan logo memakai lambang Aoto yang benar.
- Windows: layar masuk selalu muncul saat belum login.

## 2.104.0

- Windows: pemutar ditulis ulang. Lagu diunduh dulu ke cache lalu diputar dari file lokal (tidak lagi langsung dari link YouTube), dengan sumber cadangan Piped/Invidious, percobaan ulang otomatis, prefetch lagu berikutnya, dan tombol "Coba lagi".
- Windows: beranda selalu berisi rak lagu (dengan cache dan kerangka saat memuat), halaman Cari punya 16 kartu genre, tampilan sidebar/koleksi/pemutar/Setelan dirapikan, dan ada Dynamic Island desktop yang simpel dan hemat RAM (bisa dimatikan di Setelan).
- Windows: rilis sekarang terbit di halaman Releases (tag windows-v<versi>), bukan artefak.

## 2.103.0

- Kirim foto ala WhatsApp: pilih foto, lalu pangkas (geser dan cubit, rasio Asli/1:1/4:5/5:4/16:9), putar, dan tulis keterangan sebelum dikirim. Video juga bisa diberi keterangan. Keterangan tampil di dalam gelembung bersama fotonya.
- Foto dari kamera tidak lagi miring (putaran EXIF dibaca), dan ukuran foto di chat mengikuti bentuk aslinya.
- Stiker bisa dibuat langsung di app: tab Stikerku, tekan Buat, pilih foto, pangkas, tambah teks (opsional). Tombol Impor tetap ada untuk stiker WhatsApp. Tahan stiker untuk menghapus.
- Emoji kini 8 kategori (wajah, tangan & orang, hewan & alam, makanan, musik & aktivitas, perjalanan, benda, hati & simbol) dan bisa digeser. Tab "Stiker" berwarna dihapus; satu emoji yang dikirim sendirian tetap tampil besar seperti stiker.
- Pesan galat unggahan sekarang menyebut docs/chat-media.sql bila bucket belum dibuat.

## 2.102.1

- Perbaikan build (impor yang salah di panel stiker).

## 2.102.0

- Stiker dari WhatsApp: tahan stiker di WhatsApp, Bagikan, pilih Aoto, dan stikernya masuk ke tab "Stikerku" di panel stiker chat. Bisa juga tekan "+" untuk memilih file stiker (.webp/.png) dari galeri atau File. Stikerku dikirim ke chat teman sebagai gambar stiker tanpa gelembung (maks 2 MB per stiker, perlu bucket chat-media).

## 2.101.0

- Chat: baris alat baru di atas kolom ketik dengan panel Emoji (wajah, tangan & hati, musik & hewan) dan Stiker (24 stiker berwarna). Pesan yang hanya berisi emoji tampil besar. Chat global ikut dapat emoji dan stiker.
- Chat teman: kirim foto, video (maks 20 MB), dan pesan suara (rekam, dengar di gelembung). Butuh bucket `chat-media`: jalankan `docs/chat-media.sql` sekali di Supabase.
- Undangan room: saat mengundang teman, chat teman otomatis berisi kartu "Gabung" yang langsung membawa ke room tanpa buka menu Room.
- Daftar percakapan dan notifikasi menampilkan "📷 Foto", "🎤 Pesan suara", dan seterusnya, bukan teks mentah.

## 2.100.0

- Panel Owner: semua halaman dalam kini punya kepala gradien bergaya baru ("PANEL OWNER" + judul besar), label bagian dengan penanda warna, dan judul baris lebih tegas.
- Aoto Rewind: pengaturannya dipindah dari Setelan/Studio ke Panel Owner (Kontrol app). User biasa tidak lagi punya menu Rewind di sana.
- Catatan lagu: jam lirik hanya maju saat suara benar-benar berjalan (tidak saat memuat) dan didahulukan 0,26 detik agar teks tidak telat; transisi antarbaris lebih cepat dan sedikit membesar/mengecil.

## 2.99.4

- Mode Lirik: menu titik tiga/pengaturan lirik (karaoke, poster, sumber lirik, ukuran, terjemahan, geser waktu) kini ada juga di Mode Lirik, portrait maupun lanskap.
- Sumber lirik: sumber yang tidak punya lirik untuk lagu itu tidak lagi ditampilkan (dulu tampil pudar).
- Pemutaran: sumber cadangan (Piped/Invidious) kini ikut berlomba paralel setelah 3 detik, tidak menunggu semua sumber utama gagal dulu, jadi lagu tidak lagi "loading lama lalu gagal". Prefetch lagu di Beranda dan hasil pencarian diperbanyak agar lagu yang diketuk langsung mulai.

## 2.99.3

- Pencarian: menekan Enter di keyboard kini langsung menampilkan hasil lagu, tidak lagi memunculkan saran pencarian lagi (keyboard mengirim ulang teks yang sama sehingga saran terbuka kembali).

## 2.99.2

- Pemutar: tab Cover/Lirik/Antrean tidak lagi patah huruf-demi-huruf ke bawah di HP berfont besar atau layar sempit. Teks tab satu baris, baris tab bisa digeser, dan jaraknya dirapatkan.

## 2.99.1

- Windows: installer dan jendela kini memakai logo Aoto (JimzTune).

## 2.99.0

- Versi Windows kembali, dengan fitur baru ala Auvalys: halaman Equalizer 10 band dengan preset (Bass kuat, Vokal, Treble, Akustik, Elektronik, Santai) dan slider vertikal, kecepatan putar (0,75x-1,5x), timer tidur, dan pintasan keyboard (Ctrl+P, Ctrl+Kanan/Kiri). Dibangun lewat workflow "Release Windows".

## 2.98.0

- Rombak layar: Koleksi/Perpustakaan (header besar, chip animasi, sampul lebih bulat), Setelan (kartu profil, label bagian, baris lebih lega), Peringkat (podium besar, tab bergeser, baris dengan bar), Statistik (ubin gradien), halaman Album/Artis/Profil/Playlist bersama (sampul besar, tombol Putar/Acak sejajar).

## 2.97.1

- Pemutaran: awal lagu lebih cepat. Klien YouTube langsung kini ikut berlomba setelah 0,3 detik (dulu 1,2 detik menunggu NewPipe), jadi lagu yang belum ada di cache tidak lagi menunggu lama sebelum berbunyi.

## 2.97.0

- Kode lagu diganti total dengan kode khas Aoto ala Spotify Code: papan gelap, lambang Aoto di kiri, dan batang irama bertinggi beda di kanan (bukan QR lagi). Isi lagunya tersimpan di tinggi batang, lengkap dengan batang pemeriksa. Bisa dipindai lewat kamera Aoto atau dari galeri/tangkapan layar. Lagu yang id-nya tidak cocok tetap memakai QR sebagai cadangan.
- Kartu "Kode" menyesuaikan bentuk kode yang memanjang.

## 2.96.0

- Catatan lagu: pemilih lirik dirombak ala Instagram. Lirik besar tebal rata kiri, baris yang kamu pilih menyala putih dengan latar lembut dan membesar halus, baris lain meredup.
- Kode lagu: tampilan khas Aoto. Modul berbentuk titik membulat, tiga penanda sudut membulat, dan di tengah lambang Aoto dikelilingi batang irama musik melingkar (berlaku di kartu Kode dan lembar kode lagu). Isi kodenya tetap QR yang sama, jadi pemindaian tidak berubah.

## 2.95.1

- Widget: dikembalikan ke pembaruan per detik (progres dan lirik), tetap langsung pindah saat baris berikutnya tiba.

## 2.95.0

- Panel Owner dirombak: kartu ringkasan bergradien dengan angka besar (pengguna, online, aktif, baru, putar, diblokir) dan menu berupa ubin dua kolom berikon, menggantikan daftar panjang.

## 2.94.0

- Rewind: waktu muncul tidak lagi bisa diatur user. Rewind hanya muncul untuk semua orang setelah owner menekan "Munculkan Rewind" di Panel Owner (bisa ditarik kembali; "Nyalakan semua" tidak menariknya).
- Beranda: "Pilihan cepat untukmu" kini diisi dari rak, favorit, dan riwayat sehingga penuh 4 baris.
- Widget: berubah per baris lirik (bangun tepat di waktu baris berikutnya), bar progres tidak berdetak tiap detik.

## 2.93.1

- Lirik: tiga titik jeda instrumental hanya muncul untuk jeda panjang (8 detik+) di tengah lagu, tidak di intro. Barisnya nyaris tak memakan tempat sampai jeda tiba, lalu melebar halus; titiknya muncul membal satu per satu, bernapas pelan, dan menghilang halus saat lirik kembali.
- Poster (semua gaya lagu, kartu, dan Rewind): judul atau teks panjang diperkecil dulu (sampai ±70%) sebelum dipotong dengan "…", dan teks terang di poster lagu diberi bayangan lembut supaya terbaca di atas sampul cerah.

## 2.93.0

- Pencarian: rilis asli penyanyi (kanal Topic/VEVO/label dan hasil YouTube Music) diutamakan jauh di atas video YouTube biasa; video non-resmi, cover, karaoke, nightcore, dan sejenisnya dipisah ke tab "Video YouTube".
- Beranda: rak hanya berisi lagu asli (video YouTube biasa dipakai hanya kalau tidak ada pilihan lain); kartu besar, grid, dan Pilihan cepat tidak lagi menampilkan lagu yang sama; indikator kartu diberi ruang supaya tidak terhalang kartu di bawahnya.

## 2.92.1

- Beranda: titik indikator kartu besar kini mengikuti geseran jari dan memanjang halus, dengan latar kapsul tipis supaya rapi dan pas di tengah.

## 2.92.0

- Beranda: kartu besar berganti otomatis di atas (Lanjut dengar / Untukmu) dengan sampul penuh, judul besar, tombol putar, dan indikator titik.
- Dynamic Island: Mode Game (Setelan > Island > Animasi). Pil mengecil dan transparan supaya tidak menutupi game, teks lirik disembunyikan, tepi berpendar neon lebih tebal, lagu berganti tetap muncul sebentar.
- Catatan lagu: alamat audio disiapkan lebih dulu untuk catatan teman yang terlihat (potongan lagu lebih cepat mulai), dan jam lirik tidak lagi loncat mundur sehingga lebih pas dengan suara.

## 2.91.2

- Lirik: baris aktif membesar sedikit dengan pegas yang lebih lembut, dan pergantian terang-redup antarbaris lebih halus.

## 2.91.1

- Rewind: perpindahan slide lebih halus (paralaks, miring tipis, animasi 0,6 detik di semua pindah slide), musik latar baru yang lebih hangat (pad akor, petikan, kick dan shaker lembut) dengan loop 20 detik.

## 2.91.0

- Mode lirik: tombol gembok untuk Mode Fokus. Hanya lirik di layar, tanpa tombol dan menu ganti mode; status bar dan navigasi disembunyikan dan layar disematkan (screen pinning) supaya notifikasi dan geser dari atas tidak mengganggu. Keluar dengan menahan layar lalu ketuk "Keluar dari mode fokus".

## 2.90.8

- Catatan: lagu yang diputar dari catatan tidak lagi masuk riwayat dengar, statistik, streak, atau log aktivitas.
- Lirik di catatan kini menyala kata demi kata (kata yang sedang dinyanyikan berpendar), bukan sapuan per baris.

## 2.90.7

- Pemutaran: macet saat memuat dideteksi dalam 8 detik (sebelumnya 14), waktu tunggu baca jaringan 10 detik (sebelumnya 20), buffer diperbesar (40-90 detik) supaya gangguan jaringan singkat tidak terasa.
- Mini player lebih ramping; judul lagu di daftar lebih tebal.

## 2.90.6

- Tombol "Buka di Aoto" di profil web kini membuka aplikasi (aoto://u/username).

## 2.90.5

- Judul layar (Setelan, Ranking, Statistik dan lainnya), judul Koleksi, dan judul section Setelan dibuat lebih besar dan tegas ala Spotify.

## 2.90.4

- Profil: angka statistik lebih besar, judul section lebih tegas, kartu sudut lebih tajam.

## 2.90.3

- Chat: gelembung pesan lebih besar dan nyaman dibaca, warna gelembung baru.
- Widget lirik: sampul dan judul sedikit lebih besar.

## 2.90.2

- Cari: judul besar, kolom cari persegi membulat ala Spotify, judul hasil lebih tebal.

## 2.90.1

- Beranda: judul section lebih tegas, kartu lagu lebih besar dengan sudut lebih tajam, baris pilihan cepat lebih lebar dan kontras (ala Spotify).

## 2.90.0

- Pemutar ala Spotify: sampul persegi membulat dengan bayangan (bukan lagi sampul penuh yang memudar); tab Sampul/Lirik/Antrean jadi pil.

## 2.89.1

- Pemutaran: kalau semua sumber audio gagal, dicoba sekali lagi otomatis sebelum menyerah (NewPipeExtractor tetap v0.26.5; v0.27.x butuh Kotlin 2.5).
- Lirik: sumber baru QQ Music. Cache lirik dikosongkan supaya lagu yang tadinya tidak ketemu dicari ulang.
- Windows: sumber lirik NetEase dan QQ Music ditambahkan.

## 2.89.0

- Koleksi ala Spotify: chip filter beranimasi (pilih satu -> chip lain menyusut ke kiri, tombol X meluncur masuk; ketuk X untuk kembali). Perpindahan isi kini memudar sambil naik pelan, bukan geser kiri-kanan.
- Windows: layout ala Spotify desktop (navigasi + panel Koleksi di kiri, panel utama di kanan, bar pemutar di bawah) dengan animasi chip yang sama.

## 2.88.2

- Studio dipindah dari header ke baris chip Beranda (sebelah Acak semua); header hanya menyisakan Rewind.

## 2.88.1

- Beranda: tombol Rewind dan Studio dikembalikan ke header (hilang sejak rombak Beranda).

## 2.88.0

- Poster foto: kartu kini punya dua pilihan terpisah. BENTUK (Lebar, Tegak, Kotak, Pil, Piringan, Kaset, Tiket, Polaroid, Stiker, Kutipan) dan TEMA (Kaca, Blok, Neon, Vinil, Retro, Senja, Piksel, Minimal), semua kombinasi bisa dipakai.
- Gerak Live baru: "Kartu saja" (hanya kartu bergerak, orang dan latar diam) dan "Goyang utuh" (seluruh poster bergoyang bersama, latar ikut, tanpa bagian terpisah).

## 2.87.3

- Perbaikan crash "Reading a state that was created after the snapshot was taken": penyimpanan akun/profil kini dibuat sebelum tampilan dimulai.
- Layar laporan crash hanya muncul untuk pemilik aplikasi, dan teks "kirim ke Claude" dihapus.

## 2.87.2

- Dynamic Island: penguncian ukuran jendela (sejak 2.70.0) dimatikan, kembali ke perilaku lama; ini penyebab pil tampak bergeser/glitch saat diketuk.

## 2.87.1

- Perbaikan build: impor getValue/setValue di Kode lagu.

## 2.87.0

- Pemutar: tombol putar/jeda putih polos ala Spotify, ikon favorit mengikuti warna sampul.

## 2.86.0

- Dynamic Island dikembalikan ke versi lama yang stabil (tanpa perubahan animasi terbaru yang menyebabkan glitch).
- Koleksi: tampilan kotak dihapus, hanya daftar.
- Pemindai kode lagu buatan sendiri (CameraX + zxing): bingkai persegi, garis pindai, senter, jalur galeri; tidak lagi memakai tampilan pemindai Google.

## 2.85.1

- Perbaikan build: impor ikon editor poster.

## 2.85.0

- Kode lagu (QR): kode kini standar (modul persegi hitam-putih, zona tenang 4 modul) sehingga terbaca kamera; ada tombol "Dari galeri / tangkapan layar" untuk membaca QR dari gambar; pesan galat dibedakan; tautan YouTube juga dikenali.
- Foto Live kini berupa Motion Photo sungguhan (JPEG + video tertanam, dibaca Google Foto), selain video MP4.
- Editor poster dirapikan: 5 grup (Foto, Kartu, Latar & efek, Teks, Gerak) dengan ikon, label bagian, panel lebih tinggi, emoji dibuang.

## 2.84.1

- Dynamic Island: perbaikan glitch pil "bergeser dari kiri ke kanan" saat buka/tutup. Animasi kini menunggu jendela overlay selesai membesar sebelum mulai.

## 2.84.0

- Dynamic Island: tidak lagi membuka sendiri berulang (hanya saat lagu benar-benar berganti); tema Kaca/Liquid Glass lebih pekat supaya teks terbaca.
- Tombol Acak semua memakai ikon, bukan emoji.
- Koleksi: chip Favorit dihapus dari atas (Lagu yang disukai sudah tersemat di daftar); tab awal jadi Playlist.

## 2.83.0

- Setelan dan Profil searah gaya baru: judul layar 26sp tegas, judul bagian polos 18sp (tanpa garis neon/huruf kapital), jarak 16dp seragam.

## 2.82.0

- Cari dirombak searah Koleksi: judul tegas, kolom cari tanpa garis tepi, jarak 16dp seragam.
- Rak lagu Beranda: kartu lebih besar (144dp), judul lebih jelas, margin seragam.

## 2.81.0

- Dynamic Island: tidak kedip lagi saat lirik berganti, ukuran pil tidak dihitung ulang kalau tidak berubah, bentuk ringkas ikut mulus saat melebar, animasi teks tidak bertumpuk, pendar tepi dan progres tidak menggambar ulang berlebihan, titik putar membal tetap di tengah.

## 2.80.0

- Koleksi dirombak gaya Spotify: header simpel (avatar, judul, tombol +), chip filter yang bisa digeser, daftar baris datar (sampul + judul + keterangan), "Lagu yang disukai" tersemat di atas, baris Buat/Impor playlist.
- Beranda dirombak: header ringkas (avatar, sapaan, level, peringkat, notifikasi, cari), chip Acak semua + suasana, akses cepat kisi 2 kolom, banner baru dengan kartu berikutnya mengintip dan indikator memanjang, judul bagian lebih tegas.

## 2.79.1

- Perbaikan build: import animateFloat dan cabang else pada CardArt.

## 2.79.0

- Foto Live mulus 30 fps dan tajam (sampai 1080x1920): lapisan dibakar sekali + canvas perangkat keras. 8 gaya gerak (Paralaks, Orbit, Denyut, Melayang, Sinema, Goyang, Gelombang, Kilau) dengan tombol pratinjau gerak langsung di editor.
- Potongan orang lebih rapi: tepi dihaluskan, dikontraskan, dan digeser ke dalam.
- 11 bentuk kartu baru (Pemutar tegak, Polaroid, Kotak sampul, Pil, Piringan, Kaset, Tiket tegak, Stiker, Kutipan, Piksel tegak, Neon tegak) + slider ukuran kartu. Setiap kartu memuat watermark kecil AOTO.

## 2.78.0

- Pilih lagu untuk Poster foto di semua daftar lagu (Koleksi, favorit, unduhan, dst): tahan lama satu lagu jadi hijau, ketuk sampai 4, tombol Poster di bilah bawah.

## 2.77.1

- Perbaikan build: import graphicsLayer di PhotoPosterScreen.

## 2.77.0

- Poster foto dirombak: dibuka dari menu titik tiga lagu, pilih sampai 4 lagu dari playlist/album tempat lagu itu berada (hijau = terpilih), lalu editor.
- Pratinjau tajam dan mulus: tiga lapisan resolusi layar, kartu digeser tanpa menggambar ulang; bayangan/cahaya/miring dibakar sekali.
- Foto Live: gerak mengikuti jam asli (tidak patah-patah) dan berulang mulus.
- Kode lagu: di menu titik tiga lagu, dan tombol pindai di halaman Cari. Poster foto, Kode lagu, dan Mode mobil dikeluarkan dari Studio.

## 2.76.0

- Studio Poster foto dibuat ulang: potong orang otomatis (ML Kit), kartu bisa di belakang/depan orang, 6 tata letak, 4 format (9:16, 4:5, 1:1, 16:9), 9 gaya kartu dengan miring 3D, latar (asli/kabur/gradien/polos), efek, teks.
- Foto Live: video MP4 berulang mulus (paralaks, orbit, denyut) + kilau cahaya. Watermark AOTO tetap di tengah bawah.
- Perbaikan rilis: galat 429 dari Maven Central (cermin Google + ulang otomatis di workflow).

## 2.75.0

- Poster lagu digabung ke "Bagikan kartu lagu" (gaya: Vinil, Tiket, Blok, Laut, Senja, Antariksa, Retro, Sakura, Kode QR, dll).
- Poster foto: pilih foto, kartu lagu melayang (geser/cubit), 9 gaya kartu, 7 filter, Generate, versi Live (video MP4), watermark AOTO di tengah bawah.
- Pilih lagu dari koleksi: tahan lama satu lagu (hijau), ketuk sampai 4, tombol Poster.
- Kode lagu ala Spotify: QR lagu, pindai untuk langsung memutar (aoto://s/...).
- Glass/navbar mengikuti tema tampilan (Block tidak lagi liquid glass).

## 2.74.2

- Perbaikan build: noteRain, profileDeco, SongPoster.

## 2.74.1

- Bingkai avatar dihapus (tidak ada fitur kosmetik).

## 2.74.0

- Streak: cincin kemajuan berputar dengan garis skala di sekitar api, plus Tangga api (6 tingkat). Widget streak: cincin kemajuan, skala, dan bara.
- Dynamic Island: tata letak terbuka baru, kontrol di samping sampul (sampul lebih besar).
- Profil: Bingkai avatar beranimasi (Emas, Pelangi, Neon, Putus-putus, Api).

## 2.73.0

- Studio Aoto jadi halaman penuh (tombol baru di header Beranda), ada Poster Lagu baru: gaya Vinil, Tiket, Polaroid, Neon, Gelombang.
- Top Dengar punya efek sendiri (not musik + equalizer); Top Donatur tetap hujan uang. Streak punya bara api.
- Peringkat: podium naik bergantian, mahkota bergoyang, cahaya emas hanya di juara 1, baris daftar masuk bergantian dengan bar proporsi.
- Dynamic Island dan widget: 6-7 tema ilustrasi baru (Blok piksel, Vinil, Gelombang, Malam berbintang, Retro 80an, Kelopak/Berlian).
- Tema aplikasi ilustrasi baru: Blok Craft, Laut Dalam, Senja Pegunungan, Antariksa.
- Poster lirik: 7 tema ilustrasi baru (Blok, Laut, Senja, Antariksa, Retro, Sakura, Vinil).
- Profil: Gaya profil (motif kartu + vibe musik, maks 3).
- Slide Rewind punya motif berbeda tiap halaman dan kilau bintang; poster Rewind diberi cincin dan garis.

## 2.72.0

- Rewind: adegan pembuka layar penuh (lambang Aoto, gelombang kejut, tahun berputar, banjir warna) sebelum cerita; reaksi emoji dihapus.
- Top Donatur: hujan uang di dalam kartu beranda dan kolom The Big 3.
- Chat: centang diganti teks kecil Terkirim / Sampai / Dibaca.
- Nada dering dihapus dari Studio Aoto.

## 2.71.2

- Lagu terunduh tidak lagi memakai sisa cache dari file lama (unduh ulang sekarang benar-benar memutar file baru).

## 2.71.1

- Unduhan sekarang dicek durasinya: kalau file yang terunduh beda jauh dari durasi lagu aslinya (versi/lagu lain), dibuang dan diulang dengan sumber lain.

## 2.71.0

- Rewind interaktif: slide "Tebak dulu" (tebak lagu nomor satu, ada konfeti) dan tombol reaksi emoji yang melayang di setiap slide.
- Pengaturan dirapikan jadi 4 grup: Akun, Tampilan & suara, Fitur, Data & info.
- Pencarian: versi remix/slowed/sped up/cover diturunkan kalau tidak diminta, supaya lagu asli tampil duluan.

## 2.70.1

- Perbaikan build: bentrok nama setSizeLevel di LyricsPrefs.

## 2.70.0

- Karaoke, mode mobil, Tebak Lirik, dan Rewind menyembunyikan navbar HP (muncul sebentar kalau digeser dari tepi), dan tombol bawah dinaikkan lagi.
- Mode Lirik punya 3 mode: Potret, Lanskap, Mobil.
- Kustom lirik: 12 jenis huruf, warna isian (9 warna siap pakai + penggeser warna bebas), pratinjau langsung, penggeser ukuran baru. Berlaku di halaman lirik, karaoke, dan mode mobil.
- Pilihan di pengaturan (Ukuran, Rata teks, dst.) diganti kontrol bersegmen dengan penanda meluncur; chip dibuat lebih halus.
- Rekap dengar dihapus (Rewind tidak lagi bertabrakan dengan fitur lain).
- Dynamic Island tidak patah-patah saat membesar: jendela dikunci selama animasi; animasi lebih ringan di HP spesifikasi rendah.
- Mode HP rendah otomatis (RAM kecil): blur dan animasi berat dilewati.
- Pemutar bisa digulir di mode lanskap.
- Poster: hanya lambang A + cincin (tanpa kapsul/lingkaran latar).
- Pilihan ikon aplikasi menampilkan lambang asli dan pratinjau di layar utama.
- Pencocokan lagu lebih ketat: versi remix/slowed/live tidak lagi menang atas rilis asli, dan unggahan pengganti harus lagu yang sama.
- Unduhan: notifikasi progres naik per 1%, bilah progres di aplikasi juga halus.
- Header Pengaturan lebih rapi.

## 2.69.1

- Perbaikan build: impor matchParentSize di kartu pengumuman.

## 2.69.0

- Rewind: banner besar di Beranda diganti tombol kecil berlogo A dengan cincin di header (titik oranye berdenyut selama Rewind terbuka). Saat popup "Rewind telah tiba" ditutup dengan "Nanti", layar menyorot tombolnya dengan cincin berdenyut dan jari yang menunjuk.
- Karaoke kuat: vokal 0% kini juga meredam sisa vokal di samping (gema, vokal latar) dan desis konsonan.
- Fitur baru Gacha Lagu di Studio Aoto: undi lagu dari favorit dan playlist; makin jarang diputar makin langka (Biasa, Langka, Epik, Harta Karun).
- Owner: desainer pop-up pengumuman (5 gaya: Gradien, Kaca, Neon, Poster, Pesta; warna, emoji, gambar sampul, pratinjau langsung) dan 5 templat cepat. Desain ikut terkirim lewat penanda di ujung pesan, tanpa perubahan SQL.

## 2.68.0

- Tombol tidak lagi tertutup navbar HP: semua layar penuh (karaoke, mode mobil, Tebak Lirik, Rewind) membaca inset sistem dari jendela aplikasi dan memberi jarak bawah ekstra.
- Mode mobil: kotak lirik tetap dengan baris yang berganti geser + pudar halus, plus baris berikutnya; tulisan jelas bila lirik belum bersinkron.
- Karaoke: bisa dibuka untuk lirik tanpa sinkron, lirik tampil sebagai daftar gulir.
- Lambang A Aoto (huruf A dengan garis gelombang, tanpa cincin) kini ada di semua poster: lirik, lagu, Rewind, dan rekap/streak.
- Navbar bawah mengikuti gaya UI: Pixel jadi blok bertepi keras dengan penanda kuning, Manga jadi panel bersudut miring dengan penanda merah dan label kapital.

## 2.67.1

- Perbaikan build: deklarasi scope ganda di RewindStory.

## 2.67.0

- Lab Suara diperkuat: pemisah tiga pita Linkwitz-Riley (bass | tengah | treble) untuk jalur tengah (vokal) dan samping (gitar). 0% pada Vokal kini menghapus seluruh isi tengah-mix pita tengah, 0% pada Bass memotong tajam di bawah 180 Hz, bukan sekadar mengecil.
- Karaoke didesain ulang: latar sampul buram dengan cahaya bergerak, lirik bercahaya dan bergeser halus, titik hitung mundur memantul, tombol putar berdenyut, dan slider "Vokal asli" 0-100% (0% = hilang).
- Mode mobil didesain ulang: latar sampul buram, sampul dengan cahaya berdenyut, bilah progres bergradasi dengan pegangan, tombol kaca yang memantul.
- Rewind: kanal YouTube tidak lagi muncul sebagai artis. "X - Topic" dirapikan jadi "X" dan digabung, kanal seperti Lyrics, Records, Entertainment, Music, TV dibuang.
- Poster Rewind dibuat ulang: nama akun dan foto profil, kartu kepribadian dengan lambang dan ciri, tiga angka utama, lagu #1 di atas piringan hitam, lima artis teratas berfoto, latar bintang dan garis kecepatan dengan warna sesuai kepribadian.

## 2.66.1

- Perbaikan build: tipe file di RewindSound.

## 2.66.0

- Tema Pixel Art dibuat ulang setelah mempelajari ciri 8/16-bit: palet 16 warna terindeks (Sweetie-16) tanpa gradasi, sudut bertangga dua anak tangga, bayangan keras tanpa blur, bevel terang-gelap dan dither di kartu, langit berpita dengan bintang dan siluet kota berjendela di latar.
- Tema Manga dibuat ulang: panel komik berbingkai putih tebal dengan bayangan blok, sudut miring (kiri atas dan kanan bawah), screentone, garis fokus kecil di pojok kartu, garis kecepatan memancar di latar, dan satu aksen merah. Font isi memakai sans bersih supaya terbaca.
- Bentuk Pixel dan Manga kini ikut ke tombol, chip, sheet, dan dialog (bukan hanya kartu).
- Semua menu (Setelan, menu lagu, menu lirik, chip, ubin) kini memantul saat ditekan.

## 2.65.0

- Lab Suara (tab baru di Kontrol suara, juga lewat Studio Aoto): empat fader animasi untuk mengecilkan atau menghilangkan Bass, Vokal, Gitar/melodi, dan Treble, plus preset Karaoke, Tanpa bass, Tanpa gitar, Fokus vokal, Akustik. Ini perkiraan lewat filter frekuensi dan posisi stereo, bukan pemisah instrumen asli.
- Studio Aoto: satu lembar berisi kartu beranimasi untuk semua alat (Setelan, Studio Aoto).
- Tombol Mode karaoke (mikrofon), Poster lirik (palet), dan Pengaturan kini terlihat langsung di pojok kanan atas tab lirik. Karaoke punya tombol "Kecilkan vokal asli" dan baris yang bergeser halus.
- Poster lirik: tab Tema baru berisi galeri 7 gaya dengan pratinjau langsung dari lirik pilihanmu.
- Desain ulang Tebak Lirik (progres, angka berlari, getar saat salah, cincin skor), Putar per mood (kartu warna), dan Pembuat nada dering (gelombang, daftar bersampul). Semua tombol memantul saat ditekan.
- Suara Rewind: musik latar lembut, efek tiap slide (whoosh, tik hitung total, dentuman artis dan kepribadian, kilau, lonceng), dan potongan lagu nomor satu saat slide piringan hitam. Tombol bisukan di pojok atas. Musik di pemutar dijeda selama Rewind dan dilanjutkan setelahnya.

## 2.64.0

- Tebak Lirik: satu baris lirik, empat pilihan judul dari lagu di favorit, riwayat, unduhan, dan playlist-mu. 10 ronde, skor, streak, dan rekor.
- Pembuat nada dering: pilih lagu yang sudah diunduh, geser potongan (maks 40 detik), dengar dulu, lalu simpan atau langsung pasang sebagai dering, notifikasi, atau alarm. Izin baru: WRITE_SETTINGS (diminta saat memasang).
- Tag mood: menu titik tiga lagu, Tandai mood (Galau, Semangat, Fokus, Santai, Pesta, Romantis, Nostalgia). Setelan, Putar per mood memutar acak semua lagu bertanda itu.

## 2.63.0

- Mode karaoke (menu lirik, Lainnya): lirik raksasa terisi per kata, baris sebelumnya/berikutnya, titik hitung mundur saat jeda instrumen, tombol ulang baris. Mikrofon opsional memberi skor seberapa sering kamu bersuara saat ada lirik (bukan ketepatan nada; pakai headset). Vokal asli lagu tidak bisa dihilangkan.
- Poster lirik: 7 tema siap pakai (Aurora, Poster, Kaca, Minimal, Kertas, Neon, Puisi) satu ketuk di tab Gaya.
- Izin baru: RECORD_AUDIO (hanya diminta saat mikrofon karaoke dinyalakan).

## 2.62.0

- Rewind didesain ulang total, nuansa sinematik: logo AOTO tergambar sendiri di antara medan bintang, spektrum melingkar yang menari untuk total menit, kalender kebiasaan dengan gelombang cahaya, grafik bulan berupa kurva yang menggambar dirinya, piringan hitam berputar dengan jarum untuk lagu #1 (latar sampul diburamkan), kartu lagu yang meluncur bergantian, sorot panggung dan bingkai berputar untuk artis #1 dengan ukuran persen yang terisi, gelembung foto artis yang melayang, grafik radial hari dalam seminggu, dan kipas lima sampul di kartu akhir.
- Kepribadian dengar kini punya ilustrasi animasi sendiri (Penjelajah: gunung, kompas dan bendera; Setia: hati berdenyut di atas piringan; Maraton: headphone dan equalizer; Konsisten: kalender dan api; Repeat: panah berputar; Santai: senja di laut) dengan foto artis teratas yang mengorbit.
- Pita teks kerangka raksasa bergulir di latar tiap slide, letusan konfeti, huruf judul yang memantul.

## 2.61.1

- Perbaikan build: bentrok nama setEnabled di Rewind.
- Rewind: popup "Rewind telah tiba" sekali per tahun saat tanggalnya tiba (juga saat app terbuka melewati tengah malam), plus notifikasi pukul 09.00 yang membuka popup saat diketuk.
- Owner selalu melihat kartu Rewind di Beranda (pratinjau), bisa membuka ceritanya kapan saja dan menguji popup + notifikasi dari Setelan, Aoto Rewind. Pengguna biasa baru bisa melihat setelah tanggal muncul.
- Cerita Rewind lebih hidup: pita teks raksasa bergulir di latar, huruf judul memantul satu per satu, sinar berputar, cincin gelombang di lagu/artis teratas, dan konfeti di total menit, kepribadian, dan kartu akhir.

## 2.61.0

- Baru: Aoto Rewind, rangkuman musik setahun ala cerita layar penuh (11 slide: total menit, kalender kebiasaan, bulan puncak, lagu dan artis teratas, hari favorit, kepribadian dengar, kartu akhir yang bisa dibagikan). Kartu Rewind muncul di Beranda mulai tanggal yang kamu atur (Setelan, Aoto Rewind), dan hitungan otomatis mulai dari nol tepat 1 Januari pukul 00.00 (jam diperbarui tiap tengah malam, termasuk saat app terbuka). Arsip Rewind tahun lalu tetap bisa dilihat dari Setelan.
- Baru: Mode mobil (Setelan, Mode mobil): layar hitam, tombol raksasa, judul dan lirik besar, layar tetap menyala.

## 2.60.0

- Gaya UI sekarang tema penuh, bukan cuma kartu: Pixel, Terminal, Hand-drawn, Y2K Chrome, Bauhaus, Aurora, Vaporwave, Manga, dan Material You masing-masing punya warna, font, bentuk sudut, bentuk tombol/avatar, dan pola latar sendiri (Pixel: font piksel + semua kotak siku + latar titik; Terminal: font mono hijau + garis pindai; Vaporwave: matahari + grid; Manga: font komik + screentone, dst).
- Logo aplikasi dirombak: 29 pilihan warna solid yang rapi (tanpa gradasi berlebihan), tiap logo punya warna ikon dan aksen yang serasi.
- Font yang dibundel (lisensi OFL): Anonymous Pro, Comic Relief, Archivo Black, Anton, dan font piksel buatan sendiri.

## 2.59.2

- Antrean: geser urutan memakai salinan baris yang mengikuti jari (di atas daftar). Gulir otomatis ke atas/bawah sekarang jalan terus saat jari ditahan di tepi, dan baris tidak lagi "balik sendiri" saat tergulir keluar layar.

## 2.59.1

- Antrean: daftar tidak lagi loncat ke posisi lain setelah lagu dipindah (posisi gulir dicatat lalu dikembalikan), dan gulir otomatis di tepi dibuat lebih pelan.

## 2.59.0

- Perbaikan build: impor `scrollBy` di antrean (geser urutan).
- Gaya UI baru di Setelan → Tampilan → Gaya kartu: Material You, Terminal, Hand-drawn, Y2K Chrome, Bauhaus, Pixel Art, Aurora Gradient, Vaporwave, dan Manga (Liquid Glass sudah ada). Semua kartu langsung mengikuti gaya yang dipilih.

## 2.58.2

- Antrean: geser urutan ditulis ulang. Baris tidak dipindah selama digeser, baris lain bergeser satu slot dengan halus, urutan baru diterapkan saat dilepas. Tidak ada lagi baris saling tumpuk atau loncat; daftar ikut menggulir otomatis di tepi atas/bawah.

## 2.58.1

- Sampul pemutar dimulai di bawah tombol atas (tab Sampul/Lirik/Antrean) dan memudar di atas serta bawah, tidak menutupi tombol.
- Tombol Audio | Video hanya muncul untuk klip video sungguhan; versi audio/Topic YouTube tidak dihitung.
- Layar atur foto profil: tombol bawah naik, tidak tertutup tombol navigasi HP.
- Profil publik: warna profil kini mewarnai latar halaman, bukan teksnya.

## 2.58.0

- Sumber lirik baru: BiniLyrics (per kata/baris), lrc.red, Unison, dan YouTube Subtitle. Total 12 sumber di pemilih sumber.
- Simpanan lirik dibuat ulang supaya sumber baru ikut dicari.

## 2.57.0

- Logo aplikasi: 30 varian ikon layar utama (Sunset, Fajar, Samudra, Lavender, Sakura, Emas, dst.), dipilih di Setelan → Tampilan → Logo aplikasi.

## 2.56.0

- Antrean dirombak: nomor urut, durasi, menu ⋮ per lagu (termasuk hapus), sorotan lagu yang diputar, tepi atas/bawah memudar, total durasi di judul.
- Pemutar: sampul penuh di atas yang memudar ke latar (gaya Apple Music), plus penggeser volume.
- Tombol Audio | Video di bawah sampul untuk lagu yang punya video klip (video tanpa suara, ikut posisi dan jeda lagu).

## 2.55.0

- Lirik: tombol "Pilih sumber lirik" membuka daftar semua sumber; yang tidak punya lirik tampil pudar dan tidak bisa ditekan, plus "Otomatis".
- Lirik: sumber baru LyricsPlus (per suku kata) dan daftar sumber hingga 12 pilihan.
- Lirik: "Salin semua lirik" di pengaturan lirik.
- Lirik: animasi baris aktif memakai pegas (naik sedikit lalu mendarat), gulir lebih halus.

## 2.54.0
- Koleksi: tab baru Artis dan Album (tombol Simpan di halaman artis dan album; ikut tersinkron ke cloud).
- Unduhan dikelompokkan per playlist / album asal: muncul sebagai kartu yang dibuka satu per satu.
- Saat offline, lagu yang belum diunduh tampil lebih gelap di daftar Koleksi dan playlist.
- Unduhan kini ikut menyimpan lirik (lagu lama dilengkapi saat "Unduh semua" dijalankan lagi).
- Logo di poster lirik memakai logo asli Aoto (huruf A).
- Perbaikan layar atur foto: tombol bawah tidak lagi tenggelam di balik bilah navigasi.

## 2.53.1
- Perbaikan build (import clipPath dan detectTapGestures di layar atur foto).

## 2.53.0
- Foto profil dan banner: setelah memilih gambar, muncul layar atur posisi (geser, cubit, slider zoom, pratinjau bingkai bulat/banner) sebelum dipasang. GIF tetap langsung dipakai.
- Warna profil: pemilih warna lengkap (preset + slider rona/kejenuhan/kecerahan).
- Warna plate (kartu profil): pilih warna dan gaya (kaca/solid/gradien) dengan pratinjau langsung; tampil di profil dalam app dan di halaman web profil.
- Halaman web profil dipercantik: latar mengikuti warna aksen, kartu Tentang dan Top lagu, animasi masuk, tombol salin tautan.
- Butuh SQL baru: tahap50_warna_profil.sql (dan deploy ulang web).

## 2.52.0
- Pengaturan playlist (ikon gerigi): Publik/Privat, daftar kolaborator + tombol Keluarkan, Undang kolaborator, Setel ulang undangan. Untuk playlist orang lain: lihat pemilik dan kolaborator.
- Perbaikan tautan undangan: token undangan (?k=) kini ikut lewat halaman web ke aplikasi, dan playlist privat tetap bisa dibuka oleh pembawa undangan.
- Butuh SQL baru: tahap49_playlist_privat.sql (dan web/app.html perlu di-deploy ulang).

## 2.51.1
- Perbaikan build (import launch di Koleksi).

## 2.51.0
- Playlist bersama: menyimpan playlist dari tautan kini membuat salinan hanya-baca yang menampilkan pemiliknya dan ikut berubah saat pemilik mengedit.
- Kolaborasi gaya Spotify: pemilik memakai "Undang kolaborator" (tautan undangan); kolaborator bisa tambah/hapus/urut lagu (bukan ganti nama/sampul). Foto profil dan nama kolaborator tampil di playlist.
- Sinkron otomatis (unggah tertunda 0,9 dtk, tarik tiap 15 dtk saat playlist dibuka).
- Butuh SQL baru: tahap48_playlist_kolab.sql.

## 2.50.2
- Setelan: animasi halaman kini hanya fade+geser masuk (tidak lagi bertumpuk dengan halaman lama).
- Antrean: geser urutan tidak lagi bolak-balik/glitch (penukaran menunggu tata letak terbaru).
- Dynamic island: posisi kembali normal setiap kali pil menghilang dan muncul lagi.

## 2.50.1
- Perbaikan build: Setelan (animasi halaman) dan import SocialNav.

## 2.50.0
- Poster lirik dirombak: pratinjau tetap di atas, tab Lirik/Gaya/Teks, slider berpersen (keburaman, kegelapan, kepekatan kaca, lengkung sudut, ukuran huruf, jarak baris, bayangan, warna sendiri), tombol Atur ulang.
- Logo Aoto kini permanen di poster lirik dan kartu lagu (opsi "Tanpa" dihapus).
- Pemilih lirik baru (poster dan catatan lagu): kolom cari, nomor urut, penanda baris yang sedang diputar.
- Catatan lagu: lirik 3 hasil teratas dimuat lebih awal supaya tahap pilih potongan langsung siap.

## 2.49.0
- Chat: navbar kini tembus pandang (blur) seperti halaman lain, dan tetap tampil di semua tab chat.
- Navbar otomatis turun saat membuka/menulis catatan.
- Room: lanjut ke antrean berikutnya saat lagu habis diperbaiki (cadangan jika RPC gagal).
- Dynamic island: tema Liquid Glass kini netral (bukan biru); tahan lalu geser pil untuk memindahkan, posisi tersimpan.
- Beranda: kartu "Acak lagu" memutar antrean acak hingga 150 lagu.
- Setelan: animasi geser/pudar antar subhalaman; fitur "Hapus cache lirik" dihapus.

## 2.48.3
- Lirik AI: koreksi dengan lirik web sekarang juga dijalankan langsung dari HP (tidak lagi bergantung pada server yang harus di-deploy ulang). Aplikasi mencari halaman lirik, memilih yang paling cocok dengan hasil dengar, lalu mengganti baris yang mirip dengan teks aslinya.

## 2.48.2
- Lirik AI: kalimat panjang dipecah dua dan jarak antarbaris dilebarkan supaya tidak menumpuk.
- Sumber lirik AI kini menampilkan status rujukan web ("+ web (x/y baris)" atau "tanpa rujukan web") agar kelihatan apakah koreksi web jalan.
- Server: pencarian lirik punya cadangan Bing dan lyrics.ovh kalau DuckDuckGo diblokir.

## 2.48.1
- Perbaikan build (SocialHost ime).

## 2.48.0
- Navbar tetap muncul di halaman Pesan, Teman, Chat global, dan Ruang (seperti Beranda/Playlist/Setelan); chat pribadi & room tetap layar penuh. Menekan tab lain di navbar menutup halaman sosial.
- Room dirombak ke gaya liquid glass (kartu buat room, kartu room aktif, undangan, kotak lirik, dialog keluar).
- Lirik AI: baris "judul/artis" yang dihalusinasikan Whisper di awal lagu dibuang; cache lirik dibersihkan supaya lagu dibuat ulang dengan alur web.

