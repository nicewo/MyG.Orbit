---
model: sonnet
max_turns: 25
---
# Reklam ve izleyici engelleme

Amaç: Bilinen reklam alan adları yüklenmesin.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `Istemci.shouldInterceptRequest`, üst çubuk
- app/src/main/java/com/mygtech/orbit/Engel.kt: yeni
- app/src/main/assets/engel.txt: yeni, her satır bir alan adı
- app/src/test/java/com/mygtech/orbit/EngelTest.kt: yeni

## Yapılacak
- engel.txt: yaygın 150 kadar reklam/izleyici alan adı; kendin yaz, lisanslı liste kopyalama.
- Engel.kt: alt alan adını da eşler (a.b.com → b.com), HashSet, test edilebilir saf sınıf.
- Engellenen isteğe boş 204 yanıtı; ana sayfa isteği hiç engellenmez. Engellenen video adresi yakalananlara eklenmez.
- Üst çubuğa kalkan düğmesi: bu sitede aç/kapat, tercih saklanır.

## Kabul
- EngelTest: alt alan, benzer ad (notb.com) eşleşmez.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
