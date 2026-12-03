# Inserts swgram hooks into exteraGram sources. Each anchor must match exactly once.
import pathlib, sys
J = 'TMessagesProj/src/main/java/'
P = [
 (J+'org/telegram/tgnet/ConnectionsManager.java',
  '        try {\n            String requestName = object.getClass().getSimpleName();\n',
  '        try {\n            final TLObject swReq = object;\n            int swAct = com.swgram.Sw.onRequest(swReq, () -> Utilities.stageQueue.postRunnable(() -> sendRequestInternal(swReq, onComplete, onCompleteTimestamp, onQuickAck, onWriteToSocket, flags, datacenterId, connectionType, immediate, requestToken)));\n            if (swAct == com.swgram.Sw.DEFER) return;\n            if (swAct == com.swgram.Sw.DROP) { Utilities.stageQueue.postRunnable(() -> { if (onComplete != null) onComplete.run(null, null); else if (onCompleteTimestamp != null) onCompleteTimestamp.run(null, null, 0); }); return; }\n            String requestName = object.getClass().getSimpleName();\n'),
 (J+'org/telegram/ui/ActionBar/ActionBarLayout.java',
  '        ActionBarPopupWindow.ActionBarPopupWindowLayout menu = params.menuView;\n',
  '        ActionBarPopupWindow.ActionBarPopupWindowLayout menu = params.menuView;\n        if (com.swgram.Sw.onPresent(this, params)) return false;\n'),
 (J+'org/telegram/messenger/MessagesController.java',
  'public boolean processUpdateArray(ArrayList<TLRPC.Update> updates, ArrayList<TLRPC.User> usersArr, ArrayList<TLRPC.Chat> chatsArr, boolean fromGetDifference, int date) {\n',
  'public boolean processUpdateArray(ArrayList<TLRPC.Update> updates, ArrayList<TLRPC.User> usersArr, ArrayList<TLRPC.Chat> chatsArr, boolean fromGetDifference, int date) {\n        com.swgram.Sw.onUpdates(currentAccount, updates);\n'),
 (J+'org/telegram/messenger/MessagesController.java',
  '            return new ArrayList<>();\n        }\n        return dialogs;\n    }\n\n    public int getAllFoldersDialogsCount',
  '            return new ArrayList<>();\n        }\n        return com.swgram.Sw.filterDialogs(dialogs);\n    }\n\n    public int getAllFoldersDialogsCount'),
 (J+'org/telegram/messenger/MessagesController.java',
  'public boolean isDialogMuted(long dialogId, long topicId, TLRPC.Chat chat) {\n',
  'public boolean isDialogMuted(long dialogId, long topicId, TLRPC.Chat chat) {\n        if (com.swgram.Sw.hidden(dialogId)) return true;\n'),
 (J+'org/telegram/messenger/NotificationsController.java',
  'public void processNewMessages(ArrayList<MessageObject> messageObjects, boolean isLast, boolean isFcm, CountDownLatch countDownLatch) {\n',
  'public void processNewMessages(ArrayList<MessageObject> messageObjects, boolean isLast, boolean isFcm, CountDownLatch countDownLatch) {\n        if (messageObjects != null) messageObjects.removeIf(m -> m != null && com.swgram.Sw.hidden(m.getDialogId()));\n'),
 (J+'org/telegram/ui/Adapters/DialogsSearchAdapter.java',
  'private void updateSearchResults(final ArrayList<Object> result, final ArrayList<CharSequence> names, final ArrayList<TLRPC.User> encUsers,  final ArrayList<ContactsController.Contact> contacts, final int searchId) {\n',
  'private void updateSearchResults(final ArrayList<Object> result, final ArrayList<CharSequence> names, final ArrayList<TLRPC.User> encUsers,  final ArrayList<ContactsController.Contact> contacts, final int searchId) {\n        com.swgram.Sw.filterSearch(result, names);\n'),
 (J+'org/telegram/ui/Cells/ChatMessageCell.java',
  '        timeString = timeString(currentMessageObject, messageObject, edited, currentMessagesGroup != null ? currentMessagesGroup.getMaxEditDate() : messageObject.messageOwner.edit_date);\n',
  '        timeString = timeString(currentMessageObject, messageObject, edited, currentMessagesGroup != null ? currentMessagesGroup.getMaxEditDate() : messageObject.messageOwner.edit_date);\n        timeString = com.swgram.Sw.decorateTime(messageObject, timeString);\n'),
 (J+'org/telegram/ui/LaunchActivity.java',
  '    protected void onResume() {\n        super.onResume();\n',
  '    protected void onResume() {\n        super.onResume();\n        com.swgram.Sw.onResume(this);\n'),
 (J+'org/telegram/messenger/UserConfig.java',
  '        return hasPremiumOnAccounts() ? 5 : 3;\n', '        return MAX_ACCOUNT_COUNT;\n'),
 (J+'com/exteragram/messenger/preferences/MainPreferencesActivity.kt',
  '        OTHER_CATEGORY,\n', '        OTHER_CATEGORY,\n        SWGRAM,\n'),
 (J+'com/exteragram/messenger/preferences/MainPreferencesActivity.kt',
  '        items.add(uButton(PreferenceItem.OTHER_CATEGORY, getString(R.string.LocalOther), R.drawable.msg_fave, linkAlias = "other"))\n',
  '        items.add(uButton(PreferenceItem.OTHER_CATEGORY, getString(R.string.LocalOther), R.drawable.msg_fave, linkAlias = "other"))\n        items.add(uButton(PreferenceItem.SWGRAM, "Все функции " + com.swgram.Sw.name(), R.drawable.msg_settings))\n'),
 (J+'com/exteragram/messenger/preferences/MainPreferencesActivity.kt',
  '            PreferenceItem.OTHER_CATEGORY -> presentFragment(OtherPreferencesActivity())\n',
  '            PreferenceItem.OTHER_CATEGORY -> presentFragment(OtherPreferencesActivity())\n            PreferenceItem.SWGRAM -> presentFragment(com.swgram.SwSettingsActivity())\n'),
 (J+'org/telegram/messenger/FlagSecureReason.java',
  '        if (isSecuredNow(window)) {\n', '        if (isSecuredNow(window) || com.swgram.Sw.on("noshots")) {\n'),
 (J+'org/telegram/ui/ProfileActivity.java',
  'detailCell.setTextAndValue(text, LocaleController.getString(isFragmentPhoneNumber ? R.string.AnonymousNumber : R.string.PhoneMobile), needsDivider);',
  'detailCell.setTextAndValue(com.swgram.Sw.blur("p" + userId, text), LocaleController.getString(isFragmentPhoneNumber ? R.string.AnonymousNumber : R.string.PhoneMobile), needsDivider);'),
 (J+'org/telegram/ui/ProfileActivity.java',
  'detailCell.setTextAndValue(text, alsoUsernamesString(username, usernames, value), needsDivider);',
  'detailCell.setTextAndValue(com.swgram.Sw.blur("u" + userId + "_" + chatId, text), alsoUsernamesString(username, usernames, value), needsDivider);'),
 (J+'org/telegram/ui/ProfileActivity.java',
  '    private boolean processOnClickOrPress(final int position, final View view, final float x, final float y, boolean longPress) {\n',
  '    private boolean processOnClickOrPress(final int position, final View view, final float x, final float y, boolean longPress) {\n        if (!longPress && com.swgram.Sw.reveal(position == phoneRow ? "p" + userId : position == usernameRow ? "u" + userId + "_" + chatId : null)) { if (listAdapter != null) listAdapter.notifyItemChanged(position); return true; }\n'),
 (J+'org/telegram/ui/Components/AlertsCreator.java',
  '        if (hasUnsafePaidSuggestedPostStars) {\n',
  '        final AlertDialog.OnButtonClickListener swDeleteAction = (swD, swW) -> com.swgram.Sw.confirmDelete(deleteForAll[0], chat != null, () -> deleteAction.onClick(swD, swW));\n        if (hasUnsafePaidSuggestedPostStars) {\n'),
 (J+'org/telegram/ui/Components/DeleteMessagesBottomSheet.java',
  'actionButton.setOnClickListener(e -> proceed());', 'actionButton.setOnClickListener(e -> com.swgram.Sw.confirmDelete(true, true, () -> proceed()));'),
 (J+'org/telegram/messenger/UserConfig.java',
  'public final static int MAX_ACCOUNT_COUNT = 16;', 'public final static int MAX_ACCOUNT_COUNT = 32;'),
 ('TMessagesProj/jni/tgnet/Defines.h', '#define MAX_ACCOUNT_COUNT 16', '#define MAX_ACCOUNT_COUNT 32'),
]
def run(root):
    root = pathlib.Path(root); bad = 0
    ac = root/(J+'org/telegram/ui/Components/AlertsCreator.java')
    for f, a, b in P:
        p = root/f; s = p.read_text(encoding='utf-8'); n = s.count(a)
        if n != 1: print('ANCHOR FAIL', n, f, a[:70].strip()); bad += 1; continue
        p.write_text(s.replace(a, b), encoding='utf-8')
    t = ac.read_text(encoding='utf-8'); k = t.index('final AlertDialog.OnButtonClickListener swDeleteAction'); e = t.index('builder.setNegativeButton', k)
    ac.write_text(t[:k] + t[k:e].replace(', deleteAction);', ', swDeleteAction);') + t[e:], encoding='utf-8')
    if bad: sys.exit(1)
    print('swgram hooks:', len(P))
if __name__ == '__main__': run(sys.argv[1])
