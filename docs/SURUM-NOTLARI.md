# Deleter 1.1.1

Yalnızca tanı paketinin maskelemesi değişti. Silme motoru, ekran türleri ve beğeni/yorum silme 1.1.0 ile aynı.

- Tanı paketi V2'nin tanıyacağı düğme yazılarını artık gizlemiyor: Arşivle, Kaldır, Kaydedilenlerden kaldır, Tümünü temizle, Tüm gönderiler, Takiptesin, Takip et, Takipten çık ve menü adları (Yanıtlar, Fotoğraflar ve videolar...). 1.1.0 bunları gizlediği için paket V2 için eksik kalıyordu.
- Bilinmeyen bir menü adı yalnızca bütün kelimeleri kapalı bir arayüz sözlüğündeyse (TR + EN) açık kalır. Kişi adı olarak da kullanılan kelimeler (Can, Deniz, Su...) sözlükte yok.
- Gizlilik düzeltmesi (1.1.0'da da vardı): bir ekran başlığıyla aynı yazılan kullanıcı adları ("reels", "following", "son.aramalar") 1.1.0'ın paketinde açık kalabiliyordu. Artık @, _, # içeren, harfleri arasında nokta olan ya da tek kelime ve küçük harfle başlayan yazılar her zaman gizli.
- Kullanıcı adları, isimler, yorumlar, arama satırları ve uzun numaralar gizli kalıyor; Son aramalar ve Takip edilenler ekranları için ayrı testler eklendi.

# Deleter 1.1.0

1.0.0'ın üstüne **Tanı paketi**: Instagram ekranlarını hiçbir şeye dokunmadan kaydedip tek dosyada paylaşma. Yeni silme türü yok; beğeni ve yorum silme 1.0.0 ile aynı.

**İndir:** aşağıdaki `deleter.apk`. 1.0.0'ın üstüne doğrudan kurulur. Kurulum ve kullanım: [README](https://github.com/iwillcodesomething/deleter#readme).

## Yenilikler
- Paneldeki **Ekranı kaydet**: açık ekranı yalnızca okur ve maskeli dökümünü pakete ekler. Dokunmaz, kaydırmaz, silmez.
- **Paket (n)**: toplanan ekranları tek dosya olarak paylaşma penceresiyle gönderir. Basılı tutunca paket silinir.
- Ekran türü tanıma: kaydedilen her ekran Beğeniler, Yorumlar, Hikâye yanıtları, Son aramalar gibi türlere ayrılır.
- Hangi 6 ekranın kaydedileceği (~4 dk): [docs/TANI-PAKETI.md](https://github.com/iwillcodesomething/deleter/blob/main/docs/TANI-PAKETI.md).
- Tanı raporu ve paket: kullanıcı adları ve yorumlar gizli. Bir yorumda engel ya da hata ifadesi geçse bile yorumun kendisi gizli kalır.
- Paket dosyası yalnızca paylaşma anında, salt okunur ve geçici izinle verilir; uygulama dışına kendiliğinden çıkmaz.

## Güvenlik düzeltmeleri (1.0.0'da da vardı)
- Instagram'da önceden açık kalmış bir seçim (ör. seçim sırasında Durdur'a basılmışsa) artık önce İptal ile temizlenir. 1.0.0 yeni partiyi eski seçimin üstüne ekleyip ikisini birlikte silebiliyor ve günlük sınırı aşabiliyordu.
- Parti, silme düğmesine basıldığı anda bugünkü sayıya yazılır. Silme bitmeden Durdur'a basılsa, ekran kapansa ya da engel uyarısı gelse de silinenler sayılır (en kötü durumda sayı biraz fazla çıkar, hiçbir zaman eksik değil).
- Seçilen sayı parti hedefini aşarsa (geç güncellenen sayaç) onaylamaz, partiyi baştan kurar.
- Gelen arama, bildirim ya da sohbet balonu Instagram'ın üstündeyse ona dokunmaz; düğmenin üstü örtülüyse durur.
- 24 saatlik engel beklemesi artık uygulamadan kaldırılamaz ("Engel uyarısını kaldır" düğmesi yok); ana ekran beklemenin ne zaman biteceğini gösterir. Deneme bu sürede de çalışır.
- Tanı raporunda bilinen bir arayüz kelimesiyle başlayan ya da biten kişisel yazılar ("Sil bunu …" gibi) artık gizlenir; yalnızca tam arayüz yazıları açık kalır.
- Sayaçlar diske hemen yazılır; parti sonrası uygulama kapansa da bugünkü sayı kaybolmaz.
- Ekran türü her parti başında ve silmeden önce yeniden denetlenir. Dinlenme sırasında Instagram'da başka bir ekrana (ör. Gönderiler) geçilirse hiçbir şeye dokunmadan durur. 1.0.0 yalnızca ilk partide denetliyordu.
- Tanı raporunda arayüz kelimesiyle gelen uzun ya da birden çok sayı grubu ("Tamam 0532 …" gibi telefon numaraları) gizlenir; yalnızca kısa seçim sayaçları açık kalır.
- Instagram'ın işlem engeli penceresi, yazısı pencerenin kaydırılabilir gövdesindeyken de tanınır. 1.0.0 bu durumda engeli kaçırıp 24 saatlik beklemeyi başlatmayabiliyordu.
- Bir gönderinin yorum sayfasındaki "Kapat" gibi düğmeler artık seçim modu sanılmaz; seçim modu yalnızca İptal/Cancel ya da işaret kutularıyla tanınır, satırlara dokunulmaz.
- Partiler arasındaki dinlenmede ve hata sonrası beklemede ekran her saniye yalnızca okunur (hiçbir şeye dokunulmaz). Dinlenme sırasında çıkıp kapanan bir işlem engeli uyarısı da görülür ve Deleter durur; 1.0.0 bunu kaçırıp silmeye devam edebiliyordu. Dinlenmenin süresi değişmedi.
- Seçim sayacı binlik ayraçla ("1.234", "1,234") yazılınca doğru okunur. Sayaç seçim sırasında küçülürse silmeden durur. 1.0.0 "1.000"i 1 okuyup günlük sınırı aşabiliyordu.
- Kıvrık kesme işaretiyle yazılmış hata uyarıları da ("Couldn’t unlike", "Couldn’t delete") tanınır; İngilizce arayüzde böyle bir hata görülünce sonraki partiye geçilmez, beklenir ve gerekirse durulur. 1.0.0 yalnız düz kesme işaretli biçimi tanıyordu.
- Çalışma hangi nedenle durursa dursun (Durdur'a basmak, ekranın değişmesi, başka bir uyarı) o anda Instagram ekranı yalnızca okunur; ekranda işlem engeli uyarısı varsa neden "işlem engeli" olarak kaydedilir ve 24 saatlik bekleme başlar. Sil'e basıldığında ekranın başlığı görünmüyor ama engel penceresi açıksa da engel kaydedilir. Listedeki bir yorumda engel ifadesi geçmesi beklemeyi başlatmaz. 1.0.0 bu durumlarda engeli kaydetmiyor, Sil hemen yeniden açılabiliyordu.
- Instagram'ın üstündeki pencere denetimi artık emin olamayınca dokunmuyor: pencereler okunamazsa, Instagram penceresi bulunamazsa ya da içeriği okunamayan bir pencere dokunulacak yeri örterse aynı adım kısa süre (yaklaşık 2 sn) yeniden denenir, sürerse dokunmadan durulur. Bekletilen adım uygulanmadan önce Instagram ekranı yeniden okunur; ekran, onay penceresi ya da seçim sayısı bu arada değiştiyse dokunulmaz ve durulur. Kaydırmanın parmak yolu da denetleniyor. Deleter'ın paneli, dokunulacak yeri örtmeyen durum ve gezinme çubukları ve Instagram'ın kendi onay penceresi çalışmayı durdurmaz. Durma mesajında ve Tanı raporunda öteki uygulamanın paket adı yerine pencere türü yazılır; eski sürümün kaydında kalmış paket adları da gösterilmez. 1.0.0 belirsizlikte dokunuyor ve kaydırmayı hiç denetlemiyordu.
- Günlük sınırı dolduran son partiden sonra 5 saniye daha yalnızca okuyarak izlenir; bu sırada çıkan işlem engeli uyarısı da görülür ve 24 saatlik bekleme başlar. 1.0.0 sınıra varınca hemen duruyor, son partinin engelini kaçırabiliyordu.
- Onay penceresine basmadan hemen önce düğmedeki sayı ve pencerenin sorusundaki sayı yeniden okunur. Seçim ekrana geç yansıyıp sayı sayılandan büyük çıkarsa onaylanmaz, parti baştan kurulur; üç kez olursa silmeden durulur. Sınır: Instagram sayıyı ne düğmede ne pencerede gösterirse bu denetim yapılamaz; o zaman yalnızca dokunulan sayı sayılır.

## Değişmeyenler
- Günlük sınır ve partiler arası dinlenme aynı; hiçbirini atlayan bir yol yok (sınır ve denetim testleri).
- İnternet izni yok, şifre istemez.

## Bilinen sınırlar
- Instagram arayüzünü değiştirirse Deleter o ekranı tanımayıp durabilir; Tanı raporu ya da paket gönder.
- Silinen beğeni ve yorumlar geri gelmez.
