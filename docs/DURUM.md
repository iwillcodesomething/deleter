# Durum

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
