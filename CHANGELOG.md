## 2.47.1
- Lirik AI diubah total: lirik dari web jadi acuan utama (dicari di beberapa situs, AI hanya menyalin & memverifikasi bahwa itu lagu yang benar), hasil dengar Whisper hanya memberi waktu. Tiap baris dicocokkan: yang mirip memakai teks web, yang sangat berbeda mencari sumber lain, dan kalau benar-benar tidak ada baru memakai hasil dengar AI.

## 2.47.0
- Fitur kosmetik dihapus: menu Kosmetik di Setelan & Privasi, halaman kosmetik, panel owner Kosmetik, dan semua tampilan bingkai/plat/efek/bubble kosmetik di profil dan chat.
- Lirik: judul pendek kembar ("Nak" vs "Nak.." vs "Nak.") dibedakan dari titik dan durasi (selisih maksimal 5 dtk); cache lirik lama dibuang.
- Lirik AI: lirik rujukan dari web dicari dulu dan dipakai sebagai petunjuk kosakata untuk Whisper, lalu dipakai lagi untuk koreksi (kata seperti "nak" tidak jadi "nah").

## 2.46.3
- Bug "Nak" vs "Nak..": hasil pencarian dengan judul beda tanda baca tidak lagi dianggap duplikat, jadi dua-duanya muncul dan yang persis sama didahulukan. Lirik juga tidak lagi tertukar antar judul yang beda titik.
- Lirik dari audio: server mencari lirik rujukan di web, lalu AI membetulkan kata yang salah dengar / berlebih sebelum ditampilkan.

## 2.46.2
- Perbaikan build (AudioTranscriber).

## 2.46.1
- Pencarian dirombak dan dipakai di SEMUA tempat (Cari, Dengar Bareng, tambah ke playlist, catatan): ketik "artis judul" atau "judul artis" -> kartu artis di paling atas, lagu yang dimaksud tepat di bawahnya. Judul yang persis sama ("Nak") kini menang atas yang mirip ("Nak..").
- Pencari lagu Dengar Bareng: fokus otomatis, tombol hapus, kartu artis, lebih cepat (300 ms).
- Lirik dari audio: audio diunduh 4 potongan sekaligus (jauh lebih cepat) dan layar lirik menampilkan tahap ("Mengunduh audio 45%", "Mentranskripsi di server").

## 2.46.0
- Semua kosmetik non-owner digambar ulang: bingkai (cincin timbul + permata + kilau, Emas bermahkota, Sakura berbunga, Hiu bersirip, Api & Es berbentuk baru), plat nama (lapisan kaca, bulan/hiu/matahari/ombak berlapis), gelembung chat (kilap kaca + hiasan per tema), efek profil (kilau, gelembung pelangi, kelopak, salju, hujan percik, hati, konfeti 3D, matrix, bara).
- Kepala naga tidak lagi tampil sendirian: emblem Raja Iblis dan adegan Slayer kini menampilkan naga utuh (leher, badan, sayap, ekor). Lidah api bingkai Raja Iblis memakai bentuk api berkelok.
- Lirik: batas waktu penyedia dipercepat (7 -> 4,5 dtk). Pengaturan lirik menampilkan sisa kesempatan "Buat dari audio" dan jam reset.

## 2.45.0
- Lirik dari audio: kalau lagu tidak punya lirik di sumber mana pun, tombol "Buat lirik dari audio" mengirim audio lagu ke Whisper (Edge Function transcribe-lyrics) dan menghasilkan teks bersinkron per baris dan per kata. Hasil disimpan di perangkat. Opsi otomatis di Pengaturan lirik.

## 2.44.1
- Api digambar ulang di semua kosmetik owner (bingkai, plat, gelembung, efek, adegan Phoenix): bukan lagi paku runcing, tapi lidah api berkelok dengan badan bulat, ujung menekuk, empat lapis warna (halo, merah-jingga, kuning, inti terang).

## 2.44.0
- Plat nama owner digambar ulang (prototipe teruji): Storm (awan, hujan, petir berkedip), Slayer (baja sikat + pedang diagonal + bingkai emas + kilau menyapu), Phoenix (api naik + bara + bulu emas).
- Gelembung chat owner: kilap kaca, hujan (Storm), ornamen sudut emas (Slayer), cahaya api (Phoenix), nebula (Void), garis dalam di tepi.
- Efek latar: riak air + awan gelap (Storm), lingkaran sihir emas (Slayer), bulu api melayang (Phoenix).

## 2.43.1
- Bingkai owner digambar ulang (diuji lewat prototipe): Storm = cincin awan petir + petir bercabang yang berkedip; Slayer = cincin baja-emas bergerigi, sinar suci berputar, empat pedang menyilang, permata; Phoenix = sayap kecil tiga lapis di kiri-kanan cincin api.

## 2.43.0
- Phoenix digambar ulang (sudah diuji lewat prototipe): sayap terbuka tiga lapis, ekor merak dengan mata tepat di ujung bulu, lidah api di antara bulu, badan lebih besar.
- Raja Iblis: naga kini hitam arang dengan cahaya tepi merah, mata merah menyala, membran sayap gelap, duri/jambul bercahaya merah.

## 2.42.0
- Navbar: gelembung penanda kini kaca (rim, sorot, pembiasan, bayangan).
- Dynamic Island tema "Liquid Glass": lapisan kaca (sorot atas, bayangan dasar, tepi gradasi).
- Dengar Bareng lebih rapat: polling 350/450 ms, toleransi drift 450 ms (jeda 2 dtk antar seek), pemilik menyiarkan posisi tiap 1,5 dtk dan langsung saat loncat >0,7 dtk.

## 2.41.0
- Room: pemutar dikunci ke satu lagu room (antrean sisa/ulangi/acak dibuang tiap siklus), jadi habis lagu pemilik lanjut ke antrean room, bukan lagu lain.
- Room: tombol mode lirik pindah ke kiri atas (sebelumnya menimpa tombol pengaturan lirik).
- Liquid Glass: sorot putih di ujung/sudut dihapus; tepi kini gradasi halus atas-bawah.
- Widget baru bertema "Liquid Glass" (id 12) dan tema Dynamic Island "Liquid Glass".
- Phoenix didesain ulang: ekor merak bermata, sayap tiga lapis (jingga, biru-ungu, emas), jambul api, sisik dada.

