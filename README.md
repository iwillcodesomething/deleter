# Deleter

Instagram'daki beğenilerini ve yorumlarını **telefonunda, Instagram'ın kendi "Hareketlerin" ekranı üzerinden** toplu silen Android uygulaması. Sonraki sürümlerde öteki etkinlik türleri ve öteki sosyal medya uygulamaları gelecek ([yol haritası](docs/YOL-HARITASI.md)).

- **Şifre istemez.** Telefonda zaten açık olan Instagram hesabında çalışır.
- **İnternete bağlanmaz.** Uygulamanın internet izni yok; hiçbir sunucuya, API'ye veri göndermez.
- **Önce dener.** "Dene" birkaç öğe seçip bırakır, hiçbir şey silmez; her adımın telefonunda çalıştığını gösterir.
- **Yavaş ve temkinli.** Partiler halinde, aralarda bekleyerek siler. Instagram "işlem engeli" gösterirse kendiliğinden durur.

> ⚠ Silinen beğeni ve yorumlar geri gelmez.

## İndir

**[deleter.apk (son sürüm)](https://github.com/iwillcodesomething/deleter/releases/latest/download/deleter.apk)**

APK, GitHub Actions'ta derlenir ve [Releases](https://github.com/iwillcodesomething/deleter/releases) sayfasına konur.

## Kurulum (Samsung / Android 13+)

1. APK'yı indirip kur (tarayıcının "bilinmeyen uygulamaları yükleme" iznini istemesi normal).
2. Deleter'ı aç, **Erişilebilirlik ayarlarını aç**'a bas, *Yüklü uygulamalar > Deleter temizleyici*'yi açmayı dene. Android "kısıtlı ayar" uyarısı verirse:
3. Deleter'da **Uygulama bilgisini aç**'a bas, sağ üstteki **⋮ > Kısıtlı ayarlara izin ver**'i seç, sonra 2. adımı yeniden yap.
4. Instagram'da **Profil > ☰ > Hareketlerin > Etkileşimler > Beğeniler** (ya da **Yorumlar**) ekranını aç. Ekranın solunda Deleter paneli çıkar.
5. Önce **Dene**, sonuç iyiyse **Sil** (iki kez bas). Durdurmak için kırmızı yuvarlak düğme.

Ayrıntılı deneme adımları: [docs/S25-DENEME.md](docs/S25-DENEME.md).

## Nasıl çalışır?

Android erişilebilirlik servisi Instagram ekranını okur ve senin yapacağın dokunuşları yapar: **Seç** → birkaç öğeye dokun → **Beğenmekten Vazgeç / Sil** → onayla → bekle → tekrar. Mantık telefondan bağımsız bir modülde (`motor/`) durur ve sahte bir Instagram ekranında test edilir.

Instagram arayüzü değişirse panelden **Tanı** raporu gönder: ekranın yapısını, kullanıcı adlarını ve yorum metinlerini gizleyerek paylaşır.

## Belgeler

- [Yol haritası](docs/YOL-HARITASI.md)
- [Durum](docs/DURUM.md)
- [Kararlar](docs/KARARLAR.md)
- [Instagram arayüzü bulguları](docs/INSTAGRAM-ARAYUZ.md)

## Lisans

[MIT](LICENSE)
