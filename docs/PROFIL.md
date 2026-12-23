# Süre dökümü (profil)

Deleter ağ isteği yapmaz; Instagram'ın kendi ekranını erişilebilirlik servisiyle kullanır. Bu yüzden süre; ekranı okumaya, dokunmaya, kaydırmaya, Instagram'ın ekranı güncellemesini beklemeye, onay penceresine, Instagram'ın silmeyi bitirmesine ve partiler arası dinlenmeye gider.

## Aşamalar

| Aşama | Ne ölçülür |
|---|---|
| Ekranı okuma | Erişilebilirlik ağacının okunması (her adımda bir kez) |
| Seç'e basıp seçim modunu bekleme | Seç dokunuşu ve seçim modunun açılması |
| Karelere dokunma | Toplu tıklama ya da çok-parmaklı dokunuş hareketi |
| Listeyi kaydırma | Kaydırma hareketi (220 ms sürükleme + 60 ms tutma) |
| Seçimin ekrana yansımasını bekleme | "(n)" sayacının ve ☑'lerin yetişmesi için kısa beklemeler |
| Beğenmekten Vazgeç'e basma ve onay penceresi | Alt düğme ve onay penceresi |
| Instagram'ın silmeyi bitirmesini bekleme | Onaydan sonra listenin yenilenmesi (sunucu yanıtı dahil) |
| Partiler arası dinlenme | Hız ayarındaki bekleme; süre hedefine sayılmaz |

Telefonda her çalışmadan sonra panel parti sürelerini gösterir; aşama aşama döküm **Tanı** raporundadır ("Son çalışma" bölümü).

## Benzetim (sahte Instagram ekranı, 100 beğeni, tek parti)

Varsayımlar: ekran okuma 100 ms, erişilebilirlik tıklaması 3 ms, parmak dokunuşu 10 ms ve aralar 12–16 ms, kaydırma 280 ms. Gerçek telefonda sayılar farklı olacak; bu tablo yalnızca sürenin nereye gittiğini gösterir.

| Aşama | Tıklama | Parmak | Parmak, ekran 2 okuma geç | Parmak, ekran geç, Instagram silmeyi ~2 sn'de bitiriyor |
|---|---|---|---|---|
| Ekranı okuma | 1,3 sn | 2,0 sn | 2,2 sn | 2,8 sn |
| Seç ve seçim modu | 0,3 sn | 0,3 sn | 0,3 sn | 0,3 sn |
| Karelere dokunma | 0,3 sn | 1,7 sn | 1,7 sn | 1,7 sn |
| Listeyi kaydırma | 2,2 sn | 2,2 sn | 2,2 sn | 2,2 sn |
| Seçimin yansımasını bekleme | 1,2 sn | 2,0 sn | 2,2 sn | 2,2 sn |
| Vazgeç ve onay | 0,3 sn | 0,3 sn | 0,3 sn | 0,3 sn |
| Instagram'ın silmesi | 0,4 sn | 0,4 sn | 0,4 sn | 1,7 sn |
| **Toplam (dinlenme hariç)** | **5,9 sn** | **8,8 sn** | **9,3 sn** | **11,1 sn** |

Hedef: onay ve Instagram'ın silmesi dahil 100 beğeni **15 sn'nin altında**. Test (`yuz begeni suresi olculur`) bu dört durumda hedefi denetler.

0.1.7'de gerçek telefonda 100 beğeni 39 sn sürmüştü. Nedenleri: her okumada önbelleğin baştan boşaltılması, karelere tek tek ve her dokunuşun bitmesi beklenerek dokunulması, ayrı doğrulama ve kaydırma adımları, adımlar arası en az 150 ms sabit bekleme. 0.1.9'da bunlar kaldırıldı.

## Uyarlanır bekleme

- **Ekran beklemeleri** (seçimin ve onay penceresinin görünmesi, dokunuş araları) sorunsuz partilerde %30'a kadar kısalır, dokunuşlar kaçınca 1,5 katına çıkar (en çok 3 kat).
- **Partiler arası dinlenme** yalnızca uzayabilir: Instagram silmeyi ~3 sn'den geç bitirirse ya da hata gösterirse iki katına çıkar (en çok 4 kat), sorunsuz partilerde yeniden hız ayarındaki süreye iner. **Hiçbir zaman ayardakinden kısa olmaz.**
- **İşlem engeli** görülünce, uyarlanır beklemeden bağımsız olarak hemen durulur ve 24 saat uyarısı verilir. Günlük sınır (Temkinli 300) değişmez.
