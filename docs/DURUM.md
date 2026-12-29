# Durum

## 2026-12-23 — V4.5 Ekran tanıma sertleştirme (dal `claude/v4-5-tanima`)
- Seçili sekme işareti yazının üst düğümünde olsa da (TikTok ve X sekmeleri böyle çizilebiliyor) sekme tanınıyor; eskiden profil sayılıyordu.
- Sekmeler kayan sayfanın içinde ya da ekranın ortasında (üst %60) olsa da seçili sekme tanınıyor; liste içindeki seçili olmayan kullanıcı yazıları yine sayılmıyor.
- Bütün sayfayı kaplayan "seçili" düğüm sekme sayılmıyor; alt gezinme çubuğundaki seçili sekme sayılmıyor.
- TikTok "Liked" / "Beğenilen" sekme adları eklendi. Sayılı başlıklar ("Gönderiler 1.234") tanınıyor.
- 9 yeni test; 3'ü eski kodda başarısızdı. Gerçek TikTok/X/Facebook dökümleri gelince kesinleşecek.
- Rastgele koşul testi (KarisikTest): 300 koşulda motor kuralları (sonlanma, denemede silmeme, günlük sınır, seçim modu dışında dokunmama, engelde durma, fazla saymama, yanlış alarm olmaması). İki hata buldu ve düzeltildi: V3 doğrulaması Instagram'ın seçim sınırına takılan kareleri "silinmedi" sayıp yanlış duruyordu (300'de 10); tek kaçan dokunuş "seçim olmadı" ile durduruyordu (300'de 6; V1'e de taşındı). 99 test.

## 2026-12-23 — V4.4 Sağlamlık (dal `claude/v4-4-saglamlik`)
- V1 düzeltmesi (tüm dallara işlendi): "Sayaçları sıfırla" bugünkü sayıyı ve son engeli de siliyordu; günlük sınır ve 24 saatlik bekleme atlanabiliyordu. Artık yalnızca toplamlar sıfırlanıyor ("Toplamları sıfırla").
- Takipten çıkma: satır listeden kalkıp alttaki yukarı kayınca hesap "hâlâ takipte" sanılıyordu; satır artık hesap adıyla izleniyor. Dokunuş hesap sayfasını açarsa sayılmıyor, orada hiçbir şeye dokunmadan duruluyor.
- Hatırlatma telefon yeniden başlayınca kayboluyordu: zaman saklanıyor, açılışta yeniden kuruluyor (kapalıyken geçtiyse hemen gösteriliyor). Yeni izin: RECEIVE_BOOT_COMPLETED.
- Ana ekranda bugün takipten çıkılan / sınır. CI'da Android lint raporu (derlemeyi durdurmaz; 0 hata, 16 uyarı, hepsi görünüm/çeviri türünden).
- Tanı raporu: engel/hata ifadesi geçen yorumlar artık açık yazılmıyor, yalnızca ifade ve uzunluk.
- Android 12+ yedekleme ve cihaz aktarımı kapalı (sayaçlar, ayarlar, tanı paketi telefondan çıkmaz). 87 test.

