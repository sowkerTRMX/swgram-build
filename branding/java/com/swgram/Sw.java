/* swgram core: ghost, anti-delete, online log, autoreply, sKey, locks, pins. Based on exteraGram (GPL-3). */
package com.swgram;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import org.telegram.messenger.*;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.*;
import org.telegram.ui.ActionBar.*;
import org.telegram.ui.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public final class Sw {
    public static final int GO = 0, DROP = 1, DEFER = 2;
    public static volatile boolean raw;
    static final HashMap<String, Long> session = new HashMap<>();
    static final Map<String, String> texts = Collections.synchronizedMap(new LinkedHashMap<String, String>(512, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 8000; }
    });
    static final Map<Long, Long> replied = Collections.synchronizedMap(new HashMap<>());

    static SharedPreferences p() { return ApplicationLoader.applicationContext.getSharedPreferences("swgram", 0); }
    public static boolean on(String k) { return p().getBoolean(k, false); }
    static void on(String k, boolean v) { p().edit().putBoolean(k, v).apply(); }
    static String str(String k, String d) { return p().getString(k, d); }
    static void setStr(String k, String v) { p().edit().putString(k, v).apply(); }
    static Set<String> ids(String k) { return new HashSet<>(p().getStringSet(k, Collections.emptySet())); }
    static void ids(String k, Set<String> s) { p().edit().putStringSet(k, s).apply(); }
    static boolean in(String k, long id) { return p().getStringSet(k, Collections.emptySet()).contains(String.valueOf(id)); }
    public static boolean hidden(long did) { return !raw && in("skey", did); }
    public static String name() { return str("name", "swgram"); }
    static boolean unlocked(String k) { Long t = session.get(k); return t != null && t > System.currentTimeMillis(); }
    static void unlock(String k) { session.put(k, System.currentTimeMillis() + 3 * 60_000); }

    // ---- network: ghost mode + password on gifts/stars ----
    public static int onRequest(TLObject o, Runnable resend) {
        if (on("ghost")) {
            if (o instanceof TLRPC.TL_messages_readHistory || o instanceof TLRPC.TL_channels_readHistory
                    || o instanceof TLRPC.TL_messages_readMessageContents || o instanceof TLRPC.TL_channels_readMessageContents
                    || o instanceof TLRPC.TL_messages_readDiscussion || o instanceof TLRPC.TL_messages_readReactions
                    || o instanceof TL_stories.TL_stories_readStories || o instanceof TL_stories.TL_stories_incrementStoryViews
                    || o instanceof TLRPC.TL_messages_setTyping) return DROP;
            if (o instanceof TL_account.updateStatus) ((TL_account.updateStatus) o).offline = true;
        }
        boolean pay = o instanceof TL_stars.TL_payments_sendStarsForm || o instanceof TLRPC.TL_payments_sendPaymentForm
                || o instanceof TLRPC.TL_messages_sendPaidReaction || o instanceof TL_stars.transferStarGift
                || o instanceof TL_stars.convertStarGift || o instanceof TL_stars.upgradeStarGift;
        if (pay && SwLock.has("pay") && !unlocked("pay")) {
            AndroidUtilities.runOnUIThread(() -> SwLock.ask("pay", "Подарки и звёзды", () -> { unlock("pay"); resend.run(); }));
            return DEFER;
        }
        return GO;
    }

    // ---- updates: keep deleted, log edits, online tracker, autoreply ----
    public static void onUpdates(int acc, ArrayList<TLRPC.Update> ups) {
        boolean keep = on("antidel");
        for (Iterator<TLRPC.Update> it = ups.iterator(); it.hasNext(); ) {
            TLRPC.Update u = it.next();
            if (u instanceof TL_update.TL_updateNewMessage || u instanceof TL_update.TL_updateNewChannelMessage) {
                TLRPC.Message m = u instanceof TL_update.TL_updateNewMessage ? ((TL_update.TL_updateNewMessage) u).message : ((TL_update.TL_updateNewChannelMessage) u).message;
                if (m != null) { texts.put(key(acc, m.peer_id, m.id), m.message); autoReply(acc, m); }
            } else if (keep && u instanceof TL_update.TL_updateDeleteMessages) {
                for (int id : ((TL_update.TL_updateDeleteMessages) u).messages) markDeleted(acc + "_0_" + id);
                it.remove();
            } else if (keep && u instanceof TL_update.TL_updateDeleteChannelMessages) {
                TL_update.TL_updateDeleteChannelMessages d = (TL_update.TL_updateDeleteChannelMessages) u;
                for (int id : d.messages) markDeleted(acc + "_" + d.channel_id + "_" + id);
                it.remove();
            } else if (keep && (u instanceof TL_update.TL_updateEditMessage || u instanceof TL_update.TL_updateEditChannelMessage)) {
                TLRPC.Message m = u instanceof TL_update.TL_updateEditMessage ? ((TL_update.TL_updateEditMessage) u).message : ((TL_update.TL_updateEditChannelMessage) u).message;
                if (m == null) continue;
                String k = key(acc, m.peer_id, m.id), old = texts.get(k);
                if (old != null && !old.equals(m.message)) { log("✎ " + peer(acc, m.peer_id) + ": «" + old + "» → «" + m.message + "»"); ids("edited", add(ids("edited"), k)); }
                texts.put(k, m.message);
            } else if (on("track") && u instanceof TL_update.TL_updateUserStatus) {
                TL_update.TL_updateUserStatus s = (TL_update.TL_updateUserStatus) u;
                TLRPC.User user = MessagesController.getInstance(acc).getUser(s.user_id);
                String n = user != null ? UserObject.getUserName(user) : String.valueOf(s.user_id);
                online(n + (s.status instanceof TLRPC.TL_userStatusOnline ? " — в сети" : " — вышел(а)"));
            }
        }
    }
    static String key(int acc, TLRPC.Peer p, int id) { return acc + "_" + (p != null ? p.channel_id : 0) + "_" + id; }
    static String peer(int acc, TLRPC.Peer p) { return p == null ? "?" : MessagesController.getInstance(acc).getPeerName(MessageObject.getPeerId(p)); }
    static Set<String> add(Set<String> s, String v) { if (s.size() > 5000) s.clear(); s.add(v); return s; }
    static void markDeleted(String k) {
        ids("deleted", add(ids("deleted"), k));
        log("🗑 удалено: «" + texts.getOrDefault(k, "(медиа или старое сообщение)") + "»");
    }
    public static CharSequence decorateTime(MessageObject mo, CharSequence t) {
        if (mo == null || mo.messageOwner == null || !on("antidel")) return t;
        String k = key(mo.currentAccount, mo.messageOwner.peer_id, mo.getId());
        if (texts.get(k) == null && mo.messageOwner.message != null) texts.put(k, mo.messageOwner.message);
        Set<String> d = p().getStringSet("deleted", Collections.emptySet());
        if (d.contains(k)) return new SpannableStringBuilder("🗑 ").append(t);
        if (p().getStringSet("edited", Collections.emptySet()).contains(k)) return new SpannableStringBuilder("✎ ").append(t);
        return t;
    }
    static void autoReply(int acc, TLRPC.Message m) {
        if (!on("auto") || m.out || m.peer_id == null || m.peer_id.user_id == 0) return;
        TLRPC.User u = MessagesController.getInstance(acc).getUser(m.peer_id.user_id);
        if (u == null || u.bot || u.self) return;
        long did = m.peer_id.user_id; Long last = replied.get(did);
        if (last != null && System.currentTimeMillis() - last < 30 * 60_000) return;
        replied.put(did, System.currentTimeMillis());
        String txt = str("auto_text", "Сейчас не могу ответить, напишу позже.");
        AndroidUtilities.runOnUIThread(() -> SendMessagesHelper.getInstance(acc).sendMessage(SendMessagesHelper.SendMessageParams.of(txt, did)), 1500);
    }

    // ---- local logs (only on device) ----
    static File file(String n) { return new File(ApplicationLoader.applicationContext.getFilesDir(), n); }
    static synchronized void write(String f, String s) {
        try (FileWriter w = new FileWriter(file(f), true)) { w.write(new SimpleDateFormat("dd.MM HH:mm:ss", Locale.US).format(new Date()) + "  " + s.replace('\n', ' ') + "\n"); } catch (Exception ignore) {}
    }
    static void log(String s) { write("sw_messages.log", s); }
    static void online(String s) { write("sw_online.log", s); }
    static String read(String f) {
        try (BufferedReader r = new BufferedReader(new FileReader(file(f)))) {
            LinkedList<String> l = new LinkedList<>(); String s;
            while ((s = r.readLine()) != null) { l.addFirst(s); if (l.size() > 400) l.removeLast(); }
            return l.isEmpty() ? "Пусто" : String.join("\n", l);
        } catch (Exception e) { return "Пусто"; }
    }

    // ---- dialogs list: hide sKey chats, local pins on top ----
    public static ArrayList<TLRPC.Dialog> filterDialogs(ArrayList<TLRPC.Dialog> list) {
        if (raw || list == null) return list;
        Set<String> hid = p().getStringSet("skey", Collections.emptySet()), pins = p().getStringSet("pins", Collections.emptySet());
        if (hid.isEmpty() && pins.isEmpty()) return list;
        ArrayList<TLRPC.Dialog> top = new ArrayList<>(), rest = new ArrayList<>();
        for (TLRPC.Dialog d : list) {
            String id = String.valueOf(d.id);
            if (hid.contains(id)) continue;
            (pins.contains(id) ? top : rest).add(d);
        }
        top.addAll(rest);
        return top;
    }
    public static void filterSearch(ArrayList<Object> res, ArrayList<CharSequence> names) {
        if (res == null) return;
        for (int i = res.size() - 1; i >= 0; i--) {
            Object o = res.get(i); long did = 0;
            if (o instanceof TLRPC.User) did = ((TLRPC.User) o).id; else if (o instanceof TLRPC.Chat) did = -((TLRPC.Chat) o).id;
            if (did != 0 && hidden(did)) { res.remove(i); if (names != null && i < names.size()) names.remove(i); }
        }
    }

    // ---- navigation: passwords on chats / sKey / settings ----
    public static boolean onPresent(ActionBarLayout layout, INavigationLayout.NavigationParams params) {
        BaseFragment f = params.fragment; String k = null, title = null;
        if (f instanceof ChatActivity && f.getArguments() != null) {
            Bundle a = f.getArguments(); long did = a.getLong("user_id", 0) != 0 ? a.getLong("user_id") : -a.getLong("chat_id", 0);
            if (did != 0 && in("skey", did)) { k = "skey"; title = "sKey"; }
            else if (did != 0 && in("lockchats", did)) { k = "chat"; title = "Защищённый чат"; }
        } else if (f instanceof SettingsActivity || f instanceof PrivacySettingsActivity || f instanceof ThemeActivity
                || f instanceof SwSettingsActivity || f instanceof com.exteragram.messenger.preferences.BasePreferencesActivity) {
            k = "settings"; title = "Настройки";
        }
        if (k == null || !SwLock.has(k) || unlocked(k)) return false;
        final String fk = k;
        SwLock.ask(k, title, () -> { unlock(fk); layout.presentFragment(params); });
        return true;
    }

    // ---- screenshots off (turning it back on needs the cloud password) ----
    public static void applySecure(android.app.Activity a) {
        if (a == null) return;
        if (on("noshots")) a.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        else a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    }

    // ---- blur phone / username, tap to reveal ----
    static final Set<String> revealed = Collections.synchronizedSet(new HashSet<>());
    public static CharSequence blur(String key, CharSequence t) {
        if (t == null || !on("blur") || revealed.contains(key)) return t;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) { char c = t.charAt(i); b.append(i < 2 || c == ' ' || c == '@' ? c : '•'); }
        return b.append("  👁");
    }
    public static boolean reveal(String key) { return key != null && on("blur") && revealed.add(key); }

    // ---- "are you SURE" before deleting ----
    public static void confirmDelete(boolean forAll, boolean group, Runnable go) {
        if (!on("delconfirm")) { go.run(); return; }
        String who = !forAll ? "только у себя" : group ? "у всех участников" : "у обоих участников";
        new android.app.AlertDialog.Builder(LaunchActivity.instance, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Удаление").setMessage("Вы ТОЧНО хотите удалить это сообщение " + who + "?")
                .setPositiveButton("Удалить", (d, w) -> go.run()).setNegativeButton("Отмена", null).show();
    }

    // ---- app start: dark theme by default, voice bubble ----
    public static void onResume(LaunchActivity a) {
        if (!p().getBoolean("inited", false)) {
            p().edit().putBoolean("inited", true).putBoolean("jelly", true).putBoolean("delconfirm", true).apply();
            try { Theme.applyTheme(Theme.getTheme("Night")); } catch (Exception ignore) {}
        }
        applySecure(a);
        SwVoice.attach(a, on("voice"));
    }
}
