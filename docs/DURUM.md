# Durum

## 2026-12-15 — 0.1.6: hızlı seçim, ayarlanabilir parti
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