## 2.40.1
- Perbaikan build: bentrok nama setter di GlassStyle.

## 2.40.0
- Liquid Glass merata: semua halaman sosial (Chat, Room, Catatan, Profil) kini berlatar Samudra, bukan hitam polos; gelembung chat, kolom ketik, chip, tombol ikon, dan baris di Beranda/Koleksi/Profil/Statistik/Room memakai kaca bening dengan tepi bercahaya.
- Pemutar penuh: sampul bersudut 30 dp dengan tepi kaca, tombol putar kaca bertinta warna lagu.
- Dialog, tab (indikator kaca), dan kolom pencarian bergaya kaca.

## 2.39.0
- Redesain Liquid Glass: gaya Liquid Glass + latar Samudra (teal-biru gelap dengan cahaya melayang) jadi bawaan; pengguna lama dipindah sekali (bisa diganti di Tampilan).
- Saklar, slider, tombol bulat, tombol kapsul, sheet, navbar dan mini-player sekarang kaca: tepi bercahaya, pantulan, pembiasan warna, bayangan.
- Halaman baru Setelan -> Gaya kaca: Blur, Pembiasan, Pantulan, Tepi, Bayangan dengan pratinjau langsung dan tombol reset.

## 2.38.0
- Desain kartu lagu lebih kecil dan rapat bergaya Spotify: kartu rak Beranda 160 -> 132 dp (sudut 10 dp, tanpa bayangan/gradien, penanda sedang diputar kecil di pojok), kotak pilihan cepat & daftar dua baris jadi ubin 56 dp dengan sampul rata kiri, baris lagu 48 dp, kotak di Koleksi/Pencarian sudut 8 dp, teks 13/12 sp.
- Semua kartu dan baris lagu memantul halus saat ditekan.

## 2.37.1
- Perbaikan build: ikon kutip di Room (import FormatQuote).
- Perpindahan halaman sosial (Pesan, Chat, Teman, Room, Profil, Kosmetik, dll) kini beranimasi: masuk dari bawah aplikasi dengan geser + fade + zoom, keluar dengan arah sebaliknya, dan antarhalaman geser maju/mundur dengan paralaks. Sebelumnya muncul dan hilang mendadak.
- Umpan balik tekan memantul (pegas) pada kartu Chat Global dan baris lagu.

