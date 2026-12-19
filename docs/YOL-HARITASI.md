# Yol haritası

Hedef: Seçilen hesabın **tüm** etkinliğini, en hızlı ama hesabı riske atmayan yoldan temizlemek. Önce Instagram, sonra öteki uygulamalar.

Yöntem (tüm sürümler): Android erişilebilirlik servisi, uygulamanın kendi etkinlik ekranlarını sürer. Şifre yok, harici API yok, internet izni yok.

## V1 — Beğeniler ve yorumlar (bu sürüm)
- [x] Saf Kotlin motor: ekran analizi, seç > sil > onayla durum makinesi, TR + EN arayüz yazıları.
- [x] Deneme modu: birkaç öğe seçer, silme düğmesini bulur, seçimi iptal eder; rapor verir.
- [x] Toplu silme: partiler, sayaç, günlük sınır, kaldığı yerden devam (sayaçlar telefonda saklanır).
- [x] Hız ayarı (Temkinli varsayılan), uzun molalar, işlem engelinde otomatik durma ve 24 saat uyarısı.
- [x] Yüzen panel; çalışırken tek durdur düğmesi; panelin altına dokunulmaz.
- [x] Maskeli tanı raporu (arayüz değişince düzeltmek için).
- [x] GitHub Actions'ta imzalı APK, sabit indirme bağlantısı.
- [ ] **Galaxy S25+'ta gerçek deneme** (Ekrem). Etiketler ve seçim davranışı telefonda doğrulanacak.

Çıkış ölçütü: S25+'ta Dene başarılı (✓ Seç, ✓ seçim modu, ✓ silme düğmesi) ve en az 50 beğeni + 20 yorum engelsiz silinmiş olacak.

## V2 — Öteki Instagram etkinlikleri
- Hikâye yanıtları, değerlendirmeler, etiketler, anket/test yanıtları.
- Kaydedilenler (koleksiyonlardan çıkarma).
- Takip edilen hesaplar (takipten çıkma; ayrı ve daha düşük günlük sınır).
- Son aramalar (tek dokunuşla temizleme).
- **Gönderiler, reels, hikâyeler: önce arşive.** Kalıcı silme ayrı bir uygulama içi onayın arkasında, varsayılan kapalı.
- Uygulama içinden Hareketlerin ekranına otomatik gitme (şu an kullanıcı açıyor).

## V3 — Sağlamlık
- Engel sonrası zamanlanmış otomatik devam (kullanıcı izniyle), günlük kota takvimi.
- Arayüz İngilizce/Türkçe seçimi, öteki diller için etiket paketi.
- Arayüz değişimini yakalayan testler: gerçek tanı raporlarından üretilmiş ekran örnekleri (`motor/src/test/resources`).
- Sayıları doğrulama: silme sonrası listedeki öğe sayısının düştüğünü kontrol etme.

## V4 — Öteki uygulamalar
- Aynı motor, uygulamaya özel etiket ve ekran tanımlarıyla: X (beğeniler, gönderiler, yanıtlar), TikTok (beğeniler, yorumlar, yeniden paylaşımlar), Facebook (Etkinlik günlüğü).
- Her uygulama ayrı deneme moduyla açılır; etiket paketi doğrulanmadan Sil düğmesi kapalı.
