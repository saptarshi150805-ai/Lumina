package app.lumina.music;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedDispatcher;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> pick;
    private boolean asked;
    private static final int PICK = 7, NOTE = 8;
    private static final int BG = Color.parseColor("#1A1C66");

    /** What the page can call: a media notification that keeps playback alive, and the build's Jamendo client ID. */
    public class Bridge {
        @JavascriptInterface
        public void state(String title, String artist, boolean playing) {
            if (playing && !asked) {
                asked = true;
                runOnUiThread(() -> {
                    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, NOTE);
                    }
                });
            }
            PlayService.update(MainActivity.this, title, artist, playing);
        }

        /** Opens the phone's share sheet (WhatsApp, Instagram, Telegram, Messages and so on) with the song's text. */
        @JavascriptInterface
        public void share(String title, String text) {
            runOnUiThread(() -> {
                try {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT, title);
                    send.putExtra(Intent.EXTRA_TEXT, text);
                    startActivity(Intent.createChooser(send, "Share song"));
                } catch (Exception e) {
                    /* no app can take the share; nothing to do */
                }
            });
        }

        @JavascriptInterface
        public String youtubeKey() {
            return BuildConfig.YOUTUBE_KEY;
        }

        @JavascriptInterface
        public String jamendoId() {
            return BuildConfig.JAMENDO_ID;
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        if (Build.VERSION.SDK_INT < 35) {
            w.setStatusBarColor(BG);
            w.setNavigationBarColor(BG);
        }
        web = new WebView(this);
        web.setBackgroundColor(BG);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        /* Android 15 and later draw the app behind the status and navigation bars (and the keyboard), so keep the page clear of them */
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets b = ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(b.left, b.top, b.right, b.bottom);
                return WindowInsets.CONSUMED;
            }
            v.setPadding(ins.getSystemWindowInsetLeft(), ins.getSystemWindowInsetTop(), ins.getSystemWindowInsetRight(), ins.getSystemWindowInsetBottom());
            return ins.consumeSystemWindowInsets();
        });
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        web.addJavascriptInterface(new Bridge(), "LuminaNative");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                if ("https".equals(u.getScheme()) || "http".equals(u.getScheme())) startActivity(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (pick != null) pick.onReceiveValue(null);
                pick = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("audio/*");
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try {
                    startActivityForResult(Intent.createChooser(i, "Add songs"), PICK);
                } catch (Exception e) {
                    pick = null;
                    cb.onReceiveValue(null);
                    return false;
                }
                return true;
            }
        });
        setContentView(root);
        /* Android 16 apps no longer get onBackPressed, so register the back handler for Android 13 and later */
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> goBack());
        }
        web.loadUrl("file:///android_asset/index.html");
    }

    private void goBack() {
        web.evaluateJavascript("window.luminaBack ? window.luminaBack() : false", v -> {
            if (!"true".equals(v)) finish();
        });
    }

    @Override
    public void onBackPressed() {
        goBack();
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (code == PICK && pick != null) {
            pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            pick = null;
        } else {
            super.onActivityResult(code, result, data);
        }
    }

    @Override
    protected void onDestroy() {
        if (isFinishing()) PlayService.stop(this);
        super.onDestroy();
    }
}
