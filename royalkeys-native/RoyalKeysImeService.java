package mz.valterfernandomanuessa.royalkeys;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Build;
import android.os.Vibrator;
import android.os.VibrationEffect;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.PopupWindow;
import android.view.accessibility.AccessibilityManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.textservice.SpellCheckerSession;
import android.view.textservice.SuggestionsInfo;
import android.view.textservice.TextInfo;
import android.view.textservice.TextServicesManager;
import java.util.Locale;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import java.util.ArrayList;

/** Native Android InputMethodService. User-triggered clipboard and speech only. */
public final class RoyalKeysImeService extends InputMethodService {
    private LinearLayout root;
    private final StringBuilder personalWordDraft = new StringBuilder();
    private TextView personalWordDraftView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private PopupWindow accentPopup;
    private final ArrayList<Runnable> activeTouchCallbacks = new ArrayList<>();
    private static final long BACKSPACE_REPEAT_START_MS = 360L;
    private static final long BACKSPACE_REPEAT_INTERVAL_MS = 55L;
    private static final int ACCESSIBILITY_SHOW_ACCENTS = 0x7f0f0001;
    private static final int ACCESSIBILITY_DELETE_PREVIOUS_WORD = 0x7f0f0002;
    private static final long ACCENT_LONG_PRESS_MS = 450L;
    private static final long BACKSPACE_WORD_LONG_PRESS_MS = 550L;
    private boolean shifted, symbols, emojiMode, moreSymbols, phoneField, digitsOnly;
    private boolean personalWordManagerVisible, personalWordEntryVisible, shortcutManagerVisible, shortcutEntryVisible;
    private int shortcutDraftTarget;
    private final StringBuilder shortcutAbbreviationDraft=new StringBuilder(), shortcutExpansionDraft=new StringBuilder();
    private android.widget.EditText personalWordInput, shortcutAbbreviationInput, shortcutExpansionInput;
    private ToneGenerator keyTone;
    private Vibrator keyVibrator;
    private boolean systemHapticsEnabled = true;
    private SpeechRecognizer recognizer;
    private String speechLocale = "pt-PT";
    private String writingLocale = "pt-PT";
    private SharedPreferences prefs;
    private int keySize = 16;
    private boolean secureField;
    private String pendingDictation = "";
    private int emojiCategory;
    private boolean optionsExpanded;
    private boolean clipboardPanelVisible;
    private LinearLayout suggestionRow;
    private LinearLayout emojiList;
    private SpellCheckerSession spellSession;
    private final Handler suggestionHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSuggestionRequest;
    private String activeWord = "";
    private final StringBuilder learningToken = new StringBuilder();
    private int learningExpectedCursor = -1;
    private boolean learningAllowedField, suggestionsAllowedField;
    private long inputGeneration;
    private boolean autoSentenceStart;
    private boolean cursorAtEnd = true;
    private int trackedSelStart = -1, trackedSelEnd = -1, expectedCursor = -1;
    private int spellSequence;
    private PendingAutoCorrection pendingAutoCorrection;
    private static final class PendingAutoCorrection {
        final int sequence; final long generation; final InputConnection connection;
        final String word, extractedText; final int startOffset, selectionStart, selectionEnd;
        PendingAutoCorrection(int sequence,long generation,InputConnection connection,String word,
                String extractedText,int startOffset,int selectionStart,int selectionEnd){
            this.sequence=sequence;this.generation=generation;this.connection=connection;this.word=word;
            this.extractedText=extractedText;this.startOffset=startOffset;
            this.selectionStart=selectionStart;this.selectionEnd=selectionEnd;
        }
    }
    private int dictationSelectionStart = -1, dictationSelectionEnd = -1;
    private DictationHostSnapshot dictationHostSnapshot;
    private static final class DictationHostSnapshot {
        final InputConnection connection;
        final long generation;
        final int startOffset, localSelectionStart, localSelectionEnd;
        final int selectionStart, selectionEnd;
        final String extractedText;
        DictationHostSnapshot(InputConnection connection,long generation,int startOffset,
                int localSelectionStart,int localSelectionEnd,String extractedText){
            this.connection=connection;this.generation=generation;this.startOffset=startOffset;
            this.localSelectionStart=localSelectionStart;this.localSelectionEnd=localSelectionEnd;
            this.selectionStart=startOffset+localSelectionStart;this.selectionEnd=startOffset+localSelectionEnd;
            this.extractedText=extractedText;
        }
    }
    private final String[][] letters = {{"q","w","e","r","t","y","u","i","o","p"},{"a","s","d","f","g","h","j","k","l"},{"⇧","z","x","c","v","b","n","m","⌫"}};
    private final String[][] digits = {{"1","2","3","4","5","6","7","8","9","0"},{"@","#","$","%","&","-","+","(",")","/"},{"=","*","\"","'",":",";","!","?","⌫"}};
    private final String[][] extraSymbols = {{"~","^","_","|","[","]","{","}","\\","`"},{"€","£","¥","₹","±","×","÷","§","©","®"}};
    private final String[][] phoneDigits = {{"1","2","3"},{"4","5","6"},{"7","8","9"},{"*","0","#"}};
    private static final String[][] EMOJIS = {
        {"🆒", "🫀", "😠", "👿", "😧", "😰", "😲", "😁", "💓", "🖤", "💙", "💔", "🤎", "🐱", "😹", "😼", "🤡", "🥶", "😖", "😕", "💑", "🐮", "🤠", "🫫", "😿", "😢", "🔮", "😞", "🥸", "🫪", "🤿", "🐶", "🫥", "😓", "🐲", "🤤", "😡", "😑", "😘", "🥹", "😋", "😱", "🤮", "🫩", "😵", "🫤", "🤭", "🤕", "😷", "🧐", "🫢", "😮", "🫣", "🤨", "🙄", "😤", "🤬", "😂", "🤒", "😛", "😶", "😨", "🌛", "😳", "☹️", "😦", "🌝", "💚", "🩶", "😬", "😺", "😸", "😀", "😃", "😄", "😅", "😆", "💗", "💟", "❣️", "🫶", "♥️", "💘", "💝", "🐴", "🥵", "😯", "🕹️", "💏", "💋", "😽", "😗", "😚", "😙", "🌜", "🩵", "😭", "🤥", "🫠", "🤑", "🐵", "🐭", "🤢", "🤓", "😐", "🌚", "🧡", "🥳", "😔", "😣", "🤦", "👲", "🐷", "🩷", "🥺", "💜", "🐰", "❤️", "😌", "💞", "🤣", "😥", "🫡", "🫨", "🤫", "💀", "☠️", "😴", "😪", "🙁", "🙂", "😻", "☺️", "😇", "😍", "🥰", "😈", "🤗", "😊", "😎", "🥲", "😏", "🤧", "💖", "😝", "🌞", "🤔", "🐯", "😫", "💕", "😒", "🙃", "😩", "🤍", "🌬️", "😉", "😜", "🥴", "😟", "🥱", "💛", "🤪", "🤐"},
        {"🇧🇳", "🇧🇮", "🇰🇾", "🇩🇪", "🇭🇲", "🇮🇲", "👌", "🇴🇲", "🇷🇴", "🏈", "👶", "👼", "🍼", "🐤", "🚼", "👇", "👈", "👉", "👆", "🐻", "👦", "🎯", "🤙", "🪑", "🎬", "👏", "🤞", "🧏", "👂", "🌽", "🦻", "👁️", "👀", "👪", "🫆", "🙏", "🪭", "🦶", "👣", "🐥", "⚙️", "👧", "🪮", "🫈", "🖐️", "🫰", "👜", "🤝", "🙉", "🪯", "🫲", "🫷", "🫹", "🦵", "🖇️", "💄", "👨", "🕺", "🥭", "🕰️", "🦽", "👞", "🦿", "👬", "🧜", "🖕", "🦼", "🪍", "👃", "👴", "👵", "🧓", "👐", "🫳", "🫴", "🛂", "🍐", "🫂", "👯", "🤼", "🧑", "🧔", "🚴", "👱", "⛹️", "🙇", "🤸", "🧗", "🤺", "🙍", "🙅", "🙆", "💇", "💆", "🏌️", "🛌", "🧘", "🧖", "🕴️", "🤵", "🤹", "🧎", "🏋️", "🚵", "🤾", "🤽", "🙎", "🙋", "🚣", "🏃", "🤷", "🧍", "🏄", "🏊", "🛀", "💁", "🚶", "👳", "🫅", "👰", "🐽", "🤌", "🤏", "🍗", "📿", "🫃", "🫄", "🤰", "🤚", "✋", "🙌", "🫱", "🫸", "🫺", "🏉", "🎽", "👟", "☃️", "⛄", "🚙", "🏅", "🍵", "📆", "🧸", "👎", "👍", "✌️", "👋", "🙀", "♿", "👩", "👫", "💃", "🧕", "👢", "👚", "👒", "👡", "👭", "✍️"},
        {"🇧🇭", "🎄", "🈸", "🇺🇦", "🐦", "🐡", "🧠", "🐛", "🚅", "🐈", "🐔", "☁️", "🌩️", "⛈️", "🌧️", "🌨️", "🖱️", "🐄", "🌙", "🌳", "🐕", "🍆", "🌲", "🫯", "🔥", "🚒", "🧯", "🧨", "🎆", "🌓", "🐟", "🍥", "🎣", "🎴", "🦊", "🐸", "🌕", "🦮", "🐹", "🚄", "🌭", "🪪", "🪼", "🐨", "🌗", "🪾", "🦁", "🐒", "🥮", "🎑", "🐁", "🪤", "🌑", "🌴", "🐼", "🐧", "🐖", "🪴", "😾", "🐇", "🌈", "🙈", "🏔️", "🏂", "❄️", "🙊", "🐳", "☀️", "⛅", "🌥️", "🌦️", "🌤️", "🌻", "🕶️", "🌅", "🌄", "🌇", "🎋", "🐅", "🚆", "🐠", "☔", "🌘", "🌖", "🌒", "🌔", "🐋", "💮", "🥀"},
        {"🥖", "🍌", "🍺", "🎂", "🥣", "🍞", "🧋", "🥫", "🧀", "🍫", "🍻", "🍚", "🍪", "🧁", "🍛", "🥩", "🫓", "🍴", "🍽️", "🥠", "🍟", "🍇", "🍏", "🍔", "🔶", "🍋", "🍖", "🍈", "📙", "🟠", "🟧", "🥞", "🍍", "🍕", "🍲", "🍎", "🍙", "🍘", "🥘", "🌾", "🍰", "🔸", "🥄", "🍜", "🥙", "🫖", "🍹", "🍉", "🍷"},
        {"🥇", "🥈", "🥉", "🇧🇶", "🈺", "🇲🇬", "🇳🇮", "✈️", "🛬", "🛫", "🏦", "🏖️", "🌉", "🏗️", "🚌", "🚏", "👤", "👥", "🗃️", "📇", "🗂️", "🎠", "🎏", "🪚", "🥕", "🏛️", "💳", "🚚", "🏚️", "💵", "💶", "🌎", "🌏", "🌍", "🌐", "🏥", "🏨", "🏠", "🏡", "🏘️", "🛙", "🏩", "🗾", "🍁", "🚐", "⛰️", "🚠", "🚞", "🏢", "🚍", "🚔", "🚖", "🛳️", "🛻", "🪧", "🛐", "🚓", "🚨", "💷", "🏎️", "🚃", "🚀", "🧣", "🏫", "🚢", "🛒", "🛩️", "🤩", "🚕", "🚋", "🚎", "🗺️", "💴"},
        {"⏰", "🩰", "🎈", "🗳️", "⚾", "🏀", "📘", "🔖", "📑", "📚", "📷", "📸", "🔃", "📕", "🌂", "💽", "🎊", "🔄", "🏏", "🖥️", "🫏", "🕗", "🕚", "🏑", "🕔", "🔦", "🕓", "🎲", "📗", "🎸", "🎧", "🚥", "🏒", "🔑", "⌨️", "#️⃣", "*️⃣", "0️⃣", "1️⃣", "🔟", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣", "7️⃣", "8️⃣", "9️⃣", "💡", "🚈", "🔒", "🔐", "🔏", "📣", "🎤", "🎖️", "🪩", "📱", "📴", "📲", "💰", "💸", "🎥", "🎹", "🎵", "🎶", "🎼", "🕘", "📵", "📓", "📔", "🗝️", "🕐", "📖", "🎉", "✏️", "🎱", "🎷", "🕖", "🕕", "⚽", "🥎", "💬", "⏱️", "🎙️", "☎️", "📞", "🕙", "💭", "🕒", "⏲️", "🧰", "🖲️", "🏆", "🦃", "🕛", "🕑", "☂️", "⛱️", "🔓", "🚦", "📹", "🎮", "🏐", "⌚", "🎁"},
        {"🆎", "🏧", "🅰️", "🇦🇫", "🇦🇱", "🇩🇿", "🇦🇸", "🇦🇩", "🇦🇴", "🇦🇮", "🇦🇶", "🇦🇬", "♒", "🇦🇷", "♈", "🇦🇲", "🇦🇼", "🇦🇨", "🇦🇺", "🇦🇹", "🇦🇿", "🔙", "🅱️", "🇧🇸", "🇧🇩", "🇧🇧", "🇧🇾", "🇧🇪", "🇧🇿", "🇧🇯", "🇧🇲", "🇧🇹", "🇧🇴", "🇧🇦", "🇧🇼", "🇧🇻", "🇧🇷", "🇮🇴", "🇻🇬", "🇧🇬", "🇧🇫", "🆑", "🇰🇭", "🇨🇲", "🇨🇦", "🇮🇨", "♋", "🇨🇻", "♑", "🇨🇫", "🇪🇦", "🇹🇩", "🇨🇱", "🇨🇳", "🇨🇽", "🇨🇵", "🇨🇨", "🇨🇴", "🇰🇲", "🇨🇬", "🇨🇩", "🇨🇰", "🇨🇷", "🇭🇷", "🇨🇺", "🇨🇼", "🇨🇾", "🇨🇿", "🇨🇮", "🇩🇰", "🇩🇬", "🇩🇯", "🇩🇲", "🇩🇴", "🔚", "🇪🇨", "🇪🇬", "🇸🇻", "🏴󠁧󠁢󠁥󠁮󠁧󠁿", "🇬🇶", "🇪🇷", "🇪🇪", "🇸🇿", "🇪🇹", "🇪🇺", "🆓", "🇫🇰", "🇫🇴", "🇫🇯", "🇫🇮", "🇫🇷", "🇬🇫", "🇵🇫", "🇹🇫", "🇬🇦", "🇬🇲", "♊", "🇬🇪", "🇬🇭", "🇬🇮", "🇬🇷", "🇬🇱", "🇬🇩", "🇬🇵", "🇬🇺", "🇬🇹", "🇬🇬", "🇬🇳", "🇬🇼", "🇬🇾", "🇭🇹", "🇭🇳", "🇭🇰", "🇭🇺", "🆔", "🇮🇸", "🇮🇳", "🇮🇩", "🇮🇷", "🇮🇶", "🇮🇪", "🇮🇱", "🇮🇹", "🇯🇲", "🇯🇵", "🉑", "🉐", "🏯", "㊗️", "🈹", "🎎", "🈚", "🈁", "🈷️", "🈵", "🈶", "🈴", "🏣", "🈲", "🈯", "㊙️", "🈂️", "🔰", "🈳", "🇯🇪", "🇯🇴", "🇰🇿", "🇰🇪", "🇰🇮", "🇽🇰", "🇰🇼", "🇰🇬", "🇱🇦", "🇱🇻", "🇱🇧", "♌", "🇱🇸", "🇱🇷", "♎", "🇱🇾", "🇱🇮", "🇱🇹", "🇱🇺", "🇲🇴", "🇲🇼", "🇲🇾", "🇲🇻", "🇲🇱", "🇲🇹", "🇲🇭", "🇲🇶", "🇲🇷", "🇲🇺", "🇾🇹", "🇲🇽", "🇫🇲", "🇲🇩", "🇲🇨", "🇲🇳", "🇲🇪"}
    };
    @Override public void onCreate() { super.onCreate(); prefs=PreferenceManager.getDefaultSharedPreferences(this); speechLocale=prefs.getString("speech_locale","pt-PT"); writingLocale=prefs.getString("writing_locale","pt-PT"); keyVibrator=(Vibrator)getSystemService(VIBRATOR_SERVICE); refreshSystemHapticsSetting(); SetupActivity.setLiveService(this); }
    private void refreshSystemHapticsSetting(){try{systemHapticsEnabled=Settings.System.getInt(getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,1)!=0;}catch(Exception ignored){systemHapticsEnabled=true;}}
    public void setSpeechLocale(String locale){speechLocale=locale; if(prefs!=null)prefs.edit().putString("speech_locale",locale).apply();}
    public void refreshKeyboard(){if(root!=null)buildKeyboard();}
    public void onUiLanguageChanged(){if(root==null)return;if(personalWordInput!=null){personalWordDraft.setLength(0);personalWordDraft.append(personalWordInput.getText());}if(shortcutAbbreviationInput!=null){shortcutAbbreviationDraft.setLength(0);shortcutAbbreviationDraft.append(shortcutAbbreviationInput.getText());}if(shortcutExpansionInput!=null){shortcutExpansionDraft.setLength(0);shortcutExpansionDraft.append(shortcutExpansionInput.getText());}buildKeyboard();}
    public void onWritingLanguageChanged(){writingLocale=prefs==null?"pt-PT":prefs.getString("writing_locale","pt-PT");closeSpellChecker();spellSequence++;if(root!=null)buildKeyboard();}
    public void refreshSpellcheck(){if(root!=null){if(!prefs.getBoolean("spellcheck_enabled",true))closeSpellChecker();buildKeyboard();}}
    public void announceCaseMode(String message){if(message!=null)TransientNoticeQueue.post(this,message);}
    @Override public View onCreateInputView() { buildKeyboard(); return root; }
    @Override public boolean onEvaluateFullscreenMode() { return false; }
    private boolean isSecure(EditorInfo e) {
        if(e==null)return false;
        int cls=e.inputType&android.text.InputType.TYPE_MASK_CLASS, variation=e.inputType&android.text.InputType.TYPE_MASK_VARIATION;
        return (e.inputType&(android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|0x01000000))!=0 || (cls==android.text.InputType.TYPE_CLASS_TEXT && (variation==android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD || variation==android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || variation==android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) || (cls==android.text.InputType.TYPE_CLASS_NUMBER && variation==android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    }
    private boolean suggestionsAllowedInCurrentField(){return !secureField&&suggestionsAllowedField;}
    private void buildKeyboard() {
        dismissAccentPopup();
        if(root==null)root=new LinearLayout(this); else root.removeAllViews();
        UiLocalization.applyDirection(root,UiLocalization.localizedContext(this));
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(4,5,4,5); root.setFocusable(false); root.setFocusableInTouchMode(false); root.setBackgroundColor(prefs.getBoolean("high_contrast",false)?0xFF000000:(prefs.getBoolean("dark_theme",true)?0xFF18212B:0xFFF3F6FA));
        // Fixed ten-column header: options occupy the first cell, dictation always the last (above P).
        // The eight-cell spacer is reserved whether options are expanded or this is a secure field.
        LinearLayout top=row();
        addKey(top,optionsExpanded?"×":"☰",optionsExpanded?ui(R.string.ui_options_hide):ui(R.string.ui_options_show),ui(R.string.ui_options_accessibility),this::toggleOptions,1f);
        View spacer=new View(this); top.addView(spacer,new LinearLayout.LayoutParams(0,dp(44),8f));
        if(!secureField)addKey(top,"🎙",ui(R.string.ui_dictation_voice),ui(R.string.ui_start_dictation),this::startDictation,1f);
        else top.addView(new View(this),new LinearLayout.LayoutParams(0,dp(44),1f));
        root.addView(top);
        if(optionsExpanded&&!secureField){LinearLayout tools=createOptionsRow();tools.setTag("royalkeys_options_row");root.addView(tools,1);}
        if(clipboardPanelVisible&&!secureField){showClipboardItems(loadClipboardHistory());return;}
        if(personalWordManagerVisible&&!secureField) addPersonalWordManagerPanel();
        if(shortcutEntryVisible&&!secureField) addShortcutEntryPanel();
        if(shortcutManagerVisible&&!secureField) addShortcutManagerPanel();
        if(!personalWordManagerVisible&&!shortcutEntryVisible&&suggestionsAllowedInCurrentField()&&!symbols&&!emojiMode&&!digitsOnly&&!phoneField){suggestionRow=row();root.addView(suggestionRow);scheduleSpellCheck();}else{suggestionRow=null;closeSpellChecker();}
        if(emojiMode){ buildEmojiPanel(); return; }
        emojiList=null;
        if(!symbols&&!digitsOnly&&!phoneField&&prefs.getBoolean("number_row_enabled",false)){LinearLayout numberRow=row();for(String n:new String[]{"1","2","3","4","5","6","7","8","9","0"})addKey(numberRow,n,n,"",()->commit(n),1f);root.addView(numberRow);}
        if(!symbols&&!digitsOnly&&!phoneField&&prefs.getBoolean("emoji_bar_enabled",false)){String recent=prefs.getString("recent_emoji","");if(!recent.isEmpty()){LinearLayout recentRow=row();String[] arr=recent.split("\\|");for(int i=0;i<Math.min(arr.length,10);i++){String em=arr[i];addKey(recentRow,em,"Emoji "+em,"Inserir emoji recente "+em,()->{commit(em);rememberEmoji(em);},1f);}root.addView(recentRow);}}
        String[][] rows=phoneField?phoneDigits:(digitsOnly?new String[][]{{"1","2","3","4","5","6","7","8","9","0"},{"*","#","+"}}:symbols?(moreSymbols?extraSymbols:digits):writingLetters());
        if(symbols&&!phoneField){LinearLayout returnRow=row();addKey(returnRow,"ABC","Voltar para teclados","Voltar para teclados",()->{symbols=false;moreSymbols=false;digitsOnly=false;buildKeyboard();notifyUi(ui(R.string.ui_status_letter_keyboard));},1f);root.addView(returnRow);}
        for(int r=0;r<rows.length;r++) { LinearLayout line=row(); if(("ar".equals(writingLocale)||"fa-IR".equals(writingLocale)))line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); if(r==1) line.setPadding(12,0,12,0);
            for(String value:rows[r]) { String label=value; String mode=prefs.getString("case_mode","auto"); String rendered=label.equals("⇧")?"Shift":(label.equals("⌫")||symbols)?label:(mode.equals("upper")||(mode.equals("auto")&&shouldAutoCapitalize())||(shifted&&(mode.equals("auto")||mode.equals("shift")))?label.toUpperCase(Locale.ROOT):label);
                addKey(line,rendered,label.equals("⇧")?"Shift":spokenKey(rendered),label.equals("⌫")?"Apagar carácter anterior":label.equals("⇧")?"Alternar maiúsculas":"",()->onKey(label),1f); }
            root.addView(line);
        }
        LinearLayout bottom=row(); String symbolLabel=(digitsOnly||symbols&&moreSymbols)?"ABC":(symbols?"Mais":"?123"); String symbolDescription=(digitsOnly||symbols&&moreSymbols)?"Voltar para teclados":(symbols?"Mais símbolos":"Números e símbolos"); String symbolAction=(digitsOnly||symbols&&moreSymbols)?"Voltar para teclados alfabéticos":(symbols?"Mostrar mais símbolos":"Alternar para números ou símbolos"); addKey(bottom,symbolLabel,symbolDescription,symbolAction,()->{if(digitsOnly||symbols&&moreSymbols){digitsOnly=false;symbols=false;moreSymbols=false;}else if(!symbols){symbols=true;moreSymbols=false;}else if(!phoneField){moreSymbols=true;}else{symbols=false;moreSymbols=false;}emojiMode=false;buildKeyboard();notifyUi(digitsOnly?ui(R.string.ui_status_number_keyboard):symbols?(moreSymbols?ui(R.string.ui_status_extra_symbols):ui(R.string.ui_status_symbol_keyboard)):ui(R.string.ui_status_letter_keyboard));},1.0f); addKey(bottom,",",spokenKey(","),"",()->commitComposerBoundary(","),0.7f); if(!secureField)addKey(bottom,"☺","Emojis","Abrir categorias de emojis",()->{emojiMode=true;symbols=false;buildKeyboard();notifyUi(ui(R.string.ui_status_emoji_panel_open));},0.8f); addKey(bottom,"Espaço","Espaço","",this::commitComposerSpace,2.5f); addKey(bottom,".",spokenKey("."),"",()->commitComposerBoundary("."),0.7f); String enterLabel=enterActionLabel(); addKey(bottom,enterLabel,enterLabel,enterAccessibilityDescription(),this::commitComposerEnter,1.0f); root.addView(bottom);
        
    }
    private String[][] writingLetters(){
        if("uk-UA".equals(writingLocale))return new String[][]{{"ґ","й","ц","у","к","е","н","г","ш","щ","з","х","ї"},{"ф","і","в","а","п","р","о","л","д","ж","є"},{"⇧","я","ч","с","м","и","т","ь","б","ю","⌫"}};
        if("fr-FR".equals(writingLocale))return new String[][]{{"a","z","e","r","t","y","u","i","o","p"},{"q","s","d","f","g","h","j","k","l","m"},{"⇧","w","x","c","v","b","n","⌫"}};
        if("id-ID".equals(writingLocale))return new String[][]{{"q","w","e","r","t","y","u","i","o","p"},{"a","s","d","f","g","h","j","k","l"},{"⇧","z","x","c","v","b","n","m","⌫"}};
        // Arabic 101-derived character rows; Shift exposes the documented 101 shifted letter layer below.
        if("ar".equals(writingLocale))return new String[][]{{"ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج","د"},{"ش","س","ي","ب","ل","ا","ت","ن","م","ك","ط"},{"⇧","ئ","ء","ؤ","ر","لا","ى","ة","و","ز","ظ","⌫"}};
        // Persian letter rows based on the Persian standard keyboard's primary letter layer.
        if("fa-IR".equals(writingLocale))return new String[][]{{"ض","ص","ث","ق","ف","غ","ع","ه","خ","ح","ج","چ"},{"ش","س","ی","ب","ل","ا","ت","ن","م","ک","گ"},{"ظ","ط","ز","ر","ذ","د","پ","و","⌫"}};
        // Direct Unicode InScript-style character rows. Vowel signs are committed as Unicode marks;
        // Android editors perform display shaping, while this IME does not implement composition.
        if("hi-IN".equals(writingLocale))return new String[][]{{"ौ","ै","ा","ी","ू","ब","ह","ग","द","ज","ड","़"},{"ो","े","्","ि","ु","प","र","क","त","च","ट"},{"⇧","अ","आ","इ","ई","उ","म","न","व","ल","स","⌫"}};
        if("bn-BD".equals(writingLocale))return new String[][]{{"ৌ","ৈ","া","ী","ূ","ব","হ","গ","দ","জ","ড"},{"ো","ে","্","ি","ু","প","র","ক","ত","চ","ট"},{"⇧","অ","আ","ই","ঈ","উ","ম","ন","ল","স","⌫"}};
        // Khmer NiDA-style Unicode character set. Vowels/marks are direct commits, not a composing IME.
        if("km-KH".equals(writingLocale))return new String[][]{{"ឆ","ឹ","េ","រ","ត","យ","ុ","ិ","ោ","ផ","ៀ"},{"ា","ស","ដ","ថ","ង","ហ","ជ","ក","ល","ើ"},{"⇧","ឋ","ខ","ច","វ","ប","ន","ម","⌫"}};
        return letters;
    }
    private LinearLayout createOptionsRow(){LinearLayout tools=row();addKey(tools,ui(R.string.l10n_ime_000),ui(R.string.l10n_ime_000),ui(R.string.l10n_ime_001)+translationTargetDisplayName(),this::beginActiveTextTranslation,1f);addKey(tools,"📋",ui(R.string.l10n_ime_002),ui(R.string.l10n_ime_003),this::showClipboard,1f);addKey(tools,"⚙",ui(R.string.l10n_ime_004),ui(R.string.l10n_ime_005),this::openSetup,1f);addKey(tools,ui(R.string.l10n_ime_006),ui(R.string.l10n_ime_007),ui(R.string.l10n_ime_008),this::cycleLanguage,1f);addKey(tools,"Abc",ui(R.string.l10n_ime_009),ui(R.string.l10n_ime_010),this::showTextShortcuts,1f);addKey(tools,ui(R.string.l10n_ime_011),ui(R.string.l10n_ime_012),ui(R.string.l10n_ime_013),this::showPersonalWords,1f);return tools;}
    private static final String DEFAULT_TRANSLATION_TARGET_LANGUAGE = "Portuguese (Portugal)";
    private String translationTargetLanguage(){return prefs.getString("translation_target_language",DEFAULT_TRANSLATION_TARGET_LANGUAGE);}
    private String translationTargetDisplayName(){String value=translationTargetLanguage();String[] vals={"Portuguese (Portugal)","Portuguese (Brazil)","English","Spanish","French","German","Italian","Arabic","Hindi","Ukrainian","Japanese","Simplified Chinese"};int[] ids={R.string.l10n_setup_133,R.string.l10n_setup_134,R.string.l10n_setup_135,R.string.l10n_setup_136,R.string.l10n_setup_137,R.string.l10n_setup_138,R.string.l10n_setup_139,R.string.l10n_setup_140,R.string.l10n_setup_141,R.string.l10n_setup_142,R.string.l10n_setup_143,R.string.l10n_setup_144};for(int i=0;i<vals.length;i++)if(vals[i].equals(value))return ui(ids[i]);return value;}
    private String speechLanguageDisplayName(){String[] vals={"pt-PT","uk-UA","en-US","es-ES","ar-SA","hi-IN","fa-IR","bn-BD","km-KH","id-ID"};int[] ids={R.string.l10n_setup_133,R.string.l10n_setup_142,R.string.l10n_setup_145,R.string.l10n_setup_136,R.string.l10n_setup_140,R.string.l10n_setup_141,R.string.l10n_setup_146,R.string.l10n_setup_147,R.string.l10n_setup_148,R.string.l10n_setup_149};for(int i=0;i<vals.length;i++)if(vals[i].equals(speechLocale))return ui(ids[i]);return speechLocale;}
    private static final class ActiveTextSnapshot {
        final String text; final int selectionStart, selectionEnd;
        ActiveTextSnapshot(String text,int selectionStart,int selectionEnd){this.text=text;this.selectionStart=selectionStart;this.selectionEnd=selectionEnd;}
    }
    private boolean isOrdinaryTextEditor(){
        EditorInfo editor=getCurrentInputEditorInfo();
        if(editor==null||secureField||isSecure(editor))return false;
        int type=editor.inputType;
        int variation=type&android.text.InputType.TYPE_MASK_VARIATION;
        return (type&android.text.InputType.TYPE_MASK_CLASS)==android.text.InputType.TYPE_CLASS_TEXT
            &&variation!=android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            &&variation!=android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            &&variation!=android.text.InputType.TYPE_TEXT_VARIATION_URI;
    }
    /** Read the complete active add/edit field, without requiring a user selection. */
    private ActiveTextSnapshot captureActiveText(){
        if(!isOrdinaryTextEditor())return null;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return null;
        try{
            android.view.inputmethod.ExtractedText extracted=ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(extracted==null||extracted.text==null||extracted.startOffset!=0||extracted.selectionStart<0||extracted.selectionEnd<0
                    ||extracted.selectionStart>extracted.text.length()||extracted.selectionEnd>extracted.text.length()
                    ||extracted.partialStartOffset!=-1)return null;
            String text=extracted.text.toString();
            if(text.trim().isEmpty())return null;
            return new ActiveTextSnapshot(text,extracted.selectionStart,extracted.selectionEnd);
        }catch(Exception ignored){return null;}
    }
    private void beginActiveTextTranslation(){
        if(secureField)return;
        final ActiveTextSnapshot captured=captureActiveText();
        if(captured==null){say(ui(R.string.l10n_ime_014));return;}
        final String model=prefs.getString("mistral_model","");final String token;
        try{token=MistralKeyStore.load(this);}catch(Exception failure){say(ui(R.string.l10n_ime_015));return;}
        if(token.isEmpty()){say(ui(R.string.l10n_ime_016));return;}
        if(model.isEmpty()){say(ui(R.string.l10n_ime_017));return;}
        final long generation=inputGeneration;final InputConnection capturedConnection=getCurrentInputConnection();
        final String targetLanguage=translationTargetLanguage();
        new Thread(()->{try{
            String translated=MistralClient.translate(token,model,captured.text,targetLanguage);
            if(translated==null||translated.trim().isEmpty())throw new Exception("empty translation");
            mainHandler.post(()->applyActiveTextTranslation(translated,captured,capturedConnection,generation));
        }catch(Exception failure){mainHandler.post(()->{if(generation==inputGeneration&&!secureField&&getCurrentInputConnection()==capturedConnection)say(ui(R.string.l10n_ime_019));});}}).start();
    }
    private void applyActiveTextTranslation(String translated,ActiveTextSnapshot captured,InputConnection capturedConnection,long generation){
        if(generation!=inputGeneration||secureField||capturedConnection==null||getCurrentInputConnection()!=capturedConnection){say(ui(R.string.l10n_ime_020));return;}
        ActiveTextSnapshot current=captureActiveText();
        if(current==null||!captured.text.equals(current.text)||captured.selectionStart!=current.selectionStart||captured.selectionEnd!=current.selectionEnd){say(ui(R.string.l10n_ime_021));return;}
        boolean batch=false,selectionChanged=false;
        try{
            batch=capturedConnection.beginBatchEdit();
            if(getCurrentInputConnection()!=capturedConnection||generation!=inputGeneration){say(ui(R.string.l10n_ime_020));return;}
            ActiveTextSnapshot verified=captureActiveText();
            if(verified==null||!captured.text.equals(verified.text)||captured.selectionStart!=verified.selectionStart||captured.selectionEnd!=verified.selectionEnd){say(ui(R.string.l10n_ime_021));return;}
            if(!capturedConnection.setSelection(0,captured.text.length())){say(ui(R.string.l10n_ime_022));return;}
            selectionChanged=true;
            if(!capturedConnection.commitText(translated,1)){
                capturedConnection.setSelection(captured.selectionStart,captured.selectionEnd);selectionChanged=false;
                say(ui(R.string.l10n_ime_023));return;
            }
        }catch(RuntimeException failure){if(selectionChanged)try{capturedConnection.setSelection(captured.selectionStart,captured.selectionEnd);}catch(RuntimeException ignored){}say(ui(R.string.l10n_ime_023));return;}
        finally{if(batch)try{capturedConnection.endBatchEdit();}catch(RuntimeException ignored){}}
        trackedSelStart=trackedSelEnd=expectedCursor=-1;inspectEditorContext();
    }
    private void refreshOptionsRow(){
        if(root==null||!optionsExpanded||secureField)return;
        View old=root.findViewWithTag("royalkeys_options_row");if(old==null)return;
        int index=root.indexOfChild(old);root.removeView(old);LinearLayout replacement=createOptionsRow();replacement.setTag("royalkeys_options_row");root.addView(replacement,index);
    }
    private void toggleOptions(){optionsExpanded=!optionsExpanded;if(root==null)return;View old=root.findViewWithTag("royalkeys_options_row");if(optionsExpanded&&!secureField){LinearLayout tools=createOptionsRow();tools.setTag("royalkeys_options_row");root.addView(tools,1);}else if(old!=null)root.removeView(old);View button=root.getChildAt(0) instanceof LinearLayout?((LinearLayout)root.getChildAt(0)).getChildAt(0):null;if(button instanceof Button){((Button)button).setText(optionsExpanded?"×":"☰");((Button)button).setContentDescription(optionsExpanded?ui(R.string.ui_options_hide):ui(R.string.ui_options_show));}notifyUi(optionsExpanded?ui(R.string.ui_options_opened):ui(R.string.ui_options_closed));}
    private static final String TEXT_SHORTCUTS_KEY = "text_shortcuts_json";
    private ArrayList<String[]> loadTextShortcuts(){ArrayList<String[]> out=new ArrayList<>();String raw=prefs.getString(TEXT_SHORTCUTS_KEY,"");if(!raw.isEmpty())try{org.json.JSONArray a=new org.json.JSONArray(raw);for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);if(o==null)continue;String ab=o.optString("abbreviation","");String ex=o.optString("expansion","");if(!ab.isEmpty()&&!ex.isEmpty())out.add(new String[]{ab,ex});}}catch(Exception ignored){}return out;}
    private void saveTextShortcuts(ArrayList<String[]> entries){org.json.JSONArray a=new org.json.JSONArray();for(String[] entry:entries){org.json.JSONObject o=new org.json.JSONObject();try{o.put("abbreviation",entry[0]);o.put("expansion",entry[1]);a.put(o);}catch(org.json.JSONException ignored){}}prefs.edit().putString(TEXT_SHORTCUTS_KEY,a.toString()).apply();}
    private void showTextShortcuts(){if(secureField)return;personalWordManagerVisible=false;personalWordEntryVisible=false;shortcutManagerVisible=true;shortcutEntryVisible=true;shortcutDraftTarget=0;shortcutAbbreviationDraft.setLength(0);shortcutExpansionDraft.setLength(0);shortcutAbbreviationInput=null;shortcutExpansionInput=null;buildKeyboard();say(ui(R.string.l10n_ime_035));}
    private void addShortcutManagerPanel(){
        ScrollView sc=new ScrollView(this);LinearLayout panel=new LinearLayout(this);UiLocalization.applyDirection(panel,UiLocalization.localizedContext(this));panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(8),dp(4),dp(8),dp(4));

