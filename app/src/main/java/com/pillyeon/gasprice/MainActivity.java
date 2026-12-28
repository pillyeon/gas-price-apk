package com.pillyeon.gasprice;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 일산 기름값 — 독립 실행 앱.
 * assets/index.html(v1.3.0 샘플 A 클린 스카이 벤토 UI · 정유사 가로 칩 줄을 `[⛽ 정유사: 전체 (63) ▾]` 팝업 선택 메뉴 버튼 1개로 교체 · 상단 유틸 줄 🗺️ 지도 버튼을 현위치 세그 옆으로 이동 · 기본 가격순 정렬 고정 · 2026-12-27 오피넷 조회 데이터 내장)을 WebView로 띄우고,
 * 📍 현위치 버튼의 위치 요청은 안드로이드 런타임 권한을 받아 네이티브 GPS로 처리한다.
 * 🔄 새로고침(오피넷 무료 OpenAPI 실시간 조회)은 네이티브 HTTPS 브리지
 * AndroidGas.httpGetAsync(requestId, url)로 보낸다 — 오피넷 API 주소만 허용한다.
 * 네이버지도 [N] 버튼 같은 https: 링크는 기본 브라우저에서 연다.
 */
public class MainActivity extends Activity {

    private static final String START_URL = "file:///android_asset/index.html";
    private static final int PAGE_BG = Color.parseColor("#F4F7FB");
    private static final int REQ_LOCATION = 1001;
    private static final int REQ_FILE_CHOOSER = 1002;

    /** 네이티브 HTTP 브리지가 허용하는 주소 — 오피넷 OpenAPI만 (리다이렉트 포함). */
    private static final String ALLOWED_API_PREFIX = "https://www.opinet.co.kr/api/";
    /** 리다이렉트 최대 횟수 (같은 오피넷 API 주소 안에서만). */
    private static final int MAX_REDIRECTS = 3;
    /** 응답 본문 최대 크기(안전 상한). */
    private static final int MAX_BODY_BYTES = 2 * 1024 * 1024;

    private static boolean isAllowedApiUrl(String url) {
        if (url == null) return false;
        if (url.indexOf('\n') >= 0 || url.indexOf('\r') >= 0) return false;
        return url.startsWith(ALLOWED_API_PREFIX);
    }

    private WebView webView;

    // 위치 권한 창이 떠 있는 동안 WebView에 돌려줄 콜백
    private GeolocationPermissions.Callback pendingGeoCallback;
    private String pendingGeoOrigin;
    private boolean geoPermissionRequestInFlight = false;

    private ValueCallback<Uri[]> filePathCallback;

    @SuppressLint("SetJavaScriptEnabled")
    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(PAGE_BG);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        webView = new WebView(this);
        webView.setBackgroundColor(PAGE_BG);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.addView(webView);

        // setContentView 이후에 시스템 바·Insets를 설정해야 DecorView가 생성된 상태라 충돌하지 않는다.
        // (Samsung One UI / Android 11~16에서 getInsetsController()를 먼저 부르면 시작 시 종료되던 문제)
        setContentView(root);

