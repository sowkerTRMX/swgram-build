/* TestMode: draggable VoiceCommand bubble. Hold and say: "открой настройки", "открой функции",
   "открой чат Маша", "напиши Маша привет", "назад". */
package com.swgram;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.*;
import android.view.*;
import android.widget.*;
import org.telegram.messenger.*;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.*;
import org.telegram.ui.ActionBar.BaseFragment;
import java.util.ArrayList;

public final class SwVoice {
    static TextView bubble;

    public static void attach(LaunchActivity a, boolean show) {
        ViewGroup root = (ViewGroup) a.getWindow().getDecorView();
        if (!show) { if (bubble != null) root.removeView(bubble); bubble = null; return; }
        if (bubble != null) return;
        bubble = new TextView(a); bubble.setText("🎙"); bubble.setTextSize(24); bubble.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColors(new int[]{0xCC8E7CFF, 0xCC4FC3F7}); bubble.setBackground(g);
        int s = AndroidUtilities.dp(56); FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s); lp.leftMargin = AndroidUtilities.dp(16); lp.topMargin = AndroidUtilities.dp(160);
        root.addView(bubble, lp);
        final float[] d = new float[3];
        bubble.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: d[0] = e.getRawX() - v.getX(); d[1] = e.getRawY() - v.getY(); d[2] = 0;
                    v.postDelayed(() -> { if (d[2] == 0) { d[2] = 2; v.setScaleX(1.25f); v.setScaleY(1.25f); listen(a); } }, 350); return true;
                case MotionEvent.ACTION_MOVE: if (d[2] != 2 && Math.abs(e.getRawX() - d[0] - v.getX()) > 12) d[2] = 1;
                    if (d[2] == 1) { v.setX(e.getRawX() - d[0]); v.setY(e.getRawY() - d[1]); } return true;
                default: v.setScaleX(1f); v.setScaleY(1f); if (d[2] == 0) d[2] = 1; return true;
            }
        });
    }

    static void listen(LaunchActivity a) {
        if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 5050); return; }
        SpeechRecognizer r = SpeechRecognizer.createSpeechRecognizer(a);
        r.setRecognitionListener(new RecognitionListener() {
            public void onResults(Bundle b) { ArrayList<String> l = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); r.destroy(); if (l != null && !l.isEmpty()) run(a, l.get(0).toLowerCase().trim()); }
            public void onError(int e) { r.destroy(); SwLock.toast("Не расслышал"); }
            public void onReadyForSpeech(Bundle b) {} public void onBeginningOfSpeech() {} public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {} public void onEndOfSpeech() {} public void onPartialResults(Bundle b) {} public void onEvent(int t, Bundle b) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU").putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        r.startListening(i);
    }

    static void run(LaunchActivity a, String c) {
        BaseFragment last = LaunchActivity.getLastFragment();
        if (last == null) return;
        SwLock.toast("«" + c + "»");
        if (c.startsWith("открой настройки")) last.presentFragment(new com.exteragram.messenger.preferences.MainPreferencesActivity());
        else if (c.startsWith("открой функции")) last.presentFragment(new SwSettingsActivity());
        else if (c.equals("назад")) last.finishFragment();
        else if (c.startsWith("открой чат ")) { long did = find(c.substring(11), null); if (did != 0) open(last, did); }
        else if (c.startsWith("напиши ")) {
            String rest = c.substring(7).replaceFirst("^контакту ", "");
            String[] w = rest.split(" ");
            for (int n = w.length - 1; n >= 1; n--) {
                String name = String.join(" ", java.util.Arrays.copyOfRange(w, 0, n)), text = String.join(" ", java.util.Arrays.copyOfRange(w, n, w.length));
                long did = find(name, null);
                if (did != 0) { open(last, did); SendMessagesHelper.getInstance(UserConfig.selectedAccount).sendMessage(SendMessagesHelper.SendMessageParams.of(text, did)); return; }
            }
            SwLock.toast("Контакт не найден");
        } else SwLock.toast("Не знаю такой команды");
    }
    static long find(String name, Object unused) {
        MessagesController mc = MessagesController.getInstance(UserConfig.selectedAccount);
        for (TLRPC.Dialog d : mc.getDialogs(0)) {
            String n = mc.getPeerName(d.id); if (n != null && n.toLowerCase().contains(name.trim())) return d.id;
        }
        return 0;
    }
    static void open(BaseFragment f, long did) {
        Bundle b = new Bundle(); if (did > 0) b.putLong("user_id", did); else b.putLong("chat_id", -did);
        f.presentFragment(new ChatActivity(b));
    }
}
