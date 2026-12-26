package mz.dr.mario.galeriaia;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

/** Functional native-Java foundation for Galeria com IA. */
public final class MainActivity extends Activity {
  private static final String PREF="galeria_native_v1"; private static final int PICK=41,CAMERA=42;
  private Uri pendingCameraUri;
  private android.content.SharedPreferences prefs; private final android.os.Handler main=new android.os.Handler(Looper.getMainLooper());
  private LinearLayout root,body,nav; private TextView status,result,modelText; private ImageView preview; private EditText question,chatField,keyField; private Spinner analysisModeSpinner;
  private final ArrayList<Uri> images=new ArrayList<>();
  private String page="gallery", language="Português", model="", analysisMode=AnalysisMode.GENERAL;
  private boolean busy=false;
  private boolean keyProtectionIssue=false;
  private JSONArray messages=new JSONArray();
  private JSONArray chatSessions=new JSONArray();
  private String activeSessionId="";
  private int dark=Color.rgb(9,14,22), fg=Color.rgb(247,249,252), muted=Color.rgb(194,204,218), accent=Color.rgb(0,190,170), panel=Color.rgb(23,33,47);
  @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences(PREF,MODE_PRIVATE);migrateLegacyKey();model=prefs.getString("model","");language=prefs.getString("language","Português");analysisMode=prefs.getString("analysis_mode",AnalysisMode.GENERAL);loadMessages();getWindow().setStatusBarColor(dark);getWindow().setNavigationBarColor(dark);getWindow().getDecorView().setSystemUiVisibility(0);render("gallery");handleIntent(getIntent());}
  @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
  private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);} private int color(String s){return Color.parseColor(s);}
  private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
  private TextView text(String s,int size,int col){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(col);v.setPadding(dp(6),dp(7),dp(6),dp(7));return v;}
  private void button(LinearLayout host,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(fg);b.setTextSize(15);b.setMinHeight(dp(50));b.setBackgroundTintList(ColorStateList.valueOf(color("#26394C")));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(7);host.addView(b,p);}
  private void addField(LinearLayout host,EditText e,String hint,int min){e.setHint(hint);e.setHintTextColor(muted);e.setTextColor(fg);e.setTextSize(16);e.setPadding(dp(12),dp(12),dp(12),dp(12));e.setMinHeight(dp(min));e.setBackgroundTintList(ColorStateList.valueOf(color("#7790A8")));host.addView(e,new LinearLayout.LayoutParams(-1,-2));}
  private void render(String target){page=target;root=column();root.setBackgroundColor(dark);root.setPadding(dp(14),dp(8),dp(14),dp(8));nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);String[][] items={{"Galeria","gallery"},{"Assistente","chat"},{"Histórico","history"},{"Definições","settings"}};for(String[] it:items){Button b=new Button(this);b.setText(it[0]);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(fg);b.setMinHeight(dp(48));b.setBackgroundTintList(ColorStateList.valueOf(it[1].equals(target)?color("#08796F"):color("#26394C")));b.setContentDescription(it[0]);b.setOnClickListener(v->render(it[1]));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(52),1);p.setMargins(dp(2),0,dp(2),dp(6));nav.addView(b,p);}root.addView(nav);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=column();body.setPadding(dp(5),dp(8),dp(5),dp(14));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));status=text("",14,accent);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);setContentView(root);if(target.equals("gallery"))gallery();else if(target.equals("settings"))settings();else if(target.equals("chat"))chat();else if(target.equals("history"))historyPage();else gallery();}
  private void gallery(){body.addView(text("Escolha uma ou mais imagens para analisar",18,fg));body.addView(text("As imagens só são enviadas à Mistral quando pedir a análise.",14,muted));button(body,"Escolher imagens",()->pickImages());button(body,"Tirar fotografia",()->openCamera());preview=new ImageView(this);preview.setAdjustViewBounds(true);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackgroundColor(panel);preview.setContentDescription("Pré-visualização das imagens selecionadas");body.addView(preview,new LinearLayout.LayoutParams(-1,dp(220)));updatePreview();TextView selected=text(images.isEmpty()?"Nenhuma imagem selecionada":images.size()+" imagem(ns) selecionada(s)",14,accent);body.addView(selected);button(body,"Remover imagens selecionadas",()->{images.clear();render("gallery");say("Seleção removida.");});body.addView(text("Modo de análise",16,fg));analysisModeSpinner=new Spinner(this);analysisModeSpinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,AnalysisMode.OPTIONS));analysisModeSpinner.setContentDescription("Selecionar modo de análise da imagem");int modeIndex=Arrays.asList(AnalysisMode.OPTIONS).indexOf(analysisMode);analysisModeSpinner.setSelection(Math.max(0,modeIndex));analysisModeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){analysisMode=AnalysisMode.OPTIONS[pos];prefs.edit().putString("analysis_mode",analysisMode).apply();}});body.addView(analysisModeSpinner);question=new EditText(this);question.setMinLines(2);question.setGravity(Gravity.TOP|Gravity.START);addField(body,question,"Pedido adicional (opcional)",80);modelText=text("Modelo Mistral: "+(model.isEmpty()?"não selecionado":model),14,muted);body.addView(modelText);button(body,"Descrever imagem",()->analyze());result=text(prefs.getString("latest_result",""),17,fg);result.setTextIsSelectable(true);result.setContentDescription("Resultado da análise mais recente: "+result.getText());body.addView(result);button(body,"Partilhar descrição",()->shareText(result.getText().toString()));button(body,"Partilhar imagem e descrição",()->shareImageAndDescription(result.getText().toString(),images.isEmpty()?null:images.get(0)));}
  private void updatePreview(){if(preview==null)return;if(images.isEmpty()){preview.setImageDrawable(null);return;}try{preview.setImageURI(images.get(0));}catch(Exception e){preview.setImageDrawable(null);}}
  private void pickImages(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
  private void openCamera(){
    try{
      Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
      if(i.resolveActivity(getPackageManager())==null){say("Não foi encontrada uma aplicação de câmara.");return;}
      if(Build.VERSION.SDK_INT>=29){
        ContentValues values=new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME,"Galeria_"+System.currentTimeMillis()+".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/GaleriaIA");
        values.put(MediaStore.Images.Media.IS_PENDING,1);
        pendingCameraUri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);
        if(pendingCameraUri==null){say("Não foi possível preparar o armazenamento da fotografia.");return;}
        i.putExtra(MediaStore.EXTRA_OUTPUT,pendingCameraUri);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        i.setClipData(ClipData.newRawUri("camera-output",pendingCameraUri));
      }
      startActivityForResult(i,CAMERA);
    }catch(Exception e){deletePendingCameraUri();say("Não foi possível abrir a câmara.");}
  }
  private void deletePendingCameraUri(){
    if(pendingCameraUri!=null){try{getContentResolver().delete(pendingCameraUri,null,null);}catch(Exception ignored){}pendingCameraUri=null;}
  }
  private boolean cameraOutputHasData(Uri uri){
    if(uri==null)return false;
    try(android.os.ParcelFileDescriptor fd=getContentResolver().openFileDescriptor(uri,"r")){
      return fd!=null&&fd.getStatSize()>0;
    }catch(Exception e){return false;}
  }
  private Uri saveCameraThumbnail(Intent data){
    if(data==null||data.getExtras()==null)return null;
    Object value=data.getExtras().get("data");if(!(value instanceof Bitmap))return null;
    Bitmap bitmap=(Bitmap)value;
    try{
      if(Build.VERSION.SDK_INT>=29){
        ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"Galeria_thumbnail_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/GaleriaIA");
        Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)return null;
        try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null||!bitmap.compress(Bitmap.CompressFormat.JPEG,95,out)){getContentResolver().delete(uri,null,null);return null;}}
        return uri;
      }
      String path=MediaStore.Images.Media.insertImage(getContentResolver(),bitmap,"Galeria com IA","Captura em resolução de miniatura");
      return path==null?null:Uri.parse(path);
    }catch(Exception e){return null;}
  }
  private void settings(){body.addView(text("Ligação Mistral e acessibilidade",20,fg));body.addView(text("A chave fica cifrada no armazenamento privado desta aplicação, protegida pelo Android Keystore. Não inclua chaves pessoais num APK distribuído.",14,muted));boolean configured=!getApiKey().isEmpty();body.addView(text(configured?"Uma chave API está guardada neste dispositivo.":"Nenhuma chave API guardada.",14,accent));keyField=new EditText(this);keyField.setSingleLine(true);keyField.setInputType(129);addField(body,keyField,"Introduza ou substitua a chave API Mistral",56);CheckBox showKey=new CheckBox(this);showKey.setText("Mostrar chave enquanto escrevo");showKey.setTextColor(fg);body.addView(showKey);showKey.setOnCheckedChangeListener((v,checked)->{int at=keyField.getSelectionStart();keyField.setInputType(checked?android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD:android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);keyField.setSelection(Math.max(0,Math.min(at,keyField.length())));});button(body,"Guardar chave cifrada",()->{String value=keyField.getText().toString().trim();if(value.isEmpty()){say("Introduza uma chave antes de guardar.");return;}try{if(!prefs.edit().putString("key_cipher",encryptSecret(value)).commit())throw new IOException("Não foi possível guardar a chave cifrada.");prefs.edit().remove("key").commit();keyField.setText("");say("Chave cifrada e guardada neste dispositivo.");render("settings");}catch(Exception e){say("Não foi possível proteger a chave com o armazenamento seguro do Android.");}});if(configured)button(body,"Remover chave guardada",()->new AlertDialog.Builder(this).setMessage("Remover a chave API deste dispositivo?").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(d,w)->{prefs.edit().remove("key_cipher").remove("key").apply();render("settings");say("Chave removida deste dispositivo.");}).show());button(body,"Carregar modelos da conta",()->fetchModels());body.addView(text("Modelo atual: "+(model.isEmpty()?"não selecionado":model),15,accent));body.addView(text("Idioma das respostas",16,fg));String[] langs={"Português","English","Español","العربية","فارسی","हिन्दी","বাংলা","ខ្មែរ","Bahasa Indonesia","Українська"};Spinner spin=new Spinner(this);spin.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,langs));spin.setContentDescription("Selecionar idioma das respostas");spin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){language=langs[pos];prefs.edit().putString("language",language).apply();}});spin.setSelection(Math.max(0,Arrays.asList(langs).indexOf(language)));body.addView(spin);body.addView(text("A navegação Android do sistema continua ativa. Controlos nativos têm rótulos acessíveis.",14,muted));if(keyProtectionIssue)body.addView(text("A chave antiga não pôde ser migrada com segurança. Introduza-a novamente para a guardar cifrada.",14,Color.YELLOW));}
  private void chat(){
    body.addView(text("Conversa com IA",20,fg));
    body.addView(text("As conversas são guardadas neste dispositivo.",14,muted));
    button(body,"Iniciar nova conversa",()->createChatSession());
    body.addView(text("Conversas guardadas",16,fg));
    for(int i=0;i<chatSessions.length();i++){
      JSONObject session=chatSessions.optJSONObject(i); if(session==null)continue;
      String id=session.optString("id"), title=session.optString("title","Conversa");
      LinearLayout card=column(); card.setBackgroundColor(panel); card.setPadding(dp(8),dp(5),dp(8),dp(5));
      button(card,(id.equals(activeSessionId)?"● ":"")+title,()->openChatSession(id));
      LinearLayout actions=new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
      Button rename=new Button(this); rename.setText("Renomear"); rename.setAllCaps(false); rename.setOnClickListener(v->renameChatSession(id));
      Button delete=new Button(this); delete.setText("Apagar"); delete.setAllCaps(false); delete.setOnClickListener(v->deleteChatSession(id));
      actions.addView(rename,new LinearLayout.LayoutParams(0,-2,1)); actions.addView(delete,new LinearLayout.LayoutParams(0,-2,1)); card.addView(actions);
      body.addView(card);
    }
    TextView history=text(messages.length()==0?"Ainda não há mensagens nesta conversa.":"Mensagens: "+messages.length(),14,muted); body.addView(history);
    for(int i=0;i<messages.length();i++){JSONObject m=messages.optJSONObject(i);if(m!=null)body.addView(text(m.optString("role")+": "+m.optString("content"),15,fg));}
    chatField=new EditText(this);chatField.setMinLines(2);chatField.setGravity(Gravity.TOP|Gravity.START);addField(body,chatField,"Escreva uma mensagem",80);
    button(body,"Enviar mensagem",()->sendChatMessage());
  }
  private void historyPage(){
    body.addView(text("Histórico de análises",20,fg));
    JSONArray entries=HistoryRepository.load(this);
    if(entries.length()==0)body.addView(text("Ainda não há análises guardadas.",15,muted));
    for(int i=entries.length()-1;i>=0;i--){JSONObject item=entries.optJSONObject(i);if(item==null)continue;final String id=item.optString("id"),title=item.optString("title","Análise"),content=item.optString("content","");final long date=item.optLong("date",0);String previewText=content.length()>140?content.substring(0,140)+"…":content;LinearLayout card=column();card.setBackgroundColor(panel);card.setPadding(dp(8),dp(5),dp(8),dp(5));card.addView(text(title+" · "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.getDefault()).format(new java.util.Date(date)),14,accent));TextView bodyText=text(previewText,15,fg);bodyText.setTextIsSelectable(true);card.addView(bodyText);LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);Button copy=new Button(this);copy.setText("Copiar");copy.setAllCaps(false);copy.setOnClickListener(v->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText(title,content));say("Análise copiada.");});Button rename=new Button(this);rename.setText("Renomear");rename.setAllCaps(false);rename.setOnClickListener(v->renameHistoryItem(id,title));Button delete=new Button(this);delete.setText("Apagar");delete.setAllCaps(false);delete.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("Apagar esta análise do histórico?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(d,w)->{HistoryRepository.delete(this,id);render("history");say("Análise apagada.");}).show());actions.addView(copy,new LinearLayout.LayoutParams(0,-2,1));actions.addView(rename,new LinearLayout.LayoutParams(0,-2,1));actions.addView(delete,new LinearLayout.LayoutParams(0,-2,1));card.addView(actions);body.addView(card);}
    if(entries.length()>0)button(body,"Limpar todo o histórico",()->new AlertDialog.Builder(this).setMessage("Apagar todas as análises guardadas?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar tudo",(d,w)->{HistoryRepository.clear(this);render("history");say("Histórico apagado.");}).show());
  }
  private void renameHistoryItem(String id,String current){EditText input=new EditText(this);input.setText(current);new AlertDialog.Builder(this).setTitle("Renomear análise").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{HistoryRepository.rename(this,id,input.getText().toString());render("history");say("Análise renomeada.");}).show();}
  private void createChatSession(){
    String id=UUID.randomUUID().toString(); JSONObject s=new JSONObject();
    try{s.put("id",id);s.put("title","Conversa nova");s.put("created",System.currentTimeMillis());}catch(Exception ignored){}
    chatSessions.put(s);activeSessionId=id;messages=new JSONArray();persistMessages();render("chat");say("Nova conversa criada.");
  }
  private void openChatSession(String id){
    activeSessionId=id;messages=loadSessionMessages(id);persistMessages();render("chat");
  }
  private void renameChatSession(String id){
    JSONObject session=findSession(id);if(session==null)return;EditText input=new EditText(this);input.setText(session.optString("title","Conversa"));
    new AlertDialog.Builder(this).setTitle("Renomear conversa").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{try{session.put("title",input.getText().toString().trim().isEmpty()?"Conversa":input.getText().toString().trim());saveSessions();render("chat");say("Conversa renomeada.");}catch(Exception ignored){}}).show();
  }
  private void deleteChatSession(String id){
    new AlertDialog.Builder(this).setMessage("Apagar esta conversa?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(d,w)->{for(int i=chatSessions.length()-1;i>=0;i--){JSONObject s=chatSessions.optJSONObject(i);if(s!=null&&id.equals(s.optString("id")))chatSessions.remove(i);}prefs.edit().remove("chat_session_"+id).apply();if(id.equals(activeSessionId)){if(chatSessions.length()>0){JSONObject s=chatSessions.optJSONObject(chatSessions.length()-1);activeSessionId=s==null?"":s.optString("id");messages=loadSessionMessages(activeSessionId);}else{activeSessionId="";messages=new JSONArray();}}saveSessions();persistMessages();render("chat");say("Conversa apagada.");}).show();
  }
  private JSONObject findSession(String id){for(int i=0;i<chatSessions.length();i++){JSONObject s=chatSessions.optJSONObject(i);if(s!=null&&id.equals(s.optString("id")))return s;}return null;}
  private void saveSessions(){prefs.edit().putString("chat_sessions",chatSessions.toString()).apply();}
  private JSONArray loadSessionMessages(String id){if(id==null||id.isEmpty())return new JSONArray();try{return new JSONArray(prefs.getString("chat_session_"+id,"[]"));}catch(Exception e){return new JSONArray();}}
  private void loadMessages(){try{chatSessions=new JSONArray(prefs.getString("chat_sessions","[]"));}catch(Exception ignored){chatSessions=new JSONArray();}activeSessionId=prefs.getString("active_session_id","");if(activeSessionId.isEmpty()&&chatSessions.length()>0){JSONObject s=chatSessions.optJSONObject(chatSessions.length()-1);if(s!=null)activeSessionId=s.optString("id","");}messages=loadSessionMessages(activeSessionId);}
  private void persistMessages(){prefs.edit().putString("active_session_id",activeSessionId).putString("chat_session_"+activeSessionId,messages.toString()).apply();saveSessions();}
  private void sendChatMessage(){
    String value=chatField.getText().toString().trim();if(value.isEmpty()){say("Escreva uma mensagem antes de enviar.");return;}if(getApiKey().isEmpty()){say("Guarde uma chave Mistral nas definições antes de enviar.");return;}if(activeSessionId.isEmpty()){createChatSession();}
    JSONObject user=new JSONObject();try{user.put("role","user");user.put("content",value);}catch(Exception ignored){}messages.put(user);persistMessages();render("chat");requestChatReply(value);
  }
  private void requestChatReply(String value){
    if(model.isEmpty()){say("Selecione um modelo Mistral nas definições antes de conversar.");return;}busy=true;status.setText("A obter resposta…");
    new Thread(()->{HttpURLConnection c=null;try{JSONObject payload=new JSONObject();payload.put("model",model);JSONArray msgs=new JSONArray();for(int i=0;i<messages.length();i++){JSONObject old=messages.optJSONObject(i);if(old!=null)msgs.put(old);}payload.put("messages",msgs);c=(HttpURLConnection)new URL("https://api.mistral.ai/v1/chat/completions").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(60000);c.setDoOutput(true);c.setRequestProperty("Authorization","Bearer "+getApiKey());c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(payload.toString().getBytes("UTF-8"));}int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();String body=readAll(in);if(code>=400)throw new IOException("API Mistral (HTTP "+code+"): "+body);JSONObject response=new JSONObject(body);String answer=response.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");JSONObject assistant=new JSONObject();assistant.put("role","assistant");assistant.put("content",answer);messages.put(assistant);persistMessages();main.post(()->{busy=false;render("chat");say("Resposta recebida.");});}catch(Exception e){main.post(()->{busy=false;say("Falha na conversa: "+e.getMessage());});}finally{if(c!=null)c.disconnect();}}).start();
  }
  private void fetchModels(){if(getApiKey().isEmpty()){say("Guarde uma chave Mistral primeiro.");return;}say("A carregar modelos Mistral…");new Thread(()->{HttpURLConnection c=null;try{c=(HttpURLConnection)new URL("https://api.mistral.ai/v1/models").openConnection();c.setRequestProperty("Authorization","Bearer "+getApiKey());c.setConnectTimeout(15000);c.setReadTimeout(30000);int code=c.getResponseCode();String body=readAll(code<400?c.getInputStream():c.getErrorStream());if(code>=400)throw new IOException("HTTP "+code+": "+body);JSONObject json=new JSONObject(body);JSONArray data=json.getJSONArray("data");ArrayList<String> ids=new ArrayList<>();for(int i=0;i<data.length();i++)ids.add(data.getJSONObject(i).getString("id"));main.post(()->showModelPicker(ids));}catch(Exception e){main.post(()->say("Falha ao carregar modelos: "+e.getMessage()));}finally{if(c!=null)c.disconnect();}}).start();}
  private void showModelPicker(ArrayList<String> ids){if(ids.isEmpty()){say("A conta não devolveu modelos.");return;}String[] options=ids.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Escolha o modelo Mistral").setItems(options,(d,w)->{model=options[w];prefs.edit().putString("model",model).apply();render("settings");say("Modelo selecionado.");}).setNegativeButton("Cancelar",null).show();}
  private void analyze(){if(images.isEmpty()){say("Escolha ou capture uma imagem primeiro.");return;}if(getApiKey().isEmpty()){say("Guarde uma chave Mistral nas definições antes de analisar.");return;}if(model.isEmpty()){say("Selecione um modelo nas definições antes de analisar.");return;}if(busy){say("Já existe uma análise em curso.");return;}busy=true;status.setText("A analisar imagem…");ArrayList<Uri> input=new ArrayList<>(images);String prompt=question.getText().toString().trim();new Thread(()->performAnalysis(input,prompt)).start();}
  private void performAnalysis(ArrayList<Uri> input,String prompt){HttpURLConnection c=null;try{JSONArray content=new JSONArray();JSONObject textPart=new JSONObject();textPart.put("type","text");textPart.put("text",buildPrompt(prompt));content.put(textPart);for(Uri u:input){Bitmap bitmap=decodeImage(u);ByteArrayOutputStream bytes=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.JPEG,88,bytes);String base64=android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP);JSONObject imageUrl=new JSONObject();imageUrl.put("url","data:image/jpeg;base64,"+base64);JSONObject imagePart=new JSONObject();imagePart.put("type","image_url");imagePart.put("image_url",imageUrl);content.put(imagePart);bitmap.recycle();}JSONArray msgs=new JSONArray();JSONObject user=new JSONObject();user.put("role","user");user.put("content",content);msgs.put(user);JSONObject payload=new JSONObject();payload.put("model",model);payload.put("messages",msgs);c=(HttpURLConnection)new URL("https://api.mistral.ai/v1/chat/completions").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(90000);c.setDoOutput(true);c.setRequestProperty("Authorization","Bearer "+getApiKey());c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(payload.toString().getBytes("UTF-8"));}int code=c.getResponseCode();String response=readAll(code<400?c.getInputStream():c.getErrorStream());if(code>=400)throw new IOException("API Mistral (HTTP "+code+"): "+response);JSONObject json=new JSONObject(response);String answer=json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");HistoryRepository.add(this,answer,analysisMode);prefs.edit().putString("latest_result",answer).apply();main.post(()->{busy=false;render("gallery");say("Análise concluída.");});}catch(Exception e){main.post(()->{busy=false;say("Falha na análise: "+e.getMessage());});}finally{if(c!=null)c.disconnect();}}
  private String buildPrompt(String extra){String lang=language;String mode=analysisMode;if(lang.equals("Português")){return "Responda em português de forma clara e útil. Modo: "+mode+". Descreva apenas o que é possível observar; indique incertezas. "+extra;}return "Reply in "+lang+". Analysis mode: "+mode+". Describe only what is visible and note uncertainty. "+extra;}
  private Bitmap decodeImage(Uri uri)throws Exception{android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}o.inSampleSize=Math.max(1,Math.min(o.outWidth,o.outHeight)/1800);o.inJustDecodeBounds=false;try(InputStream in=getContentResolver().openInputStream(uri)){Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException("Não foi possível ler a imagem.");return b;}}
  private String readAll(InputStream in)throws Exception{if(in==null)return "";try(BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"))){StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null)b.append(line);return b.toString();}}
  private void handleIntent(Intent i){if(i==null)return;Uri u=i.getData();if(u!=null&&"image".equals(i.getType()!=null?i.getType().split("/")[0]:"")){images.clear();images.add(u);render("gallery");}}
  private void say(String s){if(status!=null)status.setText(s);}
  private void shareText(String s){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,s);startActivity(Intent.createChooser(i,"Partilhar descrição"));}
  private void shareImageAndDescription(String description,Uri image){if(image==null){say("Escolha uma imagem para partilhar juntamente com a descrição.");return;}Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/*");i.putExtra(Intent.EXTRA_STREAM,image);i.putExtra(Intent.EXTRA_TEXT,description);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Partilhar imagem e descrição"));}
  private SecretKey keyEncryptionKey()throws Exception{java.security.KeyStore store=java.security.KeyStore.getInstance("AndroidKeyStore");store.load(null);String alias="galeria_api_key_v1";if(store.containsAlias(alias))return (SecretKey)store.getKey(alias,null);KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");generator.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());return generator.generateKey();}
  private String encryptSecret(String plain)throws Exception{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,keyEncryptionKey());byte[] encrypted=cipher.doFinal(plain.getBytes("UTF-8"));byte[] iv=cipher.getIV();byte[] packed=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,packed,0,iv.length);System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);return android.util.Base64.encodeToString(packed,android.util.Base64.NO_WRAP);}
  private String decryptSecret(String encoded)throws Exception{byte[] packed=android.util.Base64.decode(encoded,android.util.Base64.NO_WRAP);if(packed.length<29)throw new IOException("Dados cifrados inválidos.");byte[] iv=Arrays.copyOfRange(packed,0,12),encrypted=Arrays.copyOfRange(packed,12,packed.length);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,keyEncryptionKey(),new GCMParameterSpec(128,iv));return new String(cipher.doFinal(encrypted),"UTF-8");}
  private void migrateLegacyKey(){String legacy=prefs.getString("key","");if(legacy.isEmpty())return;try{String encrypted=encryptSecret(legacy);if(!prefs.edit().putString("key_cipher",encrypted).commit())throw new IOException("Não foi possível guardar a chave cifrada.");prefs.edit().remove("key").commit();}catch(Exception e){keyProtectionIssue=true;}}
  private String getApiKey(){String encrypted=prefs.getString("key_cipher","");if(!encrypted.isEmpty()){try{return decryptSecret(encrypted);}catch(Exception e){keyProtectionIssue=true;return "";}}String legacy=prefs.getString("key","");if(!legacy.isEmpty())keyProtectionIssue=true;return legacy;}
  @Override protected void onActivityResult(int req,int res,Intent d){
    super.onActivityResult(req,res,d);
    if(req==CAMERA){
      Uri captured=null;boolean fullResolution=false;
      if(res==RESULT_OK&&pendingCameraUri!=null&&cameraOutputHasData(pendingCameraUri)){
        captured=pendingCameraUri;fullResolution=true;
        try{ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(captured,values,null,null);}catch(Exception ignored){}
        pendingCameraUri=null;
      }else{
        deletePendingCameraUri();
        if(res==RESULT_OK)captured=saveCameraThumbnail(d);
      }
      if(res==RESULT_OK){
        if(captured!=null){images.clear();images.add(captured);render("gallery");say(fullResolution?"Fotografia capturada.":"Fotografia capturada e guardada; algumas aplicações de câmara podem fornecer apenas uma miniatura.");}
        else say("A câmara não devolveu uma fotografia utilizável.");
      }
      return;
    }
    if(res!=RESULT_OK||d==null)return;
    if(req==PICK){images.clear();if(d.getData()!=null)images.add(d.getData());if(d.getClipData()!=null){images.clear();for(int i=0;i<Math.min(4,d.getClipData().getItemCount());i++)images.add(d.getClipData().getItemAt(i).getUri());}try{for(Uri u:images)getContentResolver().takePersistableUriPermission(u,d.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}render("gallery");say(images.size()+" imagem(ns) selecionada(s).");}
  }
  @Override public void onBackPressed(){if(!page.equals("gallery")){render("gallery");return;}super.onBackPressed();}
}
