package mz.dr.mario.galeriaia;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import android.net.Uri;
import android.util.Base64;
import java.util.Collections;

/** Local analysis history; follows the reference cap and preserves legacy reference history. */
final class HistoryRepository {
    private static final String PREFS = "galeria_native_history";
    private static final String ITEMS = "items_v1";
    private static final int MAX_ITEMS = 25;
    private final Context context;
    private final SharedPreferences prefs;

    static final class Entry {
        final String id, text, model, imageRef, dateText, title, imageUri;
        final long createdAt;
        final boolean favorite;
        Entry(String id, String text, String model, long createdAt, String imageRef, String dateText, boolean favorite) { this(id,text,model,createdAt,imageRef,dateText,favorite,""); }
        Entry(String id, String text, String model, long createdAt, String imageRef, String dateText, boolean favorite,String title) { this(id,text,model,createdAt,imageRef,dateText,favorite,title,""); }
        Entry(String id, String text, String model, long createdAt, String imageRef, String dateText, boolean favorite,String title,String imageUri) {
            this.id=id; this.text=text; this.model=model; this.createdAt=createdAt;
            this.imageRef=imageRef==null?"":imageRef; this.dateText=dateText==null?"":dateText; this.favorite=favorite;this.title=title==null?"":title;this.imageUri=imageUri==null?"":imageUri;
        }
        String dateLabel() {
            if(!dateText.isEmpty()) return dateText;
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(new Date(createdAt));
        }
    }

