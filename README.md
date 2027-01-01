# MYG Orbit
Vestel Android TV için tarayıcı. Sayfadaki video akışını (m3u8, mpd, mp4, webm…) ağ isteğinden yakalar, Media3 ile TV'nin donanım çözücüsünde tam ekran oynatır.

- Yön tuşları: imleç (basılı tutunca hızlanır, kenarda sayfa kayar) · OK: tıkla · OK'e basılı tut ya da Oynat: yakalanan videoyu aç · en üstte yukarı: adres çubuğu · Geri: önceki sayfa · Geri'ye basılı tut: ana sayfa
- Sayfada video oynarken düğme "Oynatıcıda devam et" olur: aynı saniyeden TV oynatıcısı açılır, dönünce sayfadaki video o konumda duraklar.
- Sayfa tam ekrandayken de OK'e basılı tutmak ya da Oynat aynı işi yapar (kısa OK sayfaya gider); korumalı (DRM) video yalnız sayfada izlenir.
- Ana sayfa: arama, yarım kalan videolar, siteler, yıldızlılar, son gezilenler. Geçmiş yalnız cihazda durur, tek düğmeyle silinir.
- Reklam ve izleyici engeli (`assets/engel.txt`), site bazında kapatılabilir. Kendiliğinden açılan pencereler engellenir.
- DRM korumalı yayınlar (Netflix vb.) oynamaz; blob/MSE ile parça parça gelen siteler (YouTube) yalnızca sayfa içinde oynar.
- Çerezler her adrese kendi alan adına göre eklenir; `intent://` bağlantıları engellidir.

`main`'e gönderilen her değişiklik GitHub Actions'ta derlenip imzalanır ve Release olarak yayınlanır; uygulama açılışta yeni sürümü sorar.
