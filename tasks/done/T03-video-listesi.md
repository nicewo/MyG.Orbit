---
model: sonnet
max_turns: 25
---
# Video listesi sayfa içi geçişte doğru kalsın (1/4)

Amaç: Site sayfayı yenilemeden (pushState, ileri/geri) yeni videoya geçince eski video değil yenisi seçilsin.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/VideoListesi.kt: yeni, Android'siz saf Kotlin
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `Video` (27), `videolar`, `sirali`/`ekle`/`videoYaz` (152-162), `Istemci` (184-209)
- app/src/test/java/com/mygtech/orbit/VideoListesiTest.kt: yeni

## Yapılacak
- `Video(url, baslik, tur: String? = null, ana: Boolean = false, cerceve: String? = null)`; `tur`: "hls", "dash" ya da null.
- `VideoListesi`: `ekle(v, an)`, `adresDegisti(yeni, an)`, `temizle()`, `sirali()`. Saat dışarıdan verilir.
- Aynı url yeniden gelirse kopya olmaz; en yeni sayılır, dolu alanlar korunur. En çok 12, dolunca en eski düşer.
- `adresDegisti`: # sonrası hariç adres aynıysa bir şey yapma. Değiştiyse son 3 saniyede gelenler kalır, eskiler o adresin arşivine gider (en çok 10 adres). Arşivdeki adrese dönülünce listesi geri gelir.
- `sirali`: önce `ana`, sonra hls/dash (tur ya da uzantı), sonra dosyalar; eşitlikte EN YENİ önde.
- `doUpdateVisitedHistory` `adresDegisti` çağırsın, düğme yazısı yenilensin. `onPageStarted` her şeyi temizler.
- `ServiceWorkerController` istemcisi de aynı uzantı kontrolü ve reklam engelinden geçsin; kod ortak fonksiyonda olsun.

## Kabul
- Test: tekrar url, 3 saniye kuralı, arşivden dönüş, # değişimi, sıralama, 12 sınırı.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:13, sonnet)
Local build: 

STATUS: SUCCESS
Files changed: app/src/main/java/com/mygtech/orbit/VideoListesi.kt (yeni), app/src/main/java/com/mygtech/orbit/MainActivity.kt, app/src/test/java/com/mygtech/orbit/VideoListesiTest.kt (yeni)
Build/Test: not run (Verify komutu ve doğrudan `gradlew` çağrısı izin verilmediği için çalışmadı)
Remaining: Derleme ve testler runner'da doğrulanmalı. pushState/ileri-geri geçişi ve service worker istekleri donanimda dogrulanmadi.
