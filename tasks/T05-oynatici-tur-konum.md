---
model: sonnet
max_turns: 25
---
# Oynatıcı türü ve başlangıç konumunu alsın (3/4)

Amaç: Uzantısız akış açılsın, oynatma verilen saniyeden başlasın ve bitince konum geri dönsün.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: `onStart` (44-85), `onStop`
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `oynat(v)` (171-180)
- app/src/main/java/com/mygtech/orbit/Oynatma.kt: yeni, saf fonksiyonlar
- app/src/test/java/com/mygtech/orbit/OynatmaTest.kt: yeni

## Yapılacak
- Intent ekleri: "tur" ("hls"/"dash"), "bas" (ms, yoksa -1). MIME önce "tur"a, yoksa uzantıya göre.
- Konum sırası: döndürme/arka plan sonrası `konum`, sonra "bas", sonra geçmişteki yer. "bas" verildiyse geçmiş uygulanmaz ve "Kaldığın yerden" bildirimi çıkmaz. Canlı yayında "bas" yok sayılır.
- "bas" süreyi aşarsa baştan başlar.
- Oynatıcı `setResult` ile son konumu ("son", ms) ve "bitti" bilgisini döndürür; Geri tuşunda, video bitince ve hata penceresinde de çalışır. Konum oynatıcı bırakılmadan okunur.
- `oynat(v, bas: Long = -1)` `startActivityForResult` kullanır; sonuç `sonKonum` alanına yazılır (sonraki parça sayfaya uygular).

## Kabul
- Test: tür seçimi (tur, uzantı, ikisi de yok), konum önceliği, canlı, süre aşımı.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
