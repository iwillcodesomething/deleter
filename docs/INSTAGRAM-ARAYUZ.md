# Instagram Android arayüzü — bulgular

Durum işaretleri: **[kaynak]** yazılı kaynaktan, **[varsayım]** tahmin, **[doğrulandı]** telefonda görüldü.

## Yol
- Profil > ☰ > **Your activity / Hareketlerin** > **Interactions / Etkileşimler** > **Likes / Beğeniler** ya da **Comments / Yorumlar**. [kaynak: GuidingTech 2024, Alphr]
- Türkçe menü adları "Hareketlerin", "Etkileşimler", "Beğeniler", "Yorumlar". [varsayım — telefonda doğrulanacak]

## Beğeniler ekranı — Instagram 459.0.0.47.68, Türkçe, Galaxy S25+ (2026-12-15 tanı raporu)
Test verisi: `motor/src/test/resources/tani/ig459-begeniler-secim.txt` ve `ig459-begeniler-3-secili.txt` (maskeli).
- Başlık **"Beğenmeler"**, sağ üstte **"Seç"** düğmesi. [doğrulandı]
- Ekran Bloks ile çiziliyor. Arkada ana akış (eksi genişlikli, görünmez düğümler) ağaçta duruyor; yok sayılmalı. [doğrulandı]
- Izgara bir RecyclerView ama **kaydırılabilir işaretli değil**; kaydırılabilir olan onu saran sayfa kaydırıcısı. 0.1.1 yanlış listeyi seçtiği için 0 öğe buldu. [doğrulandı]
- Izgara satır başına 3 kare; her kare kimliksiz, işaretlenebilir bir **CompoundButton (☐)**. [doğrulandı]
- Seç'e basmadan önce de altta **"Beğenmekten Vazgeç"** çubuğu var (sayı yok), seçim yokken **pasif**. [doğrulandı]
- Kareye (☐) parmakla dokununca kare **☑** oluyor, iç düğmesi seçili işaretini alıyor. [doğrulandı, 0.1.3 raporu]
- Seçim varken alt çubuk **etkin** ve sayılı: "Beğenmekten Vazgeç (3)"; üstteki "Seç" yerine **"İptal"** geliyor. [doğrulandı]
- Ekran güncellenince erişilebilirlik ağacı hemen yenilenmeyebiliyor; uygulama her okumadan önce önbelleği temizliyor ve seçimi birkaç kez yeniden okuyarak karar veriyor. [0.1.3'teki yanlış sonucun nedeni, çıkarım]
- Deleter paneli sol sütundaki karelerin üstüne gelebiliyor; o kareye panelin dışında kalan bir noktasından dokunuluyor. [0.1.3 raporu: 9 kareden 7'si sayıldı]
- Sıralama çipleri ayrı bir yatay listede: "En yeniden en eskiye", "Tüm tarihler". [doğrulandı]
- Onay penceresi ve silme sonrası görünüm: **henüz görülmedi**.

## Beğeniler ekranı — ilk kaynak notları
- Beğenilen gönderiler ızgara hâlinde; üstte **Sort & filter / Sırala ve filtrele**. [kaynak]
- Sağ üstte **Select / Seç**; seçim modunda karelere dokunarak seçilir, altta **Unlike (N) / Beğenmekten Vazgeç**. [kaynak: GuidingTech, Alphr]
- Uzun basarak seçim de mümkün. [kaynak: Alphr, iOS üzerinden]
- Bir seferde seçilebilecek en fazla öğe: **bilinmiyor**. Parti boyu ayardan seçilir (10 / 50 / 100 / Instagram'ın izin verdiği kadar). Kareler seçilmez olunca motor bunu sınır sayar, seçili olanları siler ve sonraki partiye geçer.
- Onay penceresi var mı, düğme yazısı ne: **bilinmiyor**. Motor iki durumu da işler.

## Yorumlar ekranı
- Liste hâlinde; **Select / Seç** > işaretle > **Delete / Sil** > onay. [kaynak: instagram.com web sürümü betikleri, 2026; Android'de varsayım]
- Bir gönderideki yorumlarda tek seferde en fazla 25 seçilebiliyor. [kaynak: NerdsChalk, gönderi içi toplu silme; Hareketlerin ekranı için bilinmiyor]

## Hız ve engel
- Instagram resmî sınır yayımlamıyor. Topluluk: günde ~300 beğeni geri alma "güvenli" kabul ediliyor; binlercesi hesap kilidine yol açabiliyor. [kaynak: Alphr, GuidingTech — doğrulanmadı]
- 2026 web betiği yorumları: Instagram sayfa yapısını sık değiştiriyor, çok partiden sonra "rate limit" ve silme isteklerini kabul etmeme görülüyor; yalnızca İngilizce arayüzde çalışan betikler var. [kaynak: GitHub gist yorumları, Nisan–Ağustos 2026]
- Engel uyarısı yazıları: "Try Again Later", "We restrict certain activity to protect our community" / "Daha Sonra Tekrar Dene", "…belirli etkinlikleri kısıtlıyoruz". [TR varsayım]

## Teknik varsayımlar
- Hareketlerin ekranları sunucudan çizilen (Bloks) arayüz olabilir; erişilebilirlik ağacında düğme yazıları metin ya da içerik açıklaması olarak gelebilir. Motor ikisine de bakar.
- Karelerde seçim, erişilebilirlik tıklaması yerine gerçek dokunuşla yapılır.

## Kaynaklar
- https://www.guidingtech.com/unlike-and-unsave-all-posts-on-instagram/
- https://www.alphr.com/delete-all-likes-instagram/
- https://gist.github.com/sbolel/a2b2bfde16b3ab185fbc2e2049240abc
- https://nerdschalk.com/how-to-delete-instagram-comments-in-bulk/