## 2026-12-22 — V4.3 Facebook: tanı paketi (dal `claude/v4-3-facebook`)
- Panel Facebook'ta da çıkıyor; silme ve Git kapalı, Ekranı kaydet ve Paket çalışır.
- Facebook ekranları: etkinlik günlüğü, yorumlar ve ifadeler, yorumlar, beğeniler ve ifadeler, gönderileri yönet, arşiv, çöp kutusu (TR + EN, doğrulanmadı).
- Liste: [TANI-PAKETI.md](TANI-PAKETI.md#facebook-v43). 81 test geçiyor (2 yeni).
- V4 uygulamalarında silmeyi açmak için sıradaki adım: gelen tanı paketlerinden gerçek ekran örnekleri, eylem yazıları ve her uygulama için deneme modu.

## 2026-12-22 — V4.2 X: tanı paketi (dal `claude/v4-2-x`)
- Panel X'te de çıkıyor; silme ve Git kapalı, Ekranı kaydet ve Paket çalışır.
- X ekranları: profil, gönderiler, yanıtlar, medya, beğeniler, ayarlar (TR + EN, doğrulanmadı). Sekmeli ekranlarda seçili sekme türü belirler.
- Liste: [TANI-PAKETI.md](TANI-PAKETI.md#x-v42). 79 test geçiyor (3 yeni).

## 2026-12-22 — V4.1 TikTok: tanı paketi (dal `claude/v4-1-tiktok`)
- Panel artık TikTok'ta da çıkıyor (başlıkta "Deleter · TikTok"). **Silme ve Git kapalı**; Ekranı kaydet ve Paket çalışır.
- TikTok ekranları tanınıyor: profil, beğenilen videolar, favoriler, yeniden paylaşımlar, ayarlar, etkinlik merkezi, izleme geçmişi, yorum geçmişi (TR + EN, telefonda doğrulanmadı).
- Uygulamalar birbirinin ekranını almaz; paket her ekranın uygulamasını yazar; tanı raporu yüklü bütün desteklenen uygulamaların sürümünü yazar.
- Ekrem için liste: [TANI-PAKETI.md](TANI-PAKETI.md#tiktok-v41).
- 76 test geçiyor (4 yeni).

## 2026-12-22 — V3 Sağlamlık (dal `claude/v3-saglamlik`)
- **Silme sonrası doğrulama:** onaydan önce seçilenler (ekranda tek açıklamalı olanlar) not alınır; silmeden sonra yarısından fazlası listede durursa kısa süre beklenir, yine duruyorsa parti sayılmadan durulur ("Silme doğrulanamadı").
- **İzinli hatırlatma:** kullanıcı açarsa, işlem engelinden 24 saat sonra ya da günlük sınır dolunca ertesi sabah 09:00'da bildirim. Deleter kendiliğinden silmeye başlamaz.
- **Regresyon seti:** `motor/src/test/resources/tani/beklenen.txt`; her gerçek tanı dökümünün beklenen ekran türü. Yeni döküm eklenip satırı yazılmazsa test düşer.
- 72 test geçiyor (4 yeni).

## 2026-12-22 — V2.3 Ekranlara kendiliğinden gitme (dal `claude/v2-3-gezinme`)
- Git'in dokunuşları da üstteki pencere denetiminden geçer (28 Aralık): Instagram'ın üstünde başka bir uygulama ya da okunamayan bir pencere varsa dokunulmaz, kısa süre yeniden okunur, sürerse durulur; bekletilen adım ancak ekran değişmediyse uygulanır. Git sırasında işlem engeli görülürse 24 saat beklemesi başlar ve Sil o süre kapalı kalır. Git hangi nedenle durursa dursun, o anda ekranda engel uyarısı varsa da bekleme başlar.
- Git son basamağa (ör. Gönderiler, Reels, Beğeniler) yalnız yolun bir önceki ekranında basar (29 Aralık): alt çubuktaki Reels sekmesine ve profildeki Gönderiler/Reels/Etiketler sekmelerine basmaz. Seçimli hedeflerde yalnız başlık yetmez; son basamağa önceki ekrandan basılmış ya da ekranda Seç düğmesi olmalı. Reels akışı (Seç düğmesi yok) ne Git'in hedefi ne de arşiv türü sayılır. Tür tahmini yalnız ekranın üst kısmındaki başlığa bakar; alt çubuktaki Reels Beğeniler/Yorumlar tahminini bozmaz. Varsayım: Instagram 459'da alt çubuk ve profil sekmelerinin gerçek açıklamaları telefonda görülmedi.
- Panelde **Git**: Instagram'ın herhangi bir ekranından, Deleter'da seçilen hedefe gider (Beğeniler, Yorumlar, Hikâye yanıtları, Değerlendirmeler, Çıkartma yanıtları, Etiketler, Son aramalar, Gönderiler, Reels, Kaydedilenler > Tüm gönderiler).
- Her okumada yolun en ileri görünen adımına basar (Profil > Seçenekler > Hareketlerin > ...), yolun ortasından devam eder. Yalnızca yol üzerindeki gezinme yazılarına dokunur; bir yazı üç kez açılmazsa ya da yolun hiçbir adımı ekranda yoksa durur. Takip edilenler elle açılır.
- 68 test geçiyor (5 yeni; Türkçe ve İngilizce menü ağacıyla).
- **Doğrulanmadı:** menü yazıları (Seçenekler düğmesinin açıklaması, Fotoğraflar ve videolar) telefonda.

## 2026-12-22 — V2.2 Gönderiler: önce arşiv (dal `claude/v2-2-arsiv`)
- Gönderiler / Reels ekranında (Hareketlerin > Fotoğraflar ve videolar) seçilenler **arşivlenir** ("Arşivle"): geri alınabilir. Reels ekranında yalnız arşivleme açıktır; kalıcı silme yalnız Gönderiler ekranında yapılır, Reels'te açıksa dokunmadan durulur (28 Aralık). Bir iş hangi ekranda başladıysa o ekranda sürer: Gönderiler'de başlayan iş Reels'e, Kaydedilenler'de başlayan iş başka bir ekrana geçilince durur. Kaydedilenler'in "Tüm gönderiler" ekranı da Kaydedilenler sayılır.
- Kalıcı silme ayrı bir tür; varsayılan kapalı. Açmak için: (1) Deleter'da "Gönderileri kalıcı silmeye izin ver" kutusu, (2) açılan onay penceresinde "Evet, kalıcı sil", (3) panelde Sil'e iki kez basmak. Onay yoksa motor hiçbir şeye dokunmadan durur (testli).
- Deneysel: ekran telefonda doğrulanmadı.
- 63 test geçiyor (6 yeni).

## 2026-12-22 — V2.1 Kaydedilenler ve takipten çıkma (dal `claude/v2-1-kaydedilen-takip`)
- **Kaydedilenler:** seç > "Kaydedilenlerden kaldır" > onayla (Profil > ☰ > Kaydedilenler > Tüm gönderiler).
- **Takip edilenler:** seçim yok; satırdaki "Takiptesin"e tek tek basılır, onay penceresi çıkarsa "Takibi bırak" ile onaylanır, düğme "Takip et"e dönünce sayılır. Her hesaptan sonra dinlenme (Temkinli 6–12 sn), ayrı günlük sınır (Temkinli 50, Normal 100, Hızlı 150). Üç hesapta art arda onaylanmazsa durur.
- İkisi de deneysel: Dene hiçbir şeye dokunmaz; Sil yalnızca "Deneysel türlerde silmeye izin ver" açıksa.
- 57 test geçiyor (6 yeni).

## 2026-12-22 — V2.0 Etkileşimler (dal `claude/v2-0-etkilesimler`)
- Yeni türler: hikâye yanıtları, değerlendirmeler, etiketler (eylem "Etiketleri kaldır"), çıkartma yanıtları — aynı seç > sil > onayla akışıyla; son aramalar — tek "Tümünü temizle" düğmesi ve onayla.
- Bu ekranlar telefonda doğrulanmadı: **deneysel**. Dene her zaman çalışır ve hiçbir şey silmez; Sil yalnızca Deleter'da "Deneysel türlerde silmeye izin ver" açıksa (varsayılan kapalı).
- "Tümünü temizle" listenin hepsini birden sildiği için önce liste sonuna kadar yalnızca okuyarak kaydırılır ve kayıtlar tek tek sayılır (27 Aralık düzeltmesi). Liste kaydırılabilir görünmese de kaydırılır; ardışık ekranlar örtüşen satırlarıyla birleştirilir. Sayım kesin değilse düğmeye hiç basılmaz ve açık bir mesajla durulur: satırlar birbirinden ayırt edilemiyorsa, kaydırınca liste kesintisiz okunamıyorsa ya da 80 kaydırmada listenin sonuna varılamıyorsa. Toplam günlük sınırdan büyükse yine hiç başlanmaz.
- Ekran türü, başlıklardan yalnızca biri görünüyorsa belirlenir (Etkileşimler menüsü gibi çok başlıklı ekranlarda başlamaz).
- V2 türleri "Silinen diğer" sayacında; günlük sınır bütün türler için ortak.
- V2 ve sonrası dalların derlemeleri ön sürüm olarak, kendi bağlantılarıyla yayınlanıyor; sabit bağlantı V1/V1.1'de kalıyor.
- 51 test geçiyor (10 yeni).
- **Doğrulanmadı:** bu beş ekranın gerçek yazıları ve düzeni; Tanı paketi gelince gerçek dökümlerle düzeltilecek.

## 2026-12-22 — V1.1 Tanı paketi (dal `claude/v1-1-tani`)
- Panelde **Ekranı kaydet**: ekranı yalnızca okur, türünü tanır (Hareketlerin, Etkileşimler, Beğeniler, Yorumlar, Hikâye yanıtları, Değerlendirmeler, Etiketler, Çıkartma yanıtları, Son aramalar, Gönderiler, Reels, Hikâyeler, Kaydedilenler, Takip edilenler), maskeli dökümünü pakete ekler.
- **Paket (n)**: kaydedilen ekranlar tek dosya olarak paylaşılır; basılı tutunca paket silinir. Dosya dışa kapalı bir sağlayıcıyla, yalnızca paylaşım sırasında okunabilir.
- Ekran başlıkları (yalnızca Beğeniler telefonda doğrulandı) tanı dökümünde maskelenmiyor; kullanıcı yazıları maskeli.
- 41 test geçiyor (7 yeni: gerçek döküm → tür, başlık tanıma, listedeki yazının başlık sayılmaması, maskeleme, hiçbir şeye dokunmama, paket sınırı).
- Ekrem için liste: [TANI-PAKETI.md](TANI-PAKETI.md).

## 2026-12-20 — kalıcı imza
- `KEYSTORE_PAROLA` secret'ı eklendi. Bu dal derlemesi kalıcı anahtarı üretip şifreli olarak `imza/deleter.keystore.enc` dosyasına koyar; bundan sonraki bütün sürümler aynı anahtarla imzalanır. Geçici imzalı sürümden geçerken eski uygulama bir kez kaldırılır.

## 2026-12-19 — süre dökümü, uyarlanır bekleme, README
- Her çalışmada aşama aşama süre ölçülüyor (okuma, Seç, dokunma, kaydırma, seçimin yansıması, onay, Instagram'ın silmesi, dinlenme); panel parti sürelerini, Tanı raporu dökümün tamamını gösteriyor. Ayrıntı: [PROFIL.md](PROFIL.md).
- Parmak dokunuşları arası 18–24 ms'den 12–16 ms'ye indi.
- Uyarlanır bekleme: ekran beklemeleri sorunsuzken kısalıyor, dokunuş kaçınca uzuyor; partiler arası dinlenme Instagram yavaşlayınca ya da hata verince uzuyor, hiçbir zaman ayardakinden kısa olmuyor. İşlem engelinde durma ve günlük sınır aynı.
- Benzetimde 100 beğeni, onay ve silme dahil: tıklamayla 5,9 sn, parmakla 8,8 sn, Instagram silmeyi geç bitirse bile 11,1 sn (hedef 15 sn altı).
- README kurulum ve kullanım için yenilendi (Türkçe, kısa İngilizce).
- Yorumlarda hızlı seçim, geciken ekran ve geç biten silme için test eklendi.
- v1.0.0 hazırlığı: `v*` etiketiyle derleme gerçek sürüm olarak (ön sürüm değil) yayınlanıyor, sürüm adı etiketten geliyor ("1.0.0"); geçici anahtarla imzalanmayı reddediyor. Gerçek sürüm çıktıktan sonra dal derlemeleri ön sürüm olarak yayınlanıyor, sabit indirme bağlantısı gerçek sürümde kalıyor. Sürüm notu taslağı: [SURUM-NOTLARI.md](SURUM-NOTLARI.md).
- 34 test geçiyor.
- **Doğrulanmadı:** telefondaki gerçek süre ve 100'lük gerçek Sil, Yorumlar ekranı.
- **v1.0.0 için Ekrem'in adımları:** S25+'ta 100'lük Sil ve Tanı raporu; Yorumlar ekranında Dene; repo secret'ı `KEYSTORE_PAROLA`; PR #1'i birleştirme ve v1.0.0'ı yayınlama onayı.

## 2026-12-15 — makine hızında seçim
- 0.1.7 denemesi: 100 beğeni 39 sn. Süre şuralara gidiyordu: her ekran okumasında düğüm önbelleği baştan boşaltılıp bütün ağaç yeniden çekiliyordu; kareler tek tek, her dokunuşun bitmesi beklenerek seçiliyordu; her geçişten sonra doğrulama ve kaydırma ayrı adımlardı; adımlar arası en az 150 ms sabit bekleme vardı.
- Değişenler:
  - Önbellek yalnızca motor isteyince ya da 1 sn'de bir boşaltılıyor; ekran dışındaki (eksi genişlikli) sayfaların içine inilmiyor. Okuma süresi ölçülüp özette ve tanı raporunda gösteriliyor.
  - Tıklama modunda ekrandaki bütün karelere art arda ACTION_CLICK gönderiliyor, hiçbir olay beklenmiyor. Parmak modunda hepsi tek çok-parmaklı harekette (en fazla 20 parmak, aralarında 18–24 ms).
  - İlk geçiş bir kez doğrulanıyor; sonraki geçişlerde dokunuş ve kaydırma tek adım, doğrulama yalnızca alt düğmedeki "(n)" sayacıyla, sayaç 30 geride kalınca ya da hedefe varınca. Hedefe varınca hemen Beğenmekten Vazgeç'e basılıyor.
  - Sayaç iki okumada artmazsa Instagram'ın seçim sınırı sayılıyor, seçili olanlar siliniyor.
  - Aynı kareye iki kez dokunulmuyor (ikinci dokunuş seçimi kaldırırdı): dokunulan kareler açıklamasıyla ya da yeriyle izleniyor.
  - Kaydırma uzun ve hızlı (220 ms), sonda parmak 60 ms bekletiliyor ki liste savrulmasın.
  - Tıklama işe yaramazsa parmağa geçiliyor ve bu bir dahaki çalıştırmada hatırlanıyor.
- Sahte ekranda ölçüm (okuma 100 ms varsayımı; parti arası dinlenme hariç): 100 beğeni tıklama modunda ~5,6 sn'de seçiliyor, ~6,1 sn'de siliniyor; parmak modunda ~9,4 / ~9,9 sn.
- Instagram'da daha hızlı yerli yol: 459 sürümünün dökümünde "Tümünü seç" yok; yalnızca sıralama ("En yeniden en eskiye") ve tarih filtresi ("Tüm tarihler") var. Tarih filtresi seçimi hızlandırmıyor, yalnızca listeyi daraltıyor. Uzun basıp sürükleyerek çoklu seçim doğrulanmadı.
- 30 test geçiyor.
- **Doğrulanmadı:** telefondaki gerçek süre, karelere ACTION_CLICK'in işleyip işlemediği, Instagram'ın art arda gelen dokunuşları kaçırıp kaçırmadığı, uzun kaydırmanın kare atlatıp atlatmadığı, seçim sınırı, onay penceresi, sunucu tarafında silmenin süresi, Yorumlar ekranı.

## 2026-12-15 — 0.1.7: hızlı seçim, ayarlanabilir parti
- 0.1.5 denemesi: seçim elle yapmaktan yavaştı, 10'luk parti zorunluydu.
- Ekrandaki seçilmemiş kareler tek geçişte sırayla dokunulup seçiliyor; geçişten sonra bir kez okunup doğrulanıyor (☑ ya da "(n)"), sonra kaydırıp devam ediliyor. Önce erişilebilirlik tıklaması deneniyor; seçim olmazsa parmak dokunuşuna geçiliyor.
- Parti boyu ayarı: 10 / 50 / 100 (varsayılan) / Instagram'ın izin verdiği kadar. Instagram daha fazla seçtirmezse seçili olanlar silinip sonraki partiye geçiliyor.
- Sahte ekranda ölçüm (okuma 150 ms, dokunuş 30 ms varsayımıyla): 100 beğeni Temkinli ~18 sn'de seçiliyor, ~21 sn'de siliniyor; parti arası dinlenme ayrı. Telefonda süre farklı olabilir; panel her partinin seçim süresini gösteriyor.
- 29 test geçiyor.
- **Doğrulanmadı:** erişilebilirlik tıklamasının Instagram karelerinde çalışıp çalışmadığı, hızlı dokunuşları Instagram'ın kaçırıp kaçırmadığı, kaydırma, Instagram'ın seçim sınırı, onay penceresi, Yorumlar ekranı.

## 2026-12-15 — 0.1.4: seçim doğru okunuyor
- 0.1.3 raporları: seçim aslında çalışmıştı (3 kare ☑, "Beğenmekten Vazgeç (3)" etkin, üstte İptal) ama uygulama eski ekranı okuyup "seçim olmadı" dedi. Hiçbir şey silinmedi.
- Düzeltmeler: her okumada erişilebilirlik önbelleği temizleniyor, içerik değişimi olayları dinleniyor; seçim kararı birkaç okuma bekleyip ☑, düğmedeki "(n)" sayısı, düğmenin etkinliği ve İptal'e bakarak veriliyor; tüm dokunuşlar parmak hareketiyle; panelin altında kalan kareye panelin dışındaki bir noktasından dokunuluyor.
- İkinci gerçek ekran (3 seçili) test verisi olarak eklendi; 24 test geçiyor.
- **Doğrulanmadı:** onay penceresi, silme sonrası görünüm, Yorumlar ekranı.

## 2026-12-15 — 0.1.2: gerçek ekrana göre düzeltme
- İlk S25+ tanı raporu (Instagram 459) geldi: 0.1.1 Beğeniler ızgarasını bulamadı (yanlış liste seçimi), alttaki "Beğenmekten Vazgeç"i göremedi.
- Liste artık işaret kutularını içeren en küçük liste; görünmez/ekran dışı düğümler atılıyor; öğeler kare kare CompoundButton; alt çubuğun altına düşen kareye dokunulmuyor; silme düğmesinin pasif/etkin hâli izleniyor; kaydırılamayan listede parmakla kaydırma.
- Gerçek ekran test verisi eklendi; 21 test geçiyor.
- **Doğrulanmadı:** karelere dokunuşun seçmesi, onay penceresi, silme sonrası görünüm, Yorumlar ekranı.

## 2026-12-15 — V1 kodlandı, telefonda denenmedi
- Motor yazıldı; sahte Instagram ekranında 15 test geçiyor (TR/EN, ızgara satırları, onay penceresinin yeri, deneme, günlük sınır, işlem engeli, yanlış ekran, bozuk Seç düğmesi, panelin altı).
- Android katmanı yazıldı: erişilebilirlik servisi, yüzen panel, ana ekran, tanı raporu.
- APK GitHub Actions'ta derleniyor (bu ortamda Android SDK indirilemediği için yerelde derlenmedi).
- **Doğrulanmadı:** Instagram'ın gerçek ekran yapısı ve yazıları (bkz. INSTAGRAM-ARAYUZ.md). İlk S25+ denemesi ve tanı raporu bekleniyor.
