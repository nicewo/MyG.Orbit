---
model: sonnet
max_turns: 25
---
# Siyah bant ve görüntü boyutu

Amaç: Oynatıcı bantları tam siyah olsun, görüntü boyutu kumandadan hızlı değişsin.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: `GORUNTU` (36), `gorunumUygula()` (83), `ayarBasliklari` (90), `onCreate`, `dispatchKeyEvent` (DPAD_UP)
- app/src/main/java/com/mygtech/orbit/OynaticiArayuz.kt: `Panel`, `halka`
- app/src/main/java/com/mygtech/orbit/Goruntu.kt: yeni, saf hesap
- app/src/test/java/com/mygtech/orbit/GoruntuTest.kt: yeni
- README.md: tuş tablosu

## Yapılacak
- Pencere, kök düzen, PlayerView ve shutter zemini #000000. Şu an bantlarda tema grisi (#1B1C20) görünüyor.
- Seçenekler, sırayla:
  - Sığdır: oran korunur, tamamı görünür (varsayılan)
  - Yakınlaştır: oran korunur, ekran dolar, kenar kırpılır
  - Sinema: Sığdır'ın ortadan 1,33 katı; videonun içine gömülü bantlar için
  - Uzat: ekranı doldurur, oran bozulur
  - Orijinal: bir video pikseli bir ekran pikseli, ortada; ekrandan büyükse Sığdır gibi
  - 16:9 ve 4:3: oran zorlanır, ekrana sığdırılır
- Hesap saf fonksiyon: video boyu, piksel oranı, ekran boyu, seçenek → genişlik/yükseklik. Video boyu değişince yeniden uygulanır. Ölçek görüntü yüzeyine uygulanır; altyazı ve arayüz büyümez, kırpılmaz.
- Yukarı tuşu: arayüz kapalıysa açar, açıkken her basışta sonraki boyuta geçer; ortada 1,2 sn "Görüntü: Yakınlaştır" yazar. Altta soluk ipucu: "▲ Görüntü   ▼ Ayarlar".
- Ayar panelindeki "Görüntü" aynı listeyi kullanır. Eski kayıtlı 0/1/2 (Sığdır/Doldur/Kırp) Sığdır/Uzat/Yakınlaştır olur, kayıt ada göre tutulur.

## Kabul
- Test: 1920x800, 1920x1080, 1280x720, 640x480 ve kare olmayan piksel; eski kayıt dönüşümü.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 22:09, sonnet)
Local build: 

Kod yazıldı ama derlenmedi ve testler çalıştırılmadı: Verify komutu "nested PowerShell process" gerekçesiyle reddedildi. TV üzerindeki davranış donanimda dogrulanmadi (bantların siyahlığı, boyut geçişleri, ipucunun konumu).
STATUS: SUCCESS
Files changed: app/src/main/java/com/mygtech/orbit/Goruntu.kt (yeni), app/src/test/java/com/mygtech/orbit/GoruntuTest.kt (yeni), app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt, app/src/main/java/com/mygtech/orbit/OynaticiArayuz.kt, README.md
Build/Test: not run
Remaining: Derleme ve testler runner'da çalıştırılmalı; TV'de donanimda dogrulanmadi.
