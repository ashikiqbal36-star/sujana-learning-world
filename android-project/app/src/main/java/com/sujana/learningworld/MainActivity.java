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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.DocumentSnapshot;

import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;

import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {

    private static final String ADMIN_UID = "O9M8k2Ss51TPLzWfqaA6jPiKm0o2";

    private WebView web;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String pendingText = null;
    private String pendingLanguage = "bn-BD";

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        tts = new TextToSpeech(this, this);

        web = new WebView(this);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);

        web.addJavascriptInterface(new AndroidTTS(), "AndroidTTS");
        web.addJavascriptInterface(new AndroidFirebase(), "AndroidFirebase");

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient());

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    // ---------- Native Text To Speech ----------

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

    // ---------- Firebase JavaScript Bridge ----------

    private void sendResult(String callbackId, JSONObject result) {
        if (web == null || callbackId == null) return;

        String safeId = JSONObject.quote(callbackId);
        String payload = result.toString();

        runOnUiThread(() -> {
            if (web == null) return;

            String script =
                "if(window.onFirebaseResult){" +
                "window.onFirebaseResult(" + safeId + "," + payload + ");" +
                "}";

            web.evaluateJavascript(script, null);
        });
    }

    private JSONObject success(Object data) {
        JSONObject result = new JSONObject();
        try {
            result.put("ok", true);
            result.put("data", data);
        } catch (JSONException ignored) {}
        return result;
    }

    private JSONObject failure(String message) {
        JSONObject result = new JSONObject();
        try {
            result.put("ok", false);
            result.put("error", message == null ? "অজানা সমস্যা" : message);
        } catch (JSONException ignored) {}
        return result;
    }

    private boolean isAdminUser() {
        return auth != null &&
            auth.getCurrentUser() != null &&
            ADMIN_UID.equals(auth.getCurrentUser().getUid());
    }

    private boolean validDocumentId(String id) {
        return id != null &&
            Pattern.matches("[A-Za-z0-9_-]{1,100}", id);
    }

    private Map<String, Object> jsonObjectToMap(JSONObject object)
            throws JSONException {

        Map<String, Object> map = new HashMap<>();
        Iterator<String> keys = object.keys();

        while (keys.hasNext()) {
            String key = keys.next();
            Object value = object.get(key);

            if (value == JSONObject.NULL) {
                map.put(key, null);
            } else if (value instanceof JSONObject) {
                map.put(key, jsonObjectToMap((JSONObject) value));
            } else if (value instanceof JSONArray) {
                map.put(key, jsonArrayToList((JSONArray) value));
            } else {
                map.put(key, value);
            }
        }
        return map;
    }

    private List<Object> jsonArrayToList(JSONArray array)
            throws JSONException {

        List<Object> list = new ArrayList<>();

        for (int i = 0; i < array.length(); i++) {
            Object value = array.get(i);

            if (value == JSONObject.NULL) {
                list.add(null);
            } else if (value instanceof JSONObject) {
                list.add(jsonObjectToMap((JSONObject) value));
            } else if (value instanceof JSONArray) {
                list.add(jsonArrayToList((JSONArray) value));
            } else {
                list.add(value);
            }
        }
        return list;
    }

    private class AndroidFirebase {

        @JavascriptInterface
        public boolean isAdmin() {
            return isAdminUser();
        }

        @JavascriptInterface
        public boolean isSignedIn() {
            return auth != null && auth.getCurrentUser() != null;
        }

        @JavascriptInterface
        public void signIn(String email, String password, String callbackId) {
            if (email == null || password == null ||
                email.trim().isEmpty() || password.isEmpty()) {
                sendResult(callbackId, failure("ইমেইল ও পাসওয়ার্ড লিখুন।"));
                return;
            }

            auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> {
                    if (!isAdminUser()) {
                        auth.signOut();
                        sendResult(callbackId,
                            failure("এই অ্যাকাউন্টের Admin অনুমতি নেই।"));
                        return;
                    }

                    sendResult(callbackId, success("Admin Login সফল হয়েছে।"));
                })
                .addOnFailureListener(error ->
                    sendResult(callbackId,
                        failure("Login ব্যর্থ: " + error.getLocalizedMessage()))
                );
        }

        @JavascriptInterface
        public void signOut(String callbackId) {
            auth.signOut();
            sendResult(callbackId, success("Logout সফল হয়েছে।"));
        }

        @JavascriptInterface
        public void fetchContent(String callbackId) {
            boolean admin = isAdminUser();

            if (auth.getCurrentUser() != null && !admin) {
                auth.signOut();
            }

            if (admin) {
                firestore.collection("learning_content")
                    .get()
                    .addOnSuccessListener(snapshot -> handleContent(snapshot, callbackId))
                    .addOnFailureListener(error ->
                        sendResult(callbackId,
                            failure("কনটেন্ট লোড হয়নি: " +
                                error.getLocalizedMessage()))
                    );
            } else {
                firestore.collection("learning_content")
                    .whereEqualTo("published", true)
                    .get()
                    .addOnSuccessListener(snapshot -> handleContent(snapshot, callbackId))
                    .addOnFailureListener(error ->
                        sendResult(callbackId,
                            failure("অনলাইন কনটেন্ট পাওয়া যায়নি: " +
                                error.getLocalizedMessage()))
                    );
            }

            // Firestore Android SDK নিজস্ব offline cache ব্যবহার করে।
        }

        private void handleContent(QuerySnapshot snapshot, String callbackId) {
            JSONArray items = new JSONArray();

            for (DocumentSnapshot document : snapshot.getDocuments()) {
                Map<String, Object> data = document.getData();
                if (data == null) continue;

                // Firestore Timestamp JSON-এ পাঠানোর প্রয়োজন নেই।
                Map<String, Object> safeData =
                        new java.util.HashMap<>(data);
                safeData.remove("updatedAt");
                safeData.put("id", document.getId());
                items.put(new JSONObject(safeData));
            }

            JSONObject result = new JSONObject();
            try {
                result.put("ok", true);
                result.put("data", items);
            } catch (JSONException ignored) {}

            sendResult(callbackId, result);
        }

        @JavascriptInterface
        public void saveContent(String documentId, String jsonPayload,
                                String callbackId) {

            if (!isAdminUser()) {
                sendResult(callbackId, failure("Admin Login প্রয়োজন।"));
                return;
            }

            if (!validDocumentId(documentId)) {
                sendResult(callbackId, failure("কনটেন্ট ID সঠিক নয়।"));
                return;
            }

            try {
                JSONObject json = new JSONObject(jsonPayload);
                Map<String, Object> data = jsonObjectToMap(json);

                data.remove("id");
                data.put("updatedAt", FieldValue.serverTimestamp());

                firestore.collection("learning_content")
                    .document(documentId)
                    .set(data, SetOptions.merge())
                    .addOnSuccessListener(unused ->
                        sendResult(callbackId,
                            success("কনটেন্ট সংরক্ষণ হয়েছে।"))
                    )
                    .addOnFailureListener(error ->
                        sendResult(callbackId,
                            failure("সংরক্ষণ ব্যর্থ: " +
                                error.getLocalizedMessage()))
                    );

            } catch (Exception error) {
                sendResult(callbackId,
                    failure("কনটেন্টের তথ্য সঠিক নয়: " +
                        error.getLocalizedMessage()));
            }
        }

        @JavascriptInterface
        public void deleteContent(String documentId, String callbackId) {
            if (!isAdminUser()) {
                sendResult(callbackId, failure("Admin Login প্রয়োজন।"));
                return;
            }

            if (!validDocumentId(documentId)) {
                sendResult(callbackId, failure("কনটেন্ট ID সঠিক নয়।"));
                return;
            }

            firestore.collection("learning_content")
                .document(documentId)
                .delete()
                .addOnSuccessListener(unused ->
                    sendResult(callbackId, success("কনটেন্ট মুছে ফেলা হয়েছে।"))
                )
                .addOnFailureListener(error ->
                    sendResult(callbackId,
                        failure("মুছতে সমস্যা: " +
                            error.getLocalizedMessage()))
                );
        }
    }

    // ---------- Android Back ----------

    @Override
    public void onBackPressed() {
        if (web == null) {
            super.onBackPressed();
            return;
        }

        web.evaluateJavascript(
            "(function(){try{return window.sujanaHandleAndroidBack ? (window.sujanaHandleAndroidBack() ? 'handled' : 'exit') : 'exit';}catch(e){return 'exit';}})();",
            result -> {
                if (!"\"handled\"".equals(result)) {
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
