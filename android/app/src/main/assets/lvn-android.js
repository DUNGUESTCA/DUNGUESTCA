/* Cầu nối giữa phần mềm HTML và Android – được chèn tự động vào đầu trang */
(function () {
  var A = window.AndroidLVN;
  if (!A || window.__lvnAndroid) return;
  window.__lvnAndroid = true;

  // 1) In / Lưu PDF: thay cửa sổ bật lên bằng hộp thoại in của Android
  window.print = function () { A.printPage(); };
  window.open = function (url) {
    url = url || '';
    if (url === '' || url === 'about:blank') {
      var buf = [], fns = [], loaded = false;
      var fire = function () {
        loaded = true;
        var list = fns.slice(); fns = [];
        list.forEach(function (f) { try { f(); } catch (e) {} });
      };
      var w = {
        closed: false,
        document: {
          open: function () { buf = []; },
          write: function () { for (var i = 0; i < arguments.length; i++) buf.push(String(arguments[i])); },
          writeln: function (s) { buf.push(String(s) + '\n'); },
          close: function () { setTimeout(fire, 60); }
        },
        focus: function () {}, blur: function () {},
        close: function () { w.closed = true; },
        addEventListener: function (ev, fn) {
          if (ev !== 'load') return;
          if (loaded) setTimeout(fn, 0); else fns.push(fn);
        },
        removeEventListener: function () {},
        print: function () {
          var h = buf.join('');
          var m = h.match(/<title>([^<]*)<\/title>/i);
          A.printHtml(h, m ? m[1] : 'Lich Van Nien');
        }
      };
      return w;
    }
    // 2) Liên kết ra ngoài (ChatGPT, Gemini, Claude...): mở bằng trình duyệt
    try { A.openExternal(new URL(url, location.href).href); } catch (e) {}
    return null;
  };

  // 3) Tải tệp (xuất lá số JSON): lưu bằng hộp thoại "Lưu tệp" của Android
  var blobs = {};
  var origCreate = URL.createObjectURL;
  URL.createObjectURL = function (o) {
    var u = origCreate.call(URL, o);
    if (o instanceof Blob) blobs[u] = o;
    return u;
  };
  var origClick = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function () {
    var name = this.getAttribute('download');
    var b = blobs[this.href];
    if (name !== null && b) {
      var r = new FileReader();
      r.onload = function () {
        var s = String(r.result), i = s.indexOf(',');
        A.saveFileBase64(name || 'tep', b.type || 'application/octet-stream', s.slice(i + 1));
      };
      r.readAsDataURL(b);
      return;
    }
    return origClick.call(this);
  };

  // 4) Sao chép vào bộ nhớ tạm
  try {
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: {
        writeText: function (t) { A.copyText(String(t)); return Promise.resolve(); },
        readText: function () { return Promise.resolve(''); }
      }
    });
  } catch (e) {}
})();
