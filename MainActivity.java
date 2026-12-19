package com.carsgooner.tolyan;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.core.util.Consumer;
import androidx.window.java.layout.WindowInfoTrackerCallbackAdapter;
import androidx.window.layout.DisplayFeature;
import androidx.window.layout.FoldingFeature;
import androidx.window.layout.WindowInfoTracker;
import androidx.window.layout.WindowLayoutInfo;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String HOME =
        "https://appassets.androidplatform.net/index.html";

    private static final int PICK_FILE = 101;
    private static final int SAVE_FILE = 102;

    private WebView web;
    private FrameLayout root;

    private ValueCallback<Uri[]> fileCallback;

    private WindowInfoTrackerCallbackAdapter tracker;
    private Consumer<WindowLayoutInfo> listener;

    private WindowLayoutInfo lastLayout;

    private File backupFile;
    private FileOutputStream backupStream;

    private boolean pageReady = false;
    private boolean saving = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#101312"));

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#101312"));

        root.addView(
            web,
            new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        );

        setContentView(root);

        getWindow().setStatusBarColor(
            Color.parseColor("#101312")
        );

        getWindow().setNavigationBarColor(
            Color.parseColor("#101312")
        );

        if (Build.VERSION.SDK_INT >= 30) {

            getWindow().setDecorFitsSystemWindows(false);

            root.setOnApplyWindowInsetsListener((view, insets) -> {

                android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime()
                );

                view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    bars.bottom
                );

                web.post(this::updateFold);

                return insets;
            });

            root.requestApplyInsets();
        }

        WebSettings settings = web.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);

        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);

        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);

        settings.setMixedContentMode(
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        );

        settings.setTextZoom(100);

        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        web.addJavascriptInterface(
            new NativeBridge(),
            "Android"
        );

        web.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request
            ) {
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(
                WebView view,
                WebResourceRequest request
            ) {

                if (HOME.equals(request.getUrl().toString())) {
                    try {

                        return new WebResourceResponse(
                            "text/html",
                            "UTF-8",
                            getAssets().open("index.html")
                        );

                    } catch (Exception e) {
                        // Handled below
                    }
                }

                return new WebResourceResponse(
                    "text/plain",
                    "UTF-8",
                    new ByteArrayInputStream(new byte[0])
                );
            }

            @Override
            public void onPageFinished(
                WebView view,
                String url
            ) {
                pageReady = true;
                updateFold();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {

                if (fileCallback != null) {
                    fileCallback.onReceiveValue(null);
                }

                fileCallback = callback;

                boolean json = false;

                for (String type : params.getAcceptTypes()) {
                    if (type != null && type.contains("json")) {
                        json = true;
                    }
                }

                Intent intent = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT
                );

                intent.addCategory(Intent.CATEGORY_OPENABLE);

                if (json) {

                    intent.setType("*/*");

                } else {

                    intent.setType("image/*");
                }

                intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                );

                try {

                    startActivityForResult(intent, PICK_FILE);

                } catch (Exception e) {

                    callback.onReceiveValue(null);
                    fileCallback = null;

                    notifyUser("Не удалось открыть файлы");
                }

                return true;
            }
        });

        tracker = new WindowInfoTrackerCallbackAdapter(
            WindowInfoTracker.Companion.getOrCreate(this)
        );

        listener = info -> {

            lastLayout = info;
            updateFold();
        };

        web.addOnLayoutChangeListener(
            (v, l, t, r, b, ol, ot, or, ob) -> updateFold()
        );

        backupFile = new File(
            getCacheDir(),
            "tolyan-export.json"
        );

        web.loadUrl(HOME);
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (tracker != null) {

            tracker.addWindowLayoutInfoListener(
                this,
                getMainExecutor(),
                listener
            );
        }
    }

    @Override
    protected void onStop() {

        if (tracker != null && listener != null) {
            tracker.removeWindowLayoutInfoListener(listener);
        }

        super.onStop();
    }

    private void updateFold() {

        if (!pageReady || web == null) {
            return;
        }

        String data = "null";

        if (lastLayout != null) {

            for (DisplayFeature feature :
                lastLayout.getDisplayFeatures()) {

                if (!(feature instanceof FoldingFeature)) {
                    continue;
                }

                FoldingFeature fold = (FoldingFeature) feature;

                if (!fold.isSeparating()
                    && fold.getOcclusionType()
                        != FoldingFeature.OcclusionType.FULL) {
                    continue;
                }

                Rect rect = fold.getBounds();

                int[] pos = new int[2];
                web.getLocationInWindow(pos);

                float density =
                    getResources().getDisplayMetrics().density;

                float x = (rect.left - pos[0]) / density;
                float y = (rect.top - pos[1]) / density;

                float w = rect.width() / density;
                float h = rect.height() / density;

                boolean vertical =
                    fold.getOrientation()
                    == FoldingFeature.Orientation.VERTICAL;

                data = String.format(
                    Locale.US,
                    "{x:%.2f,y:%.2f,w:%.2f,h:%.2f,vertical:%s}",
                    x,
                    y,
                    w,
                    h,
                    vertical ? "true" : "false"
                );

                break;
            }
        }

        web.evaluateJavascript(
            "if(window.setFold){window.setFold(" + data + ");}",
            null
        );
    }

    public class NativeBridge {

        @JavascriptInterface
        public synchronized boolean beginExport() {

            if (saving) {
                return false;
            }

            try {

                if (backupStream != null) {
                    backupStream.close();
                }

                backupStream = new FileOutputStream(
                    backupFile,
                    false
                );

                return true;

            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public synchronized boolean appendExport(String chunk) {

            try {

                if (backupStream == null) {
                    return false;
                }

                backupStream.write(
                    chunk.getBytes(StandardCharsets.UTF_8)
                );

                return true;

            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public synchronized boolean finishExport() {

            try {

                if (backupStream == null) {
                    return false;
                }

                backupStream.close();
                backupStream = null;

                saving = true;

                runOnUiThread(() -> {

                    Intent intent = new Intent(
                        Intent.ACTION_CREATE_DOCUMENT
                    );

                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/json");

                    String date = new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                    ).format(new Date());

                    intent.putExtra(
                        Intent.EXTRA_TITLE,
                        "SamSebeTolyan-" + date + ".json"
                    );

                    try {

                        startActivityForResult(intent, SAVE_FILE);

                    } catch (Exception e) {

                        saving = false;
                        notifyUser("Ошибка сохранения");
                    }
                });

                return true;

            } catch (Exception e) {

                saving = false;
                return false;
            }
        }

        @JavascriptInterface
        public void setLightTheme(boolean light) {

            runOnUiThread(() -> {

                int color = Color.parseColor(
                    light ? "#f1f4ef" : "#101312"
                );

                root.setBackgroundColor(color);

                getWindow().setStatusBarColor(color);
                getWindow().setNavigationBarColor(color);

                View decor = getWindow().getDecorView();

                int flags = decor.getSystemUiVisibility();

                if (light) {

                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;

                } else {

                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }

                decor.setSystemUiVisibility(flags);
            });
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {

        super.onActivityResult(
            requestCode,
            resultCode,
            data
        );

        if (requestCode == PICK_FILE) {

            if (fileCallback != null) {

                Uri[] result = null;

                if (resultCode == RESULT_OK
                    && data != null
                    && data.getData() != null) {

                    result = new Uri[]{data.getData()};
                }

                fileCallback.onReceiveValue(result);
                fileCallback = null;
            }
        }

        if (requestCode == SAVE_FILE) {

            if (resultCode != RESULT_OK
                || data == null
                || data.getData() == null) {

                saving = false;
                backupFile.delete();
                notifyUser("Сохранение отменено");
                return;
            }

            Uri destination = data.getData();

            new Thread(() -> {

                try (
                    FileInputStream input =
                        new FileInputStream(backupFile);

                    OutputStream output =
                        getContentResolver().openOutputStream(
                            destination,
                            "w"
                        )
                ) {

                    if (output == null) {
                        throw new Exception();
                    }

                    byte[] buffer = new byte[65536];

                    int count;

                    while ((count = input.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }

                    output.flush();

                    notifyUser("Резервная копия сохранена");

                } catch (Exception e) {

                    notifyUser("Ошибка записи резервной копии");

                } finally {

                    backupFile.delete();
                    saving = false;
                }

            }).start();
        }
    }

    private void notifyUser(String message) {

        runOnUiThread(() -> Toast.makeText(
            MainActivity.this,
            message,
            Toast.LENGTH_LONG
        ).show());
    }

    @Override
    public void onBackPressed() {

        if (web == null) {
            super.onBackPressed();
            return;
        }

        web.evaluateJavascript(
            "window.goBack ? window.goBack() : false",
            result -> {

                if (!"true".equals(result)) {
                    MainActivity.super.onBackPressed();
                }
            }
        );
    }

    @Override
    protected void onDestroy() {

        try {

            if (backupStream != null) {
                backupStream.close();
            }

        } catch (Exception ignored) {
        }

        if (web != null) {

            web.removeJavascriptInterface("Android");
            root.removeView(web);
            web.destroy();
            web = null;
        }

        super.onDestroy();
    }
}
