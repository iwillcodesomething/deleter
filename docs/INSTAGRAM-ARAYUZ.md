# Instagram Android arayüzü — bulgular

Durum işaretleri: **[kaynak]** yazılı kaynaktan, **[varsayım]** tahmin, **[doğrulandı]** telefonda görüldü.

## Yol
- Profil > ☰ > **Your activity / Hareketlerin** > **Interactions / Etkileşimler** > **Likes / Beğeniler** ya da **Comments / Yorumlar**. [kaynak: GuidingTech 2024, Alphr]
- Türkçe menü adları "Hareketlerin", "Etkileşimler", "Beğeniler", "Yorumlar". [varsayım — telefonda doğrulanacak]

## Beğeniler ekranı — Instagram 459.0.0.47.68, Türkçe, Galaxy S25+ (2026-12-15 tanı raporu)
Test verisi: `motor/src/test/resources/tani/ig459-begeniler-secim.txt` (maskeli).
- Başlık **"Beğenmeler"**, sağ üstte **"Seç"** düğmesi. [doğrulandı]
- Ekran Bloks ile çiziliyor. Arkada ana akış (eksi genişlikli, görünmez düğümler) ağaçta duruyor; yok sayılmalı. [doğrulandı]
- Izgara bir RecyclerView ama **kaydırılabilir işaretli değil**; kaydırılabilir olan onu saran sayfa kaydırıcısı. 0.1.1 yanlış listeyi seçtiği için 0 öğe buldu. [doğrulandı]
- Izgara satır başına 3 kare; her kare kimliksiz, işaretlenebilir bir **CompoundButton (☐)**. [doğrulandı]
- Seçim modunda üstteki "Seç" yerinde kalıyor; altta **"Beğenmekten Vazgeç"** çubuğu çıkıyor (sayı yok), seçim yokken **pasif**. [doğrulandı, seçim modunun bu olduğu çıkarım]
- Sıralama çipleri ayrı bir yatay listede: "En yeniden en eskiye", "Tüm tarihler". [doğrulandı]
- Karelere dokununca işaretlenip işaretlenmediği, onay penceresi ve silme sonrası görünüm: **henüz görülmedi**.

## Beğeniler ekranı — ilk kaynak notları
- Beğenilen gönderiler ızgara hâlinde; üstte **Sort & filter / Sırala ve filtrele**. [kaynak]
- Sağ üstte **Select / Seç**; seçim modunda karelere dokunarak seçilir, altta **Unlike (N) / Beğenmekten Vazgeç**. [kaynak: GuidingTech, Alphr]
- Uzun basarak seçim de mümkün. [kaynak: Alphr, iOS üzerinden]
- Bir seferde seçilebilecek en fazla öğe: **bilinmiyor**. Motor 10–25'lik partiler kullanır.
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
