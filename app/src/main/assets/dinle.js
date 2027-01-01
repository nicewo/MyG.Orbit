// Her çerçevede sayfadan önce çalışır: akış listelerini uzantıdan değil içerikten tanır.
(function () {
  'use strict';
  try {
    var kopru = window.orbitKopru;
    if (!kopru) return;
    var SINIR = 2 * 1024 * 1024;
    var c = Math.random().toString(36).slice(2, 10);
    var gonderilen = {}; // anahtar → son yollama anı
    var sayac = 0;

    function bildir(url, tur, ana) {
      try {
        var u = new URL(url, document.baseURI).href;
        if (!/^https?:/i.test(u) || u.length > 4000) return;
        var anahtar = u + (ana ? ' a' : '');
        var an = Date.now();
        if (an - gonderilen[anahtar] < 2000) return;
        if (!(anahtar in gonderilen) && ++sayac > 300) { gonderilen = {}; sayac = 1; }
        gonderilen[anahtar] = an;
        kopru.postMessage(JSON.stringify({ k: 'akis', url: u, tur: tur, ana: ana, c: c }));
      } catch (e) {}
    }

    function turden(tip) {
      tip = (tip || '').toLowerCase();
      if (tip.indexOf('mpegurl') >= 0) return 'hls';
      if (tip.indexOf('dash+xml') >= 0) return 'dash';
      return null;
    }

    // 'hls', 'dash', null (değil) ya da '' (karar için daha çok veri gerek)
    function govdeden(s) {
      var t = s.replace(/^[\uFEFF\s]+/, '');
      while (/^<[?!]/.test(t)) {
        var son = t.indexOf(t.indexOf('<!--') === 0 ? '-->' : '>');
        if (son < 0) return '';
        t = t.slice(son + 1).replace(/^[->\s]+/, '');
      }
      if (t.indexOf('#EXTM3U') === 0) return 'hls';
      if (/^<MPD[\s>]/.test(t)) return 'dash';
      return '#EXTM3U'.indexOf(t) === 0 || '<MPD '.indexOf(t) === 0 ? '' : null;
    }

    function sonuc(url, tip, metin) {
      var tur = (metin && govdeden(metin)) || turden(tip);
      if (tur) bildir(url, tur, !!metin && metin.indexOf('#EXT-X-STREAM-INF') >= 0);
    }

    function okunmaz(tip, uzunluk) {
      return /^\s*video\//i.test(tip || '') || Number(uzunluk) > SINIR;
    }

    // Kopyanın yalnız başını okur; akış listesi değilse hemen bırakır.
    function kopyaOku(yanit, url, tip) {
      var okur = yanit.clone().body.getReader();
      var cozucu = new TextDecoder();
      var metin = '';
      var boy = 0;
      function birak() { try { okur.cancel().catch(function () {}); } catch (e) {} }
      function oku() {
        okur.read().then(function (p) {
          try {
            if (!p.done) {
              boy += p.value.byteLength;
              if (boy > SINIR) { birak(); sonuc(url, tip, ''); return; }
              metin += cozucu.decode(p.value, { stream: true });
              if (govdeden(metin) !== null) { oku(); return; }
              birak();
            }
            sonuc(url, tip, metin);
          } catch (e) {}
        }, function () { sonuc(url, tip, ''); });
      }
      oku();
    }

    var asilFetch = window.fetch;
    if (asilFetch) {
      window.fetch = function (girdi) {
        var soz = asilFetch.apply(this, arguments);
        try {
          var url = typeof girdi === 'string' ? girdi : (girdi && girdi.url) || String(girdi);
          soz.then(function (y) {
            try {
              if (!y.ok) return;
              var tip = y.headers.get('content-type');
              if (!y.body || okunmaz(tip, y.headers.get('content-length'))) sonuc(url, tip, '');
              else kopyaOku(y, url, tip);
            } catch (e) {}
          }, function () {});
        } catch (e) {}
        return soz;
      };
    }

    var X = window.XMLHttpRequest;
    if (X) {
      var adresler = new WeakMap();
      var asilOpen = X.prototype.open;
      var yuklendi = function () {
        try {
          var x = this;
          if (x.status < 200 || x.status >= 300) return;
          var url = adresler.get(x);
          var tip = x.getResponseHeader('content-type');
          var metin = '';
          if (!okunmaz(tip, 0)) {
            if (x.responseType === '' || x.responseType === 'text') {
              if (x.responseText.length <= SINIR) metin = x.responseText;
            } else if (x.responseType === 'arraybuffer' && x.response && x.response.byteLength <= SINIR) {
              var bas = new TextDecoder().decode(new Uint8Array(x.response, 0, Math.min(x.response.byteLength, 1024)));
              metin = govdeden(bas) === null ? '' : new TextDecoder().decode(x.response);
            }
          }
          sonuc(url, tip, metin);
        } catch (e) {}
      };
      X.prototype.open = function (yontem, url) {
        try {
          adresler.set(this, String(url));
          this.addEventListener('load', yuklendi); // aynı dinleyici ikinci kez eklenmez
        } catch (e) {}
        return asilOpen.apply(this, arguments);
      };
    }

    // Medya olayları köpürmez; yakalama aşamasında dinlenir.
    function video(olay) {
      try {
        var v = olay.target;
        if (v && v.tagName === 'VIDEO') {
          // Duraklat/sürdür ve ileri sarma loadstart üretmez
          if (olay.type === 'loadstart') kopru.postMessage(JSON.stringify({ k: 'yeni', c: c }));
          var src = v.currentSrc || v.src;
          if (/^https?:/i.test(src)) bildir(src, null, false);
        }
      } catch (e) {}
    }
    document.addEventListener('loadstart', video, true);
    document.addEventListener('play', video, true);

    // Bu çerçevedeki en büyük görünen videonun durumu; "Oynatıcıda devam et" bunu kullanır.
    var korumali = new WeakSet();
    var izlenen = null;

    function enBuyuk() {
      var en = null;
      var alan = 0;
      var l = document.querySelectorAll('video');
      for (var i = 0; i < l.length; i++) {
        var r = l[i].getBoundingClientRect();
        var a = r.width * r.height;
        if (a > alan && (l[i].currentSrc || l[i].src) && getComputedStyle(l[i]).visibility !== 'hidden') { en = l[i]; alan = a; }
      }
      return en;
    }

    function yok() { kopru.postMessage(JSON.stringify({ k: 'yok', c: c })); }

    function durum() {
      try {
        var v = enBuyuk();
        if (!v) {
          if (izlenen) { izlenen = null; yok(); }
          return;
        }
        izlenen = v;
        var src = v.currentSrc || v.src;
        var sure = v.duration;
        kopru.postMessage(JSON.stringify({
          k: 'durum', c: c, t: v.currentTime || 0,
          sure: sure === Infinity ? -1 : sure || 0,
          oynuyor: !v.paused && !v.ended,
          src: src.length > 4000 ? '' : src,
          drm: korumali.has(v) || !!v.mediaKeys
        }));
      } catch (e) {}
    }

    ['play', 'pause', 'seeked'].forEach(function (ad) { document.addEventListener(ad, durum, true); });
    document.addEventListener('emptied', function (o) { korumali.delete(o.target); durum(); }, true);
    document.addEventListener('encrypted', function (o) { korumali.add(o.target); durum(); }, true);
    window.addEventListener('pagehide', function () { try { if (izlenen) yok(); } catch (e) {} });
    setInterval(durum, 1000);

    kopru.onmessage = function (o) {
      try {
        if (!izlenen) return;
        var komut = String(o.data);
        if (komut === 'durdur') izlenen.pause();
        else if (komut.indexOf('git:') === 0) {
          var sn = Number(komut.slice(4));
          if (!isFinite(sn) || sn < 0) return;
          izlenen.pause();
          izlenen.currentTime = sn;
        }
      } catch (e) {}
    };
  } catch (e) {}
})();
