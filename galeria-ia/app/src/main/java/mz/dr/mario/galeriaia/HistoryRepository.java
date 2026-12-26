package mz.dr.mario.galeriaia;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

/** Local-only persistence and export formatting for completed image analyses. */
final class HistoryRepository {
    private static final String PREFS = "galeria_native_history";
    private static final String ITEMS = "items_v1";
    private static final int MAX_ITEMS = 100;
    private final SharedPreferences prefs;

    static final class Entry {
        final String id, text, model, imageUri;
        final long createdAt;
        final boolean favorite;
        Entry(String id, String text, String model, long createdAt, String imageUri, boolean favorite) {
            this.id=id; this.text=text; this.model=model; this.createdAt=createdAt;
            this.imageUri=imageUri; this.favorite=favorite;
        }
        String dateLabel() {
            return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                    .format(new Date(createdAt));
        }
    }

    HistoryRepository(Context context) {
        prefs=context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    synchronized ArrayList<Entry> all() {
        ArrayList<Entry> out=new ArrayList<>();
        try {
            JSONArray a=new JSONArray(prefs.getString(ITEMS,"[]"));
            for(int i=0;i<a.length();i++) {
                JSONObject o=a.optJSONObject(i);
                if(o==null) continue;
                String id=o.optString("id","");
                if(id.isEmpty()) continue;
                out.add(new Entry(id,o.optString("text",""),o.optString("model",""),
                        o.optLong("createdAt",0),o.optString("imageUri",""),o.optBoolean("favorite",false)));
            }
        } catch(JSONException ignored) { /* Corrupt local data is treated as empty, not fatal. */ }
        return out;
    }

    /** Returns newest-first items matching text; optionally restricts the result to favorites. */
    synchronized ArrayList<Entry> search(String query, boolean favoritesOnly) {
        String needle=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        ArrayList<Entry> matches=new ArrayList<>();
        for(Entry entry:all()) {
            if(favoritesOnly && !entry.favorite) continue;
            if(!needle.isEmpty() && !entry.text.toLowerCase(Locale.ROOT).contains(needle)
                    && !entry.model.toLowerCase(Locale.ROOT).contains(needle)) continue;
            matches.add(entry);
        }
        return matches;
    }

    synchronized void add(String text,String model,String imageUri) {
        ArrayList<Entry> rows=all();
        long now=System.currentTimeMillis();
        rows.add(0,new Entry(UUID.randomUUID().toString(),text==null?"":text,
                model==null?"":model,now,imageUri==null?"":imageUri,false));
        while(rows.size()>MAX_ITEMS) rows.remove(rows.size()-1);
        save(rows);
    }

    synchronized void setFavorite(String id, boolean value) {
        ArrayList<Entry> rows=all();
        ArrayList<Entry> changed=new ArrayList<>();
        for(Entry e:rows) changed.add(e.id.equals(id)
                ?new Entry(e.id,e.text,e.model,e.createdAt,e.imageUri,value):e);
        save(changed);
    }

    synchronized void delete(String id) {
        ArrayList<Entry> kept=new ArrayList<>();
        for(Entry e:all()) if(!e.id.equals(id)) kept.add(e);
        save(kept);
    }

    synchronized void clear() { prefs.edit().remove(ITEMS).apply(); }

    /** RFC-4180-style quoted UTF-8 CSV text; caller chooses where/how to save it. */
    synchronized String exportCsv() {
        StringBuilder out=new StringBuilder("id,date,model,favorite,description,image_uri\r\n");
        for(Entry e:all()) {
            out.append(csv(e.id)).append(',').append(csv(e.dateLabel())).append(',')
                    .append(csv(e.model)).append(',').append(e.favorite).append(',')
                    .append(csv(e.text)).append(',').append(csv(e.imageUri)).append("\r\n");
        }
        return out.toString();
    }

    /** Plain-text export retains full descriptions and makes no network calls. */
    synchronized String exportText() {
        StringBuilder out=new StringBuilder();
        for(Entry e:all()) {
            if(out.length()>0) out.append("\n\n--------------------\n\n");
            out.append(e.dateLabel()).append(" · ").append(e.model);
            if(e.favorite) out.append(" · ★");
            out.append("\n\n").append(e.text);
        }
        return out.toString();
    }

    private static String csv(String value) {
        String safe=value==null?"":value;
        return "\""+safe.replace("\"","\"\"")+"\"";
    }

    private void save(ArrayList<Entry> rows) {
        JSONArray a=new JSONArray();
        try {
            for(Entry e:rows) a.put(new JSONObject().put("id",e.id).put("text",e.text)
                    .put("model",e.model).put("createdAt",e.createdAt).put("imageUri",e.imageUri)
                    .put("favorite",e.favorite));
        } catch(JSONException impossible) { throw new IllegalStateException(impossible); }
        prefs.edit().putString(ITEMS,a.toString()).apply();
    }
}
