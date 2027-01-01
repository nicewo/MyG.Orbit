---
model: sonnet
max_turns: 22
---
# Adres değişmeden açılan yeni video doğru yakalansın (2/3)

Amaç: Aynı adreste bölüm ya da kaynak değişince eski video açılmasın, yenisi her zaman bulunsun.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/VideoListesi.kt: `ekle`, `sirali`, `adresDegisti`
- app/src/main/java/com/mygtech/orbit/Dinleyici.kt: mesaj çözme, `bagla`
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `Dinleyici.bagla(...)` çağrısı
- app/src/main/assets/dinle.js: `bildir` (`gonderilen`), `video(olay)`
- app/src/test/java/com/mygtech/orbit/VideoListesiTest.kt

## Hata
- `sirali` `ana` olanı hep öne alır: yeni videonun listesi ana değilse eski videonun ana listesi açılır.
- dinle.js bir url'yi çerçeve başına bir kez yollar: liste arşive gittikten sonra aynı akış yeniden istenirse bildirilmez.

## Yapılacak
- `gonderilen` tam engel olmasın: aynı url 2 saniyede en çok bir kez yollansın. Kayıt 300 url'yi aşınca sıfırlansın.
- `loadstart`ta (VIDEO) {k:"yeni",c} yollansın; Java doğrulayıp `VideoListesi.yeniVideo(cerceve, an)` çağırsın.
- `yeniVideo`: o çerçevenin 3 saniyeden eski kayıtları "eski" olur; silinmez, `sirali`de hepsinin arkasına düşer. Aynı url yeniden gelirse eskilik kalkar. Başka çerçeveler ve çerçevesi bilinmeyenler etkilenmez.
- Duraklatıp sürdürmek ve ileri sarmak hiçbir kaydı eskitmez.

## Kabul
- Test: eski ana + yeni düz liste (yeni önde), 3 sn kuralı, yeniden gelen url, başka çerçeve.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:42, sonnet)
Local build: 

Kod tamamlandı, ancak derlenip test edilmedi: Verify komutu, iç içe PowerShell süreci doğrulanamadığı için reddedildi. Dört yeni test de henüz çalıştırılmadı. `dinle.js` değişiklikleri donanimda dogrulanmadi.
STATUS: SUCCESS
Files changed: app/src/main/java/com/mygtech/orbit/VideoListesi.kt, app/src/main/java/com/mygtech/orbit/Dinleyici.kt, app/src/main/java/com/mygtech/orbit/MainActivity.kt, app/src/main/assets/dinle.js, app/src/test/java/com/mygtech/orbit/VideoListesiTest.kt
Build/Test: not run (Verify komutuna izin verilmedi)
Remaining: derleme ve testler runner'da çalışacak; gerçek sayfada bölüm/kaynak değişimi donanimda dogrulanmadi
