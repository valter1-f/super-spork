package mz.valterfernandomanuessa.royalkeys;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.preference.PreferenceManager;
import java.util.List;

/** Definições RoyalKeys e entrada para as definições nativas do IME Android. */
public final class SetupActivity extends Activity {
    public static final String ACTION_REQUEST_MIC="mz.valterfernandomanuessa.royalkeys.REQUEST_MIC";
    private static RoyalKeysImeService liveService;
    public static void setLiveService(RoyalKeysImeService service){liveService=service;}
    @Override protected void attachBaseContext(android.content.Context base) { super.attachBaseContext(UiLocalization.localizedContext(base)); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(ACTION_REQUEST_MIC.equals(getIntent().getAction())){
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},22);
            else {if(liveService!=null)liveService.onMicrophonePermissionGranted();finish();} return;
        }
        LinearLayout screen=new LinearLayout(this);screen.setOrientation(LinearLayout.VERTICAL);ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(24,18,24,24);scroll.addView(root);screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        TextView title=new TextView(this);title.setText("RoyalKeys");title.setTextSize(26);title.setGravity(Gravity.CENTER_VERTICAL);title.setFocusable(true);title.setContentDescription("RoyalKeys");root.addView(title);
        addButton(root,getString(R.string.settings_enable_keyboard),getString(R.string.settings_enable_keyboard_desc),()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        addButton(root,getString(R.string.settings_choose_current_keyboard),getString(R.string.settings_choose_current_keyboard_desc),()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        addButton(root,ui(R.string.ui_language_label),ui(R.string.ui_language_description),()->chooseUiLanguage());
        addButton(root,getString(R.string.settings_key_height),ui(R.string.l10n_setup_000),()->chooseKeyHeight());
        addButton(root,getString(R.string.settings_text_size),ui(R.string.l10n_setup_001),()->chooseTextSize());
        addButton(root,getString(R.string.settings_case),ui(R.string.l10n_setup_002),()->chooseCase());
        addButton(root,getString(R.string.settings_speech_language),ui(R.string.l10n_setup_003),()->chooseLanguage());
        addButton(root,getString(R.string.settings_translation_language),ui(R.string.l10n_setup_004),()->chooseTranslationLanguage());
        addToggleStatus(root,getString(R.string.settings_spellcheck),"spellcheck_enabled",true);
        addToggleStatus(root,getString(R.string.settings_autocorrect),"auto_correct_enabled",true);
        addToggleStatus(root,getString(R.string.settings_offline_learning),"offline_learning_enabled",false);
        addButton(root,getString(R.string.settings_clear_learned),ui(R.string.l10n_setup_005),()->confirmClearLearnedWords());
        TextView feedbackTitle=new TextView(this);feedbackTitle.setText(getString(R.string.settings_touch_feedback));feedbackTitle.setTextSize(19);feedbackTitle.setPadding(0,16,0,6);root.addView(feedbackTitle);
        addFeedbackToggle(root,"key_vibration",getString(R.string.settings_vibration),false);
        addButton(root,getString(R.string.settings_mic_title),ui(R.string.ui_setup_vibration),()->chooseVibrationIntensity());
        addButton(root,getString(R.string.settings_contrast),ui(R.string.l10n_setup_006),()->toggle("high_contrast",getString(R.string.settings_contrast),false));
        addButton(root,getString(R.string.settings_dark_theme),ui(R.string.l10n_setup_007),()->toggle("dark_theme",getString(R.string.settings_dark_theme),true));
        addButton(root,getString(R.string.settings_number_row),ui(R.string.l10n_setup_008),()->toggle("number_row_enabled",getString(R.string.settings_number_row),false));
        addButton(root,getString(R.string.settings_recent_emoji),ui(R.string.l10n_setup_009),()->toggle("emoji_bar_enabled",ui(R.string.l10n_setup_010),false));
        addFeedbackToggle(root,"key_sound",getString(R.string.settings_sound),false);
        TextView mistral=new TextView(this);mistral.setText(getString(R.string.settings_mistral_title));mistral.setTextSize(19);mistral.setPadding(0,20,0,6);root.addView(mistral);
        addButton(root,getString(R.string.settings_api_label),ui(R.string.l10n_setup_011),()->editToken());
        addButton(root,getString(R.string.settings_query_models),ui(R.string.l10n_setup_012),()->loadModels());
        addButton(root,getString(R.string.settings_create_key),getString(R.string.settings_create_key_desc),()->openMistralKeyCreation());
        addButton(root,getString(R.string.settings_saved_model),ui(R.string.l10n_setup_013),()->chooseSavedModel());
        addButton(root,getString(R.string.settings_manual_model),ui(R.string.l10n_setup_014),()->editModel());
        addButton(root,getString(R.string.settings_mistral_toggle),ui(R.string.l10n_setup_015),()->toggle("mistral_correction",ui(R.string.l10n_setup_016),false));
        addToggleStatus(root,getString(R.string.settings_contextual_emoji),"mistral_keep_emojis",false);
        addButton(root,getString(R.string.settings_remove_key),ui(R.string.l10n_setup_017),()->clearToken());
        addButton(root,getString(R.string.settings_clear_emoji_history),ui(R.string.l10n_setup_018),()->{PreferenceManager.getDefaultSharedPreferences(this).edit().remove("recent_emoji").apply();toast(getString(R.string.settings_cleared_emoji));});
        Button backToKeyboards=new Button(this);backToKeyboards.setText(getString(R.string.settings_back));backToKeyboards.setAllCaps(false);backToKeyboards.setContentDescription(getString(R.string.settings_back_desc));backToKeyboards.setFocusable(true);backToKeyboards.setOnClickListener(v->{finish();if(android.os.Build.VERSION.SDK_INT>=28&&liveService!=null)liveService.requestShowSelf(0);});screen.addView(backToKeyboards,new LinearLayout.LayoutParams(-1,-2));setContentView(screen);backToKeyboards.requestFocus();TransientNoticeQueue.post(this,getString(R.string.settings_opened));
    }
    private String ui(int id){return UiLocalization.localizedContext(this).getString(id);}
    private void chooseUiLanguage(){
        android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);
        String[] labels={ui(R.string.ui_language_portuguese),ui(R.string.ui_language_english)};
        String current=UiLocalization.getLanguage(this);int selected="en".equals(current)?1:0;
        new AlertDialog.Builder(this).setTitle(ui(R.string.ui_language_dialog)).setSingleChoiceItems(labels,selected,(d,w)->{
            String next=w==1?"en":"pt";p.edit().putString(UiLocalization.PREF_UI_LANGUAGE,next).apply();d.dismiss();
            if(liveService!=null)liveService.onUiLanguageChanged();recreate();
            toast(UiLocalization.localizedContext(this).getString(R.string.ui_setting_language_changed));
        }).setNegativeButton(getString(R.string.settings_cancel),null).show();
    }
    private void confirmClearLearnedWords(){new AlertDialog.Builder(this).setTitle(getString(R.string.settings_clear_learned_title)).setMessage(getString(R.string.settings_clear_learned_body)).setNegativeButton(getString(R.string.settings_cancel),null).setPositiveButton(ui(R.string.l10n_setup_019),(d,w)->{OfflineWordLearner.clear(PreferenceManager.getDefaultSharedPreferences(this));if(liveService!=null)liveService.refreshKeyboard();toast(ui(R.string.l10n_setup_020));}).show();}
    private void addButton(LinearLayout p,String text,String desc,Runnable action){Button b=new Button(this);b.setText(text);b.setContentDescription(desc);b.setOnClickListener(v->action.run());p.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private void toast(String s){TransientNoticeQueue.post(this,s);}
    private void addToggleStatus(LinearLayout parent,String name,String key,boolean defaultValue){android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);Button b=new Button(this);Runnable update=()->{boolean enabled=p.getBoolean(key,defaultValue);String state=enabled?ui(R.string.ui_case_enabled):ui(R.string.ui_case_disabled);b.setText(name+": "+state);b.setContentDescription(name+": "+state+ui(R.string.ui_case_tap));};update.run();b.setOnClickListener(v->{boolean enabled=!p.getBoolean(key,defaultValue);p.edit().putBoolean(key,enabled).apply();update.run();if(liveService!=null)liveService.refreshKeyboard();if("spellcheck_enabled".equals(key)&&liveService!=null)liveService.refreshSpellcheck();toast(name+(enabled?getString(R.string.settings_activated):getString(R.string.settings_deactivated)));});parent.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private void toggle(String key,String name,boolean defaultValue){android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);boolean now=!p.getBoolean(key,defaultValue);p.edit().putBoolean(key,now).apply();if(liveService!=null)liveService.refreshKeyboard();toast(name+(now?getString(R.string.settings_toggle_on):getString(R.string.settings_toggle_off)));}
    private void addFeedbackToggle(LinearLayout parent,String key,String name,boolean defaultValue){
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        Button button=new Button(this);
        Runnable update=()->{boolean enabled=prefs.getBoolean(key,defaultValue);String state=enabled?ui(R.string.ui_case_enabled):ui(R.string.ui_case_disabled);button.setText(name+": "+state);button.setContentDescription(name+". "+ui(R.string.ui_currently)+" "+state+ui(R.string.ui_case_tap));};
        update.run();
        button.setOnClickListener(v->{boolean enabled=!prefs.getBoolean(key,defaultValue);prefs.edit().putBoolean(key,enabled).apply();update.run();if(liveService!=null)liveService.refreshKeyboard();toast(name+(enabled?getString(R.string.settings_activated):getString(R.string.settings_deactivated)));});
        parent.addView(button,new LinearLayout.LayoutParams(-1,-2));
    }
    private void chooseVibrationIntensity(){
        String[] labels={getString(R.string.settings_light),getString(R.string.settings_medium),getString(R.string.settings_strong)};
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        int selected=Math.max(0,Math.min(2,prefs.getInt("key_vibration_intensity",0)));
        new AlertDialog.Builder(this).setTitle(getString(R.string.settings_mic_title)).setSingleChoiceItems(labels,selected,(dialog,which)->{
            prefs.edit().putInt("key_vibration_intensity",which).apply();dialog.dismiss();
            toast(ui(R.string.l10n_setup_023)+new String[]{ui(R.string.l10n_setup_024),ui(R.string.l10n_setup_025),ui(R.string.l10n_setup_026)}[which]+".");
        }).setNegativeButton(getString(R.string.settings_cancel),null).show();
    }
    private void chooseKeyHeight(){String[] labels={getString(R.string.settings_compact),getString(R.string.settings_default_height),getString(R.string.settings_large_height),getString(R.string.settings_xlarge_height)};int[] vals={44,49,58,68};int current=PreferenceManager.getDefaultSharedPreferences(this).getInt("key_height",44);int selected=0;for(int i=0;i<vals.length;i++)if(vals[i]==current)selected=i;new AlertDialog.Builder(this).setTitle(getString(R.string.settings_key_height)).setSingleChoiceItems(labels,selected,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("key_height",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();d.dismiss();}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private void chooseTextSize(){String[] labels={getString(R.string.settings_small_text),getString(R.string.settings_default_text),getString(R.string.settings_large_text),getString(R.string.settings_xlarge_text),getString(R.string.settings_xxlarge_text)};int[] vals={14,16,20,24,28};new AlertDialog.Builder(this).setTitle(getString(R.string.settings_text_size)).setSingleChoiceItems(labels,-1,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("key_text_size",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();d.dismiss();toast(getString(R.string.settings_text_size_updated));}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private String caseState(String mode){switch(mode){case "lower":return ui(R.string.l10n_setup_027);case "upper":return ui(R.string.l10n_setup_028);case "shift":return ui(R.string.l10n_setup_029);default:return ui(R.string.l10n_setup_030);}}
    private void chooseCase(){String[] labels={getString(R.string.settings_case_auto),getString(R.string.settings_case_lower),getString(R.string.settings_case_upper),getString(R.string.settings_case_shift)};String[] vals={"auto","lower","upper","shift"};android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);int selected=0;String current=prefs.getString("case_mode","auto");for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;new AlertDialog.Builder(this).setTitle(ui(R.string.l10n_setup_031)).setSingleChoiceItems(labels,selected,(d,w)->{prefs.edit().putString("case_mode",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();String announcement=caseState(vals[w])+".";toast(announcement);d.dismiss();}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private void chooseTranslationLanguage(){
        String[] names={ui(R.string.l10n_setup_133),ui(R.string.l10n_setup_134),ui(R.string.l10n_setup_135),ui(R.string.l10n_setup_136),ui(R.string.l10n_setup_137),ui(R.string.l10n_setup_138),ui(R.string.l10n_setup_139),ui(R.string.l10n_setup_140),ui(R.string.l10n_setup_141),ui(R.string.l10n_setup_142),ui(R.string.l10n_setup_143),ui(R.string.l10n_setup_144)};
        String[] vals={"Portuguese (Portugal)","Portuguese (Brazil)","English","Spanish","French","German","Italian","Arabic",ui(R.string.l10n_setup_141),"Ukrainian","Japanese","Simplified Chinese"};
        android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);String current=p.getString("translation_target_language","Portuguese (Portugal)");int selected=0;for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;
        new AlertDialog.Builder(this).setTitle(getString(R.string.settings_translation_language)).setSingleChoiceItems(names,selected,(d,w)->{p.edit().putString("translation_target_language",vals[w]).apply();d.dismiss();toast(ui(R.string.l10n_setup_032)+names[w]+".");if(liveService!=null)liveService.refreshKeyboard();}).setNegativeButton(getString(R.string.settings_cancel),null).show();
    }
    private void chooseWritingLanguage(){
        String[] names={ui(R.string.ui_write_pt),ui(R.string.ui_write_en),ui(R.string.ui_write_es),ui(R.string.ui_write_fr),ui(R.string.ui_write_uk),ui(R.string.ui_write_id),ui(R.string.ui_write_ar),ui(R.string.ui_write_hi),ui(R.string.ui_write_fa),ui(R.string.ui_write_bn),ui(R.string.ui_write_km)};
        String[] vals={"pt-PT","en-US","es-ES","fr-FR","uk-UA","id-ID","ar","hi-IN","fa-IR","bn-BD","km-KH"};
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        String current=prefs.getString("writing_locale","pt-PT");int selected=0;
        for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;
        new AlertDialog.Builder(this).setTitle(ui(R.string.ui_writing_language_title))
            .setMessage(ui(R.string.ui_writing_language_message))
            .setSingleChoiceItems(names,selected,(d,w)->{
                prefs.edit().putString("writing_locale",vals[w]).apply();
                if(liveService!=null)liveService.onWritingLanguageChanged();
                d.dismiss();toast(ui(R.string.ui_writing_language_updated)+names[w]+".");
            }).setNegativeButton(getString(R.string.settings_cancel),null).show();
    }
    private void chooseLanguage(){String[] names={ui(R.string.l10n_setup_133),ui(R.string.l10n_setup_142),ui(R.string.l10n_setup_145),ui(R.string.l10n_setup_136),ui(R.string.l10n_setup_140),ui(R.string.l10n_setup_141),ui(R.string.l10n_setup_146),ui(R.string.l10n_setup_147),ui(R.string.l10n_setup_148),ui(R.string.l10n_setup_149)};String[] vals={"pt-PT","uk-UA","en-US","es-ES","ar-SA","hi-IN","fa-IR","bn-BD","km-KH","id-ID"};int sel=0;String current=PreferenceManager.getDefaultSharedPreferences(this).getString("speech_locale","pt-PT");for(int i=0;i<vals.length;i++)if(vals[i].equals(current))sel=i;new AlertDialog.Builder(this).setTitle(getString(R.string.settings_speech_language)).setSingleChoiceItems(names,sel,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putString("speech_locale",vals[w]).apply();if(liveService!=null)liveService.setSpeechLocale(vals[w]);d.dismiss();toast(getString(R.string.settings_dictation_updated));}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private void editToken(){EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint(getString(R.string.settings_api_hint));new AlertDialog.Builder(this).setTitle(getString(R.string.settings_api_title)).setView(input).setPositiveButton(getString(R.string.settings_save),(d,w)->{String token=input.getText().toString().trim();if(token.isEmpty()){toast(getString(R.string.settings_empty_key));return;}try{MistralKeyStore.save(this,token);toast(getString(R.string.settings_key_saved));}catch(Exception e){toast(getString(R.string.settings_save_key_error));}}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private String token(){try{return MistralKeyStore.load(this);}catch(Exception e){return "";}}
    private void openMistralKeyCreation(){
        Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse("https://console.mistral.ai/api-keys"));
        try{
            intent.setPackage("com.android.chrome");
            startActivity(intent);
            finish();
            return;
        }catch(android.content.ActivityNotFoundException|SecurityException ignored){
            intent.setPackage(null);
        }
        try{
            startActivity(intent);
            finish();
        }catch(android.content.ActivityNotFoundException|SecurityException ignored){
            toast(getString(R.string.settings_no_browser));
        }
    }
    private void loadModels(){String t=token();if(t.isEmpty()){toast(getString(R.string.settings_save_key_first));return;}new Thread(()->{try{List<String> models=MistralClient.models(t);runOnUiThread(()->{if(!isFinishing())chooseModelList(models);});}catch(Exception ignored){runOnUiThread(()->{if(!isFinishing())new AlertDialog.Builder(this).setTitle(getString(R.string.settings_query_error_title)).setMessage(getString(R.string.settings_query_error)).setPositiveButton(getString(R.string.settings_ok),null).show();});}}).start();}
    private void chooseModelList(List<String> models){String[] opts=models.toArray(new String[0]);new AlertDialog.Builder(this).setTitle(getString(R.string.settings_models_title)).setItems(opts,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putString("mistral_model",opts[w]).apply();toast(ui(R.string.l10n_setup_034)+opts[w]);}).setNegativeButton(getString(R.string.settings_close),null).show();}
    private void chooseSavedModel(){String model=PreferenceManager.getDefaultSharedPreferences(this).getString("mistral_model","");toast(model.isEmpty()?getString(R.string.settings_no_saved_model):ui(R.string.l10n_setup_035)+model);}
    private void editModel(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint(getString(R.string.settings_model_hint));input.setContentDescription(getString(R.string.settings_model_accessibility));input.setText(PreferenceManager.getDefaultSharedPreferences(this).getString("mistral_model",""));new AlertDialog.Builder(this).setTitle(getString(R.string.settings_model_title)).setView(input).setPositiveButton(getString(R.string.settings_save),(d,w)->{String model=input.getText().toString().trim();if(model.isEmpty()){toast(getString(R.string.settings_empty_model));return;}PreferenceManager.getDefaultSharedPreferences(this).edit().putString("mistral_model",model).apply();toast(ui(R.string.l10n_setup_034)+model);}).setNegativeButton(getString(R.string.settings_cancel),null).show();}
    private void clearToken(){new AlertDialog.Builder(this).setTitle(getString(R.string.settings_remove_key_title)).setMessage(getString(R.string.settings_remove_key_body)).setNegativeButton(getString(R.string.settings_cancel),null).setPositiveButton(getString(R.string.settings_remove),(d,w)->{try{MistralKeyStore.clear(this);toast(getString(R.string.settings_key_removed));}catch(Exception e){toast(getString(R.string.settings_remove_key_error));}}).show();}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==22){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&liveService!=null)liveService.onMicrophonePermissionGranted();else { /* Keep denied dictation permission silent. */ }finish();}}
}
