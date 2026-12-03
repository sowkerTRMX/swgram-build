/* "Все функции swgram": one screen with every swgram feature. */
package com.swgram;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.telegram.messenger.*;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.*;
import org.telegram.ui.ChatActivity;
import java.util.*;

public class SwSettingsActivity extends BaseFragment {
    LinearLayout list;

    @Override protected View createView(Context c) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Все функции " + Sw.name());
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        ScrollView sv = new ScrollView(c);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF0B0B12, 0xFF1A1030, 0xFF071B2A});
        sv.setBackground(bg);
        list = new LinearLayout(c); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(8), AndroidUtilities.dp(14), AndroidUtilities.dp(40));
        sv.addView(list);
        build(c);
        return fragmentView = sv;
    }

    void build(Context c) {
        list.removeAllViews();
        head(c, "Ghost");
        sw(c, "Ghost режим", "Не видно что вы в сети, печатаете, прочитали сообщение или посмотрели историю. Сообщения читаются «в симуляции».", "ghost");
        head(c, "Удалённые и изменённые");
        sw(c, "Сохранять удалённые и изменённые", "Сообщения остаются у вас с пометкой 🗑, правки — с пометкой ✎", "antidel");
        btn(c, "Журнал удалённых и правок", () -> show("Журнал", Sw.read("sw_messages.log")));
        head(c, "FreeTool");
        sw(c, "Отслеживать время в сети", "Локальный журнал: кто и когда заходил", "track");
        btn(c, "Журнал онлайна", () -> show("Онлайн", Sw.read("sw_online.log")));
        sw(c, "Автоответчик", "Отвечает в личных чатах не чаще раза в 30 минут", "auto");
        btn(c, "Текст автоответа", () -> text("Автоответ", "auto_text", "Сейчас не могу ответить, напишу позже."));
        note(c, "Распознавание голосовых и кружочков без Premium: удерживайте сообщение → «Распознать» (офлайн-движок Vosk). Реклама отключается в «Другое → Блокировка рекламы».");
        head(c, "sKey — секретный архив");
        btn(c, (SwLock.has("skey") ? "Сменить" : "Поставить") + " пароль sKey", () -> SwLock.setup("skey", "sKey", () -> build(c)));
        btn(c, "Чаты в sKey", () -> SwLock.ask("skey", "sKey", () -> {
            show("Внимание", "Чаты из sKey скрыты из списка и поиска, уведомления не приходят, вход по юзу — только с паролем.\n\nЕсли открыть аккаунт в другом клиенте или форке — эти чаты там будут видны и открыты.");
            pick("Чаты в sKey", "skey");
        }));
        btn(c, "Открыть sKey", () -> SwLock.ask("skey", "sKey", () -> { Sw.unlock("skey"); openList("sKey", "skey"); }));
        head(c, "Password All");
        btn(c, "Пароль на выбранные чаты", () -> SwLock.setup("chat", "Чаты", () -> pick("Защищённые чаты", "lockchats")));
        btn(c, "Выбрать защищённые чаты", () -> SwLock.ask("chat", "Чаты", () -> pick("Защищённые чаты", "lockchats")));
        btn(c, "Пароль на настройки", () -> SwLock.setup("settings", "Настройки", () -> {}));
        btn(c, "Пароль на подарки, звёзды и реакции", () -> SwLock.setup("pay", "Подарки и звёзды", () -> {}));
        btn(c, "Снять все пароли", () -> SwLock.ask("settings", "Настройки", () -> { for (String k : new String[]{"skey", "chat", "settings", "pay"}) SwLock.remove(k); build(c); }));
        head(c, "Приватность");
        sw(c, "Запретить скриншоты", "Включается сразу. Выключить — только с облачным паролем Telegram", "noshots");
        sw(c, "Блюр номеров и юзов", "В профилях номер и @юз скрыты, нажмите чтобы показать", "blur");
        sw(c, "Подтверждать удаление", "«Вы ТОЧНО хотите удалить это сообщение…» в личках и группах", "delconfirm");
        note(c, "ID пользователя показывается в каждом профиле (Настройки → Другое → ID и DC).");
        head(c, "FullMode");
        btn(c, "Локально закреплённые чаты (без лимита)", () -> pick("Закрепить", "pins"));
        note(c, "Аккаунтов можно добавить до 32 (вместо 3/5). Каждый хранится только на устройстве.");
        head(c, "Оформление");
        btn(c, "Тёмная тема", () -> Theme.applyTheme(Theme.getTheme("Night")));
        btn(c, "Светлая тема", () -> Theme.applyTheme(Theme.getTheme("Blue")));
        btn(c, "Градиент, свой цвет или фото", () -> presentFragment(new org.telegram.ui.ThemeActivity(org.telegram.ui.ThemeActivity.THEME_TYPE_BASIC)));
        btn(c, "Иконка и название приложения", () -> presentFragment(new com.exteragram.messenger.appicons.ui.AppIconsActivity()));
        btn(c, "Название внутри приложения", () -> text("Название", "name", "swgram"));
        head(c, "TestMode");
        sw(c, "Jelly button", "Прозрачные кнопки, которые пружинят как желе", "jelly");
        sw(c, "VoiceCommand", "Кружок на экране: зажмите и скажите «открой настройки» или «напиши Маша привет»", "voice");
        head(c, "Плагины");
        note(c, "Плагины .plugin от exteraGram ставятся как есть: отправьте файл в любой чат и нажмите на него, или «Настройки → Плагины». Плагины могут менять приложение как угодно.");
        note(c, Sw.name() + " основан на exteraGram — github.com/exteraSquad/exteraGram (GPL-3.0). Все пароли и журналы хранятся только на этом устройстве.");
    }

    // ---- UI helpers ----
    TextView tv(Context c, CharSequence t, int size, int color) { TextView v = new TextView(c); v.setText(t); v.setTextSize(size); v.setTextColor(color); return v; }
    void head(Context c, String t) { TextView v = tv(c, t, 13, 0xFF9C8CFF); v.setPadding(8, AndroidUtilities.dp(18), 0, AndroidUtilities.dp(6)); v.setAllCaps(true); list.addView(v); }
    void note(Context c, String t) { TextView v = tv(c, t, 13, 0xAAFFFFFF); v.setPadding(8, 8, 8, 8); list.addView(v); }
    void btn(Context c, String t, Runnable r) {
        JellyButton b = new JellyButton(c, t, v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = AndroidUtilities.dp(6); list.addView(b, lp);
    }
    void sw(Context c, String t, String sub, String key) {
        LinearLayout row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(24, 18, 12, 18);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(40); g.setColor(0x22FFFFFF); row.setBackground(g);
        LinearLayout col = new LinearLayout(c); col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(c, t, 16, 0xFFFFFFFF)); col.addView(tv(c, sub, 12, 0x99FFFFFF));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = new Switch(c); s.setChecked(Sw.on(key));
        s.setOnCheckedChangeListener((v, on) -> {
            if (key.equals("noshots") && !on) {
                s.setChecked(true);
                SwLock.input(1, "Облачный пароль", pass -> SwLock.checkCloud(pass, () -> { Sw.on("noshots", false); Sw.applySecure(getParentActivity()); s.setOnCheckedChangeListener(null); s.setChecked(false); build(c); }));
                return;
            }
            Sw.on(key, on);
            if (key.equals("noshots")) Sw.applySecure(getParentActivity()); if (key.equals("voice") && getParentActivity() instanceof org.telegram.ui.LaunchActivity) SwVoice.attach((org.telegram.ui.LaunchActivity) getParentActivity(), on); });
        row.addView(s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = AndroidUtilities.dp(6); list.addView(row, lp);
    }
    void show(String t, String msg) { new AlertDialog.Builder(getParentActivity(), android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(t).setMessage(msg).setPositiveButton("OK", null).show(); }
    void text(String t, String key, String def) {
        EditText e = new EditText(getParentActivity()); e.setText(Sw.str(key, def)); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        new AlertDialog.Builder(getParentActivity(), android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(t).setView(e)
                .setPositiveButton("Сохранить", (d, w) -> { Sw.setStr(key, e.getText().toString()); actionBar.setTitle("Все функции " + Sw.name()); }).show();
    }
    ArrayList<Long> dialogs() {
        MessagesController mc = getMessagesController(); ArrayList<Long> out = new ArrayList<>();
        Sw.raw = true;
        try { for (int f = 0; f <= 1; f++) for (TLRPC.Dialog d : mc.getDialogs(f)) if (!DialogObject.isFolderDialogId(d.id)) out.add(d.id); } finally { Sw.raw = false; }
        return out;
    }
    void pick(String title, String key) {
        ArrayList<Long> ds = dialogs(); Set<String> sel = Sw.ids(key);
        String[] names = new String[ds.size()]; boolean[] chk = new boolean[ds.size()];
        for (int i = 0; i < ds.size(); i++) { names[i] = getMessagesController().getPeerName(ds.get(i)); chk[i] = sel.contains(String.valueOf(ds.get(i))); }
        new AlertDialog.Builder(getParentActivity(), android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(title)
                .setMultiChoiceItems(names, chk, (d, i, on) -> { String id = String.valueOf(ds.get(i)); if (on) sel.add(id); else sel.remove(id); })
                .setPositiveButton("Готово", (d, w) -> { Sw.ids(key, sel); getNotificationCenter().postNotificationName(NotificationCenter.dialogsNeedReload); }).show();
    }
    void openList(String title, String key) {
        ArrayList<String> ids = new ArrayList<>(Sw.ids(key)); String[] names = new String[ids.size()];
        for (int i = 0; i < ids.size(); i++) names[i] = getMessagesController().getPeerName(Long.parseLong(ids.get(i)));
        new AlertDialog.Builder(getParentActivity(), android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(title).setItems(names, (d, i) -> {
            long did = Long.parseLong(ids.get(i)); Bundle b = new Bundle();
            if (did > 0) b.putLong("user_id", did); else b.putLong("chat_id", -did);
            presentFragment(new ChatActivity(b));
        }).show();
    }
}
