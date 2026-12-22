# Yol haritası

Hedef: seçilen hesabın **tüm** etkinliğini, en hızlı ama hesabı riske atmayan yoldan temizlemek. Önce Instagram, sonra öteki uygulamalar.

Yöntem (tüm sürümler): Android erişilebilirlik servisi, uygulamanın kendi etkinlik ekranlarını sürer. Şifre yok, harici API yok, internet izni yok.

Değişmeyen kurallar:
- Yalnızca telefonda açık olan **kendi** hesabında ve kullanıcının başlattığı çalışmalarda.
- İşlem engeli ya da doğrulama (CAPTCHA) görülünce durur; atlatmaya çalışmaz.
- Günlük sınırlar ve partiler arası dinlenme kısaltılmaz; uyarlanır bekleme yalnızca uzatır.
- Hesap riski README'de açıkça yazılı kalır.
- `main`'e birleştirme, sürüm yayınlama, hesap adımları ve telefon denemeleri Ekrem'in onayıyla.

Süreler kaba tahmindir (geliştirme süresi; telefonda deneme ve düzeltme turları hariç).

## V1 — Beğeniler ve yorumlar
- [x] Saf Kotlin motor: ekran analizi, seç > sil > onayla durum makinesi, TR + EN arayüz yazıları.
- [x] Deneme modu, toplu silme, parti boyu (10/50/100/sınırsız), günlük sınır, hız ayarı.
- [x] Toplu seçim (tek geçiş, çok-parmaklı dokunuş), aşama aşama süre dökümü, uyarlanır bekleme.
- [x] İşlem engelinde otomatik durma ve 24 saat uyarısı; maskeli tanı raporu.
- [x] GitHub Actions'ta kalıcı imzalı APK, sabit indirme bağlantısı; `v*` etiketiyle gerçek sürüm yolu.
- [ ] **Kapanış (Ekrem):** 0.1.15 ile S25+'ta 100'lük Sil + Tanı raporu, Yorumlar'da Dene, sonra "birleştir" (PR #1 → `main`, v1.0.0).

Kabul ölçütü: en az 50 beğeni ve 20 yorum engelsiz silinmiş; 100'lük parti (onay ve Instagram'ın silmesi dahil) 15 sn'nin altında.

## Durum (22 Aralık 2026)
V1.1, V2.0–V2.3, V3 ve V4.1–V4.3 kodlandı, testleri geçiyor ve her biri ayrı taslak PR'da (PR #2–#10), ön sürüm APK'larıyla. Telefonda doğrulanmadılar: V2 türleri "deneysel" ayarının arkasında, V4 uygulamalarında silme kapalı. Sıradaki adım Ekrem'in V1 denemesi ve tanı paketleri.

## V1.1 — Tanı paketi
Sonraki ekranları güvenle tanımak için gerçek ekran yapılarını toplamak.
- Panelde **Ekranı kaydet**: yalnızca okur, hiçbir şeye dokunmaz; ekranın türünü tanır, maskeli dökümünü pakete ekler.
- **Paketi gönder**: kaydedilen ekranlar tek dosya ("Tanı paketi") olarak paylaşılır. Kullanıcı adları, yorumlar, açıklamalar gizli.
- Ekrem için 5 dakikalık liste: Hareketlerin altındaki 8 ekranı sırayla açıp kaydetmek ([TANI-PAKETI.md](TANI-PAKETI.md)).

Kabul ölçütü: döküm → ekran türü testleri, maskeleme testi, yalnızca okuma modunun hiçbir eylem yapmadığını gösteren test; CI yeşil.
Tahmin: ~2–3 saat.

## V2 — Öteki Instagram etkinlikleri
Her alt sürüm, V1.1 paketinden gelen gerçek ekran dökümleriyle test örneği eklenerek başlar; ekran tanınmadan Sil açılmaz.

### V2.0 — Etkileşimler
Hikâye yanıtları, değerlendirmeler, etiketler, anket/test (çıkartma) yanıtları, son aramalar.
Kabul ölçütü: her tür için gerçek döküm testi ve S25+'ta Dene ✓; her türden en az 10 öğe engelsiz silinmiş.
Tahmin: ~6–8 saat.

### V2.1 — Kaydedilenler ve takipten çıkma
Koleksiyonlardan çıkarma; takipten çıkma ayrı ve düşük günlük sınırla (ör. Temkinli 50/gün), ayrı onayla.
Kabul ölçütü: düşük sınır testle zorunlu; S25+'ta 20 kaydedilen ve 10 takipten çıkma engelsiz.
Tahmin: ~4–6 saat.

### V2.2 — Gönderiler: önce arşiv
Gönderi, reels ve hikâyeler önce arşive taşınır. Kalıcı silme varsayılan kapalı, iki adımlı onayın arkasında.
Kabul ölçütü: kalıcı silmenin onaysız çalışmadığını gösteren test; S25+'ta 5 gönderi arşivlenip geri alınabilir.
Tahmin: ~5–7 saat.

### V2.3 — Ekranlara otomatik gitme
Uygulama içinden Profil > ☰ > Hareketlerin > seçilen ekrana kendiliğinden gitme.
Kabul ölçütü: 8 ekranın her birine gidişin gerçek dökümlerle testi; tanınmayan adımda durma.
Tahmin: ~4–5 saat.

## V3 — Sağlamlık
- Silme sonrası liste sayısının gerçekten düştüğünü doğrulama.
- Kullanıcı izniyle zamanlanmış devam (engelden 24 saat sonra, günlük kota takvimi).
- Gerçek tanı dökümlerinden regresyon seti; Instagram sürümü değişince fark raporu.

Kabul ölçütü: sayı doğrulaması yanlış silmeyi yakalayan testle; regresyon seti CI'da.
Tahmin: ~6–8 saat.

## V4 — Öteki uygulamalar
Aynı motor, uygulamaya özel etiket ve ekran tanımlarıyla. Her uygulama bir **Tanı paketiyle** başlar; etiket paketi doğrulanmadan Sil kapalı.
- **V4.1 TikTok:** beğeniler, yorumlar, yeniden paylaşımlar. Tahmin: ~8–10 saat.
- **V4.2 X:** beğeniler, gönderiler, yanıtlar. Tahmin: ~8–10 saat.
- **V4.3 Facebook:** Etkinlik günlüğü. Tahmin: ~10–12 saat.

Kabul ölçütü (her biri): gerçek dökümlerle testler, S25+'ta Dene ✓ ve en az 20 öğe engelsiz silinmiş.
