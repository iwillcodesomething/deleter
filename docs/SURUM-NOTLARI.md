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

## Değişmeyenler
- Günlük sınır, 24 saatlik engel beklemesi ve partiler arası dinlenme aynı; hiçbirini atlayan bir yol yok (yeni sınır testleri).
- İnternet izni yok, şifre istemez.

## Bilinen sınırlar
- Instagram arayüzünü değiştirirse Deleter o ekranı tanımayıp durabilir; Tanı raporu ya da paket gönder.
- Silinen beğeni ve yorumlar geri gelmez.