        try {
            Window window = getWindow();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false);
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(light, light);
                }
                root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                    @Override
                    public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                        Insets bars = insets.getInsets(
                                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                        v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                        return WindowInsets.CONSUMED;
                    }
                });
                root.requestApplyInsets();
            } else {
                window.setStatusBarColor(PAGE_BG);
                int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    window.setNavigationBarColor(PAGE_BG);
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                window.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {
            // 기기별 시스템 바 API 차이로 앱이 종료되지 않도록 무시한다.
        }

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        // file:///android_asset/ 페이지에서 로컬 저장(localStorage)과 위치 API를 그대로 쓰게 한다
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setGeolocationEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(false);
        s.setTextZoom(100);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        // v1.1.0 — 오피넷 실시간 새로고침용 네이티브 HTTP 브리지 (index.html → AndroidGas.httpGetAsync)
        webView.addJavascriptInterface(new GasBridge(), "AndroidGas");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (hasLocationPermission()) {
                    callback.invoke(origin, true, false);
                    return;
                }
                // 앞서 대기 중이던 요청이 있으면 거절 처리한다
                if (pendingGeoCallback != null) {
                    try {
                        pendingGeoCallback.invoke(pendingGeoOrigin, false, false);
                    } catch (Throwable ignored) {
                    }
                }
                pendingGeoCallback = callback;
                pendingGeoOrigin = origin;
                try {
                    geoPermissionRequestInFlight = true;
                    requestPermissions(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    }, REQ_LOCATION);
                } catch (Throwable t) {
                    geoPermissionRequestInFlight = false;
                    pendingGeoCallback = null;
                    pendingGeoOrigin = null;
                    try {
                        callback.invoke(origin, false, false);
                    } catch (Throwable ignored) {
                    }
                }
            }

            @Override
            public void onGeolocationPermissionsHidePrompt() {
                // 권한 창이 닫힐 때(런타임 요청이 아닌 경우) 대기 중인 콜백을 정리한다
                if (!geoPermissionRequestInFlight && pendingGeoCallback != null) {
                    GeolocationPermissions.Callback cb = pendingGeoCallback;
                    String o = pendingGeoOrigin;
                    pendingGeoCallback = null;
                    pendingGeoOrigin = null;
                    try {
                        cb.invoke(o, false, false);
                    } catch (Throwable ignored) {
                    }
                }
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                try {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("image/*");
                    startActivityForResult(Intent.createChooser(intent, "파일 선택"), REQ_FILE_CHOOSER);
                    return true;
                } catch (Throwable t) {
                    filePathCallback = null;
                    return false;
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(Uri.parse(url));
            }
        });

        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null) {
            webView.loadUrl(START_URL);
        }
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_LOCATION) return;

        geoPermissionRequestInFlight = false;
        boolean granted = hasLocationPermission();
        if (grantResults != null) {
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) granted = true;
            }
        }
        GeolocationPermissions.Callback cb = pendingGeoCallback;
        String origin = pendingGeoOrigin;
        pendingGeoCallback = null;
        pendingGeoOrigin = null;
        if (cb != null) {
            try {
                cb.invoke(origin, granted, false);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FILE_CHOOSER) return;
        if (filePathCallback == null) return;
        Uri[] results = null;
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            results = new Uri[]{data.getData()};
        }
        ValueCallback<Uri[]> cb = filePathCallback;
        filePathCallback = null;
        cb.onReceiveValue(results);
    }

    /** 네이버지도 [N] 등 https: 링크는 기본 브라우저에서 연다. */
    private boolean handleUrl(Uri uri) {
        if (uri == null) return true;
        String scheme = uri.getScheme();
        if ("file".equals(scheme)) return false;
        if ("http".equals(scheme) || "https".equals(scheme)) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } catch (ActivityNotFoundException ignored) {
                // 열 수 있는 브라우저가 없으면 그냥 무시한다
            }
            return true;
        }
        // prompt: 등 앱 안에서 열 수 없는 스킴은 가만히 둔다
        return true;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (pendingGeoCallback != null) {
            try {
                pendingGeoCallback.invoke(pendingGeoOrigin, false, false);
            } catch (Throwable ignored) {
            }
            pendingGeoCallback = null;
            pendingGeoOrigin = null;
        }
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
        if (webView != null) {
            try {
                webView.removeJavascriptInterface("AndroidGas");
            } catch (Throwable ignored) {
            }
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    // ---------------------------------------------------------------------------------------------
    // 오피넷 OpenAPI 전용 네이티브 HTTP 브리지 (v1.1.0)
    //   JS:  AndroidGas.httpGetAsync(requestId, url)
    //   →   window.__onNativeHttp(requestId, status, body, error)
    //   허용 주소는 ALLOWED_API_PREFIX(https://www.opinet.co.kr/api/) 뿐이다. 리다이렉트도 같다.
    // ---------------------------------------------------------------------------------------------

    public class GasBridge {

        @JavascriptInterface
        public void httpGetAsync(final String requestId, final String url) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    doNativeGet(requestId, url);
                }
            }, "gas-http").start();
        }
    }

    private void doNativeGet(String requestId, String url) {
        int status = 0;
        String respBody = "";
        String error = "";
        HttpURLConnection conn = null;
        try {
            if (requestId == null || !isAllowedApiUrl(url)) {
                error = "blocked";
            } else {
                URL current = new URL(url);
                for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                    // 리다이렉트도 허용한 오피넷 API 주소 안일 때만 따라간다
                    if (!isAllowedApiUrl(current.toString())) {
                        error = "blocked_redirect";
                        status = 0;
                        break;
                    }
                    conn = (HttpURLConnection) current.openConnection();
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(12000);
                    conn.setRequestMethod("GET");
                    conn.setInstanceFollowRedirects(false);
                    conn.setRequestProperty("Accept", "application/json, application/xml, text/xml, text/plain, */*;q=0.8");
                    conn.setRequestProperty("Accept-Charset", "UTF-8");
                    conn.setRequestProperty("User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");
                    int code = conn.getResponseCode();
                    String location = (code >= 300 && code < 400) ? conn.getHeaderField("Location") : null;
                    if (location != null && code != 304 && hop < MAX_REDIRECTS) {
                        URL next = new URL(current, location);
                        conn.disconnect();
                        conn = null;
                        current = next;
                        continue;
                    }
                    status = code;
                    InputStream in = null;
                    try {
                        in = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                        respBody = readUtf8(in);
                    } finally {
                        if (in != null) {
                            try {
                                in.close();
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                    break;
                }
            }
        } catch (Throwable t) {
            error = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
        deliverNativeHttp(requestId, status, respBody, error);
    }

    /** 오피넷 응답은 UTF-8(JSON·XML)이다 — UTF-8로 읽는다. */
    private static String readUtf8(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            if (bos.size() + n > MAX_BODY_BYTES) {
                bos.write(buf, 0, Math.max(0, MAX_BODY_BYTES - bos.size()));
                break;
            }
            bos.write(buf, 0, n);
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private void deliverNativeHttp(final String requestId, final int status, final String body, final String error) {
        if (requestId == null) return;
        final String js;
        try {
            // JSONObject.quote 결과는 JS 문자열 리터럴로 그대로 쓸 수 있다.
            // 구형 WebView에서 줄바꿈으로 해석될 수 있는 U+2028/U+2029만 추가로 막는다.
            String quotedBody = JSONObject.quote(body == null ? "" : body)
                    .replace(String.valueOf((char) 0x2028), "\\u2028")
                    .replace(String.valueOf((char) 0x2029), "\\u2029");
            js = "window.__onNativeHttp && window.__onNativeHttp("
                    + JSONObject.quote(requestId) + ","
                    + status + ","
                    + quotedBody + ","
                    + JSONObject.quote(error == null ? "" : error) + ")";
        } catch (Throwable t) {
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (webView != null) {
                    try {
                        webView.evaluateJavascript(js, null);
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }
}
