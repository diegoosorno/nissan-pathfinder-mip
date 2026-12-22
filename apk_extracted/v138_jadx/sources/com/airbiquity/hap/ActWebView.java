package com.airbiquity.hap;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActWebView extends Activity {
    public static final String KEY_DONE_STR = "ActWebView.KEY_DONE_STR";
    public static final String KEY_URL = "ActWebView.KEY_URL";
    private static final String TAG = "ActWebView";
    private WebView webview;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().requestFeature(2);
        setContentView(R.layout.act_web_view);
        if (!A.isOnline()) {
            Intent intent = new Intent(this, (Class<?>) ActMsg.class);
            intent.putExtra(A.KEY_MSG, getString(R.string.err_0_offline));
            startActivity(intent);
            finish();
            return;
        }
        this.webview = (WebView) findViewById(R.id.myWebView);
        WebSettings settings = this.webview.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        Bundle extras = getIntent().getExtras();
        String string = extras.getString(KEY_URL);
        final String string2 = extras.getString(KEY_DONE_STR);
        Log.d(TAG, "Url=" + string + "\n strDone=" + string2);
        this.webview.setWebChromeClient(new WebChromeClient() { // from class: com.airbiquity.hap.ActWebView.1
            @Override // android.webkit.WebChromeClient
            public void onProgressChanged(WebView webView, int i) {
                this.setProgress(i * 100);
            }
        });
        this.webview.setWebViewClient(new WebViewClient() { // from class: com.airbiquity.hap.ActWebView.2
            @Override // android.webkit.WebViewClient
            public void onReceivedError(WebView webView, int i, String str, String str2) {
                A.toast(str);
                Log.d(ActWebView.TAG, str);
            }

            @Override // android.webkit.WebViewClient
            public void onLoadResource(WebView webView, String str) {
                Log.d(ActWebView.TAG, "onLoadResource=" + str);
                if (string2 != null && str.contains(string2)) {
                    Log.d(ActWebView.TAG, "DONE: URL contains: " + string2);
                    ActWebView.this.setResult(-1);
                    ActWebView.this.finish();
                    return;
                }
                super.onLoadResource(webView, str);
            }

            @Override // android.webkit.WebViewClient
            public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
                Log.i(ActWebView.TAG, "onPageStarted=" + str);
                if (string2 != null && str.contains(string2)) {
                    Log.d(ActWebView.TAG, "DONE: URL has: " + string2);
                    ActWebView.this.setResult(-1);
                    ActWebView.this.finish();
                    return;
                }
                super.onPageStarted(webView, str, bitmap);
            }
        });
        this.webview.loadUrl(string);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        Log.i(TAG, "onDestroy");
        if (this.webview != null) {
            ViewGroup viewGroup = (ViewGroup) this.webview.getParent();
            if (viewGroup != null) {
                viewGroup.removeView(this.webview);
            }
            this.webview.removeAllViews();
            this.webview.clearHistory();
            this.webview.clearCache(true);
            this.webview.destroy();
        }
        super.onDestroy();
    }
}
