# Deleter — çalışma kuralları

Seçili hesabın sosyal medya etkinliğini (önce Instagram) telefonda, uygulamanın kendi ekranları üzerinden toplu temizleyen Android uygulaması.

## Değişmez kurallar
- Çalışma anında harici API, sunucu ya da internet yok. Manifest'e INTERNET izni eklenmez.
- Şifre, çerez, oturum anahtarı okunmaz, istenmez, saklanmaz. Yalnızca telefonda açık hesap, erişilebilirlik servisiyle.
- Seçim modu doğrulanmadan hiçbir öğeye dokunulmaz (yanlışlıkla gönderi açıp beğenmemek için).
- İşlem engeli görülünce hemen durulur; hız sınırı varsayılan açıktır.
- Kalıcı (geri alınamaz) silmeler, mümkünse önce geri alınabilir yol (arşiv) ve ayrı uygulama içi onay ister (V2 gönderiler).
- Tanı raporu kişisel yazıları maskeler (`Tani.maskele`); bu kural gevşetilmez.

## Yapı
- `motor/` — saf Kotlin/JVM: ekran modeli (`UiDugum`), ekran analizi, durum makinesi (`Motor`), hız ayarları, ilerleme, tanı. Telefon gerekmeden test edilir (`SahteInstagram`).
- `app/` — Android: erişilebilirlik servisi (`TemizlikServisi`), yüzen panel (`Panel`), ana ekran (`AnaEkran`), kayıt (`Kayit`). Bağımlılık yok (androidx bile).
- `.github/` — derleme, imza (`imza.sh`), yayın (`yayinla.sh`).

## Akış
- Her sürüm kendi dalında (`claude/...`) ve taslak PR'da. **main'e birleştirme yalnızca Ekrem "birleştir" deyince.**
- Belgeler Türkçe. Kararlar `docs/KARARLAR.md`'ye numarayla, durum `docs/DURUM.md`'ye tarihle yazılır.
- Instagram arayüzü hakkında her bulgu (doğrulanmış / doğrulanmamış) `docs/INSTAGRAM-ARAYUZ.md`'ye.
- Yeni arayüz yazıları `Etiketler.kt`'ye TR + EN eklenir ve `SahteInstagram` ile test edilir.

## Komutlar
- Motor testleri: `./gradlew :motor:test` (Android SDK gerekmez).
- APK: `./gradlew :app:assembleRelease` (Android SDK gerekir; CI'da derlenir).
- İmza: repo secret'ı `KEYSTORE_PAROLA`. Anahtar `imza/deleter.keystore.enc` olarak parolayla şifreli durur; düz anahtar repoya girmez.
