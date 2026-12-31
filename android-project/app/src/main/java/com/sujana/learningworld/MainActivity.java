package com.sujana.learningworld;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String pendingText = null;
    private String pendingLanguage = "bn-BD";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        tts = new TextToSpeech(this, this);

        web = new WebView(this);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        web.addJavascriptInterface(new AndroidTTS(), "AndroidTTS");

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true;

            if (pendingText != null) {
                speakNow(pendingText, pendingLanguage);
                pendingText = null;
            }
        } else {
            runOnUiThread(() ->
                Toast.makeText(this,
                    "Text-to-Speech চালু হয়নি। ফোনের TTS সেটিংস পরীক্ষা করুন।",
                    Toast.LENGTH_LONG).show()
            );
        }
    }

    private void speakNow(String text, String language) {
        if (!ttsReady || tts == null || text == null || text.trim().isEmpty()) {
            return;
        }

        Locale locale;

        if (language != null && language.toLowerCase().startsWith("en")) {
            locale = Locale.US;
        } else {
            locale = Locale.forLanguageTag("bn-BD");
        }

        int result = tts.setLanguage(locale);

        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED) {

            if (language == null || !language.toLowerCase().startsWith("en")) {
                result = tts.setLanguage(new Locale("bn"));
            }

            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
                runOnUiThread(() ->
                    Toast.makeText(this,
                        "এই ভাষার Voice Data ফোনে ইনস্টল নেই।",
                        Toast.LENGTH_LONG).show()
                );
                return;
            }
        }

        tts.setSpeechRate(0.85f);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null,
            "sujana_" + System.currentTimeMillis());
    }

    private class AndroidTTS {
        @JavascriptInterface
        public void speak(String text, String language) {
            if (!ttsReady) {
                pendingText = text;
                pendingLanguage = language;
                return;
            }
            speakNow(text, language);
        }
    }

    @Override
    public void onBackPressed() {
        if (web == null) {
            super.onBackPressed();
            return;
        }

        web.evaluateJavascript(
            "(function(){try{return window.sujanaHandleAndroidBack ? (window.sujanaHandleAndroidBack() ? 'handled' : 'exit') : 'exit';}catch(e){return 'exit';}})();",
            result -> {
                if (!"\\"handled\\"".equals(result)) {
                    finish();
                }
            }
        );
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }

        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }

        super.onDestroy();
    }
}
