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
  private static final int PICK=41, CAMERA=42;
  private static final String PREF="galeria_native_v2";
  private final Handler main=new Handler(Looper.getMainLooper());
  private SharedPreferences prefs;
  private LinearLayout root,body,nav;
  private TextView status,result,modelText;
  private EditText question,keyField,chatField;
  private ImageView preview;
  private final ArrayList<Uri> images=new ArrayList<>();
  private String page="gallery", language="Português", model="";
  private boolean busy=false;
  private boolean keyProtectionIssue=false;
  private JSONArray messages=new JSONArray();
  private int dark=Color.rgb(9,14,22), fg=Color.rgb(247,249,252), muted=Color.rgb(194,204,218), accent=Color.rgb(0,190,170), panel=Color.rgb(23,33,47);
  @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences(PREF,MODE_PRIVATE);migrateLegacyKey();model=prefs.getString("model","");language=prefs.getString("language","Português");loadMessages();getWindow().setStatusBarColor(dark);getWindow().setNavigationBarColor(dark);getWindow().getDecorView().setSystemUiVisibility(0);render("gallery");handleIntent(getIntent());}
  @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
  private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);} private int color(String s){return Color.parseColor(s);}
  private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
  private TextView text(String s,int size,int col){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(col);v.setPadding(dp(6),dp(7),dp(6),dp(7));return v;}
  private void button(LinearLayout host,String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(fg);b.setTextSize(15);b.setMinHeight(dp(50));b.setBackgroundTintList(ColorStateList.valueOf(color("#26394C")));b.setOnClickListener(v->action.run());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(7);host.addView(b,p);}
  private void addField(LinearLayout host,EditText e,String hint,int min){e.setHint(hint);e.setHintTextColor(muted);e.setTextColor(fg);e.setTextSize(16);e.setPadding(dp(12),dp(12),dp(12),dp(12));e.setMinHeight(dp(min));e.setBackgroundTintList(ColorStateList.valueOf(color("#7790A8")));host.addView(e,new LinearLayout.LayoutParams(-1,-2));}
  private void render(String target){page=target;root=column();root.setBackgroundColor(dark);root.setPadding(dp(14),dp(8),dp(14),dp(8));
    nav=new LinearLayout(this);nav.setOrientation(LinearLayout.HORIZONTAL);String[][] items={{"Galeria","gallery"},{"Assistente","chat"},{"Histórico","history"},{"Definições","settings"}};for(String[] it:items){Button b=new Button(this);b.setText(it[0]);b.setAllCaps(false);b.setTextSize(12);b.setTextColor(fg);b.setMinHeight(dp(48));b.setBackgroundTintList(ColorStateList.valueOf(it[1].equals(target)?color("#08796F"):color("#26394C")));b.setContentDescription(it[0]);b.setOnClickListener(v->render(it[1]));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(52),1);p.setMargins(dp(2),0,dp(2),dp(6));nav.addView(b,p);}root.addView(nav);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=column();body.setPadding(dp(5),dp(8),dp(5),dp(14));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));status=text("",14,accent);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);setContentView(root);
    if(target.equals("gallery"))gallery();else if(target.equals("settings"))settings();else if(target.equals("chat"))chat();else if(target.equals("history"))historyPage();else gallery();}
  private void gallery(){body.addView(text("Escolha uma ou mais imagens para analisar",18,fg));body.addView(text("As imagens só são enviadas à Mistral quando pedir a análise.",14,muted));button(body,"Escolher imagens",()->pickImages());button(body,"Tirar fotografia",()->openCamera());preview=new ImageView(this);preview.setAdjustViewBounds(true);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setBackgroundColor(panel);preview.setContentDescription("Pré-visualização das imagens selecionadas");body.addView(preview,new LinearLayout.LayoutParams(-1,dp(220)));updatePreview();TextView selected=text(images.isEmpty()?"Nenhuma imagem selecionada":images.size()+" imagem(ns) selecionada(s)",14,accent);body.addView(selected);button(body,"Remover imagens selecionadas",()->{images.clear();render("gallery");say("Seleção removida.");});question=new EditText(this);question.setMinLines(2);question.setGravity(Gravity.TOP|Gravity.START);addField(body,question,"O que pretende saber sobre a imagem?",80);modelText=text("Modelo Mistral: "+(model.isEmpty()?"não selecionado":model),14,muted);body.addView(modelText);button(body,"Descrever imagem",()->analyze());result=text("",17,fg);result.setTextIsSelectable(true);body.addView(result);button(body,"Partilhar descrição",()->shareText(result.getText().toString()));}
  private void updatePreview(){if(preview==null)return;if(images.isEmpty()){preview.setImageDrawable(null);return;}try{preview.setImageURI(images.get(0));}catch(Exception e){preview.setImageDrawable(null);}}
  private void pickImages(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);}
  private void openCamera(){try{Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);if(i.resolveActivity(getPackageManager())!=null)startActivityForResult(i,CAMERA);else say("Não foi encontrada uma aplicação de câmara.");}catch(Exception e){say("Não foi possível abrir a câmara.");}}
  private void settings(){
    body.addView(text("Ligação Mistral e acessibilidade",20,fg));
    body.addView(text("A chave fica cifrada no armazenamento privado desta aplicação, protegida pelo Android Keystore. Não inclua chaves pessoais num APK distribuído.",14,muted));
    boolean configured=!getApiKey().isEmpty();
    body.addView(text(configured?"Uma chave API está guardada neste dispositivo.":"Nenhuma chave API guardada.",14,accent));
    keyField=new EditText(this);keyField.setSingleLine(true);keyField.setInputType(129);addField(body,keyField,"Introduza ou substitua a chave API Mistral",56);
    CheckBox showKey=new CheckBox(this);showKey.setText("Mostrar chave enquanto escrevo");showKey.setTextColor(fg);body.addView(showKey);
    showKey.setOnCheckedChangeListener((v,checked)->{int at=keyField.getSelectionStart();keyField.setInputType(checked? android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD:android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);keyField.setSelection(Math.max(0,Math.min(at,keyField.length())));});
    button(body,"Guardar chave cifrada",()->{String value=keyField.getText().toString().trim();if(value.isEmpty()){say("Introduza uma chave antes de guardar.");return;}try{prefs.edit().putString("key_cipher",encryptSecret(value)).remove("key").apply();keyField.setText("");say("Chave cifrada e guardada neste dispositivo.");render("settings");}catch(Exception e){say("Não foi possível proteger a chave com o armazenamento seguro do Android.");}});
    if(configured)button(body,"Remover chave guardada",()->new AlertDialog.Builder(this).setMessage("Remover a chave API deste dispositivo?").setNegativeButton("Cancelar",null).setPositiveButton("Remover",(d,w)->{prefs.edit().remove("key_cipher").remove("key").apply();render("settings");say("Chave removida deste dispositivo.");}).show());
    button(body,"Carregar modelos da conta",()->fetchModels());body.addView(text("Modelo atual: "+(model.isEmpty()?"não selecionado":model),15,accent));body.addView(text("Idioma das respostas",16,fg));String[] langs={"Português","English","Español","العربية","فارسی","हिन्दी","বাংলা","ខ្មែរ","Bahasa Indonesia","Українська"};Spinner spin=new Spinner(this);spin.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,langs));spin.setContentDescription("Selecionar idioma das respostas");spin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){language=langs[pos];prefs.edit().putString("language",language).apply();}});spin.setSelection(Math.max(0,Arrays.asList(langs).indexOf(language)));body.addView(spin);body.addView(text("A navegação Android do sistema continua ativa. Controlos nativos têm rótulos acessíveis.",14,muted));
    if(keyProtectionIssue)body.addView(text("A chave antiga não pôde ser migrada com segurança. Introduza-a novamente para a guardar cifrada.",14,Color.YELLOW));
  }
  private SecretKey keyEncryptionKey()throws Exception{
    java.security.KeyStore store=java.security.KeyStore.getInstance("AndroidKeyStore");store.load(null);String alias="galeria_api_key_v1";
    if(store.containsAlias(alias))return (SecretKey)store.getKey(alias,null);
    KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
    generator.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());
    return generator.generateKey();
  }
  private String encryptSecret(String plain)throws Exception{
    Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,keyEncryptionKey());byte[] encrypted=cipher.doFinal(plain.getBytes("UTF-8"));byte[] iv=cipher.getIV();byte[] packed=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,packed,0,iv.length);System.arraycopy(encrypted,0,packed,iv.length,encrypted.length);return android.util.Base64.encodeToString(packed,android.util.Base64.NO_WRAP);
  }
  private String decryptSecret(String encoded)throws Exception{
    byte[] packed=android.util.Base64.decode(encoded,android.util.Base64.NO_WRAP);if(packed.length<29)throw new IOException("Dados cifrados inválidos.");byte[] iv=Arrays.copyOfRange(packed,0,12),encrypted=Arrays.copyOfRange(packed,12,packed.length);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,keyEncryptionKey(),new GCMParameterSpec(128,iv));return new String(cipher.doFinal(encrypted),"UTF-8");
  }
  private void migrateLegacyKey(){String legacy=prefs.getString("key","");if(legacy.isEmpty())return;try{String encrypted=encryptSecret(legacy);prefs.edit().putString("key_cipher",encrypted).remove("key").apply();}catch(Exception e){prefs.edit().remove("key").apply();keyProtectionIssue=true;}}
  private String getApiKey(){String encrypted=prefs.getString("key_cipher","");if(encrypted.isEmpty())return "";try{return decryptSecret(encrypted);}catch(Exception e){keyProtectionIssue=true;return "";}}
  private void chat(){body.addView(text("Conversa com IA",20,fg));body.addView(text("As mensagens são guardadas neste dispositivo.",14,muted));LinearLayout transcript=column();body.addView(transcript);for(int i=0;i<messages.length();i++){JSONObject m=messages.optJSONObject(i);if(m!=null){TextView t=text((m.optString("role").equals("user")?"Você: ":"Assistente: ")+m.optString("content"),16,fg);t.setTextIsSelectable(true);transcript.addView(t);}}chatField=new EditText(this);chatField.setMinLines(2);chatField.setGravity(Gravity.TOP|Gravity.START);addField(body,chatField,"Escreva uma mensagem…",76);button(body,"Enviar",()->sendChat());button(body,"Iniciar nova conversa",()->new AlertDialog.Builder(this).setMessage("Iniciar uma nova conversa? A conversa atual será substituída.").setNegativeButton("Cancelar",null).setPositiveButton("Iniciar",(d,w)->{messages=new JSONArray();saveMessages();render("chat");}).show());}
  private void historyPage(){
    body.addView(text("Histórico de análises",20,fg));
    body.addView(text("Pesquise descrições, filtre favoritos ou exporte o histórico guardado neste dispositivo.",14,muted));
    EditText search=new EditText(this);search.setSingleLine(true);addField(body,search,"Pesquisar descrições guardadas",54);
    CheckBox favorites=new CheckBox(this);favorites.setText("Mostrar apenas favoritos");favorites.setTextColor(fg);favorites.setButtonTintList(ColorStateList.valueOf(accent));body.addView(favorites);
    button(body,"Exportar histórico em CSV",()->shareText(new HistoryRepository(this).exportCsv()));
    button(body,"Exportar tudo em TXT",()->{String data=new HistoryRepository(this).exportText();if(data.isEmpty())say("Ainda não há descrições guardadas.");else shareText(data);});
    LinearLayout list=column();body.addView(list);
    Runnable refresh=()->populateHistory(list,search.getText().toString(),favorites.isChecked());
    search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){refresh.run();}public void afterTextChanged(android.text.Editable e){}});
    favorites.setOnCheckedChangeListener((v,checked)->refresh.run());refresh.run();
  }
  private void populateHistory(LinearLayout list,String query,boolean favoritesOnly){
    list.removeAllViews();ArrayList<HistoryRepository.Entry> rows=new HistoryRepository(this).search(query,favoritesOnly);
    if(rows.isEmpty()){list.addView(text(query.trim().isEmpty()&&!favoritesOnly?"Ainda não há descrições guardadas.":"Não foram encontrados resultados.",15,muted));return;}
    for(HistoryRepository.Entry e:rows){
      LinearLayout card=column();card.setBackgroundColor(panel);card.setPadding(dp(8),dp(6),dp(8),dp(6));
      TextView meta=text(e.dateLabel()+" · "+e.model,13,muted);card.addView(meta);
      TextView content=text(e.text,16,fg);content.setTextIsSelectable(true);content.setContentDescription("Descrição guardada: "+e.text);card.addView(content);
      button(card,e.favorite?"Remover favorito":"Favoritar",()->{new HistoryRepository(this).setFavorite(e.id,!e.favorite);populateHistory(list,query,favoritesOnly);});
      button(card,"Apagar esta análise",()->new AlertDialog.Builder(this).setMessage("Apagar esta descrição guardada?").setNegativeButton("Cancelar",null).setPositiveButton("Apagar",(d,w)->{new HistoryRepository(this).delete(e.id);populateHistory(list,query,favoritesOnly);}).show());
      LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);list.addView(card,lp);
    }
  }
  private void handleIntent(Intent in){if(in==null)return;try{if(Intent.ACTION_SEND.equals(in.getAction())){Uri u=in.getParcelableExtra(Intent.EXTRA_STREAM);if(u!=null){images.clear();images.add(u);render("gallery");}}else if(Intent.ACTION_SEND_MULTIPLE.equals(in.getAction())){ArrayList<Uri> list=in.getParcelableArrayListExtra(Intent.EXTRA_STREAM);if(list!=null){images.clear();for(Uri u:list){if(images.size()==4)break;images.add(u);}render("gallery");}}}catch(Exception ignored){}}
  @Override protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d);if(res!=RESULT_OK||d==null)return;if(req==PICK){images.clear();if(d.getData()!=null)images.add(d.getData());if(d.getClipData()!=null){images.clear();for(int i=0;i<Math.min(4,d.getClipData().getItemCount());i++)images.add(d.getClipData().getItemAt(i).getUri());}try{for(Uri u:images)getContentResolver().takePersistableUriPermission(u,d.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}render("gallery");say(images.size()+" imagem(ns) selecionada(s).");}else if(req==CAMERA&&d.getExtras()!=null){Bitmap b=(Bitmap)d.getExtras().get("data");if(b!=null){try{String path=MediaStore.Images.Media.insertImage(getContentResolver(),b,"Galeria com IA","Captura");if(path!=null){images.clear();images.add(Uri.parse(path));render("gallery");say("Fotografia capturada.");}}catch(Exception e){say("Não foi possível guardar a fotografia.");}}}}
  private void analyze(){if(busy)return;if(images.isEmpty()){say("Escolha uma imagem primeiro.");return;}String key=getApiKey();if(key.isEmpty()){say("Guarde a chave Mistral nas Definições.");return;}if(model.isEmpty()){say("Carregue e selecione um modelo nas Definições.");return;}busy=true;String promptText=question.getText().toString().trim();ArrayList<Uri> chosen=new ArrayList<>(images);final String responseLang=language;say("A preparar e analisar imagem…");new Thread(()->{try{JSONArray parts=new JSONArray();parts.put(new JSONObject().put("type","text").put("text","Descreva com rigor e sem inventar. Responda no idioma "+responseLang+". "+promptText));for(Uri u:chosen){byte[] data=read(u);String mime=getContentResolver().getType(u);if(mime==null||!mime.startsWith("image/"))mime="image/jpeg";String b64=android.util.Base64.encodeToString(data,android.util.Base64.NO_WRAP);parts.put(new JSONObject().put("type","image_url").put("image_url",new JSONObject().put("url","data:"+mime+";base64,"+b64)));}JSONObject payload=new JSONObject().put("model",model).put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",parts))).put("max_tokens",1800);String answer=completion(key,payload);main.post(()->{busy=false;if(result!=null)result.setText(answer);new HistoryRepository(this).add(answer,model,chosen.get(0).toString());say("Análise concluída.");});}catch(Exception e){main.post(()->{busy=false;say("Não foi possível concluir: "+safe(e.getMessage()));});}}).start();}
  private void sendChat(){if(busy)return;String msg=chatField.getText().toString().trim(),key=getApiKey();if(msg.isEmpty()){say("Escreva uma mensagem primeiro.");return;}if(key.isEmpty()||model.isEmpty()){say("Guarde a chave e carregue um modelo nas Definições.");return;}try{messages.put(new JSONObject().put("role","user").put("content",msg));saveMessages();}catch(JSONException ignored){}chatField.setText("");final JSONArray snapshot;try{snapshot=new JSONArray(messages.toString());}catch(JSONException ignored){say("Não foi possível preparar a conversa guardada.");return;}busy=true;say("A preparar a resposta…");new Thread(()->{try{JSONArray payloadMessages=new JSONArray();for(int i=Math.max(0,snapshot.length()-10);i<snapshot.length();i++)payloadMessages.put(snapshot.get(i));JSONObject p=new JSONObject().put("model",model).put("messages",payloadMessages).put("max_tokens",1500);String answer=completion(key,p);main.post(()->{try{messages.put(new JSONObject().put("role","assistant").put("content",answer));while(messages.length()>20){JSONArray n=new JSONArray();for(int i=messages.length()-20;i<messages.length();i++)n.put(messages.get(i));messages=n;}saveMessages();}catch(JSONException ignored){}busy=false;render("chat");say("Resposta recebida.");});}catch(Exception e){main.post(()->{busy=false;say("Falha na conversa: "+safe(e.getMessage()));});}}).start();}
  private String completion(String key,JSONObject payload)throws Exception{JSONObject r=request("POST","https://api.mistral.ai/v1/chat/completions",key,payload);JSONArray a=r.optJSONArray("choices");if(a==null||a.length()==0)throw new IOException("Resposta sem conteúdo.");JSONObject msg=a.getJSONObject(0).optJSONObject("message");if(msg==null)throw new IOException("Resposta sem mensagem.");Object content=msg.opt("content");if(content instanceof String)return (String)content;if(content instanceof JSONArray){StringBuilder out=new StringBuilder();JSONArray c=(JSONArray)content;for(int i=0;i<c.length();i++){JSONObject part=c.optJSONObject(i);if(part!=null&&part.has("text"))out.append(part.optString("text")).append('\n');}return out.toString().trim();}return "";}
  private void fetchModels(){String key=getApiKey();if(key.isEmpty()&&keyField!=null)key=keyField.getText().toString().trim();if(key.isEmpty()){say("Guarde a chave Mistral primeiro.");return;}say("A carregar modelos disponíveis…");new Thread(()->{try{JSONObject r=request("GET","https://api.mistral.ai/v1/models",key,null);JSONArray a=r.optJSONArray("data");ArrayList<String> names=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++){String n=a.optJSONObject(i).optString("id");if(!n.isEmpty())names.add(n);}if(names.isEmpty())throw new IOException("Nenhum modelo disponível para a conta.");String[] opts=names.toArray(new String[0]);main.post(()->new AlertDialog.Builder(this).setTitle("Selecionar modelo").setItems(opts,(d,n)->{model=opts[n];prefs.edit().putString("model",model).apply();render("settings");say("Modelo selecionado.");}).setNegativeButton("Cancelar",null).show());}catch(Exception e){main.post(()->say("Não foi possível carregar modelos: "+safe(e.getMessage())));}}).start();}
  private byte[] read(Uri u)throws Exception{try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException("Sem acesso ao ficheiro.");byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>10*1024*1024)throw new IOException("Imagem superior ao limite de 10 MB.");}return out.toByteArray();}}
  private JSONObject request(String method,String url,String key,JSONObject payload)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod(method);c.setConnectTimeout(20000);c.setReadTimeout(90000);c.setRequestProperty("Authorization","Bearer "+key);c.setRequestProperty("Accept","application/json");if(payload!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");try(OutputStream o=c.getOutputStream()){o.write(payload.toString().getBytes("UTF-8"));}}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null)try(InputStream x=in){byte[] b=new byte[4096];int n;while((n=x.read(b))!=-1)out.write(b,0,n);}String body=out.toString("UTF-8");if(code<200||code>=300)throw new IOException("HTTP "+code+": "+body.substring(0,Math.min(body.length(),240)));return new JSONObject(body);}
  private String safe(String s){if(s==null)return "erro desconhecido";s=s.replaceAll("[A-Za-z0-9_-]{20,}","[dado ocultado]");return s.length()>240?s.substring(0,240):s;}
  private void loadMessages(){try{messages=new JSONArray(prefs.getString("messages","[]"));}catch(JSONException e){messages=new JSONArray();}}private void saveMessages(){prefs.edit().putString("messages",messages.toString()).apply();}
  private void say(String s){if(status!=null){status.setText(s);status.setContentDescription(s);status.sendAccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT);}}
  private void shareText(String s){if(s==null||s.trim().isEmpty()){say("Ainda não há descrição para partilhar.");return;}Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,s);startActivity(Intent.createChooser(i,"Partilhar descrição"));}
  @Override public void onBackPressed(){if(!page.equals("gallery")){render("gallery");return;}super.onBackPressed();}
}
