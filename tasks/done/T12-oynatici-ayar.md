---
model: sonnet
max_turns: 30
---
# Kendi oynatıcımız: altyazı, ses, hız, kalite (3/3)

Amaç: Filmden çıkmadan sağdan açılan panelden ayar yapılsın.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/OynaticiPanel.kt: yeni
- app/src/main/java/com/mygtech/orbit/OynaticiArayuz.kt: panel açma, tuş önceliği
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: oynatıcı bağlantısı, T09'da eklenen dil kaydı (grep: `TrackSelectionParameters`)
- app/src/test/java/com/mygtech/orbit/PanelTest.kt: yeni
- README.md: oynatıcı tuşları

## Yapılacak
- Aşağı ya da MENU tuşu paneli açar: sağdan kayan, 360dp, koyu. Video oynamayı sürdürür. Panel açıkken yönler listede gezer, OK seçer, Geri ya da sol bir üst düzeye çıkar.
- Başlıklar: Altyazı (Kapalı + izler), Ses, Kalite (Otomatik + çözünürlükler, aynı yükseklik tek satır), Hız (0,75 / 1 / 1,25 / 1,5 / 2), Görüntü (Sığdır / Doldur / Kırp), Altyazı boyu (Küçük / Orta / Büyük).
- Tek seçenekli ya da boş başlık görünmez. Seçili satırda turuncu işaret, başlıkta geçerli değer yazar.
- Dil kodu Türkçe yazılır ("tr" → Türkçe); bilinmeyende izin kendi adı, o da yoksa "Ses 1".
- Ses ve altyazı dili T09 kaydıyla hatırlanır; altyazı boyu ve görüntü de kalıcıdır. Hız ve kalite her videoda sıfırlanır.
- Altyazı beyaz, ince koyu kenarlı, zeminsiz; arayüz açıkken çubuğun üstüne kayar.

## Kabul
- Test: izleri satıra çevirme (dil adı, adsız iz, aynı kalite, tek seçenek gizleme).
- README'de tuş tablosu.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:48, sonnet)
Local build: 

Ayar paneli, altyazı stili, `PanelTest.kt` ve README tuş tablosu yazıldı. Derleme ve testler çalıştırılamadı: araç, `JAVA_HOME` ayarlayan Verify komutunu iki biçimde de reddetti.
- **Panel:** Aşağı ya da MENU ile açılır. Dokunmayla ya da fareyle panelin dışına tıklamak da kapatır.
- **Altyazı görünümü:** "Kırp" modunda altyazı ekran dışında kalmasın diye altyazı katmanını görüntü kutusundan çıkarıp ekranın üstüne aldım.
- **Gömülü stiller:** "Zeminsiz" şartı için altyazının kendi stilleri kapatıldı. Bu yüzden altyazıdaki italik ve renkler de görünmez.
- **Kalite başlığı:** Videoda tek çözünürlük varsa "Otomatik" yanında tek satır kalacağı için başlık hiç görünmez.
STATUS: SUCCESS
Files changed: app/src/main/java/com/mygtech/orbit/OynaticiPanel.kt (yeni), app/src/main/java/com/mygtech/orbit/OynaticiArayuz.kt, app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt, app/src/test/java/com/mygtech/orbit/PanelTest.kt (yeni), README.md
Build/Test: not run (komuta izin verilmedi)
Remaining: derleme ve testler doğrulanmadı; panel, tuşlar ve altyazı görünümü donanimda dogrulanmadi
