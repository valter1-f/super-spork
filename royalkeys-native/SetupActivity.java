package mz.valterfernandomanuessa.royalkeys;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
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
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(ACTION_REQUEST_MIC.equals(getIntent().getAction())){
            if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},22);
            else {if(liveService!=null)liveService.onMicrophonePermissionGranted();finish();} return;
        }
        LinearLayout screen=new LinearLayout(this);screen.setOrientation(LinearLayout.VERTICAL);ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(24,18,24,24);scroll.addView(root);screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        TextView title=new TextView(this);title.setText("RoyalKeys");title.setTextSize(26);title.setGravity(Gravity.CENTER_VERTICAL);title.setFocusable(true);title.setContentDescription("RoyalKeys");root.addView(title);
        addButton(root,"Ativar o teclado","Abrir as definições de teclados do Android",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        addButton(root,"Escolher teclado atual","Abrir o seletor de teclado do Android",()->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());
        addButton(root,"Altura das teclas","Alterar a altura das teclas",()->chooseKeyHeight());
        addButton(root,"Tamanho do texto nas teclas","Ajustar tamanho do texto",()->chooseTextSize());
        addButton(root,"Maiúsculas e minúsculas","Escolher o comportamento das letras",()->chooseCase());
        addButton(root,"Idioma do ditado","Escolher idioma de reconhecimento de voz",()->chooseLanguage());
        addButton(root,"Idioma de destino da tradução","Escolher o idioma para traduções Mistral de texto seleccionado",()->chooseTranslationLanguage());
        addToggleStatus(root,"Ortografia","spellcheck_enabled",true);
        addToggleStatus(root,"Correcção automática ao tocar em Espaço","auto_correct_enabled",true);
        addToggleStatus(root,"Aprendizagem local offline","offline_learning_enabled",false);
        addButton(root,"Apagar palavras aprendidas","Apagar palavras e frequências locais aprendidas",()->confirmClearLearnedWords());
        TextView feedbackTitle=new TextView(this);feedbackTitle.setText("Resposta ao toque");feedbackTitle.setTextSize(19);feedbackTitle.setPadding(0,16,0,6);root.addView(feedbackTitle);
        addFeedbackToggle(root,"key_vibration","Vibração das teclas",false);
        addButton(root,"Intensidade da vibração","Intensidade da vibração",()->chooseVibrationIntensity());
        addButton(root,"Alto contraste","Alternar alto contraste",()->toggle("high_contrast","Alto contraste",false));
        addButton(root,"Tema escuro","Alternar tema escuro e claro",()->toggle("dark_theme","Tema escuro",true));
        addButton(root,"Fila de números","Mostrar ou ocultar fila de números acima das letras",()->toggle("number_row_enabled","Fila de números",false));
        addButton(root,"Emojis recentes","Mostrar ou ocultar a fila de emojis recentes",()->toggle("emoji_bar_enabled","Fila de emojis",false));
        addFeedbackToggle(root,"key_sound","Som das teclas",false);
        TextView mistral=new TextView(this);mistral.setText("Correção de ditado com Mistral (opcional)");mistral.setTextSize(19);mistral.setPadding(0,20,0,6);root.addView(mistral);
        addButton(root,"Guardar ou substituir chave API","Introduzir a tua própria chave API Mistral; o campo é oculto",()->editToken());
        addButton(root,"Consultar modelos da conta","Obter modelos de chat disponíveis na Mistral",()->loadModels());
        addButton(root,"Escolher modelo guardado","Ver o modelo seleccionado",()->chooseSavedModel());
        addButton(root,"Introduzir identificador de modelo","Guardar manualmente um identificador de modelo de chat",()->editModel());
        addButton(root,"Correcção Mistral no ditado","Activar ou desactivar a opção de correcção Mistral",()->toggle("mistral_correction","Correcção Mistral",false));
        addToggleStatus(root,"Emojis contextuais na correção Mistral","mistral_keep_emojis",false);
        addButton(root,"Remover chave API","Apagar a chave cifrada e a chave Keystore",()->clearToken());
        addButton(root,"Limpar histórico de emojis","Apagar a lista de emojis recentes",()->{PreferenceManager.getDefaultSharedPreferences(this).edit().remove("recent_emoji").apply();toast("Histórico de emojis apagado.");});
        Button backToKeyboards=new Button(this);backToKeyboards.setText("Voltar para teclados");backToKeyboards.setAllCaps(false);backToKeyboards.setContentDescription("Fechar as definições e voltar para teclados");backToKeyboards.setFocusable(true);backToKeyboards.setOnClickListener(v->{finish();if(android.os.Build.VERSION.SDK_INT>=28&&liveService!=null)liveService.requestShowSelf(0);});screen.addView(backToKeyboards,new LinearLayout.LayoutParams(-1,-2));setContentView(screen);backToKeyboards.requestFocus();TransientNoticeQueue.post(this,"Definições do RoyalKeys abertas");
    }
    private void confirmClearLearnedWords(){new AlertDialog.Builder(this).setTitle("Apagar palavras aprendidas?").setMessage("As palavras e frequências aprendidas serão apagadas apenas deste dispositivo. As palavras pessoais adicionadas manualmente não serão alteradas.").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(d,w)->{OfflineWordLearner.clear(PreferenceManager.getDefaultSharedPreferences(this));if(liveService!=null)liveService.refreshKeyboard();toast("Palavras aprendidas apagadas deste dispositivo.");}).show();}
    private void addButton(LinearLayout p,String text,String desc,Runnable action){Button b=new Button(this);b.setText(text);b.setContentDescription(desc);b.setOnClickListener(v->action.run());p.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private void toast(String s){TransientNoticeQueue.post(this,s);}
    private void addToggleStatus(LinearLayout parent,String name,String key,boolean defaultValue){android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);Button b=new Button(this);Runnable update=()->{boolean enabled=p.getBoolean(key,defaultValue);String state=enabled?"activada":"desactivada";b.setText(name+": "+state);b.setContentDescription(name+": "+state+". Tocar para alternar.");};update.run();b.setOnClickListener(v->{boolean enabled=!p.getBoolean(key,defaultValue);p.edit().putBoolean(key,enabled).apply();update.run();if(liveService!=null)liveService.refreshKeyboard();if("spellcheck_enabled".equals(key)&&liveService!=null)liveService.refreshSpellcheck();toast(name+(enabled?" activada.":" desactivada."));});parent.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private void toggle(String key,String name,boolean defaultValue){android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);boolean now=!p.getBoolean(key,defaultValue);p.edit().putBoolean(key,now).apply();if(liveService!=null)liveService.refreshKeyboard();toast(name+(now?" ativado.":" desativado."));}
    private void addFeedbackToggle(LinearLayout parent,String key,String name,boolean defaultValue){
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        Button button=new Button(this);
        Runnable update=()->{boolean enabled=prefs.getBoolean(key,defaultValue);String state=enabled?"activada":"desactivada";button.setText(name+": "+state);button.setContentDescription(name+". Actualmente "+state+". Tocar para alternar.");};
        update.run();
        button.setOnClickListener(v->{boolean enabled=!prefs.getBoolean(key,defaultValue);prefs.edit().putBoolean(key,enabled).apply();update.run();if(liveService!=null)liveService.refreshKeyboard();toast(name+(enabled?" activada.":" desactivada."));});
        parent.addView(button,new LinearLayout.LayoutParams(-1,-2));
    }
    private void chooseVibrationIntensity(){
        String[] labels={"Leve","Média","Forte"};
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        int selected=Math.max(0,Math.min(2,prefs.getInt("key_vibration_intensity",0)));
        new AlertDialog.Builder(this).setTitle("Intensidade da vibração").setSingleChoiceItems(labels,selected,(dialog,which)->{
            prefs.edit().putInt("key_vibration_intensity",which).apply();dialog.dismiss();
            toast("Intensidade da vibração: "+new String[]{"leve","média","forte"}[which]+".");
        }).setNegativeButton("Cancelar",null).show();
    }
    private void chooseKeyHeight(){String[] labels={"Compacta (44 dp)","Predefinida (49 dp)","Grande (58 dp)","Muito grande (68 dp)"};int[] vals={44,49,58,68};int current=PreferenceManager.getDefaultSharedPreferences(this).getInt("key_height",44);int selected=0;for(int i=0;i<vals.length;i++)if(vals[i]==current)selected=i;new AlertDialog.Builder(this).setTitle("Altura das teclas").setSingleChoiceItems(labels,selected,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("key_height",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();d.dismiss();}).setNegativeButton("Cancelar",null).show();}
    private void chooseTextSize(){String[] labels={"Pequeno (14 sp)","Predefinido (16 sp)","Grande (20 sp)","Muito grande (24 sp)","Extra grande (28 sp)"};int[] vals={14,16,20,24,28};new AlertDialog.Builder(this).setTitle("Tamanho do texto nas teclas").setSingleChoiceItems(labels,-1,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putInt("key_text_size",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();d.dismiss();toast("Tamanho do texto atualizado.");}).setNegativeButton("Cancelar",null).show();}
    private String caseState(String mode){switch(mode){case "lower":return "Minúsculas ativadas";case "upper":return "Maiúsculas ativadas";case "shift":return "Tecla Shift controla as maiúsculas";default:return "Automático ativado";}}
    private void chooseCase(){String[] labels={"Automática","Minúsculas","Maiúsculas","Tecla Shift controla"};String[] vals={"auto","lower","upper","shift"};android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);int selected=0;String current=prefs.getString("case_mode","auto");for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;new AlertDialog.Builder(this).setTitle("Letras").setSingleChoiceItems(labels,selected,(d,w)->{prefs.edit().putString("case_mode",vals[w]).apply();if(liveService!=null)liveService.refreshKeyboard();String announcement=caseState(vals[w])+".";toast(announcement);d.dismiss();}).setNegativeButton("Cancelar",null).show();}
    private void chooseTranslationLanguage(){
        String[] names={"Português (Portugal)","Português (Brasil)","Inglês","Espanhol","Francês","Alemão","Italiano","Árabe","Hindi","Ucraniano","Japonês","Chinês simplificado"};
        String[] vals={"Portuguese (Portugal)","Portuguese (Brazil)","English","Spanish","French","German","Italian","Arabic","Hindi","Ukrainian","Japanese","Simplified Chinese"};
        android.content.SharedPreferences p=PreferenceManager.getDefaultSharedPreferences(this);String current=p.getString("translation_target_language","Portuguese (Portugal)");int selected=0;for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;
        new AlertDialog.Builder(this).setTitle("Idioma de destino da tradução").setSingleChoiceItems(names,selected,(d,w)->{p.edit().putString("translation_target_language",vals[w]).apply();d.dismiss();toast("Idioma de destino da tradução: "+names[w]+".");if(liveService!=null)liveService.refreshKeyboard();}).setNegativeButton("Cancelar",null).show();
    }
    private void chooseWritingLanguage(){
        String[] names={"Português — QWERTY (predefinido)","English — QWERTY","Español — QWERTY","Français — AZERTY","Українська — українська розкладка","Indonésio — QWERTY","Árabe — Arabic 101 (letras)","Hindi — Devanágari (caracteres diretos)","Persa — Persian (letras)","Bengali — Bangla (caracteres diretos)","Khmer — Khmer (caracteres diretos)"};
        String[] vals={"pt-PT","en-US","es-ES","fr-FR","uk-UA","id-ID","ar","hi-IN","fa-IR","bn-BD","km-KH"};
        android.content.SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(this);
        String current=prefs.getString("writing_locale","pt-PT");int selected=0;
        for(int i=0;i<vals.length;i++)if(vals[i].equals(current))selected=i;
        new AlertDialog.Builder(this).setTitle("Idioma de escrita")
            .setMessage("Escolha o idioma de escrita e as teclas. Esta escolha é independente da interface, do ditado e do idioma-alvo da Mistral. Os sinais vocálicos de Hindi, Bengali e Khmer são inseridos como caracteres Unicode individuais; não há composição avançada do IME.")
            .setSingleChoiceItems(names,selected,(d,w)->{
                prefs.edit().putString("writing_locale",vals[w]).apply();
                if(liveService!=null)liveService.onWritingLanguageChanged();
                d.dismiss();toast("Idioma de escrita atualizado: "+names[w]+".");
            }).setNegativeButton("Cancelar",null).show();
    }
    private void chooseLanguage(){String[] names={"Português (Portugal)","Ucraniano","Inglês (Estados Unidos)","Espanhol","Árabe","Hindi","Persa","Bengali","Khmer","Indonésio"};String[] vals={"pt-PT","uk-UA","en-US","es-ES","ar-SA","hi-IN","fa-IR","bn-BD","km-KH","id-ID"};int sel=0;String current=PreferenceManager.getDefaultSharedPreferences(this).getString("speech_locale","pt-PT");for(int i=0;i<vals.length;i++)if(vals[i].equals(current))sel=i;new AlertDialog.Builder(this).setTitle("Idioma do ditado").setSingleChoiceItems(names,sel,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putString("speech_locale",vals[w]).apply();if(liveService!=null)liveService.setSpeechLocale(vals[w]);d.dismiss();toast("Idioma do ditado atualizado.");}).setNegativeButton("Cancelar",null).show();}
    private void editToken(){EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint("Chave API Mistral");new AlertDialog.Builder(this).setTitle("A tua chave API Mistral").setView(input).setPositiveButton("Guardar",(d,w)->{String token=input.getText().toString().trim();if(token.isEmpty()){toast("A chave não pode estar vazia.");return;}try{MistralKeyStore.save(this,token);toast("Chave guardada de forma cifrada neste dispositivo.");}catch(Exception e){toast("Não foi possível guardar a chave com Android Keystore.");}}).setNegativeButton("Cancelar",null).show();}
    private String token(){try{return MistralKeyStore.load(this);}catch(Exception e){return "";}}
    private void loadModels(){String t=token();if(t.isEmpty()){toast("Guarda primeiro a tua chave API.");return;}new Thread(()->{try{List<String> models=MistralClient.models(t);runOnUiThread(()->{if(!isFinishing())chooseModelList(models);});}catch(Exception ignored){runOnUiThread(()->{if(!isFinishing())new AlertDialog.Builder(this).setTitle("Modelos Mistral").setMessage("Não foi possível consultar os modelos. Verifica a chave e a ligação e tenta novamente.").setPositiveButton("OK",null).show();});}}).start();}
    private void chooseModelList(List<String> models){String[] opts=models.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Modelos de chat Mistral").setItems(opts,(d,w)->{PreferenceManager.getDefaultSharedPreferences(this).edit().putString("mistral_model",opts[w]).apply();toast("Modelo guardado: "+opts[w]);}).setNegativeButton("Fechar",null).show();}
    private void chooseSavedModel(){String model=PreferenceManager.getDefaultSharedPreferences(this).getString("mistral_model","");toast(model.isEmpty()?"Ainda não foi escolhido um modelo.":"Modelo actual: "+model);}
    private void editModel(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Identificador de modelo Mistral");input.setContentDescription("Escrever identificador de modelo Mistral");input.setText(PreferenceManager.getDefaultSharedPreferences(this).getString("mistral_model",""));new AlertDialog.Builder(this).setTitle("Modelo de chat").setView(input).setPositiveButton("Guardar",(d,w)->{String model=input.getText().toString().trim();if(model.isEmpty()){toast("O identificador do modelo está vazio.");return;}PreferenceManager.getDefaultSharedPreferences(this).edit().putString("mistral_model",model).apply();toast("Modelo guardado: "+model);}).setNegativeButton("Cancelar",null).show();}
    private void clearToken(){new AlertDialog.Builder(this).setTitle("Remover chave API?").setMessage("A chave guardada e a respetiva chave Android Keystore serão apagadas.").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(d,w)->{try{MistralKeyStore.clear(this);toast("Chave removida.");}catch(Exception e){toast("Não foi possível remover a chave cifrada.");}}).show();}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==22){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&liveService!=null)liveService.onMicrophonePermissionGranted();else toast("A permissão do microfone não foi concedida; o ditado não está disponível.");finish();}}
}
