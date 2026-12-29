package mz.dr.mario.galeriaia;

import android.app.Activity;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.hardware.Camera;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** In-app guided camera: frame guidance, optional automatic shutter, and always-available manual capture. */
public final class GuidedCameraController implements SurfaceHolder.Callback, Camera.PreviewCallback, Camera.FaceDetectionListener {
  public interface Listener {
    void onStatus(String text, boolean announce);
    void onCaptured(byte[] jpeg, int orientation, boolean front);
    void onFailure(String text);
    void onClose();
    boolean vibrateEnabled();
  }
  private static final int W=32,H=24,N=W*H;
  private final Activity activity; private final Listener listener; private final Handler main=new Handler(Looper.getMainLooper());
  private final SurfaceView surface; private final boolean document,automatic; private Camera camera; private int cameraId,orientation,displayOrientation,previewWidth,previewHeight;
  private boolean active=true,capturing=false,scheduled=false,faceAvailable=false,framingCue=false,analysisInFlight=false,frontFacing=false,faceFound=false; private int autoCaptureToken=0; private String spokenText=""; private long lastFrame,lastSpeech,lastFace,nextGuidanceAt;
  private int readyFrames,foundFrames,lostFrames,pendingCount,generation=0; private boolean documentFound; private String pendingKey="",lastKey="";
  private final ExecutorService analysis=Executors.newSingleThreadExecutor(); 
  private final ToneGenerator tone;
  public GuidedCameraController(Activity activity,SurfaceView surface,boolean document,boolean automatic,int cameraId,Listener listener){this.activity=activity;this.surface=surface;this.document=document;this.automatic=automatic;this.cameraId=cameraId;this.listener=listener;ToneGenerator t=null;try{t=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,80);}catch(Exception ignored){}tone=t;surface.getHolder().addCallback(this);}
  public int getCameraId(){return cameraId;}
  public void switchCamera(){if(capturing)return;int target=-1;for(int i=0;i<Camera.getNumberOfCameras();i++){Camera.CameraInfo info=new Camera.CameraInfo();Camera.getCameraInfo(i,info);if((!frontFacing&&info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT)||(frontFacing&&info.facing==Camera.CameraInfo.CAMERA_FACING_BACK)){target=i;break;}}if(target<0){say("A outra câmara não está disponível.",true);return;}cameraId=target;stopCamera();if(surface.getHolder().getSurface().isValid())main.postDelayed(this::startCamera,350);}
  public void toggleFlash(){if(camera==null||frontFacing){say("flashUnavailable",true);return;}try{Camera.Parameters p=camera.getParameters();List<String> modes=p.getSupportedFlashModes();if(modes==null){say("flashUnavailable",true);return;}String current=p.getFlashMode();String next=Camera.Parameters.FLASH_MODE_TORCH.equals(current)?Camera.Parameters.FLASH_MODE_OFF:Camera.Parameters.FLASH_MODE_TORCH;if(!modes.contains(next)){say("flashUnavailable",true);return;}p.setFlashMode(next);camera.setParameters(p);say(next.equals(Camera.Parameters.FLASH_MODE_TORCH)?"flashOn":"flashOff",true);}catch(Exception e){say("flashFailed",true);}}
  public void captureManually(){if(camera==null){say("Aguarde a câmara ficar pronta.",true);return;}cancelAutoCapture();capture(false);}
  public void close(){if(!active)return;active=false;main.removeCallbacksAndMessages(null);stopCamera();analysis.shutdownNow();if(tone!=null)try{tone.release();}catch(Exception ignored){}listener.onClose();}
  public void pause(){stopCamera();}
  public void resume(){if(active&&surface.getHolder().getSurface().isValid())startCamera();}
  @Override public void surfaceCreated(SurfaceHolder h){startCamera();}
  @Override public void surfaceChanged(SurfaceHolder h,int f,int w,int hgt){if(active&&camera!=null)restart();}
  @Override public void surfaceDestroyed(SurfaceHolder h){stopCamera();}
  private void restart(){stopCamera();if(active&&surface.getHolder().getSurface().isValid())main.postDelayed(this::startCamera,300);}
  private void stopCamera(){generation++;cancelAutoCapture();Camera old=camera;camera=null;capturing=false;scheduled=false;shotStarted=false;readyFrames=0;pendingCount=0;pendingKey="";documentFound=false;foundFrames=0;lostFrames=0;framingCue=false;if(old!=null){try{old.setPreviewCallbackWithBuffer(null);}catch(Exception ignored){}try{old.setFaceDetectionListener(null);}catch(Exception ignored){}try{old.stopPreview();}catch(Exception ignored){}try{old.release();}catch(Exception ignored){}}}
  private void startCamera(){if(!active||camera!=null||!surface.getHolder().getSurface().isValid())return;try{int count=Camera.getNumberOfCameras();if(count<1)throw new IOException("camera unavailable");if(cameraId>=count)cameraId=0;Camera.CameraInfo info=new Camera.CameraInfo();Camera.getCameraInfo(cameraId,info);orientation=info.orientation;frontFacing=info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT;int rotation=activity.getWindowManager().getDefaultDisplay().getRotation();int degrees=rotation==Surface.ROTATION_90?90:rotation==Surface.ROTATION_180?180:rotation==Surface.ROTATION_270?270:0;displayOrientation=info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT?(info.orientation+degrees)%360:(info.orientation-degrees+360)%360;camera=Camera.open(cameraId);camera.setDisplayOrientation(displayOrientation);camera.setPreviewDisplay(surface.getHolder());Camera.Parameters p=camera.getParameters();List<String> focus=p.getSupportedFocusModes();if(focus!=null){String selected=info.facing==Camera.CameraInfo.CAMERA_FACING_BACK?Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE:Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO;if(focus.contains(selected))p.setFocusMode(selected);}p.setPreviewFormat(ImageFormat.NV21);camera.setParameters(p);Camera.Parameters actual=camera.getParameters();Camera.Size sz=actual.getPreviewSize();previewWidth=sz.width;previewHeight=sz.height;camera.startPreview();lastSpeech=0;nextGuidanceAt=0;faceFound=false;if(document)installDocumentCallback(actual);else installFaceDetection(actual);say(frontFacing?"cameraFront":"cameraBack",true);main.postDelayed(()->{if(active&&camera!=null)say(document?"documentStart":"personStart",true);},1100);}catch(Exception e){stopCamera();listener.onFailure("Não foi possível iniciar a câmara orientadora. Verifique a permissão e tente novamente.");}}
  private void installFaceDetection(Camera.Parameters p){faceAvailable=false;try{if(p.getMaxNumDetectedFaces()>0){camera.setFaceDetectionListener(this);camera.startFaceDetection();faceAvailable=true;lastFace=SystemClock.elapsedRealtime();final int faceCheckGeneration=generation;main.postDelayed(new Runnable(){public void run(){if(!active||document||camera==null||faceCheckGeneration!=generation)return;if(SystemClock.elapsedRealtime()-lastFace>2500)say("faceMissing",false);main.postDelayed(this,1000);}},1000);}}catch(Exception ignored){}if(!faceAvailable)main.postDelayed(()->{if(active&&camera!=null&&!faceAvailable)say("faceDetectionUnavailable",true);},800);}
  private void installDocumentCallback(Camera.Parameters p){try{int bits=ImageFormat.getBitsPerPixel(p.getPreviewFormat());int len=previewWidth*previewHeight*bits/8+previewWidth*previewHeight/8+4096;camera.setPreviewCallbackWithBuffer(this);camera.addCallbackBuffer(new byte[len]);camera.addCallbackBuffer(new byte[len]);}catch(Exception e){throw new IllegalStateException(e);}}
  @Override public void onPreviewFrame(byte[] data,Camera source){if(data==null)return;if(!active||source!=camera||capturing||analysisInFlight){returnBuffer(source,data);return;}long now=SystemClock.elapsedRealtime();if(now-lastFrame<300){returnBuffer(source,data);return;}lastFrame=now;analysisInFlight=true;final int w=previewWidth,h=previewHeight,orient=displayOrientation;try{analysis.execute(()->{String result;try{result=analyzeDocumentFrame(data,w,h,orient,frontFacing,automatic);}catch(Exception e){result="guidanceNoDocument";}final String instruction=result;main.post(()->{analysisInFlight=false;if(!active||camera!=source){returnBuffer(source,data);return;}onDocumentResult(instruction);returnBuffer(source,data);});});}catch(Exception e){analysisInFlight=false;returnBuffer(source,data);}}
  private void returnBuffer(Camera source,byte[] b){try{if(active&&camera==source)source.addCallbackBuffer(b);}catch(Exception ignored){}}
  private static final class Cell {int area,minX,maxX,minY,maxY;double fill,score;boolean left,right,top,bottom;int touch;}
  private String analyzeDocumentFrame(byte[] data,int width,int height,int orient,boolean front,boolean auto){if(width<16||height<16||data.length<width*height)return "guidanceNoDocument";int[] yv=new int[N],uv=new int[N],vv=new int[N];int ysize=width*height;int[][] offsets={{0,0},{-1,-1},{1,-1},{-1,1},{1,1}};for(int gy=0;gy<H;gy++)for(int gx=0;gx<W;gx++){int cx=Math.min(width-1,(int)((gx+.5)*width/W)),cy=Math.min(height-1,(int)((gy+.5)*height/H));int[] ys=new int[5];for(int k=0;k<5;k++){int xx=Math.max(0,Math.min(width-1,cx+offsets[k][0]*Math.max(1,width/W/4))),yy=Math.max(0,Math.min(height-1,cy+offsets[k][1]*Math.max(1,height/H/4)));ys[k]=data[yy*width+xx]&255;}java.util.Arrays.sort(ys);int idx=gy*W+gx;yv[idx]=ys[2];int uvpos=ysize+(cy/2)*width+(cx/2)*2;if(uvpos+1<data.length){vv[idx]=data[uvpos]&255;uv[idx]=data[uvpos+1]&255;}else{vv[idx]=uv[idx]=128;}}
    int[] labels=new int[N];ArrayList<Cell> comps=new ArrayList<>();int[] stack=new int[N];for(int start=0;start<N;start++){if(labels[start]!=0)continue;int id=comps.size()+1;Cell c=new Cell();c.minX=W;c.maxX=-1;c.minY=H;c.maxY=-1;comps.add(c);int top=0;stack[top++]=start;labels[start]=id;while(top>0){int z=stack[--top],gx=z%W,gy=z/W;c.area++;c.minX=Math.min(c.minX,gx);c.maxX=Math.max(c.maxX,gx);c.minY=Math.min(c.minY,gy);c.maxY=Math.max(c.maxY,gy);int[] nb={gx>0?z-1:-1,gx<W-1?z+1:-1,gy>0?z-W:-1,gy<H-1?z+W:-1};for(int t:nb)if(t>=0&&labels[t]==0&&similar(z,t,yv,uv,vv)){labels[t]=id;stack[top++]=t;}}}
    Cell in=null,oversize=null;for(int id=1;id<=comps.size();id++){Cell c=comps.get(id-1);int bw=c.maxX-c.minX+1,bh=c.maxY-c.minY+1;if(c.area<N*.06||bw<4||bh<4)continue;int inside=0;for(int y=c.minY;y<=c.maxY;y++)for(int x=c.minX;x<=c.maxX;x++){int label=labels[y*W+x];if(label==id||comps.get(label-1).area<=8)inside++;}c.fill=inside/(double)(bw*bh);c.left=c.minX<=0;c.right=c.maxX>=W-1;c.top=c.minY<=0;c.bottom=c.maxY>=H-1;c.touch=(c.left?1:0)+(c.right?1:0)+(c.top?1:0)+(c.bottom?1:0);if(c.fill<.6)continue;if(c.touch>=3){if(oversize==null||c.area>oversize.area)oversize=c;}else{c.score=c.area*c.fill*(1-.2*c.touch);if(in==null||c.score>in.score)in=c;}}
    Cell c=in;if(c==null){if(oversize!=null&&oversize.area>=N*.35)return "guidanceFar";return "guidanceNoDocument";}if(c.left&&c.right||c.top&&c.bottom)return "guidanceFar";if(c.touch>0){double sx=0,sy=0;if(c.left)sx-=1;if(c.right)sx+=1;if(c.top)sy-=1;if(c.bottom)sy+=1;double[] d=orientOffset(sx,sy,orient,front);if(Math.abs(d[0])>=Math.abs(d[1]))return d[0]>0?"guidanceRight":"guidanceLeft";return d[1]>0?"guidanceDown":"guidanceUp";}int bw=c.maxX-c.minX+1,bh=c.maxY-c.minY+1;if(Math.max(bw/(double)W,bh/(double)H)<.42)return "guidanceNear";double rx=((c.minX+c.maxX)/2.0-(W-1)/2.0)/(W/2.0),ry=((c.minY+c.maxY)/2.0-(H-1)/2.0)/(H/2.0);double[] d=orientOffset(rx,ry,orient,front);double ax=Math.abs(d[0]),ay=Math.abs(d[1]);if(ax>.33||ay>.33){if(ax>ay)return d[0]>0?"guidanceRight":"guidanceLeft";return d[1]>0?"guidanceDown":"guidanceUp";}return auto?"documentReadyAuto":"documentReadyManual";}
  private boolean similar(int a,int b,int[] y,int[] u,int[] v){return Math.abs(y[a]-y[b])<=16&&Math.abs(u[a]-u[b])+Math.abs(v[a]-v[b])<=14;}
  private double[] orientOffset(double x,double y,int o,boolean front){double dx=x,dy=y;if(o==90){dx=-y;dy=x;}else if(o==270){dx=y;dy=-x;}else if(o==180){dx=-x;dy=-y;}if(front)dx=-dx;return new double[]{dx,dy};}
  private void cancelAutoCapture(){if(scheduled){scheduled=false;autoCaptureToken++;readyFrames=0;}}
  private void scheduleAutoCapture(String readyMessage){if(scheduled)return;scheduled=true;final int token=++autoCaptureToken;readyFrames=0;say(readyMessage,true);main.postDelayed(()->{if(active&&token==autoCaptureToken&&scheduled&&camera!=null)capture(true);},2400);}
  private void onDocumentResult(String key){
    boolean ready=key.equals("documentReadyAuto")||key.equals("documentReadyManual");
    if(!ready&&scheduled)cancelAutoCapture();
    boolean found=!key.equals("guidanceNoDocument");
    if(found){foundFrames++;lostFrames=0;}else{lostFrames++;foundFrames=0;}
    if(!documentFound&&foundFrames>=2){documentFound=true;vibrateCue();if(!ready)say("documentDetected",true);}
    if(documentFound&&lostFrames>=4){documentFound=false;framingCue=false;}
    if(key.equals(pendingKey))pendingCount++;else{pendingKey=key;pendingCount=1;}
    if(ready){readyFrames++;if(readyFrames>=2&&!framingCue)cue();}else{readyFrames=0;framingCue=false;}
    if(key.equals("documentReadyAuto")&&automatic){if(readyFrames>=2&&!scheduled)scheduleAutoCapture("documentReadyAuto");return;}
    if(scheduled)return;
    if(pendingCount<2)return;
    long now=SystemClock.elapsedRealtime();long repeat=key.equals("guidanceNoDocument")?6000:7000;
    if(!key.equals(lastKey)&&now-lastSpeech>=3000||now-lastSpeech>=repeat){lastKey=key;String msg;if(key.startsWith("documentReady"))msg="documentReadyManual";else if(key.equals("guidanceNoDocument"))msg="documentMissing";else msg=translateGuidance(key);say(msg,true);}
  }
  private String translateGuidance(String key){switch(key){case "guidanceLeft":return "moveLeft";case "guidanceRight":return "moveRight";case "guidanceUp":return "moveUp";case "guidanceDown":return "moveDown";case "guidanceNear":return "moveNear";default:return "moveFar";}}
  private void vibrateCue(){if(listener.vibrateEnabled())try{android.os.Vibrator v=(android.os.Vibrator)activity.getSystemService(Activity.VIBRATOR_SERVICE);if(v!=null){if(Build.VERSION.SDK_INT>=26)v.vibrate(android.os.VibrationEffect.createOneShot(120,android.os.VibrationEffect.DEFAULT_AMPLITUDE));else v.vibrate(120);}}catch(Exception ignored){}}
  private void cue(){framingCue=true;if(tone!=null)try{tone.startTone(ToneGenerator.TONE_PROP_ACK,180);}catch(Exception ignored){}vibrateCue();}
  @Override public void onFaceDetection(Camera.Face[] faces,Camera source){
    if(!active||source!=camera||capturing)return;
    long now=SystemClock.elapsedRealtime();
    if(faces==null||faces.length==0){faceFound=false;framingCue=false;if(scheduled)cancelAutoCapture();if(now-lastSpeech>2500)say("faceMissing",false);return;}
    lastFace=now;if(!faceFound){faceFound=true;vibrateCue();}
    Camera.Face f=faces[0];Rect r=f.rect;double rx=r.centerX()/1000.0,ry=r.centerY()/1000.0;double dx,dy;
    if(orientation==90){dx=ry;dy=rx;}else if(orientation==270){dx=-ry;dy=-rx;}else{dx=rx;dy=ry;}if(frontFacing)dx=-dx;
    double ax=Math.abs(dx),ay=Math.abs(dy);String msg;boolean perfect=false;
    if(ax>.34||ay>.34)msg=ax>ay?(dx>0?"moveRight":"moveLeft"):(dy>0?"moveDown":"moveUp");
    else if(r.width()<100)msg="moveNear";else if(r.width()>900)msg="moveFar";else{perfect=true;msg=automatic?"faceReadyAuto":"faceReadyManual";}
    if(perfect){if(!framingCue)cue();}else{framingCue=false;if(scheduled)cancelAutoCapture();}
    if(perfect&&automatic){if(++readyFrames>=2&&!scheduled)scheduleAutoCapture("faceReadyAuto");}else if(!perfect){readyFrames=0;say(msg,false);}else say(msg,false);
  }
  public void retryAfterFailure(){if(active)restart();}
  private void capture(boolean auto){if(!active||camera==null||capturing)return;capturing=true;scheduled=true;Camera source=camera;try{Camera.Parameters p=source.getParameters();if(document&&!frontFacing){try{source.autoFocus((ok,c)->main.postDelayed(()->shoot(c),120));main.postDelayed(()->shoot(source),1500);}catch(Exception e){shoot(source);}}else shoot(source);}catch(Exception e){capturing=false;scheduled=false;say("Não foi possível focar. Tente novamente.",true);}}
  private boolean shotStarted=false;
  private void shoot(Camera source){if(shotStarted||source!=camera||!active)return;shotStarted=true;try{source.takePicture(null,null,(jpeg,cam)->main.post(()->{shotStarted=false;if(!active)return;if(jpeg==null){capturing=false;scheduled=false;say("Não foi possível tirar a foto. Tente novamente.",true);restart();return;}listener.onCaptured(jpeg,orientation,frontFacing);}));}catch(Exception e){shotStarted=false;capturing=false;scheduled=false;say("Não foi possível tirar a foto. Tente novamente.",true);restart();}}
  private void say(String text,boolean force){if(!active)return;long now=SystemClock.elapsedRealtime();boolean framing=isFramingGuidance(text);if(framing&&now<nextGuidanceAt&&!force)return;if(!force&&!framing&&(now-lastSpeech<2000||(text.equals(spokenText)&&now-lastSpeech<8000)))return;spokenText=text;lastSpeech=now;if(framing)nextGuidanceAt=now+5200L;else if(text.equals("faceDetected")||text.equals("documentDetected"))nextGuidanceAt=now+3600L;else if(text.equals("cameraFront")||text.equals("cameraBack")||text.equals("personStart")||text.equals("documentStart"))nextGuidanceAt=0;listener.onStatus(text,true);}
  private boolean isFramingGuidance(String text){if(text==null)return false;return text.startsWith("move")||text.endsWith("Missing")||text.endsWith("ReadyAuto")||text.endsWith("ReadyManual")||text.equals("personStart")||text.equals("documentStart");}
}
