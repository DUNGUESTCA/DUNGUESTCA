package vn.phudien.lichvannien;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    /** Địa chỉ gốc giả lập để trang có "nguồn gốc" https cố định (giữ dữ liệu đăng nhập, gọi được kho Google). */
    private static final String BASE_URL = "https://lichvannien.app/";
    private static final String BASE_HOST = "lichvannien.app";
    /** Bản web chính thức (GitHub Pages): app mở thẳng địa chỉ này để luôn là bản mới nhất, dùng chung tài khoản với bản web. */
    private static final String WEB_URL = "https://dunguestca.github.io/DUNGUESTCA/";
    private static final String WEB_HOST = "dunguestca.github.io";
    private boolean dangDungBanCaiSan = false;
    private static final int REQ_CHON_TEP = 1;
    private static final int REQ_LUU_TEP = 2;

    private WebView webView;
    private WebView printView;              // giữ tham chiếu khi đang in
    private ValueCallback<Uri[]> chonTepCallback;
    private byte[] noiDungChoLuu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        // Chừa chỗ cho thanh trạng thái / thanh điều hướng / bàn phím (Android 15 tràn viền)
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int l, t, r, b;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets i = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
                l = i.left; t = i.top; r = i.right; b = i.bottom;
            } else {
                l = insets.getSystemWindowInsetLeft(); t = insets.getSystemWindowInsetTop();
                r = insets.getSystemWindowInsetRight(); b = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(l, t, r, b);
            return insets;
        });

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.addJavascriptInterface(new CauNoi(), "AndroidLVN");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (BASE_HOST.equals(u.getHost()) || WEB_HOST.equals(u.getHost())) return false;
                moNgoai(u.toString());
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                // Gắn cầu nối Android (in PDF, lưu tệp, mở liên kết ngoài) vào bản web
                if (url != null && url.contains(WEB_HOST)) {
                    view.evaluateJavascript(docAsset("lvn-android.js"), null);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        android.webkit.WebResourceError error) {
                // Mất mạng mà máy chưa lưu bản web: dùng bản cài sẵn trong ứng dụng
                if (request.isForMainFrame() && !dangDungBanCaiSan) {
                    dangDungBanCaiSan = true;
                    taiBanCaiSan();
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (chonTepCallback != null) chonTepCallback.onReceiveValue(null);
                chonTepCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES,
                        new String[]{"application/json", "text/plain", "application/octet-stream"});
                try {
                    startActivityForResult(Intent.createChooser(intent, "Chọn tệp lá số"), REQ_CHON_TEP);
                } catch (ActivityNotFoundException e) {
                    chonTepCallback = null;
                    callback.onReceiveValue(null);
                    return false;
                }
                return true;
            }
        });

        taiTrang();
    }

    private void taiTrang() {
        dangDungBanCaiSan = false;
        webView.loadUrl(WEB_URL);
    }

    /** Bản phần mềm đóng gói sẵn trong ứng dụng, dùng khi không có mạng. */
    private void taiBanCaiSan() {
        String html = docAsset("index.html");
        String shim = docAsset("lvn-android.js");
        String tag = "<script>" + shim + "</script>";
        Matcher m = Pattern.compile("(?i)<head[^>]*>").matcher(html);
        if (m.find()) {
            html = html.substring(0, m.end()) + tag + html.substring(m.end());
        } else {
            html = tag + html;
        }
        webView.loadDataWithBaseURL(BASE_URL, html, "text/html", "utf-8", null);
    }

    private String docAsset(String ten) {
        try (InputStream in = getAssets().open(ten)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "<p>Không đọc được " + ten + "</p>";
        }
    }

    private void moNgoai(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được liên kết", Toast.LENGTH_SHORT).show();
        }
    }

    private void inWebView(WebView v, String tenTep) {
        PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        PrintDocumentAdapter adapter = v.createPrintDocumentAdapter(tenTep);
        pm.print(tenTep, adapter, new PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
    }

    /** Các hàm trang HTML gọi được qua window.AndroidLVN */
    private class CauNoi {
        @JavascriptInterface
        public void printPage() {
            runOnUiThread(() -> inWebView(webView, "Lich_Van_Nien"));
        }

        @JavascriptInterface
        public void printHtml(final String html, final String title) {
            runOnUiThread(() -> {
                final String ten = (title == null || title.trim().isEmpty()) ? "Lich_Van_Nien" : title.trim();
                printView = new WebView(MainActivity.this);
                printView.getSettings().setJavaScriptEnabled(true);
                printView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(final WebView view, String url) {
                        view.postDelayed(() -> inWebView(view, ten), 500);
                    }
                });
                printView.loadDataWithBaseURL(BASE_URL, html, "text/html", "utf-8", null);
            });
        }

        @JavascriptInterface
        public void saveFileBase64(final String name, final String mime, final String b64) {
            runOnUiThread(() -> {
                try {
                    noiDungChoLuu = Base64.decode(b64, Base64.DEFAULT);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Lỗi dữ liệu tệp", Toast.LENGTH_SHORT).show();
                    return;
                }
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(mime == null || mime.isEmpty() ? "application/octet-stream" : mime.split(";")[0]);
                intent.putExtra(Intent.EXTRA_TITLE, name);
                try {
                    startActivityForResult(intent, REQ_LUU_TEP);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Máy không hỗ trợ lưu tệp", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @JavascriptInterface
        public void copyText(final String text) {
            runOnUiThread(() -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("Lich Van Nien", text));
                Toast.makeText(MainActivity.this, "Đã sao chép", Toast.LENGTH_SHORT).show();
            });
        }

        @JavascriptInterface
        public void openExternal(final String url) {
            runOnUiThread(() -> moNgoai(url));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CHON_TEP) {
            if (chonTepCallback != null) {
                chonTepCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                chonTepCallback = null;
            }
        } else if (requestCode == REQ_LUU_TEP) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && noiDungChoLuu != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    out.write(noiDungChoLuu);
                    Toast.makeText(this, "Đã lưu tệp", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Không lưu được tệp", Toast.LENGTH_SHORT).show();
                }
            }
            noiDungChoLuu = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        try { LichWidget.capNhatTatCa(this); } catch (Exception ignored) { }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
