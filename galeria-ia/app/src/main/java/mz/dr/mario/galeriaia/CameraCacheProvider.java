package mz.dr.mario.galeriaia;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/** Private destination for camera images when the user turns off Gallery saving. */
public final class CameraCacheProvider extends ContentProvider {
  private static final String PATH="camera-captures";
  public static Uri createUri(Context context) throws IOException {
    File dir=new File(context.getCacheDir(),PATH);
    if(!dir.exists()&&!dir.mkdirs())throw new IOException("Could not create private camera folder");
    File image=File.createTempFile("capture_", ".jpg",dir);
    return new Uri.Builder().scheme("content").authority(context.getPackageName()+".camera-cache").appendPath(image.getName()).build();
  }
  private File fileFor(Uri uri) throws FileNotFoundException {
    if(uri==null||uri.getPathSegments().size()!=1)throw new FileNotFoundException("Invalid camera image URI");
    String name=uri.getLastPathSegment();
    if(name==null||!name.matches("capture_[A-Za-z0-9._-]+\\.jpg"))throw new FileNotFoundException("Invalid camera image name");
    File dir=new File(getContext().getCacheDir(),PATH);
    File file=new File(dir,name);
    try{if(!file.getCanonicalPath().startsWith(dir.getCanonicalPath()+File.separator))throw new FileNotFoundException("Invalid camera image path");}catch(IOException e){throw new FileNotFoundException("Invalid camera image path");}
    return file;
  }
  @Override public boolean onCreate(){return true;}
  @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{return ParcelFileDescriptor.open(fileFor(uri),ParcelFileDescriptor.parseMode(mode));}
  @Override public int delete(Uri uri,String selection,String[] args){try{return fileFor(uri).delete()?1:0;}catch(Exception e){return 0;}}
  @Override public String getType(Uri uri){return "image/jpeg";}
  @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sortOrder){
    try{File file=fileFor(uri);String[] cols=projection==null?new String[]{android.provider.OpenableColumns.DISPLAY_NAME,android.provider.OpenableColumns.SIZE}:projection;android.database.MatrixCursor cursor=new android.database.MatrixCursor(cols);Object[] values=new Object[cols.length];for(int i=0;i<cols.length;i++){if(android.provider.OpenableColumns.DISPLAY_NAME.equals(cols[i]))values[i]=file.getName();else if(android.provider.OpenableColumns.SIZE.equals(cols[i]))values[i]=file.length();}cursor.addRow(values);return cursor;}catch(FileNotFoundException e){return null;}
  }
  @Override public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
  @Override public int update(Uri uri,ContentValues values,String selection,String[] args){return 0;}
}
