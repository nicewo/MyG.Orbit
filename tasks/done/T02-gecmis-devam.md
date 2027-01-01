---
model: sonnet
max_turns: 30
---
# Geçmiş ve kaldığın yerden devam

Amaç: Son siteler ve yarım kalan videolar ana sayfada görünsün.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `anaSayfa()`, `oynat()`, `doUpdateVisitedHistory`
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: `onStart`, `onStop`
- app/src/main/java/com/mygtech/orbit/Gecmis.kt: yeni
- app/src/test/java/com/mygtech/orbit/GecmisTest.kt: yeni

## Yapılacak
- Gecmis.kt: son 30 site, son 20 video (sayfa adresi, başlık, konum, süre), JSON, SharedPreferences.
- Video %95'i geçince listeden çıkar; 30 saniyeden kısa izleme yazılmaz. Yeniden açınca konumdan devam.
- Akış adresi süreli olabilir: devam kartı videonun SAYFASINI açar, aynı video yakalanınca konum uygulanır.
- Ana sayfada HTML kaçışı yapılır. "Geçmişi temizle" düğmesi.

## Kabul
- GecmisTest: sınırlar, %95 kuralı, bozuk JSON.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
