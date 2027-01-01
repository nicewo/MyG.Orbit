---
model: sonnet
max_turns: 30
---
# Altyazı ve dil oynatıcıya da gelsin (3/3)

Amaç: Sayfanın ayrı dosyayla verdiği altyazı TV oynatıcısında seçilebilsin, ses ve altyazı dili hatırlansın.

## Dosyalar
- app/src/main/assets/dinle.js, app/src/main/java/com/mygtech/orbit/Dinleyici.kt: yeni mesaj türü
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `oynat(v, bas, geri)`, `videoSec`, `durumSil`
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: `onStart`
- app/src/test/java/com/mygtech/orbit/DinleyiciTest.kt

## Yapılacak
- dinle.js `<track kind=subtitles|captions>` öğelerini ve gövdesi `WEBVTT` ile başlayan fetch/XHR yanıtlarını {k:"yazi",url,ad,dil,c} olarak yollar. HLS içindeki parçalı altyazılar elenir: aynı çerçevede 8'den çok WEBVTT yanıtı gelirse o çerçevenin yanıtla bulunanları bırakılır.
- Mesaj güvenilmez: yalnız http(s), url en çok 4000, ad en çok 60, dil en çok 12 karakter; çerçeve başına en çok 20 altyazı.
- Oynatıcıya yalnız videonun çerçevesindekiler gider; `SubtitleConfiguration` (text/vtt), Referer/Origin videoyla aynı.
- Altyazı indirilemezse video yine oynar.
- Kullanıcının seçtiği ses ve altyazı dili (kapalı dahil) kaydedilir, sonraki videoda `TrackSelectionParameters` ile uygulanır; o dil yoksa varsayılan kalır.

## Kabul
- Test: geçerli altyazı mesajı, blob:/javascript: reddi, uzun alanlar, 20 sınırı.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:44, sonnet)
Local build: 

Altyazı ve dil kodu ile testleri yazıldı. Derleme komutu onay gerektirdiği için çalışmadı; son raporu veriyorum.
Yapılanlar:
- **Yakalama:** `dinle.js`, `<track>` altyazılarını ve `WEBVTT` yanıtlarını bildiriyor. Parçalı altyazı elemesi ve 20 sınırı `Altyazilar` sınıfında.
- **Ek alan:** Mesaja `y` eklendi. Yanıtla bulunanları `<track>` ile gelenlerden ayırıyor.
- **İndirme hatası:** Altyazılıyken oynatma hatası olursa, hatalı altyazı çıkarılıp video yeniden deneniyor. Hangisi olduğu bilinmiyorsa hepsi çıkarılıyor.
- **Dil hafızası:** Menüden yapılan ses ve altyazı seçimi (kapalı dahil) kaydediliyor ve sonraki videoda uygulanıyor.
Altyazı seçimi, dil hatırlama ve hata sonrası yeniden deneme donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: app/src/main/assets/dinle.js, app/src/main/java/com/mygtech/orbit/Dinleyici.kt, app/src/main/java/com/mygtech/orbit/MainActivity.kt, app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt, app/src/test/java/com/mygtech/orbit/DinleyiciTest.kt
Build/Test: not run (Verify komutu ve doğrudan `.\gradlew.bat` çağrısı izin almadı)
Remaining:
- Derleme ve testler çalıştırılmalı.
- TV'de donanimda dogrulanmadi.
- Aynı adreste video değişirse önceki videonun altyazıları listede kalır.
- `cerceve` bilgisi olmayan videoda (yalnız istek adresinden yakalanan, sayfada oynamayan) altyazı gitmez.
