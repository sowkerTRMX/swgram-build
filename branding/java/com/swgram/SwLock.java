/* swgram locks: PIN / password / pattern / fingerprint. Everything is stored only on this device (salted SHA-256). */
package com.swgram;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.telegram.messenger.*;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.LaunchActivity;
import java.security.MessageDigest;
import java.util.*;

public final class SwLock {
    static final String[] TYPES = {"PIN-код", "Пароль", "Графический ключ"};

    public static boolean has(String k) { return Sw.p().contains("lock_" + k); }
    static String hash(String k, String v) {
        try {
            String salt = Sw.str("salt", null);
            if (salt == null) { salt = UUID.randomUUID().toString(); Sw.setStr("salt", salt); }
            byte[] d = MessageDigest.getInstance("SHA-256").digest((salt + k + v).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(); for (byte b : d) sb.append(String.format("%02x", b)); return sb.toString();
        } catch (Exception e) { return v; }
    }
    static Activity act() { return LaunchActivity.instance; }
    static AlertDialog.Builder b(String t) { return new AlertDialog.Builder(act(), android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(t); }
    static void toast(String s) { Toast.makeText(ApplicationLoader.applicationContext, s, Toast.LENGTH_SHORT).show(); }

    // --- set up ---
    public static void setup(String k, String title, Runnable done) {
        b("Пароль: " + title).setItems(TYPES, (d, w) -> input(w, "Новый " + TYPES[w], v1 -> input(w, "Повторите", v2 -> {
            if (!v1.equals(v2)) { toast("Не совпадает"); return; }
            Sw.p().edit().putString("lock_" + k, hash(k, v1)).putInt("type_" + k, w).apply();
            b("Отпечаток пальца").setMessage("Разрешить разблокировку отпечатком?")
                    .setPositiveButton("Да", (a, c) -> { Sw.on("bio_" + k, true); done.run(); })
                    .setNegativeButton("Нет", (a, c) -> { Sw.on("bio_" + k, false); done.run(); }).show();
        }))).setNegativeButton("Отмена", null).show();
        b("Внимание").setMessage("Если забыть пароль, выйти можно только двумя способами: очистить переписку защищённых чатов или подтвердить личность облачным паролем Telegram. Пароль хранится только на этом устройстве и никуда не отправляется.").setPositiveButton("Понятно", null).show();
    }
    public static void remove(String k) { Sw.p().edit().remove("lock_" + k).remove("type_" + k).remove("bio_" + k).apply(); }

    // --- ask ---
    public static void ask(String k, String title, Runnable ok) {
        if (!has(k)) { ok.run(); return; }
        Runnable manual = () -> input(Sw.p().getInt("type_" + k, 0), title, v -> {
            if (hash(k, v).equals(Sw.str("lock_" + k, ""))) ok.run(); else toast("Неверно");
        }, () -> recover(ok));
        if (Sw.on("bio_" + k) && Build.VERSION.SDK_INT >= 28) {
            try {
                new BiometricPrompt.Builder(act()).setTitle(title).setNegativeButton("Ввести код", act().getMainExecutor(), (d, w) -> manual.run()).build()
                        .authenticate(new CancellationSignal(), act().getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { ok.run(); }
                        });
                return;
            } catch (Exception ignore) {}
        }
        manual.run();
    }

    static void input(int type, String title, Utilities.Callback<String> cb) { input(type, title, cb, null); }
    static void input(int type, String title, Utilities.Callback<String> cb, Runnable forgot) {
        AlertDialog.Builder bd = b(title);
        final AlertDialog[] dlg = new AlertDialog[1];
        if (type == 2) {
            PatternView pv = new PatternView(act(), s -> { if (dlg[0] != null) dlg[0].dismiss(); cb.run(s); });
            bd.setView(pv);
        } else {
            EditText e = new EditText(act());
            e.setInputType(type == 0 ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            FrameLayout f = new FrameLayout(act()); f.setPadding(60, 20, 60, 0); f.addView(e);
            bd.setView(f).setPositiveButton("OK", (d, w) -> { if (e.length() > 0) cb.run(e.getText().toString()); });
        }
        if (forgot != null) bd.setNeutralButton("Забыли?", (d, w) -> forgot.run());
        dlg[0] = bd.setNegativeButton("Отмена", null).show();
    }

    // --- recovery: cloud password (SRP, the password itself is never sent) or wipe ---
    static void recover(Runnable ok) {
        b("Восстановление").setItems(new String[]{"Ввести облачный пароль Telegram", "Сбросить: очистить переписку защищённых чатов"}, (d, w) -> {
            if (w == 0) input(1, "Облачный пароль", pass -> checkCloud(pass, () -> { wipeLocks(); toast("Пароли swgram сброшены"); ok.run(); }));
            else b("Точно?").setMessage("Будет удалена история всех чатов из sKey и защищённых чатов, а пароли swgram сброшены.")
                    .setPositiveButton("Удалить", (a, c) -> { wipeChats(); wipeLocks(); ok.run(); }).setNegativeButton("Отмена", null).show();
        }).show();
    }
    static void checkCloud(String pass, Runnable ok) {
        ConnectionsManager cm = ConnectionsManager.getInstance(UserConfig.selectedAccount);
        cm.sendRequest(new TL_account.getPassword(), (res, err) -> {
            if (!(res instanceof TL_account.Password) || !((TL_account.Password) res).has_password) { AndroidUtilities.runOnUIThread(() -> toast("Облачный пароль не установлен")); return; }
            TL_account.Password pw = (TL_account.Password) res;
            if (!(pw.current_algo instanceof TLRPC.TL_passwordKdfAlgoSHA256SHA256PBKDF2HMACSHA512iter100000SHA256ModPow)) return;
            TLRPC.TL_passwordKdfAlgoSHA256SHA256PBKDF2HMACSHA512iter100000SHA256ModPow algo = (TLRPC.TL_passwordKdfAlgoSHA256SHA256PBKDF2HMACSHA512iter100000SHA256ModPow) pw.current_algo;
            Utilities.globalQueue.postRunnable(() -> {
                TL_account.getPasswordSettings req = new TL_account.getPasswordSettings();
                req.password = SRPHelper.startCheck(SRPHelper.getX(AndroidUtilities.getStringBytes(pass), algo), pw.srp_id, pw.srp_B, algo);
                cm.sendRequest(req, (r2, e2) -> AndroidUtilities.runOnUIThread(() -> { if (e2 == null) ok.run(); else toast("Неверный облачный пароль"); }));
            });
        });
    }
    static void wipeLocks() {
        SharedPreferences.Editor e = Sw.p().edit();
        for (String k : Sw.p().getAll().keySet()) if (k.startsWith("lock_") || k.startsWith("type_") || k.startsWith("bio_")) e.remove(k);
        e.apply();
    }
    static void wipeChats() {
        MessagesController mc = MessagesController.getInstance(UserConfig.selectedAccount);
        Set<String> all = Sw.ids("skey"); all.addAll(Sw.ids("lockchats"));
        for (String s : all) try { mc.deleteDialog(Long.parseLong(s), 1); } catch (Exception ignore) {}
    }

    // --- 3x3 pattern ---
    static class PatternView extends View {
        final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG); final ArrayList<Integer> seq = new ArrayList<>(); final Utilities.Callback<String> cb; float fx, fy;
        PatternView(Context c, Utilities.Callback<String> cb) { super(c); this.cb = cb; pt.setStrokeWidth(10); pt.setStrokeCap(Paint.Cap.ROUND); }
        protected void onMeasure(int w, int h) { int s = MeasureSpec.getSize(w); setMeasuredDimension(s, s); }
        float cx(int i) { return getWidth() * (i % 3 * 2 + 1) / 6f; }
        float cy(int i) { return getHeight() * (i / 3 * 2 + 1) / 6f; }
        protected void onDraw(Canvas c) {
            pt.setColor(0xFF8E7CFF);
            for (int i = 1; i < seq.size(); i++) c.drawLine(cx(seq.get(i - 1)), cy(seq.get(i - 1)), cx(seq.get(i)), cy(seq.get(i)), pt);
            if (!seq.isEmpty()) c.drawLine(cx(seq.get(seq.size() - 1)), cy(seq.get(seq.size() - 1)), fx, fy, pt);
            for (int i = 0; i < 9; i++) { pt.setColor(seq.contains(i) ? 0xFF8E7CFF : 0x88FFFFFF); c.drawCircle(cx(i), cy(i), getWidth() / 22f, pt); }
        }
        public boolean onTouchEvent(MotionEvent e) {
            fx = e.getX(); fy = e.getY();
            for (int i = 0; i < 9; i++) if (Math.hypot(fx - cx(i), fy - cy(i)) < getWidth() / 9f && !seq.contains(i)) { seq.add(i); performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); }
            if (e.getAction() == MotionEvent.ACTION_UP) { if (seq.size() >= 4) cb.run(seq.toString()); else seq.clear(); }
            invalidate(); return true;
        }
    }
}
