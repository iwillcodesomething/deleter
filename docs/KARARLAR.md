# Kararlar

1. **Erişilebilirlik servisi, API değil (2026-12-15).** Instagram kişisel hesaplar için toplu silme API'si sunmuyor; resmî olmayan özel API çağrıları hesabı riske atar ve Ekrem harici API'ye bağlı projelere karşı. Uygulama, Instagram'ın kendi "Hareketlerin" ekranındaki Seç / Beğenmekten Vazgeç / Sil akışını kullanıcı yerine yürütür.
2. **İnternet izni yok, şifre yok.** Telefonda açık hesapta çalışır; hiçbir veri dışarı çıkmaz. Tanı raporu yalnızca kullanıcı "Paylaş" derse ve maskeli olarak gider.
3. **Motor telefondan bağımsız.** Karar mantığı `motor/` (saf Kotlin) içinde, sahte Instagram ekranıyla test edilir. Android katmanı yalnızca ekranı okur ve dokunur. Böylece telefon olmadan CI'da test edilebilir.
4. **Seçim modu doğrulanmadan dokunma yok.** Seç'e basınca seçim modu tanınmazsa motor durur; tahminle kareye dokunmak gönderiyi açıp yanlış yere (ör. beğen düğmesine) dokunmaya yol açabilirdi.
5. **Onay yalnızca aynı eylem yazısıyla.** Onay penceresinde "Beğenmekten Vazgeç" / "Sil" görülmeden onaylanmaz. Soru cümleleri ("…vazgeçilsin mi?") düğme sayılmaz.
6. **Hız varsayılanı Temkinli: 15–25 sn parti arası, 8 partide 3 dk mola, günde 300. Parti boyu ayrı bir ayar, varsayılan 100.** Seçim dokunuşları yalnızca telefondaki ekranı değiştirir, Instagram'a istek göndermez; bu yüzden kareler tek geçişte hızla seçilir, bekleme gerçek silmenin olduğu partiler arasındadır (0.1.5'te dokunuş başına 0,4–0,9 sn bekleme ve zorunlu 10'lu parti çok yavaş bulundu). Instagram sınır yayımlamıyor; topluluk deneyimi günde birkaç yüz işlemin üstünde geçici engel görüldüğünü söylüyor (doğrulanmadı). Normal (600/gün) ve Hızlı (1500/gün, riskli) seçilebilir.
7. **İşlem engelinde dur, 24 saat uyar.** Engelden sonra Sil, 24 saat dolana kadar başlamaz; bu bekleme uygulamadan kaldırılamaz (1.1.0'dan beri). Deneme engellenmez.
8. **Kullanıcı Instagram'dan çıkarsa dur.** Öndeki uygulama değişirse motor durur; başka bir uygulamaya dokunulmaz.
9. **Sil iki basış ister** (5 sn içinde). Yanlışlıkla başlatmayı önler.
10. **Yüzen panel çalışırken 50 dp'lik yuvarlak düğmeye küçülür** ve ekranın solunda, yüksekliğin %55'inde durur. Motor bu bölgeye düşen öğelere dokunmaz.
11. **Deneme 3 öğe seçer**, silme düğmesindeki sayıyı okur, İptal (yoksa Geri) ile çıkar.
12. **Sayılar uygulamanın saydığıdır.** Silme düğmesindeki sayı ve seçilen öğe sayısının küçüğü sayılır; Instagram'ın onayı değildir. V3'te listede gerçekten azaldığı doğrulanacak.
13. **Bağımlılıksız Android.** androidx yok, düz `Activity` ve çerçeve görünümleri. APK küçük, derleme riski düşük.
14. **minSdk 29, targetSdk 34, compileSdk 35.** targetSdk 34, Android 15'in zorunlu kenardan kenara görünümünü devreye sokmaz; yan yükleme için Play kuralı gerekmez.
15. **Lisans MIT.** Basit ve serbest.
16. **İmza: `KEYSTORE_PAROLA` repo secret'ı.** İlk imzalı derlemede anahtar CI'da üretilir, bu parolayla AES-256 şifrelenip `imza/deleter.keystore.enc` olarak dala eklenir. Secret yokken geçici anahtarla imzalanır; kalıcıya geçişte bir kez kaldır-kur gerekir.
17. **Repo herkese açık.** Ekrem'in GitHub Actions kotası özel repolarda dolu; açık repolarda derleme ücretsiz.
18. **V1'de Hareketlerin ekranına gitmeyi kullanıcı yapar.** Otomatik gezinme yeni bir hata kaynağı; önce asıl silme akışı doğrulanacak (V2).
19. **Seçim makine hızında, bekleme partiler arasında.** Seçim yalnızca telefondaki ekranı değiştirir; bu yüzden kareler toplu tıklanır ya da tek çok-parmaklı hareketle dokunulur, doğrulama yalnızca sayaçla yapılır, sabit bekleme yoktur (0.1.7'de 100 beğeni 39 sn bulundu). İşlem engeli riski silme isteklerindedir; parti arası dinlenme, günlük sınır ve engelde durma aynen kalır.
20. **Uyarlanır bekleme hesabı korumak içindir, hızlandırmak için değil.** Ekran beklemeleri (yalnızca telefondaki ekranı izler) sorunsuzken kısalabilir; Instagram'a giden silme isteklerinin arasındaki dinlenme yalnızca uzayabilir ve hız ayarındakinin altına inmez. İşlem engelinde durma ve günlük sınır bundan bağımsızdır.
