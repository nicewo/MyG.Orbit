# MYG Orbit
Vestel Android TV için tarayıcı. Sayfadaki video akışını (m3u8, mpd, mp4, webm…) ağ isteğinden yakalar, Media3 ile TV'nin donanım çözücüsünde tam ekran oynatır.

- Yön tuşları: imleç · OK: tıkla · en üstte yukarı: adres çubuğu · Oynat/Dur: yakalanan videoyu aç · Geri: önceki sayfa
- DRM korumalı yayınlar (Netflix vb.) oynamaz; blob/MSE ile parça parça gelen siteler (YouTube) yalnızca sayfa içinde oynar.
- Çerezler her adrese kendi alan adına göre eklenir; `intent://` ve açılır pencereler engellidir.

`main`'e gönderilen her değişiklik GitHub Actions'ta derlenip imzalanır ve Release olarak yayınlanır; uygulama açılışta yeni sürümü sorar.