## 2.37.0
- Room: tombol Mode lirik diganti ikon kutip (") supaya tidak tertukar dengan pengaturan lirik.
- Raja Iblis: adegan jadi film 14 dtk. Naga terbang melintas dan keluar layar; gelap + bumi bergemuruh + bara berhamburan; wajah naga (desain depan baru) muncul dari jauh, membesar memenuhi layar dan mengaum; menyemburkan api ke layar; kaca layar retak lalu pecah berhamburan; naga surut jadi asap. Ada suara raungan, gemuruh, api, dan kaca pecah.
- Kegelapan: robekan ruang melebar jadi lubang hitam, nebula, galaksi spiral.
- Dewa Petir: pusaran awan badai berputar, lalu awan terbelah dan berkas matahari emas turun di akhir.
- Pembunuh Naga: naga bayangan mengamuk lalu terbelah dua oleh pedang yang jatuh dan terlempar ke kiri-kanan.
- Burung Api: lahir dari bola api yang retak bercahaya, terbang ke atas, melintas, lalu menukik ke profil.

## 2.36.0
- Navbar: Chat kini di tengah (Beranda, Cari, Chat, Koleksi, Setelan).
- Room: tombol "Mode lirik" membuka Mode Lirik biasa (potret/lanskap); pemilik bisa prev/putar/next, anggota hanya mendengar.
- Chat teman & Chat Global: otomatis turun ke pesan terbaru saat keyboard terbuka atau pesan baru masuk.
- Kosmetik owner: adegan pembuka kini 12 dtk (naga 14 dtk) dengan alur panjang per tema, efek suara yang dibuat langsung dari gelombang (tanpa berkas), dan tampilan profil ikut bereaksi: lubang hitam menyedot isi profil lalu memuntahkannya, petir mengguncang layar, pedang menghantam & meretakkan layar, api membuat tampilan bergelombang panas, naga membuat layar bergetar.
- Lubang hitam: serpihan tampilan tersedot berputar, runtuh, ledakan gelombang kejut.
- Dewa Petir: awan, hujan, empat sambaran bercabang, retakan listrik, busur listrik mengitari profil.
- Pembunuh Naga: berkas cahaya, pedang jatuh, gelombang hantam, retakan emas, lingkaran sihir berputar, pilar cahaya.
- Burung Api: dinding api, burung phoenix terbang melintas lalu menukik ke profil dengan ledakan api.
- Raja Iblis: lambang intro memakai kepala naga tampak samping (desain baru) yang menyemburkan api.

## 2.35.1
- Navbar: tombol tengah Chat kini langsung membuka Pesan (tanpa menu).
- Beranda: ikon Teman (dengan lencana permintaan) di samping lonceng.
- Beranda: kartu Chat Global di bawah streak (pesan terbaru, foto pengirim, lencana pesan baru, tap untuk membuka).

## 2.35.0
- Kosmetik: tombol Terapkan tidak lagi keluar halaman; berubah jadi "✓ Kosmetik dipakai" dan mati kalau tidak ada perubahan.
- Raja Iblis: kepala naga (samping & wajah depan di intro) digambar ulang, tanduk melengkung, mata menyala, taring, rahang terbuka; badan naga bersisik berlapis dengan sirip punggung melengkung; api berlapis (selubung, tubuh, inti) dengan gumpalan lembut.
- Kegelapan: lubang hitam baru (cincin foton, cakram akresi miring dengan efek Doppler, lengkung cahaya, butir mengorbit) di bingkai, plat, efek profil, dan adegan pembuka.
- Burung Api: bulu-bulu api bergradasi, burung phoenix utuh di adegan pembuka (sayap berlapis, ekor panjang, jambul); api lebih lembut di semua bagian.
- Dewa Petir & Pembunuh Naga: kilat berpendar berlapis, pedang lebih detail (permata, kilau tepi, cahaya).

## 2.34.1
- Perbaikan centang chat: layar chat kini memuat ulang status terkirim/dibaca (sebelumnya hanya saat ada pesan baru). Pesan masuk ditandai "sampai" saat aplikasi terbuka (cek tiap 6 dtk).
- Chat teman langsung terbuka di pesan paling bawah (tanpa menggulir dari atas), dan hanya ikut turun kalau sudah di bawah.
- Bersihkan chat (ikon tong sampah di atas chat): pesan hilang hanya dari tampilanmu. Jalankan tahap46_bersihkan_chat.sql.

## 2.34.0
- Room: auto-lanjut ke lagu berikutnya saat lagu habis (deteksi akhir lagu diperbaiki), tombol sebelumnya & ulangi (mati / semua lagu dari atas ke bawah / satu lagu), riwayat lagu sesi.
- Room: sinkron lebih cepat (polling pemilik 0,6 dtk & anggota 0,8 dtk, koreksi geser lebih rapat, lagu antrean teratas disiapkan lebih awal).
- Room: tab Lirik dirapikan dalam panel + tombol "Mode lirik" layar penuh.
- Saat di room, mini player biasa diganti kartu room (gaya sama, ketuk untuk masuk room).
- Halaman buat room didesain ulang (hero beranimasi, saran nama, daftar fitur).

## 2.33.2
- Perbaikan build: import ikon Headphones di mini player.

## 2.33.1
- Antrean dari pencarian: lagu yang diketuk langsung main, antreannya diisi lagu MIRIP (radio YouTube Music: genre, suasana, era) bukan urutan hasil pencarian. Cadangan: lagu lain dari artis yang sama.
- Beranda: chip suasana (Bahagia, Santai, Perjalanan, Semangat, Galau, Fokus) kini mencari 3 kata kunci sekaligus tanpa kata "playlist" (yang tadinya mengembalikan kompilasi panjang lalu dibuang filter, jadi kosong). Rak Beranda kini mengutamakan rilisan lagu YouTube Music dan punya cadangan filter lebih longgar supaya tidak kosong.

## 2.33.0
- Dengar Bareng didesain ulang: kartu "sedang diputar" dengan sampul berdenyut, latar sampul, equalizer, judul yang bergeser halus saat lagu ganti, progres mulus. Tab baru Lirik (tersinkron, pakai pemutar yang sudah diselaraskan room). Perpindahan tab beranimasi searah geser, garis tab membal. Chat: pesan muncul dengan animasi membal + gelembung bergradasi. Daftar antrean/request beranimasi saat berubah.
- Beranda: saat di dalam room muncul kartu room (nama, lagu, jumlah online) yang bisa diketuk untuk kembali. Mini player menampilkan pita room; anggota (bukan pemilik) tidak bisa jeda/skip dari mini player, tombolnya diganti ikon room.

## 2.32.2
- Raja Iblis diberi lapisan tambahan: lidah api neraka & tanduk tulang di bingkai, mata iblis berkedip, rune terbakar mengorbit, sungai magma + duri tulang + mata iblis di plat nama, api & tanduk di gelembung, kolom api & rune melayang di efek profil.

## 2.32.1
- Kosmetik owner (Dewa Petir, Pembunuh Naga, Burung Api, Kegelapan) diberi lapisan detail: cahaya plasma, cincin putar, komet berekor, permata, sinar suci, jambul api, orbit planet, partikel spiral, hiasan sudut & cahaya tepi pada plat dan gelembung. Label kelangkaan mythic jadi "Owner".

## 2.32.0
- Panel Owner: halaman baru "Versi aplikasi pengguna" (sebaran versi dengan bar, daftar pengguna per versi, penanda versi lama, pintasan buat pengumuman update). Kosmetik: cari, urut per kelangkaan, pratinjau hidup (efek bisa diputar ulang), dan "Beri ke semua pengguna". Jalankan tahap45_owner_versi.sql.

## 2.31.1
- Kepala naga Raja Iblis didesain ulang: surai duri berkibar, tanduk beruas, duri alis & pipi, mata berkedip dengan pupil celah, rahang bersisik dengan taring, lidah, hidung berasap & percikan bara. Kepala depan: permata dahi berdenyut, duri batang hidung, sisik pipi, kelopak berkedip, janggut api.

## 2.31.0
- 4 set kosmetik owner baru selain Raja Iblis: Dewa Petir (petir), Pembunuh Naga (pedang & cahaya suci), Burung Api (phoenix), Kegelapan (lubang hitam). Masing-masing: bingkai, plat nama, efek profil + adegan pembuka, gelembung chat. Jalankan tahap44_kosmetik_owner.sql.

## 2.30.0
- Pencarian lagu dipisah dua jenis: "Lagu" (rilis biasa dari YouTube Music, dengan artis asli di atas) dan "YouTube" (video/unggahan YouTube). Pemisah ada di halaman pencarian (tab Lagu), pencari lagu Dengar Bareng (putar / antrean / request), dan "Tambah lagu" playlist.

## 2.29.0
- Pencarian lagu: artis asli didahulukan. Lagu dari artis yang namanya disebut di ketikan naik, sedangkan kanal "mirip nama" (mis. "Iwan Fals Musica", "... Official Fanpage") turun. Berlaku juga untuk pemilih lagu di Dengar Bareng; saran playlist hanya memakai lagu artis acuan yang sebenarnya. Kartu artis memilih artis dengan nama persis sama.
- Raja Iblis, detail baru: isi gelembung (pita magma mengalir, asap naik, rune berdenyut, bayangan tepi), permata rubi di sisi gelembung, plat nama (garis filigran emas, berlian hiasan, komet cahaya di tepi, rune, asap), bingkai foto (gelombang kejut, cincin tanda emas berputar, cincin rune berlawanan arah, lapis api kedua).

## 2.28.1
- Notifikasi chat menampilkan foto profil teman (bulat); kalau foto tidak ada/gagal dimuat, dipakai lingkaran berwarna dengan huruf depan nama. Deploy ulang Edge Function push-dm agar push ikut membawa foto.

## 2.28.0
- Dengar Bareng (tahap A): buat room, undang teman, dengar lagu yang sama tersinkron (lagu, posisi, putar/jeda). Pemilik memutar lagu & mengatur antrean (lagu berikutnya otomatis), member bisa request lagu (pemilik terima/tolak), mute semua / mute per anggota, keluarkan anggota, dan chat room. Buka dari ikon 🎧 di halaman Pesan. Jalankan tahap43_room.sql.
- Suara/mic menyusul di tahap B.

## 2.27.1
- "Lirik di layar kunci" kini ada di Pengaturan untuk semua pengguna (sebelumnya hanya owner).

## 2.27.0
- Centang pesan seperti WhatsApp: ✓ terkirim, ✓✓ sampai di HP teman, ✓✓ biru dibaca. Privasi → Chat → "Tanda dibaca" bisa dimatikan (kalau dimatikan, kamu juga tidak melihat tanda dibaca teman). Jalankan tahap42_centang.sql.
- Saran lagu playlist dirapikan: dipindah ke bawah daftar lagu, dipisah garis pembatas dan kartu tersendiri ("belum ada di playlist"), baris rapi dengan tombol + berbingkai.

## 2.26.0
- Notifikasi chat bisa dibalas langsung dari notifikasi (seperti WhatsApp) dan punya tombol "Tandai dibaca"; tampilan percakapan, balasanmu muncul di notifikasi.
- Status online teman lebih real-time: detak tiap 20 detik, jendela online 50 detik, dan offline seketika saat aplikasi ditutup / musik berhenti (jalankan tahap41_presence.sql).
- Baris status push di Pengaturan dihapus.

## 2.25.1
- Pengaturan → Tentang & bantuan: baris "Notifikasi chat (push)" menampilkan status pendaftaran dan bisa didaftarkan ulang dengan satu ketukan.

## 2.25.0
- Lirik: BetterLyrics sekarang sumber utama (lalu LrcLib dan lainnya); cache lirik lama dibuang agar urutan baru berlaku.
- Saran lagu di playlist (seperti Spotify): muncul saat playlist dibuka, mengikuti artis lagu yang terakhir ditambahkan (playlist kosong: dari artis yang sering kamu dengar). Tombol + menambah, ketuk memutar, ikon segarkan untuk saran lain.
- Pesan diagnosis "Push: ..." dihilangkan. google-services.json juga dibaca langsung oleh Gradle dari Secret sebagai cadangan.

## 2.24.1
- Diagnosis push: muncul pesan singkat ("Push: ...") yang menunjukkan status pendaftaran notifikasi (aktif / Firebase tidak ikut build / gagal daftar).

## 2.24.0
- Notifikasi chat real-time lewat FCM: pesan teman masuk seketika walau aplikasi ditutup (server mengirim push saat pesan terkirim). Pengecekan berkala tetap jadi cadangan.
- Token perangkat didaftarkan setelah login dan dihapus saat keluar akun. Tanpa google-services.json aplikasi tetap terbangun (tanpa push).

## 2.23.0
- Notifikasi pesan teman: muncul saat ada chat masuk (dicek tiap ±8 detik selama aplikasi hidup, dan tiap ±15 menit lewat WorkManager walau aplikasi ditutup); diketuk langsung membuka chat-nya.
- Ikon notifikasi sekarang lambang AOTO (cincin + huruf A) untuk semua notifikasi, termasuk pemutar musik.

## 2.22.0
- Pencarian lagu: rilis resmi dari artisnya (YouTube Music, urut kepopuleran) digabung dan dinaikkan ke atas untuk hampir semua lagu, tanpa duplikat.
- Intro Raja Iblis: kepala naga depan didesain ulang (surai api, kumis, tanduk beruas, sisik, mata menyala, rahang bergerak); api kini bola api besar dari mulut + gelombang kejut + bara, bukan memenuhi layar. Naga terbang tidak diubah.
- Gelembung Raja Iblis: isi dalam dirancang ulang (obsidian bersisik, urat lava, api di dasar, bingkai emas); panjang naga dibatasi (maks 150dp) sehingga tidak ikut memanjang.
- Plat nama: bingkai foto, tanduk & sayap tidak lagi terpotong batas plat.

## 2.21.2
- Intro Raja Iblis: lambang kepala naga kini menghadap LURUS ke layar (tanduk, mata menyala, taring) dan menyemburkan api ke arah penonton; api memancar dari mulut dan menjalar dari seluruh tepi layar sampai layar terasa terbakar.

## 2.21.1
- Intro profil Raja Iblis: lambang kepala naga bernapas api di lingkaran sihir muncul dulu, baru naga raksasa masuk (±11 detik).
- Gelembung Raja Iblis: naga lebih besar dan rebahan memanjang di atas gelembung, mendengkur, sesekali mendengus api kecil dan "z z z".
- Pelat nama Raja Iblis dirancang ulang: obsidian bersisik, retakan lava, sayap naga, lidah api, bingkai emas bergerigi, tanduk sudut.
- Pencarian: rilis resmi dari artisnya (YouTube Music) didahulukan dari unggahan label; kanal lirik/cover/karaoke diturunkan.

## 2.21.0
- Raja Iblis didesain ulang total: naga raksasa (badan bersisik, sayap bertulang, tanduk, kumis, napas api) masuk saat profil dibuka, berputar keliling layar ±9 detik sambil menyemburkan api, lalu melesat pergi.
- Bingkai foto Raja Iblis: naga kecil mengepak mengorbit foto; gelembung chat Raja Iblis: naga bertengger di atas gelembung, ekor berayun & sesekali menyembur api.
- Lencana OWNER dirancang ulang: pelat berbingkai emas, tanduk & api kecil, kilau menyusuri tepi, sayap naga mengepak.

## 2.20.1
- Pencarian lagu: kata kunci di JUDUL didahulukan dari yang cuma cocok nama artis; tab Lagu hanya berisi lagu; kartu artis hanya untuk artis terkenal (>=300 rb subscriber).
- Lirik: sumber tanpa metadata ditolak untuk judul pendek/umum dan yang tanpa waktu; cache lirik lama dibuang.

## 2.20.0
- Pencarian lagu: kalau ketikan cocok dengan nama artis, kartu artis muncul paling atas, diikuti lagu aslinya; lagu yang dibawakan artis itu didahulukan dari cover.
- Chat teman: geser pesan ke kanan untuk membalas (kartu kutipan ala WA). Balasan catatan tampil rapi sebagai kartu, tanpa teks aneh.
- Indikator mengetik real-time (hilang seketika saat kolom kosong / pesan terkirim); chat teman diperbarui tiap 1,5 detik.
- Server (tahap 38).

## 2.19.2
- Saat memilih lagu untuk catatan, kartu mini tidak muncul lagi dan antreanmu dipulihkan setelah selesai.
- Lagu & lirik hasil pencarian catatan diprefetch supaya mulai lebih cepat.

## 2.19.1
- Perbaikan build 2.19.0 (animasi titik mengetik).

## 2.19.0
- Efek legendary & mythic punya adegan pembuka saat profil dibuka (naga terbang Raja Iblis, komet emas, pemindai kode, badai es) lalu menghilang pelan.
- Chat teman: gelembung titik tiga saat teman mengetik (tidak ada di chat global); animasi pop saat pesan baru di chat teman & global.
- Balasan catatan tampil sebagai kartu kutipan (judul lagu + isi), tanpa kode mentah.
- Catatan musik langsung putar dari awal potongan tanpa menunggu.
- Server (tahap 37): tabel/fungsi "mengetik".

## 2.18.3
- Perbaikan build 2.18.2 (kotak playlist).

## 2.18.2
- Akun baru langsung diarahkan ke halaman "Lengkapi profilmu" (nama, username, bio, foto); sekali per akun, bisa dilewati.

## 2.18.1
- Keamanan: gambar profil/banner/sampul dari data orang lain hanya dimuat dari host tepercaya; izin yang tidak perlu dihapus; mode kunci layar tidak bisa dipaksa aplikasi lain.
- Server (tahap 36): semua fungsi tertutup untuk tamu kecuali yang memang publik, fungsi bantu internal tidak bisa dipanggil langsung, URL foto dibatasi ke penyimpanan sendiri / Google.

## 2.18.0
- Efek profil memenuhi seluruh halaman: kuat di awal, lalu menipis jadi partikel jarang. Efek baru "Badai Es".
- Foto profil & gambar lebih cepat (cache disk, ukuran decode, muat lebih dulu di chat global).
- Foto lagu di catatan tidak lagi punya ruang kosong.
- Kartu mini tidak sempat muncul saat melihat catatan; lagu catatan mulai langsung dari potongan.
- Grid kotak dirapikan, plus mode kotak untuk playlist.
- Pencarian dan lirik lebih cepat (batas tunggu lebih pendek, lirik disiapkan lebih awal, hasil pencarian diingat).

## 2.17.3
- Lagu mulai lebih cepat: NewPipe tanpa uji awal, cadangan tidak menunggu lama, penyangga awal lebih kecil, dan alamat audio disiapkan lebih dulu untuk hasil pencarian, beranda, dan catatan teman.

## 2.17.2
- Kosmetik: pratinjau tidak lagi membengkak menutupi layar saat efek dipilih (tombol jadi bisa ditekan lagi).
- Catatan teman: lagu kita dijeda lalu dilanjutkan persis seperti semula setelah keluar; kartu mini tidak tersisa.
- Isi playlist: semua aksi (unduh, urutkan, tampilan, tambah, atur urutan, bagikan) digabung di satu tombol ⋮.

## 2.17.1
- Perbaikan build 2.17.0.
- Tautan bagikan playlist (pencarian / disukai) kini tautan Aoto; tombol bagikan di playlist disukai.
- Favorit, Riwayat, Unduhan: pilihan tampilan daftar atau kotak.
- Playlist yang baru diubah / dibuka pindah ke atas.
- Beranda: kartu lagu baru, daftar dua baris, lebih banyak lagu.

## 2.17.0
- Lirik di layar kunci asli: saklar di Pengaturan + izin tampil di atas aplikasi lain; muncul saat layar dinyalakan.
- Kosmetik Raja Iblis (bingkai, plat, efek, gelembung) khusus owner; lencana owner bertema iblis dengan sayap.
- Catatan orang lain tidak lagi menampilkan mini player; sentuhan tidak lagi tembus ke layar belakang.
- Kosmetik profil otomatis dicoba ulang bila gagal dimuat.

# Catatan perubahan

## 2.16.0
- Mode Lirik baru (ikon kutip di pemutar atau Pengaturan): lirik layar penuh, potret atau lanskap.
- Lirik catatan IG memakai komponen halaman lirik (isi per kata).
- Kosmetik: +42 item baru, jenis baru Gelembung chat (DM dan Chat Global), banyak yang bergerak; dikelompokkan per jenis lalu rarity.
- Profil orang: efek kosmetik punya animasi masuk; titik online tidak lagi tertutup bingkai.
- Profil sendiri punya dua tampilan: Saya dan Publik. Butuh SQL tahap 33.

## 2.15.0
- Layar kunci: kotak hitam di atas lirik hilang (pakai topeng pudar), lirik terisi per kata seperti halaman lirik, latar sampul kabur, kartu pemutar kini Liquid Glass (lensa pembias latar, tepi bercahaya, kilap menyapu).
- Catatan ala Instagram: potongan lagu 4 baris + lirik beranimasi per kata, lagu diputar dari awal potongan dan diulang, catatan sendiri juga beranimasi ("Tinggalkan catatan baru" / "Hapus catatan"), catatan berlaku 24 jam. Butuh SQL tahap 32.
- Chat (DM) bergaya Instagram: header dengan foto, gelembung gradasi ungu-biru dan abu gelap, foto lawan bicara di sisi gelembung, penanda waktu, kolom ketik berbentuk pil.

## 2.14.2
- Chat Global: tab Pesan/Teman dihapus, bug layar terdorong saat mengetik diperbaiki (keyboard dihitung dua kali).
- Catatan ala Instagram: lagu langsung terdengar saat catatan dibuka, lirik muncul beranimasi; pemilih lagu punya pratinjau suara.
- Mode Kunci Layar beranimasi; tombolnya dipindah ke header pemutar agar tidak bentrok dengan pengaturan lirik.
- Elemen peringkat di Beranda dihapus.

## 2.14.0
- Mode Kunci Layar: tampilan ala layar kunci (jam besar, lirik berjalan, kartu pemutar dengan sebelumnya/jeda/berikutnya), layar tetap menyala. Buka dari ikon gembok di panel lirik atau Pengaturan.
- Chat Global dirombak (kartu pesan, peringatan, pesan baru, balas, penghitung huruf, tab Global/Pesan/Teman).
- Tampilan sosial memakai latar gelap polos ala Instagram; catatan lebih besar; pemilih lagu punya tab Untuk Anda / Sedang tren.
- Animasi peringkat kini hanya di dalam kotak, dan kotaknya juga tampil di Beranda.

## 2.13.1
- Catatan gaya Instagram: tombol lagu (cari lagu), pilih satu baris lirik, editor warna terpisah (Terapkan/Hapus), ketuk lagu di catatan teman untuk memutar.
- Pemilihan pengguna di panel owner (Kosmetik) berupa daftar yang bisa dicentang.
- Lagu yang butuh login YouTube otomatis dicarikan unggahan lain.
- Chat global dan Pesan berdesain gelembung berkelompok; daftar teman dipisah Online/Offline.

## 2.13.0
- Dihapus: lirik buatan AI.
- Pesan, Teman, Chat global didesain ulang bergaya Instagram (catatan berwarna + lagu, balas lewat lembar bawah, gelembung gradasi, tab meluncur).
- Kosmetik profil: bingkai foto, plat nama, efek profil (termasuk set emas). Diberikan owner atau terbuka di level tertentu.
- Navbar: tombol garis tiga beranimasi, menu bisa digeser seperti navbar bawah, navbar tidak turun saat tidak ada lagu.
- Privasi profil didesain ulang; panel owner: Kosmetik dan Ringkasan sosial.

## 2.12.0
- Gambar di halaman Cari dan daftar lagu selalu tampil: cadangan thumbnail otomatis + placeholder, bukan kotak kosong.
- Playback: error IO berulang kini membuang cache lagu itu dan pindah ke NewPipe; percobaan ulang ditambah.
- Lirik: pencocokan lebih ketat (sumber tanpa verifikasi diberi skor rendah), cache lirik lama dibuang.
- Lirik AI sebagai pilihan terakhir (butuh Edge Function ai-lyrics).
- Streak: api berdenyut, angka menghitung naik, progres beranimasi.
- Peringkat: latar animasi berbeda untuk Mendengar dan Donasi.
- Detail playlist: simpan & bagikan digabung ke satu menu; tombol ikon punya animasi tekan.

## 2.11.0
- Sosial: ketuk nama di peringkat untuk membuka profil orang lain (status online, lagu yang sedang didengar, statistik, lagu favorit).
- Teman: permintaan teman, daftar teman, cari pengguna, blokir.
- Pesan: chat pribadi gaya Instagram dengan catatan 24 jam; chat global.
- Privasi profil: pilih siapa yang bisa melihat & bagian yang disembunyikan.
- Navbar baru: tombol tiga garis, menu terbuka ke atas (ada mini player) atau ke samping.
- Setelan dipecah jadi menu dan sub-halaman.
- Panel owner: moderasi chat global, kata terlarang, mode lambat, bisu.
- Halaman profil web dipercantik.

## 2.10.0

- **Panel Owner**: pengumuman terjadwal (pilih hari, jam mulai/selesai, tanggal mulai, dan "muncul lagi tiap hari"), pesan ke satu pengguna lewat username, tombol "Kirim tes ke akunku", salin pengumuman lama ke formulir, dan ringkasan donasi (hari ini, bulan ini, total).

## 2.9.2

- **Bagikan lagu & playlist diaktifkan kembali.** Tautan `aoto://p/KODE` dan `https://domainmu/p/KODE` kini benar-benar membuka Aoto (sebelumnya manifest tidak punya filter tautan, jadi tombol "Buka di Aoto" tidak berfungsi).
- Halaman web memberi pesan jelas kalau `CLOUD_URL` / `CLOUD_KEY` belum diisi di Vercel.

## 2.9.1

- **Notifikasi donasi** sekarang punya jalur cadangan: selain realtime, owner memeriksa donasi baru tiap ±15 detik selama Aoto berjalan.
- **Profil publik** dipindah ke kartu Akun di Setelan (langsung di bawah "Sinkronkan sekarang").
- **Setelan dirapikan**: pilihan Ikon aplikasi dan Font dihapus. Font kembali ke bawaan.

## 2.9.0

- **Donasi masuk otomatis (owner)**: webhook Trakteer, Saweria, atau umum mencatat donasi ke server, dan HP owner langsung menerima notifikasi "Donasi masuk" lewat koneksi realtime. Donasi ganda dicegah, dan pesan berisi `@username` otomatis menautkan donasi ke akun Aoto itu.
- **Profil publik**: Setelan > Privasi > "Halaman profil publik" (mati secara bawaan). Level, total dengar, dan 5 lagu teratas bisa dibuka lewat link web tanpa aplikasi.

## 2.8.0

- **Playlist cerdas** di Koleksi: "Baru kamu dengar", "Favorit bulan ini", dan "Lama nggak diputar" (favorit/isi playlist yang belum diputar 45 hari). Dibuat otomatis dari riwayat putar.
- **Hapus lagu kembar** dan **Gabungkan playlist** di halaman playlist.
- **Cari lewat lirik**: chip di halaman Cari. Ketik potongan lirik, hasilnya dicocokkan ke lagu yang bisa diputar.
- **Kartu "Sedang kuputar"**: menu lagu > Bagikan kartu lagu. Format Kotak atau Story, simpan ke galeri atau bagikan.
- **Tema ikut jam** dan **Mode hemat baterai** di Setelan > Personalisasi.
- **Getaran halus** saat pindah halaman pemutar dan saat menutupnya.
- **Panel Owner**: halaman "Lagu gagal diputar" (dicatat lokal, dengan ringkasan penyebab terbanyak).

## 2.7.0

- **Mode lirik**: pilih Daftar (menggulir seperti biasa) atau **Fokus** (satu baris besar di tengah, satu baris sebelumnya dan dua sesudahnya meredup, berganti dengan geser halus). Karaoke per kata, terjemahan, dan romanisasi tetap jalan di mode Fokus. Lirik tanpa waktu otomatis memakai Daftar.
- **Warna isian lirik**: Putih, Aksen (mengikuti sampul), Kuning, Mint, atau Pink untuk baris yang sedang dinyanyikan.

## 2.6.0

- **Tema baru: Liquid Glass** (Setelan > Tampilan > Gaya). Lebih bening dari Kaca: lekuk cahaya tebal, bayangan dalam, tepi berpendar sian/magenta. Bar bawah ikut memburamkan isi di belakangnya.
- **Lebih mulus**: blur latar sungguhan tidak lagi merekam layar saat pemutar penuh terbuka, dan bisa dimatikan di Setelan > Personalisasi.
- **Bagikan lirik**: sheet kini bisa digulir (opsi bawah tidak lagi terpotong), ada tombol **Simpan** ke galeri (Pictures/Aoto), opsi Sampul tampil/sembunyi dan Tanda logo Aoto; pratinjau dirender ringan, hasil ekspor tetap ukuran penuh.
- **Pemutar**: geser kiri hanya sampai Lirik; Antrean dibuka lewat tab, jadi mudah kembali.
- **Widget dan Dynamic Island**: tombol sebelumnya/putar-jeda/berikutnya dirombak (lingkaran kaca, ikon bersudut membulat).
- **Setelan**: Audio digabung satu kartu, tinggi baris seragam, saklar blur latar, subjudul baru.

## 2.5.0

- **Atur urutan playlist**: tombol ⇅ di playlist membuka layar seret-untuk-memindah (plus tombol "ke paling atas"). Urutan tersimpan sebagai "Urutan saya".
- **Impor playlist dari CSV** (Exportify, TuneMyMusic, dll.) lewat "Tempel daftar" > "Pilih berkas CSV"; kolom judul/artis dikenali otomatis.
- **Halaman Cari** menampilkan rak "Terakhir diputar" dan "Paling sering".
- **Beranda**: chip suasana (Bahagia, Santai, Perjalanan, Semangat, Galau, Fokus) yang langsung memutar, kisi "Speed dial" 3 kolom dari lagu paling sering diputar (dilengkapi favorit), dan "Terakhir diputar" jadi "Lanjut dengar".
- **Poster lirik**: 7 font (tambah Ramping, Santai, Tulis) dan 9 warna teks; "Otomatis" kini condong ke warna sampul.
- **Dialog donasi** menampilkan tautan berupa gambar (mis. kode QRIS) langsung di dalam dialog.

## 2.4.0

- **Navbar melipat saat scroll ke bawah** dan muncul lagi saat scroll ke atas; mini player ikut turun dan menempel di dasar layar.
- **Setelan ditata ulang**: urutan baru Akun, Audio (kualitas + kontrol suara), Tampilan & fitur, Personalisasi, Pemutaran, Penyimpanan, Privasi & cadangan, Aplikasi. Baris "Penyimpanan" yang dobel digabung.
- **Panel Owner dikelompokkan**: Pantau, Konten, Sistem; ikon dobel diganti.
- **Koleksi**: label "Playlist saya" selalu tampil.

## 2.3.0

- **Pemutar**: geser kiri untuk Lirik, geser lagi untuk Antrean (kanan untuk kembali), dengan animasi antar halaman. Tarik ke bawah untuk menutup: halaman ikut turun dan mengecil, lalu kembali ke beranda. Animasi buka/tutup dari mini player juga ikut membesar/mengecil.
- **Bagikan lirik jadi poster**: ada sampul dan judul, pratinjau langsung, latar Gradasi/Polos/Buram/Kaca, format Kotak/Story, 4 font, tebal, rata teks, dan warna teks.
- **Pencarian lebih andal**: kartu hasil memakai kunci stabil dan buang duplikat; sampul kartu genre dimuat bergantian (maks. 2) dan disimpan di perangkat, tidak lagi menyaingi pencarian sungguhan.
- **Pemilih ikon aplikasi** ditata ulang (pratinjau ikon + nama).
- Dihapus: fitur "Jeda riwayat dengar" dan lencana VIP.

## 2.2.3

- Perbaikan build: `addOutline`/`clipPath` pada tema kaca, delegasi state pada pilihan font.

## 2.2.2

- **Bluetooth resume diperbaiki**: sebelumnya tidak akan pernah terpicu di Android 12+ karena butuh izin Bluetooth; sekarang memakai deteksi perangkat audio tanpa izin.
- **Animasi widget lirik tidak lagi terpotong** oleh update progres yang masuk di tengah animasi.
- **Ikon alternatif**: nama komponen dibuat tetap supaya tidak gagal pada varian build dengan applicationId berbeda.
- **Keamanan**: tautan hanya dibuka lewat https (http dulu diizinkan), dan tautan bagikan dari aplikasi lain diabaikan selama fitur bagikan dimatikan.

## 2.2.1

- **Keamanan**: pemutar hanya menerima pengendali tepercaya (sistem, Android Auto, Wear, Bluetooth, Assistant), aplikasi lain tidak bisa mengendalikan atau membaca lagu yang sedang diputar.
- **Keamanan**: berkas cadangan dan M3U dibatasi ukurannya, dan tipe data cadangan diperiksa agar berkas rusak/jahat tidak membuat aplikasi crash.
- **Keamanan**: workflow GitHub tidak menyimpan kredensial checkout, dan artefak debug dihapus otomatis setelah 7 hari.

## 2.2.0

- **Navbar kaca sungguhan** (Android 12+): isi layar di belakang navbar benar-benar diburamkan dan ditembus, lalu diberi kilap dan tepi bercahaya. Di Android lebih lama tampil sebagai kaca bening biasa.

## 2.1.0

- **Urutkan daftar lagu** (favorit, playlist, unduhan): ditambahkan, terbaru, judul A–Z/Z–A, artis, durasi. Pilihan diingat per daftar dan ikut menentukan urutan putar.
- **Tema Kaca dibuat ulang**: kilap, pantulan cahaya, pita cahaya diagonal, dan tepi bercahaya, bukan sekadar blur.

## 2.0.0

- **Ekspor/impor playlist M3U** (tautan YouTube / YouTube Music).
- **Lanjut otomatis saat Bluetooth tersambung** (opsional, hanya jika lagu baru dijeda dalam 10 menit).

## 1.9.9

- **Navbar bisa digeser**: tekan lalu geser kiri/kanan, indikator mengikuti jari (membesar, ada getar halus) dan tab berpindah saat dilewati.
- **Pilihan font** (Bawaan, Sans, Serif, Mono, Tulis) di Pengaturan > Personalisasi.

## 1.9.8

- **Ikon aplikasi alternatif** (Biru, Neon, Ruby, Hutan, Senja, Mono), dipilih di Pengaturan > Personalisasi.
- **Refresh rate tinggi** (120 Hz) opsional.
- **Jeda riwayat dengar**: lagu yang diputar tidak dicatat ke riwayat dan statistik.

## 1.9.7

- **Cadangkan & pulihkan pengaturan** (tema, gaya, widget, streak, riwayat) ke berkas JSON lokal; data akun dan token tidak ikut.
- **Blokir tangkapan layar** dan pratinjau Recents (opsional).
- **Ubin Pengaturan Cepat** untuk putar/jeda tanpa membuka aplikasi.

## 1.9.6

- **Widget lirik beranimasi lagi**: saat baris berganti, baris lama naik & memudar lalu baris baru naik dari bawah (seperti di Dynamic Island).
  Animasi digambar sebagai gambar bertahap, jadi tidak ada lagi baris kosong atau kedip.

## 1.9.5

- **Widget lirik**: area lirik sekarang digambar sebagai satu gambar (bukan TextView/ViewFlipper), jadi baris tidak lagi kosong atau
  berkedip saat berganti; ukuran huruf menyesuaikan otomatis.
- **NewPipe jadi sumber utama** pencarian audio: berjalan lebih dulu, klien langsung ikut berlomba sebagai cadangan setelah 2,5 detik
  (langsung jalan kalau NewPipe baru gagal).
- **Judul panjang bergeser pelan** (marquee) di pemutar, mini player, dan Dynamic Island, tidak lagi terpotong "...".

## 1.9.4

- **Perbaikan crash saat dibuka**: build tanpa `CLOUD_URL` / `CLOUD_KEY` yang dipasang di atas versi lama (yang masih menyimpan sesi login)
  membuat aplikasi crash. Permintaan ke server sekarang dilewati kalau server belum dikonfigurasi.

## 1.9.3

- Pembaruan widget streak dipindah ke thread terpisah dan aman dipanggil di proses yang baru dimulai.

## 1.9.2

- Setelan -> **Lisensi & kode sumber** membuka repo kode sumber (kewajiban GPL bagi penerima APK).
- Tambah `NOTICE.md` (pemberitahuan GPL) dan catatan nama/logo di README.

## 1.9.1

- **Widget lirik**: baris lirik tidak lagi hilang sesaat saat berganti baris (animasi ViewFlipper di widget dimatikan;
  teks diganti langsung). Pilihan "Animasi pergantian baris" dihapus dari Setelan.
- **Bagikan lagu & playlist dinonaktifkan sementara** lewat satu saklar (`AppConfig.SHARE_ENABLED`): tombol disembunyikan,
  tautan bagikan yang masuk diabaikan, dan filter tautan dihapus dari manifest. Bagikan lirik/rekap/streak sebagai gambar
  tetap aktif.

## 1.9.0

- **Streak**: kartu Beranda menampilkan progres menit hari ini dan peringatan saat streak hampir putus; ringkasan
  berisi jumlah hari terhitung minggu ini.
- **Widget streak** baru (2x2): api, angka, dan tujuh hari terakhir. Bisa dipasang dari lembar Streak.
- **Lirik**: tambahan sumber cadangan Lyrics.ovh untuk lirik biasa kalau sumber bersinkron tidak menemukan apa-apa.
- **Pemutaran**: mulai berbunyi lebih cepat (buffer awal 0,6 dtk, pengecekan URL memakai sambungan yang sudah
  dihangatkan, pemanasan sambungan ke lebih banyak host, pembersihan cache lama tidak lagi di thread utama).
- **Layar pembuka** tidak menahan layar lebih lama dari animasinya.
- **Repo**: dibersihkan untuk publik (dokumentasi, templat issue/PR, kebijakan keamanan, Dependabot); konfigurasi
  server memakai nama netral (`CLOUD_URL`, `CLOUD_KEY`).

> Pengguna GitHub Actions: nama secret konfigurasi server berubah menjadi `CLOUD_URL` dan `CLOUD_KEY` (lihat `docs/BUILD.md`).
