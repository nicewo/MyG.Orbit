---
model: sonnet
max_turns: 30
---
# Akışı uzantıdan değil içerikten tanı (2/4)

Amaç: Uzantısız HLS/DASH ve gömülü çerçevelerdeki videolar her zaman yakalansın.

## Dosyalar
- app/src/main/assets/dinle.js: yeni
- app/src/main/java/com/mygtech/orbit/Dinleyici.kt: yeni; mesaj çözme (saf) ve WebView bağlantısı
- app/src/main/java/com/mygtech/orbit/MainActivity.kt: `web` kurulumu (56-71), `ekle`, `Istemci.shouldInterceptRequest`
- app/build.gradle.kts: `androidx.webkit:webkit`, compileSdk 36 ile uyumlu en yeni kararlı
- app/src/test/java/com/mygtech/orbit/DinleyiciTest.kt: yeni

## Yapılacak
- `addDocumentStartJavaScript` ve `addWebMessageListener("orbitKopru")`, tüm çerçeveler ("*"). Özellik desteklenmiyorsa eski yöntem sürer.
- dinle.js fetch ve XHR yanıtına bakar: içerik türü mpegurl/dash+xml ya da gövde `#EXTM3U` / `<MPD` ile başlıyorsa bildirir. `#EXT-X-STREAM-INF` varsa ana=true. text ve arraybuffer desteklenir; 2 MB üstü ve video/* gövde okunmaz. Sayfanın yanıtı bozulmaz, her şey try/catch içinde.
- `video` öğesinin http(s) src'si de bildirilir.
- Mesaj JSON: {k:"akis",url,tur,ana,c}; c çerçeveye özel rastgele kimlik, `Video.cerceve` olur.
- Mesaj güvenilmezdir: yalnız http(s), url en çok 4000 karakter, bozuk JSON yok sayılır, mesaj kendiliğinden oynatma başlatmaz.
- Son 200 isteğin Referer/Origin başlığı url ile tutulur, yakalanan akışa eklenir.

## Kabul
- Test: geçerli mesaj, bozuk JSON, javascript:/blob: reddi, uzun url.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`