    HistoryRepository(Context context) { this.context=context.getApplicationContext(); prefs=this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    synchronized ArrayList<Entry> all() {
        migrateReferenceHistory();
        ArrayList<Entry> out=new ArrayList<>();
        try {
            JSONArray a=new JSONArray(prefs.getString(ITEMS,"[]"));
            for(int i=0;i<a.length();i++) {
                JSONObject o=a.optJSONObject(i); if(o==null) continue;
                String id=o.optString("id",""); if(id.isEmpty()) continue;
                long created=o.optLong("createdAt",o.optLong("date",0));
                out.add(new Entry(id,o.optString("text",o.optString("content","")),o.optString("model",""),created,o.optString("imageRef",o.optString("imageUri","")),o.optString("dateText",""),o.optBoolean("favorite",false),o.optString("title",""),o.optString("originalImageUri",o.optString("imageUri",""))));
            }
        } catch(JSONException ignored) { }
        return out;
    }

    private void migrateReferenceHistory() {
        if(prefs.getBoolean("reference_history_migrated_v1",false)) return;
        SharedPreferences legacy=context.getSharedPreferences("GaleriaIA_Nativa",Context.MODE_PRIVATE);
        JSONArray raw;
        try { raw=new JSONArray(legacy.getString("gai_history","[]")); }
        catch(Exception e) { prefs.edit().putBoolean("reference_history_migrated_v1",true).apply(); return; }
        if(raw.length()==0) { prefs.edit().putBoolean("reference_history_migrated_v1",true).apply(); return; }
        ArrayList<Entry> rows=new ArrayList<>();
        try { JSONArray existing=new JSONArray(prefs.getString(ITEMS,"[]")); for(int i=0;i<existing.length();i++){JSONObject o=existing.optJSONObject(i);if(o!=null){long c=o.optLong("createdAt",0);rows.add(new Entry(o.optString("id","legacy-"+i),o.optString("text",""),o.optString("model",""),c,o.optString("imageRef",o.optString("imageUri","")),o.optString("dateText",""),o.optBoolean("favorite",false),o.optString("title",""),o.optString("originalImageUri",o.optString("imageUri",""))));}} } catch(Exception ignored) { }
        for(int i=raw.length()-1;i>=0;i--) {
            JSONObject o=raw.optJSONObject(i);if(o==null)continue;
            String text=o.optString("text",""); if(text.isEmpty())continue;
            String date=o.optString("date","");long time=parseDate(date);String id="reference-"+i+"-"+time;
            String imageRef=o.optString("imageUri","");if(imageRef.isEmpty())imageRef=o.optString("image","");
            if(!imageRef.isEmpty()){String archived=preserveImage(imageRef,time);if(archived.isEmpty()||archived.equals(imageRef)){String fallback=o.optString("image","");if(!fallback.isEmpty()&&!fallback.equals(imageRef))archived=preserveImage(fallback,time);}if(archived!=null&&!archived.isEmpty())imageRef=archived;if(imageRef.startsWith("data:image/"))imageRef="";}
            boolean exists=false;for(Entry e:rows)if(e.id.equals(id)){exists=true;break;}
            if(!exists)rows.add(new Entry(id,text,o.optString("model",""),time,imageRef,date,o.optBoolean("favorite",false),"",o.optString("imageUri","")));
        }
        Collections.sort(rows,(left,right)->Long.compare(right.createdAt,left.createdAt));
        save(rows);prefs.edit().putBoolean("reference_history_migrated_v1",true).apply();
    }
    private long parseDate(String value) {
        if(value==null||value.isEmpty())return 0;
        String[] patterns={"yyyy-MM-dd HH:mm:ss","yyyy-MM-dd'T'HH:mm:ss.SSSXXX","yyyy-MM-dd'T'HH:mm:ssXXX"};
        for(String pattern:patterns)try{return new SimpleDateFormat(pattern,Locale.ROOT).parse(value).getTime();}catch(Exception ignored){}
        return 0;
    }
    synchronized void add(String text,String model,String imageRef) {
        ArrayList<Entry> rows=all();long now=System.currentTimeMillis();String savedImage=preserveImage(imageRef,now);
        rows.add(0,new Entry("native-"+now+"-"+java.util.UUID.randomUUID(),text,model,now,savedImage,"",false,"",imageRef));
        if(rows.size()>MAX_ITEMS && rows.size()<=MAX_ITEMS+1){Entry removed=rows.remove(rows.size()-1);deletePrivateImage(removed.imageRef);}save(rows);
    }
    private String preserveImage(String imageRef,long stamp) {
        if(imageRef==null||imageRef.isEmpty())return "";
        Bitmap bitmap=null;
        try {
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            if(imageRef.startsWith("data:image/")){
                int comma=imageRef.indexOf(',');if(comma<0)return imageRef;
                byte[] raw=Base64.decode(imageRef.substring(comma+1),Base64.DEFAULT);BitmapFactory.decodeByteArray(raw,0,raw.length,bounds);
                BitmapFactory.Options opts=thumbnailOptions(bounds);bitmap=BitmapFactory.decodeByteArray(raw,0,raw.length,opts);
            }else if(imageRef.startsWith("/")){
                BitmapFactory.decodeFile(imageRef,bounds);BitmapFactory.Options opts=thumbnailOptions(bounds);bitmap=BitmapFactory.decodeFile(imageRef,opts);
            }else{
                Uri uri=Uri.parse(imageRef);try(InputStream in=context.getContentResolver().openInputStream(uri)){if(in==null)return imageRef;BitmapFactory.decodeStream(in,null,bounds);}BitmapFactory.Options opts=thumbnailOptions(bounds);try(InputStream in=context.getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
            }
            if(bitmap==null)return imageRef;
            int max=Math.max(bitmap.getWidth(),bitmap.getHeight());if(max>720){float scale=720f/max;Bitmap scaled=Bitmap.createScaledBitmap(bitmap,Math.max(1,Math.round(bitmap.getWidth()*scale)),Math.max(1,Math.round(bitmap.getHeight()*scale)),true);if(scaled!=bitmap)bitmap.recycle();bitmap=scaled;}
            File dir=new File(context.getFilesDir(),"analysis_history");if(!dir.exists()&&!dir.mkdirs())return imageRef;File target=new File(dir,"analysis_"+stamp+"_"+java.util.UUID.randomUUID()+".jpg");try(FileOutputStream out=new FileOutputStream(target)){if(!bitmap.compress(Bitmap.CompressFormat.JPEG,62,out))throw new java.io.IOException("compress");out.flush();}return target.getAbsolutePath();
        }catch(Exception ignored){return imageRef;}finally{if(bitmap!=null&&!bitmap.isRecycled())bitmap.recycle();}
    }
    private BitmapFactory.Options thumbnailOptions(BitmapFactory.Options bounds){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;int width=Math.max(1,bounds.outWidth),height=Math.max(1,bounds.outHeight);while(Math.max(width/opts.inSampleSize,height/opts.inSampleSize)>720&&opts.inSampleSize<=512)opts.inSampleSize*=2;return opts;}

    synchronized ArrayList<Entry> search(String query,boolean favoritesOnly) {
        String q=query==null?"":query.toLowerCase(Locale.ROOT).trim();ArrayList<Entry> out=new ArrayList<>();
        for(Entry e:all())if((!favoritesOnly||e.favorite)&&(q.isEmpty()||(e.text+" "+e.model+" "+e.dateLabel()).toLowerCase(Locale.ROOT).contains(q)))out.add(e);
        return out;
    }
    synchronized void setFavorite(String id, boolean value) { ArrayList<Entry> rows=all(),changed=new ArrayList<>();for(Entry e:rows)changed.add(e.id.equals(id)?new Entry(e.id,e.text,e.model,e.createdAt,e.imageRef,e.dateText,value,e.title,e.imageUri):e);save(changed); }
    synchronized void delete(String id) { ArrayList<Entry> kept=new ArrayList<>();for(Entry e:all()){if(!e.id.equals(id))kept.add(e);else deletePrivateImage(e.imageRef);}save(kept); }
    synchronized void clear() { for(Entry e:all())deletePrivateImage(e.imageRef);prefs.edit().remove(ITEMS).apply(); }
    private void deletePrivateImage(String ref){if(ref==null||ref.isEmpty())return;try{File root=new File(context.getFilesDir(),"analysis_history").getCanonicalFile();File f=new File(ref).getCanonicalFile();if(f.getParentFile()!=null&&f.getParentFile().equals(root))f.delete();}catch(Exception ignored){}}
    synchronized String exportText(String title) { StringBuilder b=new StringBuilder(title);for(Entry e:all())b.append("\n\n").append(e.dateLabel()).append(" · ").append(e.model).append("\n").append(e.text);return b.toString(); }
    synchronized String exportCsv(String dateHeading,String modelHeading,String answerHeading) { StringBuilder b=new StringBuilder("\uFEFF").append(cell(dateHeading)).append(',').append(cell(modelHeading)).append(',').append(cell(answerHeading));for(Entry e:all())b.append("\r\n").append(cell(e.dateLabel())).append(',').append(cell(e.model)).append(',').append(cell(e.text));return b.toString(); }
    private String cell(String v) { return "\""+(v==null?"":v).replace("\"","\"\"")+"\""; }
    private boolean contains(ArrayList<Entry> rows,String id){for(Entry entry:rows)if(entry.id.equals(id))return true;return false;}
    private ArrayList<Entry> allWithoutMigration(){ArrayList<Entry> out=new ArrayList<>();try{JSONArray a=new JSONArray(prefs.getString(ITEMS,"[]"));for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)out.add(new Entry(o.optString("id",""),o.optString("text",""),o.optString("model",""),o.optLong("createdAt",0),o.optString("imageRef",o.optString("imageUri","")),o.optString("dateText",""),o.optBoolean("favorite",false),o.optString("title",""),o.optString("originalImageUri",o.optString("imageUri",""))));}}catch(Exception ignored){}return out;}
    private void save(ArrayList<Entry> rows) {
        JSONArray a=new JSONArray();
        try { for(Entry e:rows) a.put(new JSONObject().put("id",e.id).put("text",e.text).put("model",e.model).put("createdAt",e.createdAt).put("imageRef",e.imageRef).put("dateText",e.dateText).put("favorite",e.favorite).put("title",e.title).put("originalImageUri",e.imageUri)); }
        catch(JSONException impossible) { throw new IllegalStateException(impossible); }
        prefs.edit().putString(ITEMS,a.toString()).apply();
    }
}