        TextView listTitle=new TextView(this);listTitle.setText(ui(R.string.l10n_ime_036));panel.addView(listTitle);ArrayList<String[]> entries=loadTextShortcuts();
        if(entries.isEmpty()){TextView empty=new TextView(this);empty.setText(ui(R.string.l10n_ime_037));panel.addView(empty);}
        for(String[] item:entries){LinearLayout itemRow=new LinearLayout(this);itemRow.setOrientation(LinearLayout.VERTICAL);TextView desc=new TextView(this);desc.setText(item[0]+" → "+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);desc.setContentDescription(ui(R.string.l10n_ime_038)+item[0]+". "+ui(R.string.ui_shortcut_expansion_fragment)+item[1]);itemRow.addView(desc);
            addPanelButton(itemRow,ui(R.string.l10n_ime_040),ui(R.string.l10n_ime_041)+item[0]+ui(R.string.l10n_ime_042),()->{if(secureField)return;InputConnection ic=getCurrentInputConnection();if(ic==null){say(ui(R.string.l10n_ime_043));return;}CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0){say(ui(R.string.l10n_ime_044));return;}shortcutManagerVisible=false;shortcutEntryVisible=false;buildKeyboard();commit(item[1]);say(ui(R.string.l10n_ime_045));});
            addPanelButton(itemRow,ui(R.string.l10n_ime_046),ui(R.string.l10n_ime_047)+item[0],()->{ArrayList<String[]> latest=loadTextShortcuts();for(int i=0;i<latest.size();i++)if(latest.get(i)[0].equals(item[0])){latest.remove(i);break;}saveTextShortcuts(latest);buildKeyboard();say(ui(R.string.l10n_ime_048));});panel.addView(itemRow);}
        addPanelButton(panel,ui(R.string.l10n_ime_031),ui(R.string.l10n_ime_049),()->{shortcutManagerVisible=false;shortcutEntryVisible=false;buildKeyboard();});sc.addView(panel);root.addView(sc,new LinearLayout.LayoutParams(-1,dp(90)));
    }
    private void beginShortcutEntry(){shortcutManagerVisible=false;shortcutEntryVisible=true;shortcutDraftTarget=0;shortcutAbbreviationDraft.setLength(0);shortcutExpansionDraft.setLength(0);buildKeyboard();say(ui(R.string.l10n_ime_050));}
    private void addShortcutEntryPanel(){
        LinearLayout panel=new LinearLayout(this);UiLocalization.applyDirection(panel,UiLocalization.localizedContext(this));panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(8),dp(4),dp(8),dp(4));
        TextView title=new TextView(this);title.setText(ui(R.string.l10n_ime_051));title.setTextSize(18);title.setContentDescription(ui(R.string.l10n_ime_051));title.setFocusable(true);panel.addView(title);
        shortcutAbbreviationInput=new android.widget.EditText(this);shortcutAbbreviationInput.setSingleLine(true);shortcutAbbreviationInput.setShowSoftInputOnFocus(false);shortcutAbbreviationInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);shortcutAbbreviationInput.setHint(ui(R.string.l10n_ime_057));shortcutAbbreviationInput.setContentDescription(ui(R.string.l10n_ime_059));shortcutAbbreviationInput.setText(shortcutAbbreviationDraft.toString());shortcutAbbreviationInput.setFocusable(true);shortcutAbbreviationInput.setFocusableInTouchMode(true);shortcutAbbreviationInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=0;});shortcutAbbreviationInput.setOnClickListener(v->{shortcutDraftTarget=0;shortcutAbbreviationInput.requestFocus();});panel.addView(shortcutAbbreviationInput,new LinearLayout.LayoutParams(-1,-2));
        shortcutExpansionInput=new android.widget.EditText(this);shortcutExpansionInput.setShowSoftInputOnFocus(false);shortcutExpansionInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);shortcutExpansionInput.setHint(ui(R.string.l10n_ime_058));shortcutExpansionInput.setMinLines(1);shortcutExpansionInput.setMaxLines(2);shortcutExpansionInput.setContentDescription(ui(R.string.l10n_ime_060));shortcutExpansionInput.setText(shortcutExpansionDraft.toString());shortcutExpansionInput.setFocusable(true);shortcutExpansionInput.setFocusableInTouchMode(true);shortcutExpansionInput.setOnFocusChangeListener((v,focused)->{if(focused)shortcutDraftTarget=1;});shortcutExpansionInput.setOnClickListener(v->{shortcutDraftTarget=1;shortcutExpansionInput.requestFocus();});panel.addView(shortcutExpansionInput,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout actions=row();addKey(actions,ui(R.string.l10n_ime_052),ui(R.string.l10n_ime_052),ui(R.string.l10n_ime_053),()->saveShortcutDraft(),1f);addKey(actions,ui(R.string.l10n_ime_054),ui(R.string.l10n_ime_054),ui(R.string.l10n_ime_055),()->{shortcutEntryVisible=false;shortcutManagerVisible=false;shortcutAbbreviationDraft.setLength(0);shortcutExpansionDraft.setLength(0);buildKeyboard();say(ui(R.string.l10n_ime_056));},1f);panel.addView(actions);root.addView(panel,Math.min(1,root.getChildCount()));
        (shortcutDraftTarget==0?shortcutAbbreviationInput:shortcutExpansionInput).setSelection((shortcutDraftTarget==0?shortcutAbbreviationInput:shortcutExpansionInput).length());
        (shortcutDraftTarget==0?shortcutAbbreviationInput:shortcutExpansionInput).requestFocus();
    }
    private android.widget.EditText activeShortcutInput(){return shortcutDraftTarget==0?shortcutAbbreviationInput:shortcutExpansionInput;}
    private void syncDraft(StringBuilder target,android.widget.EditText field){target.setLength(0);target.append(field.getText());}
    private void appendShortcutDraft(String text){
        if(text==null||text.isEmpty())return;android.widget.EditText field=activeShortcutInput();if(field==null)return;
        if(shortcutDraftTarget==0&&!text.matches("[\\p{L}\\p{N}_]+")){say(ui(R.string.l10n_ime_061));return;}
        int start=Math.max(0,field.getSelectionStart()),end=Math.max(0,field.getSelectionEnd());int lo=Math.min(start,end),hi=Math.max(start,end);
        if(field.length()-(hi-lo)+text.length()>(shortcutDraftTarget==0?32:500))return;
        field.getText().replace(lo,hi,text);field.setSelection(lo+text.length());syncDraft(shortcutDraftTarget==0?shortcutAbbreviationDraft:shortcutExpansionDraft,field);
    }
    private void deleteShortcutDraft(){
        android.widget.EditText field=activeShortcutInput();if(field==null)return;int start=Math.max(0,field.getSelectionStart()),end=Math.max(0,field.getSelectionEnd());int lo=Math.min(start,end),hi=Math.max(start,end);
        if(lo==hi){if(lo==0)return;lo-=Character.charCount(Character.codePointBefore(field.getText(),lo));}
        field.getText().delete(lo,hi);field.setSelection(lo);syncDraft(shortcutDraftTarget==0?shortcutAbbreviationDraft:shortcutExpansionDraft,field);
    }
    private void saveShortcutDraft(){if(!shortcutEntryVisible||shortcutAbbreviationInput==null||shortcutExpansionInput==null)return;String ab=shortcutAbbreviationInput.getText().toString().trim(),ex=shortcutExpansionInput.getText().toString().trim();if(!ab.matches("[\\p{L}\\p{N}_]{1,32}")||ex.isEmpty()||ex.length()>500){say(ui(R.string.l10n_ime_062));return;}ArrayList<String[]> entries=loadTextShortcuts();for(String[] item:entries)if(item[0].equalsIgnoreCase(ab)){say(ui(R.string.l10n_ime_063));return;}if(entries.size()>=100){say(ui(R.string.l10n_ime_064));return;}entries.add(new String[]{ab,ex});saveTextShortcuts(entries);shortcutEntryVisible=true;shortcutManagerVisible=true;shortcutDraftTarget=0;shortcutAbbreviationDraft.setLength(0);shortcutExpansionDraft.setLength(0);shortcutAbbreviationInput=null;shortcutExpansionInput=null;buildKeyboard();say(ui(R.string.l10n_ime_065));}


    private void showPersonalWords(){
        if(secureField)return;shortcutManagerVisible=false;shortcutEntryVisible=false;personalWordManagerVisible=true;personalWordEntryVisible=true;personalWordDraft.setLength(0);personalWordInput=null;buildKeyboard();say(ui(R.string.l10n_ime_066));
    }
    private void showAddPersonalWordDialog(){showPersonalWords();}
    private void addPersonalWordManagerPanel(){
        LinearLayout panel=new LinearLayout(this);UiLocalization.applyDirection(panel,UiLocalization.localizedContext(this));panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(8),dp(4),dp(8),dp(4));
        TextView title=new TextView(this);title.setText(ui(R.string.l10n_ime_067));title.setTextSize(18);title.setFocusable(true);title.setContentDescription(ui(R.string.l10n_ime_067));panel.addView(title);
        personalWordInput=new android.widget.EditText(this);personalWordInput.setSingleLine(true);personalWordInput.setShowSoftInputOnFocus(false);personalWordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);personalWordInput.setHint(ui(R.string.l10n_ime_068));personalWordInput.setContentDescription(ui(R.string.l10n_ime_069));personalWordInput.setFocusable(true);personalWordInput.setFocusableInTouchMode(true);personalWordInput.setText(personalWordDraft.toString());personalWordInput.setOnClickListener(v->{personalWordEntryVisible=true;personalWordInput.requestFocus();});panel.addView(personalWordInput,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout actions=row();addKey(actions,ui(R.string.l10n_ime_052),ui(R.string.l10n_ime_052),ui(R.string.l10n_ime_070),()->savePersonalWordDraft(),1f);addKey(actions,ui(R.string.l10n_ime_071),ui(R.string.l10n_ime_071),ui(R.string.l10n_ime_072),()->{personalWordManagerVisible=false;personalWordEntryVisible=false;personalWordDraft.setLength(0);personalWordInput=null;buildKeyboard();},1f);panel.addView(actions);
        ScrollView wordsScroll=new ScrollView(this);LinearLayout wordsList=new LinearLayout(this);wordsList.setOrientation(LinearLayout.VERTICAL);
        TextView wordsTitle=new TextView(this);wordsTitle.setText(ui(R.string.l10n_ime_073));wordsList.addView(wordsTitle);ArrayList<String> words=PersonalWordStore.load(prefs);
        if(words.isEmpty()){TextView empty=new TextView(this);empty.setText(ui(R.string.l10n_ime_074));wordsList.addView(empty);}else for(String word:words){LinearLayout item=row();TextView label=new TextView(this);label.setText(word);label.setContentDescription(ui(R.string.l10n_ime_075)+word);item.addView(label,new LinearLayout.LayoutParams(0,-2,1f));addKey(item,"×",ui(R.string.l10n_ime_076),ui(R.string.l10n_ime_077)+word,()->confirmRemovePersonalWord(word),0.6f);wordsList.addView(item);}
        wordsScroll.addView(wordsList);panel.addView(wordsScroll,new LinearLayout.LayoutParams(-1,dp(65)));
        root.addView(panel,Math.min(1,root.getChildCount()));personalWordInput.requestFocus();personalWordInput.setSelection(personalWordInput.length());
    }
    private void addPersonalWordEntryPanel(){addPersonalWordManagerPanel();}
    private void insertPersonalWordText(String text){if(personalWordInput==null)return;int start=Math.max(0,personalWordInput.getSelectionStart()),end=Math.max(0,personalWordInput.getSelectionEnd());int lo=Math.min(start,end),hi=Math.max(start,end);personalWordInput.getText().replace(lo,hi,text);personalWordInput.setSelection(lo+text.length());syncDraft(personalWordDraft,personalWordInput);}
    private void deletePersonalWordText(){if(personalWordInput==null)return;int start=Math.max(0,personalWordInput.getSelectionStart()),end=Math.max(0,personalWordInput.getSelectionEnd());int lo=Math.min(start,end),hi=Math.max(start,end);if(lo==hi){if(lo==0)return;lo-=Character.charCount(Character.codePointBefore(personalWordInput.getText(),lo));}personalWordInput.getText().delete(lo,hi);personalWordInput.setSelection(lo);syncDraft(personalWordDraft,personalWordInput);}
    private void refreshPersonalWordDraft(){if(personalWordDraftView!=null){personalWordDraftView.setText(personalWordDraft.toString());personalWordDraftView.setContentDescription(personalWordDraft.toString());}if(personalWordInput!=null){personalWordInput.setText(personalWordDraft.toString());personalWordInput.setSelection(personalWordInput.length());personalWordInput.requestFocus();}}
    private void savePersonalWordDraft(){
        if(!personalWordManagerVisible)return;
        String value=personalWordInput==null?"":personalWordInput.getText().toString().trim();if(value.isEmpty()){say(ui(R.string.l10n_ime_078));return;}
        for(int i=0;i<value.length();){int cp=value.codePointAt(i);if(Character.isWhitespace(cp)||Character.isSpaceChar(cp)){say(ui(R.string.l10n_ime_079));return;}i+=Character.charCount(cp);}
        if(!PersonalWordStore.add(prefs,value)){say(ui(R.string.l10n_ime_080));return;}
        personalWordDraft.setLength(0);personalWordEntryVisible=true;personalWordInput=null;buildKeyboard();say(ui(R.string.l10n_ime_081));
    }
    private void confirmRemovePersonalWord(String word){
        if(secureField)return;
        new android.app.AlertDialog.Builder(this).setTitle(ui(R.string.l10n_ime_082)).setMessage(ui(R.string.l10n_ime_083)+word+"?").setPositiveButton(ui(R.string.l10n_ime_076),(dialog,which)->{if(PersonalWordStore.remove(prefs,word)){say(ui(R.string.l10n_ime_084));showPersonalWords();}}).setNegativeButton(ui(R.string.l10n_ime_054),(dialog,which)->dialog.dismiss()).show();
    }

    private void announceMode(String message){TransientNoticeQueue.post(this,message);}
    private void notifyUi(String message){TransientNoticeQueue.post(this,message);}
    private String spokenKey(String k){
        if(k.length()==1&&Character.isLetter(k.charAt(0)))return k;
        switch(k){case "⌫":return "Apagar";case "⇧":return "Maiúsculas";case "Espaço":return "Espaço";case "↵":return "Enter";
            case ",":return "Vírgula";case ".":return "Ponto final";case "?":return "Ponto de interrogação";case "!":return "Ponto de exclamação";
            case ":":return "Dois-pontos";case ";":return "Ponto e vírgula";case "'":return "Apóstrofo";case "\"":return "Aspas";
            case "-":return "Hífen";case "_":return "Sublinhado";case "/":return "Barra";case "\\":return "Barra invertida";
            case "@":return "Arroba";case "#":return "Cardinal";case "$":return "Cifrão";case "%":return "Percentagem";case "&":return "E comercial";
            case "(":return "Parêntese esquerdo";case ")":return "Parêntese direito";case "+":return "Mais";case "=":return "Igual";case "*":return "Asterisco";
            case "[":return "Parêntese recto esquerdo";case "]":return "Parêntese recto direito";case "{":return "Chaveta esquerda";case "}":return "Chaveta direita";
            case "~":return "Til";case "^":return "Circunflexo";case "|":return "Barra vertical";case "`":return "Acento grave";case "€":return "Euro";case "£":return "Libra";case "¥":return "Iene";case "₹":return "Rupia";case "±":return "Mais ou menos";case "×":return "Multiplicação";case "÷":return "Divisão";case "§":return "Parágrafo";case "©":return "Copyright";case "®":return "Marca registada";
            default:return k;}
    }
    private void buildEmojiPanel(){
        LinearLayout cats=row(); String[] labels={"Recentes","Rostos","Pessoas","Animais e natureza","Comida","Viagens","Actividades","Símbolos e bandeiras"};
        for(int i=0;i<labels.length;i++){final int c=i;addKey(cats,labels[i],labels[i]+" emoji", "Mostrar emojis: "+labels[i],()->{emojiCategory=c;refreshEmojiGrid();notifyUi(ui(R.string.ui_status_emoji_category,labels[c]));},1f);} root.addView(cats);
        ScrollView sc=new ScrollView(this); emojiList=new LinearLayout(this);emojiList.setOrientation(LinearLayout.VERTICAL);refreshEmojiGrid();sc.addView(emojiList);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout bottom=row();addKey(bottom,"ABC","Letras","Voltar às letras",()->{emojiMode=false;buildKeyboard();notifyUi(ui(R.string.ui_status_emoji_panel_closed));},1f);addKey(bottom,"⌫","Apagar","Apagar carácter anterior",()->deleteOne(),1f);root.addView(bottom);
    }
    private void refreshEmojiGrid(){if(emojiList==null)return;emojiList.removeAllViews();if(emojiCategory==0){String recent=prefs.getString("recent_emoji","");String[] arr=recent.isEmpty()?new String[0]:recent.split("\\|");addEmojiGrid(emojiList,arr);}else addEmojiGrid(emojiList,EMOJIS[emojiCategory-1]);}
    private void addEmojiGrid(LinearLayout parent,String[] emojis){for(int start=0;start<emojis.length;start+=7){LinearLayout line=row();for(int j=start;j<Math.min(start+7,emojis.length);j++){String e=emojis[j];addKey(line,e,"Emoji "+e,"Inserir emoji "+e,()->{commit(e);rememberEmoji(e);},1f);}parent.addView(line);}}
    private void rememberEmoji(String e){String old=prefs.getString("recent_emoji","");ArrayList<String>a=new ArrayList<>();for(String x:old.split("\\|"))if(!x.equals(e)&&!x.isEmpty())a.add(x);a.add(0,e);while(a.size()>30)a.remove(a.size()-1);prefs.edit().putString("recent_emoji",android.text.TextUtils.join("|",a)).apply();}
    private LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER); return l; }
    private static String accentVariants(String key) {
        if (key == null || key.length() != 1) return "";
        boolean upper = Character.isUpperCase(key.charAt(0));
        char base = Character.toLowerCase(key.charAt(0));
        String variants;
        switch (base) {
            case 'a': variants = "á à â ã ä ª"; break;
            case 'e': variants = "é ê è ë"; break;
            case 'i': variants = "í ì î ï"; break;
            case 'o': variants = "ó ô ò õ ö º"; break;
            case 'u': variants = "ú ü ù û"; break;
            case 'c': variants = "ç"; break;
            case 'n': variants = "ñ"; break;
            default: return "";
        }
        if (!upper) return variants;
        StringBuilder result = new StringBuilder();
        for (String variant : variants.split(" ")) {
            if (result.length() > 0) result.append(' ');
            result.append(Character.isLetter(variant.charAt(0))
                    ? variant.toUpperCase(Locale.ROOT) : variant);
        }
        return result.toString();
    }

    private void addKey(LinearLayout parent,String text,String description,String actionName,Runnable action,float weight){
        Button b=new Button(this); b.setText(text); b.setTextSize(prefs.getInt("key_text_size",16)); b.setAllCaps(false); b.setTextColor(prefs.getBoolean("dark_theme",true)||prefs.getBoolean("high_contrast",false)?0xFFFFFFFF:0xFF17212B); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(prefs.getBoolean("high_contrast",false)?0xFF000000:(prefs.getBoolean("dark_theme",true)?0xFF263442:0xFFFFFFFF))); int h=prefs.getInt("key_height",44); b.setMinHeight(dp(Math.max(44,h))); b.setMinimumHeight(dp(Math.max(44,h))); String accessibleLabel=text.equals("⌫")?"Apagar":(text.equals("↵")?"Enter":description);b.setContentDescription(accessibleLabel); b.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES); if(text.length()==1&&Character.isLetter(text.charAt(0)))b.setTag("letter:"+text.toLowerCase(Locale.ROOT)); b.setFocusable(true);
        final String accents = b.getTag() instanceof String && ((String)b.getTag()).startsWith("letter:")
                ? accentVariants(text) : "";
        final boolean isBackspace = "⌫".equals(text) && actionName.startsWith("Apagar");
        final boolean[] accentLongPressConsumed = {false};
        if ((!accents.isEmpty() && description.equals(text)) || isBackspace) {
            b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    if (Build.VERSION.SDK_INT >= 21 && !accents.isEmpty() && description.equals(text))
                        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACCESSIBILITY_SHOW_ACCENTS, "Escolher acento"));
                    if (Build.VERSION.SDK_INT >= 21 && isBackspace && !secureField)
                        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACCESSIBILITY_DELETE_PREVIOUS_WORD, "Apagar palavra anterior"));
                }
                @Override public boolean performAccessibilityAction(View host, int actionId, Bundle args) {
                    if (actionId == ACCESSIBILITY_SHOW_ACCENTS && !accents.isEmpty()) { accentLongPressConsumed[0]=true; showAccentPopup(b, accents, true); return true; }
                    if (actionId == ACCESSIBILITY_DELETE_PREVIOUS_WORD && isBackspace && !secureField) { deletePreviousWord(); return true; }
                    return super.performAccessibilityAction(host, actionId, args);
                }
            });
        }
        // Standard Button activation remains intact for accessibility and ordinary click paths.
        b.setOnClickListener(v->{ if(accentLongPressConsumed[0]){accentLongPressConsumed[0]=false;return;} playKeyFeedback(v); action.run(); });
        if(!accents.isEmpty() && description.equals(text)) {
            b.setLongClickable(true);
            b.setOnLongClickListener(v->{accentLongPressConsumed[0]=true;showAccentPopup(b,accents,false);return true;});
            // Explicit physical gesture path for eligible base letters only. A held key opens
            // choices and never falls through to the base-letter click on release.
            final boolean[] moved={false}, popupShown={false};
            final float[] down={0f,0f};
            final Runnable[] longPress={null};
            longPress[0]=()->{
                activeTouchCallbacks.remove(longPress[0]);
                if(!moved[0] && b.isPressed() && isInputViewShown()) {
                    popupShown[0]=true;
                    accentLongPressConsumed[0]=true;
                    showAccentPopup(b,accents,false);
                }
            };
            b.setOnTouchListener((v,event)->{
                if(isTouchExplorationEnabled()) return false;
                int what=event.getActionMasked();
                if(what==MotionEvent.ACTION_DOWN){
                    accentLongPressConsumed[0]=false;
                    mainHandler.removeCallbacks(longPress[0]);
                    activeTouchCallbacks.remove(longPress[0]);
                    dismissAccentPopup();
                    moved[0]=false; popupShown[0]=false;
                    down[0]=event.getX(); down[1]=event.getY(); v.setPressed(true);
                    activeTouchCallbacks.add(longPress[0]);
                    mainHandler.postDelayed(longPress[0],ACCENT_LONG_PRESS_MS);
                    return true;
                }
                if(what==MotionEvent.ACTION_MOVE){
                    float slop=android.view.ViewConfiguration.get(RoyalKeysImeService.this).getScaledTouchSlop();
                    if(!moved[0] && (Math.abs(event.getX()-down[0])>slop || Math.abs(event.getY()-down[1])>slop)){
                        moved[0]=true; v.setPressed(false);
                        mainHandler.removeCallbacks(longPress[0]); activeTouchCallbacks.remove(longPress[0]);
                        if(popupShown[0]){ dismissAccentPopup(); popupShown[0]=false; }
                    }
                    return true;
                }
                if(what==MotionEvent.ACTION_UP){
                    mainHandler.removeCallbacks(longPress[0]); activeTouchCallbacks.remove(longPress[0]);
                    boolean activateBase=!moved[0] && !popupShown[0];
                    v.setPressed(false);
                    if(activateBase) v.performClick();
                    return true;
                }
                if(what==MotionEvent.ACTION_CANCEL){
                    mainHandler.removeCallbacks(longPress[0]); activeTouchCallbacks.remove(longPress[0]);
                    v.setPressed(false);
                    /* Keep the accent choices open if Android cancels the held-key gesture after showing them. */
                    return true;
                }
                return true;
            });
        }
        if(isBackspace) {
            final boolean[] moved={false};
            final float[] down={0f,0f};
            final Runnable[] repeat={null};
            if(!secureField) {
                repeat[0]=new Runnable(){
                    @Override public void run(){
                        if(!moved[0] && b.isPressed() && isInputViewShown()){
                            deleteComposerBackspace();mainHandler.postDelayed(this,BACKSPACE_REPEAT_INTERVAL_MS);
                        }
                    }
                };
                activeTouchCallbacks.add(repeat[0]);
            }
            b.setOnTouchListener((v,event)->{
                if(isTouchExplorationEnabled()) return false;
                int what=event.getActionMasked();
                if(what==MotionEvent.ACTION_DOWN){
                    moved[0]=false;down[0]=event.getX();down[1]=event.getY();v.setPressed(true);
                    playKeyFeedback(v);deleteComposerBackspace();
                    if(repeat[0]!=null)mainHandler.postDelayed(repeat[0],BACKSPACE_REPEAT_START_MS);
                    return true;
                }
                if(what==MotionEvent.ACTION_MOVE){
                    float slop=android.view.ViewConfiguration.get(RoyalKeysImeService.this).getScaledTouchSlop();
                    if(Math.abs(event.getX()-down[0])>slop||Math.abs(event.getY()-down[1])>slop){
                        moved[0]=true;v.setPressed(false);if(repeat[0]!=null)mainHandler.removeCallbacks(repeat[0]);
                    }
                    return true;
                }
                if(what==MotionEvent.ACTION_UP||what==MotionEvent.ACTION_CANCEL){
                    if(repeat[0]!=null)mainHandler.removeCallbacks(repeat[0]);v.setPressed(false);return true;
                }
                return true;
            });
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(Math.max(44,h)),weight); lp.setMargins(2,2,2,2); parent.addView(b,lp);
    }

    private String accentAccessibleName(String value) {
        switch (value) {
            case "á": case "Á": return value + ", a com acento agudo";
            case "à": case "À": return value + ", a com acento grave";
            case "â": case "Â": return value + ", a com acento circunflexo";
            case "ã": case "Ã": return value + ", a com til";
            case "ä": case "Ä": return value + ", a com trema";
            case "é": case "É": return value + ", e com acento agudo";
            case "è": case "È": return value + ", e com acento grave";
            case "ê": case "Ê": return value + ", e com acento circunflexo";
            case "ë": case "Ë": return value + ", e com trema";
            case "í": case "Í": return value + ", i com acento agudo";
            case "ì": case "Ì": return value + ", i com acento grave";
            case "î": case "Î": return value + ", i com acento circunflexo";
            case "ï": case "Ï": return value + ", i com trema";
            case "ó": case "Ó": return value + ", o com acento agudo";
            case "ò": case "Ò": return value + ", o com acento grave";
            case "ô": case "Ô": return value + ", o com acento circunflexo";
            case "õ": case "Õ": return value + ", o com til";
            case "ö": case "Ö": return value + ", o com trema";
            case "ú": case "Ú": return value + ", u com acento agudo";
            case "ù": case "Ù": return value + ", u com acento grave";
            case "û": case "Û": return value + ", u com acento circunflexo";
            case "ü": case "Ü": return value + ", u com trema";
            case "ç": case "Ç": return value + ", c cedilhado";
            case "ñ": case "Ñ": return value + ", n com til";
            case "ª": return "ordinal feminino";
            case "º": return "ordinal masculino";
            default: return value;
        }
    }

    private void commitAccentVariant(String value){
        if(shortcutEntryVisible){appendShortcutDraft(value);return;}
        if(personalWordManagerVisible||personalWordEntryVisible){if(value.codePoints().allMatch(Character::isLetter)){insertPersonalWordText(value);}else say(ui(R.string.ui_personal_letters_only));return;}
        commit(value);
    }
    private void showAccentPopup(View anchor, String variants, boolean focusFirstForAccessibility) {
        dismissAccentPopup();
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        choices.setGravity(Gravity.CENTER);
        choices.setPadding(dp(4), dp(4), dp(4), dp(4));
        choices.setBackgroundColor(prefs.getBoolean("high_contrast",false)?0xFF000000:
                (prefs.getBoolean("dark_theme",true)?0xFF18212B:0xFFF3F6FA));
        View firstChoice = null;
        for (String value : variants.split(" ")) {
            addKey(choices, value, accentAccessibleName(value), "Escolher " + value, () -> {
                dismissAccentPopup();
                playKeyFeedback(anchor);
                commitAccentVariant(value);
                String mode = prefs.getString("case_mode", "auto");
                if (shifted && mode.equals("shift")) { shifted=false; refreshLetterLabels(); }
            }, 1f);
            View choice = choices.getChildAt(choices.getChildCount()-1);
            if (firstChoice == null) firstChoice = choice;
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) choice.getLayoutParams();
            lp.width = dp(48); lp.weight = 0; choice.setLayoutParams(lp);
        }
        addKey(choices, "×", "Fechar opções de acentuação", "Fechar opções de acentuação", this::dismissAccentPopup, 1f);
        View close = choices.getChildAt(choices.getChildCount()-1);
        LinearLayout.LayoutParams closeLp = (LinearLayout.LayoutParams) close.getLayoutParams();
        closeLp.width = dp(48); closeLp.weight = 0; close.setLayoutParams(closeLp);
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(this);
        scroll.setFillViewport(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setContentDescription("Opções de acentuação; deslize horizontalmente para explorar");
        scroll.addView(choices, new android.widget.HorizontalScrollView.LayoutParams(-2, -2));
        int desiredWidth = dp(56 * (variants.split(" ").length + 1));
        int availableWidth = getResources().getDisplayMetrics().widthPixels - dp(16);
        int popupWidth = Math.min(desiredWidth, Math.max(dp(192), availableWidth));
        PopupWindow popup = new PopupWindow(scroll, popupWidth, -2, false);
        popup.setOutsideTouchable(true);
        popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
        popup.setOnDismissListener(() -> { if (accentPopup == popup) accentPopup = null; });
        accentPopup = popup;
        int x = Math.max(0, (anchor.getWidth() - popupWidth) / 2);
        popup.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING);
        popup.showAsDropDown(anchor, x, -anchor.getHeight() - dp(60), Gravity.TOP | Gravity.START);
        if (focusFirstForAccessibility && firstChoice != null) {
            View first = firstChoice;
            first.post(() -> {
                if (accentPopup == popup && popup.isShowing()) {
                    first.requestFocus();
                }
            });
        }
    }

    private void dismissAccentPopup() {
        PopupWindow popup = accentPopup;
        accentPopup = null;
        if (popup != null && popup.isShowing()) popup.dismiss();
    }
    /** One feedback event per activated key. The persisted intensity controls direct vibrator amplitude. */
    private void playKeyFeedback(View keyView){
        if(prefs.getBoolean("key_vibration",false)) playKeyVibration();
        if(prefs.getBoolean("key_sound",false)) playKeyTone();
    }
    private void playKeyVibration(){
        try {
            // Honor the Android-wide touch-haptics switch as well as RoyalKeys' own preference.
            if(!systemHapticsEnabled)return;
            Vibrator vibrator=keyVibrator;
            if(vibrator==null||!vibrator.hasVibrator())return;
            if(Build.VERSION.SDK_INT>=26){
                int level=Math.max(0,Math.min(2,prefs.getInt("key_vibration_intensity",0)));
                if(vibrator.hasAmplitudeControl()){
                    int[] amplitudes={64,144,255};
                    vibrator.vibrate(VibrationEffect.createOneShot(45,amplitudes[level]));
                }else{
                    // Devices without amplitude control still receive three distinct short durations.
                    long[] durations={22L,38L,58L};
                    vibrator.vibrate(VibrationEffect.createOneShot(durations[level],VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } else {
                // API 23–25 lack amplitude control; use three distinct short durations.
                int level=Math.max(0,Math.min(2,prefs.getInt("key_vibration_intensity",0)));
                long[] durations={22L,38L,58L};
                vibrator.vibrate(durations[level]);
            }
        } catch(Exception ignored) { /* No vibrator, restricted device, or vendor failure. */ }
    }
    private void playKeyTone(){try{if(keyTone==null)keyTone=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,80);keyTone.startTone(ToneGenerator.TONE_PROP_ACK,180);}catch(Exception ignored){}}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private void onKey(String key){ if("⇧".equals(key)){String mode=prefs.getString("case_mode","auto");String next=mode.equals("auto")?"lower":mode.equals("lower")?"upper":"auto";prefs.edit().putString("case_mode",next).apply();shifted=next.equals("upper");refreshLetterLabels();announceMode(next.equals("auto")?ui(R.string.ui_status_case_auto):next.equals("lower")?ui(R.string.ui_status_case_lower):ui(R.string.ui_status_case_upper));return;} if("⌫".equals(key)){deleteComposerBackspace();return;} String mode=prefs.getString("case_mode","auto");boolean autoUpper=mode.equals("auto")&&shouldAutoCapitalize();boolean upper=mode.equals("upper")||autoUpper||(shifted&&(mode.equals("auto")||mode.equals("shift")));boolean wasShifted=shifted;String emitted=upper?key.toUpperCase(Locale.ROOT):key.toLowerCase(Locale.ROOT);if(shortcutEntryVisible){appendShortcutDraft(emitted);}else if(personalWordManagerVisible||personalWordEntryVisible){if(emitted.codePoints().allMatch(Character::isLetter)){insertPersonalWordText(emitted);}else if(personalWordManagerVisible)say(ui(R.string.ui_personal_letters_only));else say(ui(R.string.ui_personal_letters_only));}else if(!symbols&&!digitsOnly&&!phoneField&&emitted.codePointCount(0,emitted.length())==1&&Character.isLetter(emitted.codePointAt(0)))commitTypedLetter(emitted);else{clearLearningToken();commit(emitted);} if(wasShifted&&mode.equals("shift")){shifted=false;refreshLetterLabels();} }
    private boolean shouldAutoCapitalize(){return cursorAtEnd&&autoSentenceStart;}
    private void inspectEditorContext(){InputConnection ic=getCurrentInputConnection();if(ic==null){cursorAtEnd=false;autoSentenceStart=false;return;}try{CharSequence sel=ic.getSelectedText(0);if(sel!=null&&sel.length()>0){cursorAtEnd=false;autoSentenceStart=false;return;}CharSequence after=ic.getTextAfterCursor(1,0);cursorAtEnd=after!=null&&after.length()==0;CharSequence before=ic.getTextBeforeCursor(100,0);String t=before==null?"":before.toString();if(!cursorAtEnd){autoSentenceStart=false;return;}if(t.isEmpty()){autoSentenceStart=true;return;}int i=t.length()-1;while(i>=0&&Character.isWhitespace(t.charAt(i)))i--;char c=i<0?'\0':t.charAt(i);autoSentenceStart=c=='.'||c=='?'||c=='!'||c=='\n'||c=='\r';}catch(Exception ignored){cursorAtEnd=false;autoSentenceStart=false;}}
    private void updateAutoStateAfterCommit(String text){if(text==null||text.isEmpty())return;int i=text.length()-1;while(i>=0&&Character.isWhitespace(text.charAt(i)))i--;if(i<0){if(!autoSentenceStart)autoSentenceStart=false;return;}char c=text.charAt(i);autoSentenceStart=(c=='.'||c=='?'||c=='!'||c=='\n'||c=='\r');}
    private boolean isTouchExplorationEnabled(){try{AccessibilityManager am=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);return am!=null&&am.isEnabled()&&am.isTouchExplorationEnabled();}catch(Exception ignored){return false;}}
    private void deleteOne(){if(personalWordEntryVisible){if(personalWordDraft.length()>0){int cp=Character.codePointBefore(personalWordDraft,personalWordDraft.length());personalWordDraft.delete(personalWordDraft.length()-Character.charCount(cp),personalWordDraft.length());refreshPersonalWordDraft();}return;}clearLearningToken();InputConnection ic=getCurrentInputConnection();if(ic!=null){CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)ic.commitText("",1);else if(android.os.Build.VERSION.SDK_INT>=24){try{ic.deleteSurroundingTextInCodePoints(1,0);}catch(Exception e){ic.deleteSurroundingText(1,0);}}else ic.deleteSurroundingText(1,0);}}
    private void deleteComposerBackspace(){if(shortcutEntryVisible){deleteShortcutDraft();return;}if(personalWordEntryVisible){deletePersonalWordText();return;}deleteOne();}
    /** Deletes one preceding Unicode letter/digit run, plus whitespace immediately before the caret. */
    private void deletePreviousWord(){
        clearLearningToken();
        if(secureField)return;
        EditorInfo editor=getCurrentInputEditorInfo();
        if(editor==null||isSecure(editor))return;
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return;
        try{
            CharSequence selected=ic.getSelectedText(0);
            if(selected!=null&&selected.length()>0)return;
            CharSequence before=ic.getTextBeforeCursor(10000,0);
            if(before==null||before.length()==0)return;
            String text=before.toString();
            int end=text.length(), index=end;
            while(index>0){int cp=text.codePointBefore(index);if(!Character.isWhitespace(cp))break;index-=Character.charCount(cp);}
            if(index==0)return;
            int previous=text.codePointBefore(index);
            if(!Character.isLetterOrDigit(previous))return;
            while(index>0){int cp=text.codePointBefore(index);if(!Character.isLetterOrDigit(cp))break;index-=Character.charCount(cp);}
            int count=end-index;
            if(count>0)ic.deleteSurroundingText(count,0);
        }catch(Exception ignored){/* Unsupported or stale editor context: safely do nothing. */}
    }
    private void commit(String text){
        if(shortcutEntryVisible){appendShortcutDraft(text);return;}
        if(personalWordManagerVisible||personalWordEntryVisible){if(text.codePoints().allMatch(Character::isLetter)){insertPersonalWordText(text);}else say(ui(R.string.ui_personal_letters_only_full));return;}
        clearLearningToken();commitRaw(text);
    }
    private void commitRaw(String text){InputConnection ic=getCurrentInputConnection();if(ic!=null){int base=trackedSelStart<0?-1:Math.min(trackedSelStart,trackedSelEnd);boolean wasSentenceStart=autoSentenceStart;ic.commitText(text,1);updateAutoStateAfterCommit(text);cursorAtEnd=cursorAtEnd&&base>=0;expectedCursor=base<0?-1:base+text.length();trackedSelStart=trackedSelEnd=expectedCursor;if(wasSentenceStart!=autoSentenceStart)refreshLetterLabels();if(endsWordBoundary(text))scheduleSpellCheck();}}
    private void clearLearningToken(){learningToken.setLength(0);learningExpectedCursor=-1;}
    private boolean learningContextValid(InputConnection ic){
        if(!prefs.getBoolean("offline_learning_enabled",false)||!learningAllowedField||secureField||symbols||emojiMode||digitsOnly||phoneField||ic==null)return false;
        try{CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return false;CharSequence after=ic.getTextAfterCursor(1,0);return after!=null&&after.length()==0&&cursorAtEnd;}catch(Exception ignored){return false;}
    }
    private void commitTypedLetter(String letter){
        InputConnection ic=getCurrentInputConnection();
        if(!learningContextValid(ic)){clearLearningToken();commitRaw(letter);return;}
        int caret=trackedSelStart==trackedSelEnd?trackedSelStart:-1;
        if(caret<0||(learningExpectedCursor>=0&&caret!=learningExpectedCursor))clearLearningToken();
        commitRaw(letter);
        if(learningContextValid(ic)&&trackedSelStart>=0){learningToken.append(letter);learningExpectedCursor=trackedSelStart;scheduleSpellCheck();}
        else clearLearningToken();
    }
    private void recordLearningBoundary(){
        InputConnection ic=getCurrentInputConnection();
        if(learningContextValid(ic)&&learningToken.length()>0&&learningExpectedCursor==trackedSelStart){
            String candidate=learningToken.toString();
            if(OfflineWordLearner.isLearnableWord(candidate))OfflineWordLearner.learn(prefs,candidate);
        }
        clearLearningToken();
    }
    private void commitComposerBoundary(String boundary){if(shortcutEntryVisible){appendShortcutDraft(boundary);return;}if(personalWordManagerVisible||personalWordEntryVisible){say(ui(R.string.ui_personal_letters_only_full));return;}commitLearningBoundary(boundary);}
    private void commitLearningBoundary(String boundary){recordLearningBoundary();commitRaw(boundary);}
    /** Delay the space only while Android spell check has a guarded, pending correction request. */
    private void commitComposerSpace(){if(shortcutEntryVisible){if(shortcutDraftTarget==1)appendShortcutDraft(" ");else say(ui(R.string.ui_shortcut_no_space));return;}if(personalWordManagerVisible||personalWordEntryVisible){say(ui(R.string.ui_personal_no_space));return;}commitSpaceBoundary();}
    private void commitSpaceBoundary(){
        if(personalWordEntryVisible){say(ui(R.string.ui_personal_no_space_short));return;}
        recordLearningBoundary();
        if(!requestAutoCorrectionForLastWord())commitRaw(" ");
    }
    private boolean requestAutoCorrectionForLastWord(){
        if(!prefs.getBoolean("auto_correct_enabled",true)||!prefs.getBoolean("spellcheck_enabled",true)||!suggestionsAllowedInCurrentField()||secureField)return false;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return false;
        try{
            EditorInfo editor=getCurrentInputEditorInfo();
            if(editor==null||(editor.inputType&android.text.InputType.TYPE_MASK_CLASS)!=android.text.InputType.TYPE_CLASS_TEXT)return false;
            int variation=editor.inputType&android.text.InputType.TYPE_MASK_VARIATION;
            if(variation==android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||variation==android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||variation==android.text.InputType.TYPE_TEXT_VARIATION_URI||variation==android.text.InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT)return false;
            CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return false;
            CharSequence after=ic.getTextAfterCursor(1,0);if(after==null||after.length()>0)return false;
            android.view.inputmethod.ExtractedText extracted=ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(extracted==null||extracted.text==null||extracted.startOffset<0||extracted.selectionStart<0||extracted.selectionStart!=extracted.selectionEnd||extracted.selectionEnd>extracted.text.length())return false;
            int end=extracted.selectionEnd;
            if(end<1)return false;
            int start=end;while(start>0){int cp=Character.codePointBefore(extracted.text,start);if(!Character.isLetter(cp))break;start-=Character.charCount(cp);}
            // A correction candidate must be one complete alphabetic token, not part of
            // a number, URL, email, contraction, hyphenated form, or punctuation run.
            if(start>0){int previous=Character.codePointBefore(extracted.text,start);if(!Character.isWhitespace(previous))return false;}
            String word=extracted.text.subSequence(start,end).toString();
            if(word.length()<3||word.length()>40||!isConservativeAutoWord(word)||isPersonalWord(word))return false;
            final int sequence=++spellSequence;
            pendingAutoCorrection=new PendingAutoCorrection(sequence,inputGeneration,ic,word,extracted.text.toString(),extracted.startOffset,extracted.selectionStart,extracted.selectionEnd);
            final PendingAutoCorrection queued=pendingAutoCorrection;
            suggestionHandler.postDelayed(()->{
                if(pendingAutoCorrection==queued){pendingAutoCorrection=null;commitSpaceIfSnapshotStillCurrent(queued);}
            },1200);
            if(ensureSpellSession()){spellSession.getSuggestions(new TextInfo(word,0,sequence),3);return true;}
            pendingAutoCorrection=null;return false;
        }catch(Exception ignored){pendingAutoCorrection=null;return false;}
    }
    private boolean isConservativeAutoWord(String word){
        boolean upper=word.equals(word.toUpperCase(Locale.ROOT));
        boolean title=Character.isUpperCase(word.codePointAt(0));
        for(int i=0;i<word.length();){int cp=word.codePointAt(i);if(!Character.isLetter(cp))return false;if(title&&!upper&&i>0&&Character.isUpperCase(cp))return false;i+=Character.charCount(cp);}
        return true;
    }
    private boolean isPersonalWord(String word){for(String known:PersonalWordStore.load(prefs))if(known.equalsIgnoreCase(word))return true;return false;}
    private boolean ensureSpellSession(){
        if(spellSession!=null)return true;
        TextServicesManager tsm=(TextServicesManager)getSystemService(TEXT_SERVICES_MANAGER_SERVICE);if(tsm==null)return false;
        try{spellSession=tsm.newSpellCheckerSession(null,Locale.forLanguageTag(writingLocale),new SpellCheckerSession.SpellCheckerSessionListener(){
            public void onGetSuggestions(SuggestionsInfo[] results){mainHandler.post(()->{
                PendingAutoCorrection pending=pendingAutoCorrection;
                if(pending!=null&&results!=null&&results.length>0&&results[0]!=null&&pending.sequence==results[0].getSequence()){
                    pendingAutoCorrection=null;applyAutoCorrectionIfUnchanged(pending,results);return;
                }
                if(results==null||results.length==0||results[0]==null)return;
                int resultSequence=results[0].getSequence();
                if(!suggestionsAllowedInCurrentField()||suggestionRow==null||!prefs.getBoolean("spellcheck_enabled",true)||resultSequence!=spellSequence)return;
                String requestedWord=activeWord;
                if(!isActiveWordStillAtCursor(requestedWord)){showSuggestions(new String[0],"");return;}
                ArrayList<String> out=new ArrayList<>();
                for(SuggestionsInfo info:results){if(info==null)continue;int n=info.getSuggestionsCount();for(int i=0;i<n&&out.size()<3;i++){
                    String x=info.getSuggestionAt(i);if(x!=null&&!x.equalsIgnoreCase(requestedWord)&&isConservativeAutoWord(x)&&!out.contains(x))out.add(x);
                }}
                showSuggestions(mergeLocalCandidates(out,requestedWord),requestedWord);
            });}
            public void onGetSentenceSuggestions(android.view.textservice.SentenceSuggestionsInfo[] results){}
        },true);return spellSession!=null;}catch(Exception ignored){spellSession=null;return false;}
    }
    private boolean isAutoCorrectionSnapshotCurrent(PendingAutoCorrection pending){
        if(pending==null||pending.generation!=inputGeneration||!prefs.getBoolean("auto_correct_enabled",true)
                ||!prefs.getBoolean("spellcheck_enabled",true)||!suggestionsAllowedInCurrentField()||secureField
                ||pending.connection!=getCurrentInputConnection())return false;
        try{
            CharSequence selected=pending.connection.getSelectedText(0);
            if(selected!=null&&selected.length()>0)return false;
            CharSequence after=pending.connection.getTextAfterCursor(1,0);
            if(after==null||after.length()>0)return false;
            android.view.inputmethod.ExtractedText now=pending.connection.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(now==null||now.text==null||now.startOffset!=pending.startOffset||now.selectionStart!=pending.selectionStart
                    ||now.selectionEnd!=pending.selectionEnd||now.selectionStart!=now.selectionEnd
                    ||now.selectionEnd!=now.text.length()||!pending.extractedText.contentEquals(now.text))return false;
            int end=pending.selectionEnd,start=end-pending.word.length();
            return start>=0&&now.text.subSequence(start,end).toString().equals(pending.word);
        }catch(Exception ignored){return false;}
    }
    private void commitSpaceIfSnapshotStillCurrent(PendingAutoCorrection pending){
        if(!isAutoCorrectionSnapshotCurrent(pending))return;
        commitRaw(" ");
    }
    private void applyAutoCorrectionIfUnchanged(PendingAutoCorrection pending,SuggestionsInfo[] results){
        if(!isAutoCorrectionSnapshotCurrent(pending))return;
        String candidate=null;
        if(results!=null)for(SuggestionsInfo info:results){
            if(info==null||(info.getSuggestionsAttributes()&SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY)!=0)continue;
            for(int i=0;i<info.getSuggestionsCount();i++){
                String proposed=info.getSuggestionAt(i);
                if(proposed==null||proposed.isEmpty()||proposed.length()>40||!isConservativeAutoWord(proposed)||proposed.equalsIgnoreCase(pending.word))continue;
                candidate=adaptCandidateCase(proposed,pending.word);break;
            }
            if(candidate!=null)break;
        }
        if(candidate==null){commitSpaceIfSnapshotStillCurrent(pending);return;}
        try{
            if(!isAutoCorrectionSnapshotCurrent(pending))return;
            long absoluteStart=(long)pending.startOffset+pending.selectionEnd-pending.word.length();
            long absoluteEnd=(long)pending.startOffset+pending.selectionEnd;
            if(absoluteStart<0||absoluteEnd>Integer.MAX_VALUE)return;
            if(!pending.connection.setComposingRegion((int)absoluteStart,(int)absoluteEnd))return;
            if(!pending.connection.commitText(candidate+" ",1)){pending.connection.finishComposingText();return;}
            clearLearningToken();trackedSelStart=trackedSelEnd=expectedCursor=-1;inspectEditorContext();scheduleSpellCheck();refreshLetterLabels();
        }catch(Exception ignored){try{pending.connection.finishComposingText();}catch(Exception ignoredAgain){/* Keep original text. */}}
    }
    private boolean endsWordBoundary(String text){if(text==null||text.isEmpty())return false;int cp=text.codePointBefore(text.length());return Character.isWhitespace(cp)||".,!?;:،؟。！？".indexOf(cp)>=0;}
    private void refreshLetterLabels(){if(root==null||symbols||emojiMode||digitsOnly||phoneField)return;String mode=prefs.getString("case_mode","auto");boolean upper=mode.equals("upper")||(mode.equals("auto")&&shouldAutoCapitalize())||(shifted&&(mode.equals("auto")||mode.equals("shift")));for(int i=0;i<root.getChildCount();i++){View rowView=root.getChildAt(i);if(!(rowView instanceof LinearLayout))continue;LinearLayout row=(LinearLayout)rowView;for(int j=0;j<row.getChildCount();j++){View v=row.getChildAt(j);if(!(v instanceof Button))continue;Button b=(Button)v;Object tag=b.getTag();if(!(tag instanceof String)||!((String)tag).startsWith("letter:"))continue;String key=((String)tag).substring(7);String rendered=upper?key.toUpperCase(Locale.ROOT):key.toLowerCase(Locale.ROOT);if(!rendered.contentEquals(b.getText())){b.setText(rendered);b.setContentDescription(rendered);}}}}
    private int enterAction(){
        EditorInfo editor=getCurrentInputEditorInfo();
        if(editor==null||(editor.imeOptions&EditorInfo.IME_FLAG_NO_ENTER_ACTION)!=0)return EditorInfo.IME_ACTION_UNSPECIFIED;
        int action=editor.imeOptions&EditorInfo.IME_MASK_ACTION;
        switch(action){
            case EditorInfo.IME_ACTION_GO:
            case EditorInfo.IME_ACTION_SEARCH:
            case EditorInfo.IME_ACTION_SEND:
            case EditorInfo.IME_ACTION_NEXT:
            case EditorInfo.IME_ACTION_DONE:
            case EditorInfo.IME_ACTION_PREVIOUS:
                return action;
            default:
                // UNSPECIFIED (0), NONE (1), and unknown values all mean newline here.
                return EditorInfo.IME_ACTION_UNSPECIFIED;
        }
    }
    private String enterActionLabel(){
        switch(enterAction()){
            case EditorInfo.IME_ACTION_GO:return "Go";
            case EditorInfo.IME_ACTION_SEARCH:return "Search";
            case EditorInfo.IME_ACTION_SEND:return "Send";
            case EditorInfo.IME_ACTION_NEXT:return "Next";
            case EditorInfo.IME_ACTION_DONE:return "Done";
            case EditorInfo.IME_ACTION_PREVIOUS:return "Previous";
            default:return "↵";
        }
    }
    private String enterAccessibilityDescription(){
        switch(enterAction()){
            case EditorInfo.IME_ACTION_GO:return "Go: executar a acção indicada pelo campo";
            case EditorInfo.IME_ACTION_SEARCH:return "Search: pesquisar o texto introduzido";
            case EditorInfo.IME_ACTION_SEND:return "Send: enviar o texto introduzido";
            case EditorInfo.IME_ACTION_NEXT:return "Next: avançar para o campo seguinte";
            case EditorInfo.IME_ACTION_DONE:return "Done: concluir a edição do campo";
            case EditorInfo.IME_ACTION_PREVIOUS:return "Previous: voltar ao campo anterior";
            default:return "Enter: inserir uma nova linha";
        }
    }
    private void enter(){
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return;
        int action=enterAction();
        if(action!=EditorInfo.IME_ACTION_UNSPECIFIED){ic.performEditorAction(action);return;}
        commitLearningBoundary("\n");
    }
    private void closeSpellChecker(){pendingAutoCorrection=null;if(spellSession!=null){try{spellSession.close();}catch(Exception ignored){}spellSession=null;}if(pendingSuggestionRequest!=null)suggestionHandler.removeCallbacks(pendingSuggestionRequest);pendingSuggestionRequest=null;activeWord="";}
    private void scheduleSpellCheck(){if(suggestionRow==null||!suggestionsAllowedInCurrentField())return;if(pendingSuggestionRequest!=null)suggestionHandler.removeCallbacks(pendingSuggestionRequest);final long generation=inputGeneration;pendingSuggestionRequest=()->{pendingSuggestionRequest=null;if(generation==inputGeneration&&suggestionsAllowedInCurrentField())requestSuggestions();};suggestionHandler.postDelayed(pendingSuggestionRequest,280);}
    private void requestSuggestions(){if(suggestionRow==null||!suggestionsAllowedInCurrentField())return;InputConnection ic=getCurrentInputConnection();if(ic==null)return;try{CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0){showSuggestions(new String[0],"");return;}CharSequence after=ic.getTextAfterCursor(1,0);if(after!=null&&after.length()>0){showSuggestions(new String[0],"");return;}CharSequence before=ic.getTextBeforeCursor(80,0);String text=before==null?"":before.toString();int end=text.length();while(end>0&&Character.isWhitespace(text.charAt(end-1)))end--;int start=end;while(start>0){int cp=text.codePointBefore(start);if(!Character.isLetter(cp))break;start-=Character.charCount(cp);}if(start==end){showSuggestions(new String[0],"");return;}String word=text.substring(start,end);if(word.length()<2){showSuggestions(new String[0],"");return;}activeWord=word;showSuggestions(localCandidates(word).toArray(new String[0]),word);if(!prefs.getBoolean("spellcheck_enabled",true))return;final int sequence=++spellSequence;if(ensureSpellSession())spellSession.getSuggestions(new TextInfo(word,0,sequence),3);else showSuggestions(localCandidates(word).toArray(new String[0]),word);}catch(Exception ignored){showSuggestions(localCandidates(activeWord).toArray(new String[0]),activeWord);}}
    private boolean isActiveWordStillAtCursor(String word){
        if(word==null||word.isEmpty())return false;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return false;
        try{
            CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return false;
            CharSequence after=ic.getTextAfterCursor(1,0);if(after==null||after.length()>0)return false;
            android.view.inputmethod.ExtractedText extracted=ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(extracted==null||extracted.text==null||extracted.startOffset<0||extracted.selectionStart<0||extracted.selectionStart!=extracted.selectionEnd||extracted.selectionEnd>extracted.text.length())return false;
            int end=extracted.selectionEnd;if(end<word.length())return false;
            return extracted.text.subSequence(end-word.length(),end).toString().equals(word);
        }catch(Exception ignored){return false;}
    }
    private ArrayList<String> localCandidates(String word){
        ArrayList<String> out=new ArrayList<>();
        for(String personal:PersonalWordStore.load(prefs))if(personal.length()<=40&&isConservativeAutoWord(personal)&&personal.regionMatches(true,0,word,0,word.length())&&!personal.equalsIgnoreCase(word)&&!out.contains(personal))out.add(adaptCandidateCase(personal,word));
        if(prefs.getBoolean("offline_learning_enabled",false))for(String learned:OfflineWordLearner.matching(prefs,word,3))if(learned.length()<=40&&isConservativeAutoWord(learned)&&!learned.equalsIgnoreCase(word)&&!out.contains(learned))out.add(adaptCandidateCase(learned,word));
        while(out.size()>3)out.remove(out.size()-1);
        return out;
    }
    private String adaptCandidateCase(String candidate,String typed){
        if(!typed.isEmpty()&&typed.equals(typed.toUpperCase(Locale.ROOT)))return candidate.toUpperCase(Locale.ROOT);
        if(!typed.isEmpty()&&Character.isUpperCase(typed.codePointAt(0))&&!candidate.isEmpty()){
            int cp=candidate.codePointAt(0);return new String(Character.toChars(cp)).toUpperCase(Locale.ROOT)+candidate.substring(Character.charCount(cp));
        }
        return candidate;
    }
    private String[] mergeLocalCandidates(ArrayList<String> spell,String word){
        ArrayList<String> merged=localCandidates(word);
        for(String candidate:spell)if(candidate!=null&&!candidate.equalsIgnoreCase(word)&&!merged.contains(candidate)&&merged.size()<3)merged.add(candidate);
        return merged.toArray(new String[0]);
    }
    private void showSuggestions(String[] suggestions,String word){
        if(suggestionRow==null)return;suggestionRow.removeAllViews();if(suggestions.length==0)return;
        for(String suggestion:suggestions){final String replacement=suggestion;addKey(suggestionRow,replacement,replacement,"",()->{
            InputConnection ic=getCurrentInputConnection();if(ic==null||!suggestionsAllowedInCurrentField()||!isConservativeAutoWord(replacement))return;
            try{
                CharSequence selected=ic.getSelectedText(0);if(selected!=null&&selected.length()>0)return;
                CharSequence after=ic.getTextAfterCursor(1,0);if(after==null||after.length()>0)return;
                CharSequence before=ic.getTextBeforeCursor(80,0);android.view.inputmethod.ExtractedText extracted=ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
                if(word==null||word.isEmpty()||before==null||extracted==null||extracted.text==null||extracted.startOffset<0||extracted.selectionStart<0||extracted.selectionEnd<0||extracted.selectionStart!=extracted.selectionEnd||extracted.selectionEnd>extracted.text.length()||!before.toString().endsWith(word))return;
                int localEnd=extracted.selectionEnd;
                if(localEnd<word.length()||!extracted.text.subSequence(localEnd-word.length(),localEnd).toString().equals(word))return;
                long absoluteFinish=(long)extracted.startOffset+localEnd,absoluteStart=absoluteFinish-word.length();
                if(absoluteFinish>Integer.MAX_VALUE||absoluteStart<extracted.startOffset)return;
                int finish=(int)absoluteFinish,start=(int)absoluteStart;
                // Mark the validated range as composing, then replace it with a single commit (no delete step).
                if(!ic.setComposingRegion(start,finish))return;
                if(!ic.commitText(replacement+" ",1)){ic.finishComposingText();return;}
                clearLearningToken();trackedSelStart=trackedSelEnd=expectedCursor=-1;inspectEditorContext();scheduleSpellCheck();refreshLetterLabels();
            }catch(Exception ignored){}
        },1f);}
    }
    private void openSetup(){Intent i=new Intent(this,SetupActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
    private void cycleLanguage(){String[] choices={"pt-PT","uk-UA","en-US","es-ES","ar-SA","hi-IN","fa-IR","bn-BD","km-KH","id-ID"};int n=0;for(int j=0;j<choices.length;j++)if(choices[j].equals(speechLocale))n=j;speechLocale=choices[(n+1)%choices.length];prefs.edit().putString("speech_locale",speechLocale).apply();notifyUi(ui(R.string.ui_dictation_lang)+speechLanguageDisplayName());}
    private ArrayList<String> loadClipboardHistory(){ArrayList<String> h=new ArrayList<>();String json=prefs.getString("clipboard_history_json","");if(!json.isEmpty())try{org.json.JSONArray a=new org.json.JSONArray(json);for(int i=0;i<a.length();i++){String item=a.optString(i,"");if(!item.isEmpty()&&!h.contains(item))h.add(item);}}catch(Exception ignored){}if(h.isEmpty()){String legacy=prefs.getString("clipboard_history","");for(String item:legacy.split("\\n---\\n"))if(!item.isEmpty()&&!h.contains(item))h.add(item);}return h;}
    private void saveClipboardHistory(ArrayList<String> h){org.json.JSONArray a=new org.json.JSONArray();for(String item:h)a.put(item);prefs.edit().putString("clipboard_history_json",a.toString()).apply();}
    private void showClipboard(){if(secureField)return;ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);ArrayList<String> history=loadClipboardHistory();try{if(cm!=null&&cm.hasPrimaryClip()){ClipData clip=cm.getPrimaryClip();if(clip!=null)for(int i=clip.getItemCount()-1;i>=0;i--){CharSequence c=clip.getItemAt(i).coerceToText(this);if(c!=null&&!c.toString().trim().isEmpty()&&!history.contains(c.toString()))history.add(0,c.toString());}}}catch(SecurityException ignored){}while(history.size()>10)history.remove(history.size()-1);saveClipboardHistory(history);showClipboardItems(history);notifyUi(ui(R.string.l10n_ime_033));}
    private void showClipboardItems(ArrayList<String> items){if(secureField)return;clipboardPanelVisible=true;ScrollView sc=new ScrollView(this);LinearLayout panel=new LinearLayout(this);UiLocalization.applyDirection(panel,UiLocalization.localizedContext(this));panel.setPadding(dp(8),dp(8),dp(8),dp(8));panel.setOrientation(LinearLayout.VERTICAL);TextView title=new TextView(this);title.setText(ui(R.string.ui_clipboard_title));title.setTextSize(18);title.setContentDescription(ui(R.string.ui_clipboard_title));title.setFocusable(true);panel.addView(title);if(items.isEmpty()){TextView empty=new TextView(this);empty.setText(ui(R.string.l10n_ime_024));panel.addView(empty);}for(String item:items){Button b=new Button(this);b.setText(item);b.setAllCaps(false);b.setContentDescription(item);b.setOnClickListener(v->{clipboardPanelVisible=false;InputConnection active=getCurrentInputConnection();if(active==null){say(ui(R.string.l10n_ime_025));return;}try{if(!active.commitText(item,1)){say(ui(R.string.l10n_ime_026));return;}trackedSelStart=trackedSelEnd=expectedCursor=-1;dictationSelectionStart=dictationSelectionEnd=-1;inspectEditorContext();buildKeyboard();announceMode(ui(R.string.l10n_ime_027));}catch(RuntimeException failure){say(ui(R.string.l10n_ime_028));}});panel.addView(b,new LinearLayout.LayoutParams(-1,-2));}Button clear=new Button(this);clear.setText(ui(R.string.l10n_ime_029));clear.setAllCaps(false);clear.setContentDescription(ui(R.string.l10n_ime_029));clear.setOnClickListener(v->{clipboardPanelVisible=true;prefs.edit().remove("clipboard_history").remove("clipboard_history_json").apply();say(ui(R.string.l10n_ime_030));showClipboard();});panel.addView(clear);Button back=new Button(this);back.setText(ui(R.string.l10n_ime_031));back.setAllCaps(false);back.setContentDescription(ui(R.string.l10n_ime_032));back.setOnClickListener(v->{clipboardPanelVisible=false;buildKeyboard();notifyUi(ui(R.string.l10n_ime_034));});panel.addView(back);sc.addView(panel);root.removeAllViews();root.addView(sc);title.requestFocus();}
    private String ui(int id){return UiLocalization.localizedContext(this).getString(id);}
    private String ui(int id,Object... args){return UiLocalization.localizedContext(this).getString(id,args);}
    private void say(String s){TransientNoticeQueue.post(this,s);}
    private void startDictation(){if(secureField)return;captureDictationSelection();if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==android.content.pm.PackageManager.PERMISSION_GRANTED){startSpeechAfterPermission();return;}Intent i=new Intent(this,SetupActivity.class);i.setAction(SetupActivity.ACTION_REQUEST_MIC);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
    private void captureDictationSelection(){
        dictationSelectionStart=dictationSelectionEnd=-1;dictationHostSnapshot=null;
        InputConnection ic=getCurrentInputConnection();if(ic==null)return;
        try{
            android.view.inputmethod.ExtractedText ex=ic.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(ex!=null&&ex.text!=null&&ex.startOffset>=0&&ex.selectionStart>=0&&ex.selectionEnd>=0
                    &&ex.selectionStart<=ex.text.length()&&ex.selectionEnd<=ex.text.length()
                    &&(long)ex.startOffset+ex.selectionEnd<=Integer.MAX_VALUE){
                dictationSelectionStart=ex.startOffset+ex.selectionStart;dictationSelectionEnd=ex.startOffset+ex.selectionEnd;
                dictationHostSnapshot=new DictationHostSnapshot(ic,inputGeneration,ex.startOffset,
                        ex.selectionStart,ex.selectionEnd,ex.text.toString());
            }
        }catch(Exception ignored){dictationHostSnapshot=null;}
    }
    private boolean insertDictationIntoCapturedHost(String text){
        DictationHostSnapshot captured=dictationHostSnapshot;
        if(text==null||captured==null||secureField||captured.generation!=inputGeneration
                ||captured.connection!=getCurrentInputConnection())return false;
        EditorInfo editor=getCurrentInputEditorInfo();if(editor==null||isSecure(editor))return false;
        try{
            android.view.inputmethod.ExtractedText now=captured.connection.getExtractedText(new android.view.inputmethod.ExtractedTextRequest(),0);
            if(now==null||now.text==null||now.startOffset!=captured.startOffset
                    ||now.selectionStart!=captured.localSelectionStart||now.selectionEnd!=captured.localSelectionEnd
                    ||!captured.extractedText.contentEquals(now.text))return false;
            if(!captured.connection.setSelection(captured.selectionStart,captured.selectionEnd))return false;
            if(!captured.connection.commitText(text,1))return false;
            trackedSelStart=trackedSelEnd=expectedCursor=-1;dictationHostSnapshot=null;
            dictationSelectionStart=dictationSelectionEnd=-1;inspectEditorContext();buildKeyboard();return true;
        }catch(RuntimeException failure){return false;}
    }
    private String formatDictation(String text){String t=text==null?"":text.trim();if(t.isEmpty())return t;int cp=t.codePointAt(0);t=new String(Character.toChars(cp)).toUpperCase(new Locale(speechLocale))+t.substring(Character.charCount(cp));if(!t.matches("(?s).*[.!?؟۔।។！？。]$"))t+=(speechLocale.startsWith("hi")||speechLocale.startsWith("bn"))?"।":speechLocale.startsWith("km")?"។":".";return t;}
    private void commitComposerEnter(){
        if(shortcutEntryVisible){if(shortcutDraftTarget==1)appendShortcutDraft("\n");else say(ui(R.string.ui_shortcut_no_newline));return;}
        if(personalWordManagerVisible||personalWordEntryVisible){say(ui(R.string.ui_personal_no_space));return;}
        enter();
    }
    private void addPanelButton(LinearLayout panel,String label,String description,Runnable action){
        Button button=new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setContentDescription(description);
        button.setOnClickListener(v->action.run());
        panel.addView(button,new LinearLayout.LayoutParams(-1,-2));
    }
    private boolean canOfferMistralCorrection(){if(secureField||!prefs.getBoolean("mistral_correction",false))return false;try{return !MistralKeyStore.load(this).isEmpty();}catch(Exception ignored){return false;}}
    private void offerDictation(String text){
        if(secureField)return;if(text==null||text.trim().isEmpty())return;
        String dictated=formatDictation(text);
        if(!canOfferMistralCorrection()){
            if(!insertDictationIntoCapturedHost(dictated))say(ui(R.string.l10n_ime_085));
            return;
        }
        correctDictation(dictated);
    }
    private void correctDictation(String dictated){
        if(secureField||!prefs.getBoolean("mistral_correction",false)){
            if(!insertDictationIntoCapturedHost(dictated))say(ui(R.string.l10n_ime_085));
            return;
        }
        final String model=prefs.getString("mistral_model","");
        final boolean keepEmoji=prefs.getBoolean("mistral_keep_emojis",false);
        final String text=dictated;
        if(text.trim().isEmpty()){say(ui(R.string.l10n_ime_086));return;}
        if(model.isEmpty()){say(ui(R.string.l10n_ime_087));return;}
        final String token;
        try{token=MistralKeyStore.load(this);}catch(Exception e){say(ui(R.string.l10n_ime_088));return;}
        if(token.isEmpty()){say(ui(R.string.l10n_ime_089));return;}
        final long generation=inputGeneration;final DictationHostSnapshot captured=dictationHostSnapshot;
        new Thread(()->{try{
            String corrected=MistralClient.correct(token,model,text,keepEmoji);
            mainHandler.post(()->{
                if(generation!=inputGeneration||captured==null||captured!=dictationHostSnapshot
                        ||!prefs.getBoolean("mistral_correction",false)||secureField){
                    say(ui(R.string.l10n_ime_090));return;
                }
                if(!insertDictationIntoCapturedHost(corrected))say(ui(R.string.l10n_ime_091));
            });
        }catch(Exception e){mainHandler.post(()->say(ui(R.string.l10n_ime_092)));}}).start();
    }
    public void onMicrophonePermissionGranted(){mainHandler.postDelayed(()->{if(!secureField)startSpeechAfterPermission();},350);}
    public void startSpeechAfterPermission(){if(secureField)return;if(!SpeechRecognizer.isRecognitionAvailable(this)){say(ui(R.string.ui_speech_unavailable));return;}stopRecognizer();recognizer=SpeechRecognizer.createSpeechRecognizer(this);recognizer.setRecognitionListener(new RecognitionListener(){public void onReadyForSpeech(Bundle p){}public void onBeginningOfSpeech(){}public void onRmsChanged(float r){}public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onError(int e){String error=speechError(e);stopRecognizer();if(!secureField)say(error);}public void onResults(Bundle b){ArrayList<String>a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(!secureField&&a!=null&&!a.isEmpty())offerDictation(a.get(0));stopRecognizer();}public void onPartialResults(Bundle b){}public void onEvent(int t,Bundle p){}});Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,speechLocale);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,speechLocale);i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);try{recognizer.startListening(i);}catch(Exception e){stopRecognizer();if(!secureField)say(speechError(SpeechRecognizer.ERROR_CLIENT));}}
    private String speechError(int e){switch(e){case SpeechRecognizer.ERROR_AUDIO:return ui(R.string.l10n_ime_093);case SpeechRecognizer.ERROR_CLIENT:return ui(R.string.l10n_ime_094);case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:return ui(R.string.l10n_ime_095);case SpeechRecognizer.ERROR_NETWORK:case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:return ui(R.string.l10n_ime_096);case SpeechRecognizer.ERROR_NO_MATCH:return ui(R.string.l10n_ime_097);case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:return ui(R.string.l10n_ime_098);case SpeechRecognizer.ERROR_SERVER:return ui(R.string.l10n_ime_099);case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:return ui(R.string.l10n_ime_100);default:return ui(R.string.l10n_ime_101);}}
    @Override public void onStartInput(EditorInfo attribute,boolean restarting){super.onStartInput(attribute,restarting);shifted="upper".equals(prefs.getString("case_mode","auto"));refreshSystemHapticsSetting();inputGeneration++;pendingAutoCorrection=null;closeSpellChecker();clearLearningToken();secureField=isSecure(attribute);int fieldClass=attribute==null?0:(attribute.inputType&android.text.InputType.TYPE_MASK_CLASS);int fieldVariation=attribute==null?0:(attribute.inputType&android.text.InputType.TYPE_MASK_VARIATION);phoneField=attribute!=null&&fieldClass==android.text.InputType.TYPE_CLASS_PHONE;boolean emailOrWeb=fieldClass==android.text.InputType.TYPE_CLASS_TEXT&&(fieldVariation==android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS||fieldVariation==android.text.InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS||fieldVariation==android.text.InputType.TYPE_TEXT_VARIATION_URI||fieldVariation==android.text.InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT);learningAllowedField=attribute!=null&&!secureField&&fieldClass==android.text.InputType.TYPE_CLASS_TEXT&&!emailOrWeb&&!phoneField;suggestionsAllowedField=learningAllowedField;if(secureField){pendingDictation="";}digitsOnly=attribute!=null&&!secureField&&!phoneField&&(attribute.inputType&android.text.InputType.TYPE_MASK_CLASS)==android.text.InputType.TYPE_CLASS_NUMBER;if(secureField){symbols=false;emojiMode=false;stopRecognizer();}if(phoneField){symbols=true;digitsOnly=false;moreSymbols=false;emojiMode=false;}else digitsOnly=false;if(attribute!=null&&(attribute.inputType&android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS)!=0)shifted=true;trackedSelStart=attribute==null?-1:attribute.initialSelStart;trackedSelEnd=attribute==null?-1:attribute.initialSelEnd;inspectEditorContext();if(root!=null)buildKeyboard();}
    @Override public void onUpdateSelection(int oldSelStart,int oldSelEnd,int newSelStart,int newSelEnd,int candidatesStart,int candidatesEnd){super.onUpdateSelection(oldSelStart,oldSelEnd,newSelStart,newSelEnd,candidatesStart,candidatesEnd);boolean expected=newSelStart==newSelEnd&&expectedCursor>=0&&newSelStart==expectedCursor;trackedSelStart=newSelStart;trackedSelEnd=newSelEnd;if(expected){cursorAtEnd=cursorAtEnd&&newSelStart>=0;}else{expectedCursor=-1;clearLearningToken();inspectEditorContext();refreshLetterLabels();}refreshOptionsRow();}
    private void cancelActiveTouchCallbacks(){for(Runnable callback:activeTouchCallbacks)mainHandler.removeCallbacks(callback);activeTouchCallbacks.clear();dismissAccentPopup();}
    @Override public void onFinishInputView(boolean finishingInput){cancelActiveTouchCallbacks();super.onFinishInputView(finishingInput);}
    @Override public void onFinishInput(){inputGeneration++;personalWordManagerVisible=false;personalWordEntryVisible=false;shortcutManagerVisible=false;shortcutEntryVisible=false;personalWordDraft.setLength(0);shortcutAbbreviationDraft.setLength(0);shortcutExpansionDraft.setLength(0);cancelActiveTouchCallbacks();pendingAutoCorrection=null;stopRecognizer();closeSpellChecker();pendingDictation="";dictationHostSnapshot=null;dictationSelectionStart=dictationSelectionEnd=-1;super.onFinishInput();}
    @Override public void onDestroy(){cancelActiveTouchCallbacks();pendingAutoCorrection=null;stopRecognizer();closeSpellChecker();if(keyTone!=null){keyTone.release();keyTone=null;}keyVibrator=null;super.onDestroy();}
    private void stopRecognizer(){if(recognizer!=null){try{recognizer.cancel();recognizer.destroy();}catch(Exception ignored){}recognizer=null;}}
}
