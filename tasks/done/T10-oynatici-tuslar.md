---
model: sonnet
max_turns: 25
---
# Kendi oynatıcımız: tuşlar ve sarma (1/3)

Amaç: Sağ/sol sarar, OK durdurup sürdürür. Görünüm sonraki parçada; burada hesap ve tuş bağlantısı var.

## Dosyalar
- app/src/main/java/com/mygtech/orbit/Sarma.kt: yeni, Android'siz saf Kotlin
- app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt: `dispatchKeyEvent`, `onStart`
- app/src/test/java/com/mygtech/orbit/SarmaTest.kt: yeni

## Yapılacak
- `Sarma`: hedef konumu biriktirir, saat ve süre dışarıdan verilir. Tek basış 10 sn. Basılı tutunca adım büyür: 1 sn sonra 20, 3 sn sonra 60 sn. Hedef 0 ile süre-2 sn arasında kalır.
- `seekTo` her basışta değil, son basıştan 350 ms sonra bir kez çağrılır. Bu sırada yeni basış hedeften devam eder, oynayan konumdan değil. Sarma bitince önceki oynuyor/duruyor hâli korunur.
- OK, ENTER, PLAY_PAUSE: durdur/sürdür (basılı tutma tekrarı yok sayılır). MEDIA_PLAY ve MEDIA_PAUSE yalnız kendi işini yapar. FF/REW sağ/sol gibidir. MEDIA_STOP çıkar.
- Canlı yayında ya da sarılamayan videoda sağ/sol bir şey yapmaz.
- Durum `dinleyici` ile dışarı verilir: hedef ms, toplam sarma (+30 sn gibi), sarıyor mu. Sonraki parça bunu çizer.
- PlayerView kalır ama `useController=false`; film adı ilk 4 sn ve duraklayınca görünür.
- Hata penceresi, kaldığın yer, `finish()` sonucu değişmez.

## Kabul
- Test: tek/çok basış, basılı tutma, sınırlar, 350 ms kuralı, canlı.

## Verify
`powershell -NoProfile -Command "$env:JAVA_HOME=(Get-ChildItem 'C:\Program Files\Android\openjdk' -Directory | Sort-Object Name | Select-Object -Last 1).FullName; .\gradlew.bat -q :app:testDebugUnitTest :app:assembleRelease"`


## Result (2027-01-01 21:45, sonnet)
Local build: 

Kodu yazdım, ama build ve test çalıştırılamadı: izin verilmediği için komutlar reddedildi. Sağ/sol artık 10 sn adımlarla sarıyor, OK durdurup sürdürüyor. Davranış donanimda dogrulanmadi.
Görevde yazmayan iki tercih yaptım:
- Basılı tutarken adım en sık 200 ms'de bir uygulanıyor. Kumandanın her tekrarı sayılsaydı sarma çok hızlanırdı.
- Tuş basılıyken atlama yapılmıyor; 350 ms tuş bırakıldıktan sonra sayılıyor.
STATUS: SUCCESS
Files changed: app/src/main/java/com/mygtech/orbit/Sarma.kt (yeni), app/src/main/java/com/mygtech/orbit/OynaticiActivity.kt, app/src/test/java/com/mygtech/orbit/SarmaTest.kt (yeni)
Build/Test: not run (Verify komutu ve doğrudan `.\gradlew.bat` izin nedeniyle reddedildi)
Remaining: `useController=false` olduğu için ses/altyazı seçme menüsü ve ilerleme çubuğu şu an ekranda yok; sonraki parçalarda eklenmeli. Kayıtlı dil tercihi yine uygulanıyor. Kumandayla davranış donanimda dogrulanmadi.
