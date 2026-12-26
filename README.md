# Deleter

Instagram'daki beğenilerini ve yorumlarını **telefonunda, Instagram'ın kendi "Hareketlerin" ekranı üzerinden** toplu silen açık kaynak Android uygulaması. Sonraki sürümlerde öteki etkinlik türleri ve öteki sosyal medya uygulamaları gelecek ([yol haritası](docs/YOL-HARITASI.md)).

- **Şifre istemez.** Telefonda zaten açık olan Instagram hesabında çalışır.
- **İnternete bağlanmaz.** Uygulamanın internet izni yok; hiçbir sunucuya, API'ye veri göndermez.
- **Önce dener.** "Dene" birkaç öğe seçip bırakır, hiçbir şey silmez.
- **Hızlı seçer, temkinli siler.** Ekrandaki öğeleri saniyeler içinde seçer; Instagram'a giden silme partilerinin arasında dinlenir, Instagram "işlem engeli" gösterirse kendiliğinden durur.

> ⚠ Silinen beğeni ve yorumlar geri gelmez.

English summary is [below](#english).

## İndir

**[deleter.apk (son sürüm)](https://github.com/iwillcodesomething/deleter/releases/latest/download/deleter.apk)**

APK, GitHub Actions'ta derlenir ve [Releases](https://github.com/iwillcodesomething/deleter/releases) sayfasına konur. Android 10 ve üstü gerekir.

## Kurulum

1. APK'yı indirip kur. Tarayıcı "bilinmeyen uygulamaları yükleme" iznini isterse ver.
2. Deleter'ı aç, **Erişilebilirlik ayarlarını aç**'a bas, *Yüklü uygulamalar > Deleter temizleyici*'yi aç.
3. Android **"kısıtlı ayar"** uyarısı verirse (Android 13 ve üstü, dışarıdan kurulan uygulamalarda verir): Deleter'da **Uygulama bilgisini aç**'a bas, sağ üstteki **⋮ > Kısıtlı ayarlara izin ver**'i seç, sonra 2. adımı yeniden yap.
4. Deleter'da "✓ Erişilebilirlik izni açık" yazmalı.

> Yeni sürümü kurarken "uygulama yüklenmedi" hatası alırsan eski Deleter'ı kaldırıp yeniden kur (imza anahtarı değişmiş olabilir), sonra erişilebilirlik iznini yeniden ver.

## Kullanım

1. Instagram'da **Profil > ☰ > Hareketlerin > Etkileşimler > Beğeniler** (ya da **Yorumlar**) ekranını aç. Ekranın solunda Deleter paneli çıkar.
2. **Dene**: en fazla 20 öğe seçilip bırakılır, hiçbir şey silinmez. Panelde ✓/✗ satırları çıkar.
3. Hepsi ✓ ise **Sil**'e iki kez bas. Kırmızı yuvarlak düğme silinen sayıyı gösterir; dokununca durur.
4. Bittiğinde panel her partinin kaç saniye sürdüğünü yazar.

Ayarlar (Deleter uygulamasında):

| Ayar | Seçenekler |
|---|---|
| Hız | **Temkinli** (varsayılan: partiler arası 15–25 sn, günde en çok 300), Normal (8–15 sn, 600), Hızlı (4–8 sn, 1500, riskli) |
| Parti boyu | 10 / 50 / **100** / Instagram'ın izin verdiği kadar |

## Deneysel özellikler (ön sürümler)

[Releases](https://github.com/iwillcodesomething/deleter/releases) sayfasındaki "ön sürüm" APK'larında, telefonda henüz doğrulanmamış ek ekranlar var. Hepsinde **Dene** güvenle çalışır, hiçbir şey silmez; **Sil** yalnızca uygulamada "Deneysel türlerde silmeye izin ver" açıksa çalışır.

- **Öteki etkileşimler:** hikâye yanıtları, değerlendirmeler, etiketler, çıkartma yanıtları; son aramalar tek "Tümünü temizle" ile.
- **Kaydedilenler** toplu kaldırılır. **Takip edilenler** tek tek bırakılır: hesap başına bekleme (Temkinli 6–12 sn) ve ayrı, düşük günlük sınır (Temkinli 50).
- **Gönderiler ve Reels** önce **arşivlenir** (geri alınabilir). Kalıcı silme kapalıdır; açmak için uygulamada kutu, onay penceresi ve panelde iki kez Sil gerekir.
- **Git**: seçtiğin Hareketlerin ekranına kendiliğinden gider; yalnızca menülere dokunur.
- **Silme sonrası kontrol:** seçilenler listede duruyorsa sayılmaz, Deleter durur.
- **Hatırlatma** (isteğe bağlı): engelden 24 saat sonra ya da günlük sınır dolunca ertesi sabah bildirim. Telefon yeniden başlasa da kaybolmaz. Deleter kendiliğinden hiçbir şey silmez.
- **TikTok, X, Facebook:** yalnızca Ekranı kaydet / Tanı paketi ve Dene. Silme, gerçek ekranlar gelip doğrulanana kadar kapalı.

"Toplamları sıfırla" yalnızca toplam sayıları sıfırlar; bugünkü sınır ve engel beklemesi değişmez.

## Riskler

- Instagram toplu silmeye resmî bir sınır yayımlamıyor. Çok hızlı silmek geçici **işlem engeline** yol açabilir. Deleter engeli görünce durur ve 24 saat dolmadan yeniden silmeye başlamaz (bu bekleme kısaltılamaz).
- Instagram yavaş yanıt verirse Deleter partiler arasındaki dinlenmeyi kendiliğinden uzatır; hiçbir zaman ayardakinden kısaltmaz.
- Instagram arayüzünü sık değiştirir. Deleter bir ekranı tanımazsa hiçbir şeye dokunmadan durur.
- Deleter yalnızca kendi telefonunda, kendi açık hesabında kullanılmak içindir.

## Sorun olursa

Panelde **Tanı**'ya bas ve raporu paylaş. Birden fazla ekranı birlikte göndermek için her ekranda **Ekranı kaydet**'e, sonra **Paket**'e bas ([liste](docs/TANI-PAKETI.md)); kaydetmek hiçbir şeye dokunmaz. Rapor ekranın yapısını, son çalışmanın süre dökümünü ve sürümleri içerir; kullanıcı adları ve yorum metinleri gizlenir. Raporu bir [issue](https://github.com/iwillcodesomething/deleter/issues) olarak açabilirsin.

## Nasıl çalışır?

Android erişilebilirlik servisi Instagram ekranını okur ve senin yapacağın dokunuşları yapar: **Seç** → ekrandaki öğelere toplu dokun → kaydır → **Beğenmekten Vazgeç / Sil** → onayla → dinlen → tekrar. Mantık telefondan bağımsız bir modülde (`motor/`) durur ve sahte bir Instagram ekranıyla, gerçek ekran dökümleriyle test edilir. Sürenin nereye gittiği: [docs/PROFIL.md](docs/PROFIL.md).

## Kaynaktan derleme

Gereken: JDK 17, Android SDK (compileSdk 35).

```
git clone https://github.com/iwillcodesomething/deleter.git
cd deleter
./gradlew :motor:test assembleDebug
```

Kurulabilir APK: `app/build/outputs/apk/debug/app-debug.apk`. İmzalı sürüm (`assembleRelease`) için `DELETER_KEYSTORE` (anahtar dosyası) ve `DELETER_KEYSTORE_PAROLA` ortam değişkenleri gerekir; ayrıntı: [docs/KARARLAR.md](docs/KARARLAR.md).

## Belgeler

- [Yol haritası](docs/YOL-HARITASI.md)
- [Durum](docs/DURUM.md)
- [Süre dökümü](docs/PROFIL.md)
- [Kararlar](docs/KARARLAR.md)
- [Instagram arayüzü bulguları](docs/INSTAGRAM-ARAYUZ.md)
- [Telefonda deneme adımları](docs/S25-DENEME.md)

## English

Deleter is an open-source Android app that bulk-removes your Instagram likes and comments **on your own phone**, by driving Instagram's own "Your activity" screens through an accessibility service.

- **Private:** no password and no network. The app has no internet permission and never talks to any server or API.
- **Install:** download [deleter.apk](https://github.com/iwillcodesomething/deleter/releases/latest/download/deleter.apk), install it, open Deleter and enable the *Deleter temizleyici* accessibility service. On Android 13+ you may first need *App info > ⋮ > Allow restricted settings*.
- **Use:** in Instagram open *Profile > ☰ > Your activity > Interactions > Likes* (or *Comments*). Tap **Dene** (dry run, deletes nothing), then tap **Sil** twice to start. The red button stops it.
- **Safety:** works in batches (default 100) with rests in between (default 15–25 s, at most 300 a day). It never shortens the rest below your setting and stops on Instagram's "action blocked" warning. Deleted likes and comments cannot be restored.
- **Build:** JDK 17 and the Android SDK, then `./gradlew :motor:test assembleDebug`.
- **Pre-releases (experimental):** story replies, reviews, tags, sticker responses, recent searches, saved posts, unfollowing (per-account rest, separate low daily cap), posts archived first (permanent delete needs three confirmations), a "Git" button that navigates to a chosen screen, post-delete checks and an opt-in reminder. TikTok, X and Facebook: screen capture and dry run only, deletion off. Dry run always works; real deletion on these screens needs an opt-in setting.
- The app's own UI is in Turkish; English Instagram labels are recognised.

## Lisans

[MIT](LICENSE)
