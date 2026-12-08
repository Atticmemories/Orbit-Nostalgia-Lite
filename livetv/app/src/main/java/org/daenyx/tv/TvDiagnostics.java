package org.daenyx.tv;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.exoplayer.mediacodec.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

/** Small reports to the user's existing LAN server; no media URLs or credentials. */
@androidx.media3.common.util.UnstableApi
final class TvDiagnostics {
    private static boolean handlerInstalled;
    private static volatile String lastChannel="";
    private final Context context;
    private final boolean previousAbrupt;
    private final String previousChannel;
    private final ThreadPoolExecutor work=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(16),new ThreadPoolExecutor.DiscardOldestPolicy());
    TvDiagnostics(Context context){this.context=context.getApplicationContext();android.content.SharedPreferences state=this.context.getSharedPreferences("tv-diagnostics",0);previousAbrupt=state.getBoolean("active",false);previousChannel=state.getString("channel","");installHandler();}
    private void installHandler(){synchronized(TvDiagnostics.class){if(handlerInstalled)return;handlerInstalled=true;Thread.UncaughtExceptionHandler previous=Thread.getDefaultUncaughtExceptionHandler();File file=new File(context.getFilesDir(),"last-tv-crash.txt");Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
        try(FileOutputStream out=new FileOutputStream(file)){StringBuilder s=new StringBuilder(1024);s.append(error.getClass().getName()).append('\n').append("channel=").append(lastChannel).append('\n');for(StackTraceElement frame:error.getStackTrace()){if(s.length()>6000)break;s.append(frame.getClassName()).append('.').append(frame.getMethodName()).append(':').append(frame.getLineNumber()).append('\n');}out.write(s.toString().getBytes(StandardCharsets.UTF_8));}catch(Throwable ignored){}
        if(previous!=null)previous.uncaughtException(thread,error);else android.os.Process.killProcess(android.os.Process.myPid());
    });}}
    void report(String base,String event,String channel,ExoPlayer player,PlaybackResolver.Result source,String videoDecoder,String audioDecoder,PlaybackException error,boolean inventory){
        report(base,event,channel,player,source,videoDecoder,audioDecoder,error,inventory,Double.NaN,0,0);
    }
    void report(String base,String event,String channel,ExoPlayer player,PlaybackResolver.Result source,String videoDecoder,String audioDecoder,PlaybackException error,boolean inventory,double measuredFps,int testIndex,int testTotal){
        try{
            lastChannel=channel==null?"":channel;JSONObject j=new JSONObject();j.put("event",event).put("version","0.6.9").put("channel",lastChannel).put("model",Build.MODEL).put("manufacturer",Build.MANUFACTURER).put("hardware",Build.HARDWARE).put("sdk",Build.VERSION.SDK_INT).put("maxHeapMB",Runtime.getRuntime().maxMemory()/1048576).put("freeHeapMB",(Runtime.getRuntime().maxMemory()-Runtime.getRuntime().totalMemory()+Runtime.getRuntime().freeMemory())/1048576).put("memoryClassMB",((ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryClass());
            if(event.equals("tune"))context.getSharedPreferences("tv-diagnostics",0).edit().putBoolean("active",true).putString("channel",lastChannel).apply();
            if(event.equals("background"))context.getSharedPreferences("tv-diagnostics",0).edit().putBoolean("active",false).apply();
            if(event.equals("startup"))j.put("abruptPreviousExit",previousAbrupt).put("lastChannel",previousChannel);
            if(player!=null){j.put("state",player.getPlaybackState()).put("positionMs",player.getCurrentPosition()).put("bufferMs",player.getTotalBufferedDuration()).put("transport",source==null?"pending":source.direct?"direct":"hls").put("videoDecoder",videoDecoder).put("audioDecoder",audioDecoder);Format f=player.getVideoFormat();if(f!=null)j.put("mime",f.sampleMimeType).put("codecs",f.codecs).put("width",f.width).put("height",f.height).put("fps",f.frameRate);DecoderCounters c=player.getVideoDecoderCounters();if(c!=null){c.ensureUpdated();j.put("rendered",c.renderedOutputBufferCount).put("dropped",c.droppedBufferCount).put("skipped",c.skippedOutputBufferCount);}}
            if(error!=null)j.put("errorCode",error.errorCode).put("errorType",error.getClass().getName());
            if(!Double.isNaN(measuredFps))j.put("framesPerSecond",measuredFps).put("testIndex",testIndex).put("testTotal",testTotal);
            if(inventory){JSONArray list=new JSONArray();for(String mime:new String[]{"video/avc","video/hevc","audio/mp4a-latm","audio/eac3"})try{for(MediaCodecInfo d:MediaCodecSelector.DEFAULT.getDecoderInfos(mime,false,false)){JSONObject v=new JSONObject().put("name",d.name).put("mime",mime).put("hardwareAccelerated",d.hardwareAccelerated).put("softwareOnly",d.softwareOnly);if(d.capabilities!=null){JSONArray levels=new JSONArray();for(android.media.MediaCodecInfo.CodecProfileLevel level:d.capabilities.profileLevels)levels.put(level.profile+":"+level.level);v.put("profiles",levels);if(mime.startsWith("video/")){android.media.MediaCodecInfo.VideoCapabilities video=d.capabilities.getVideoCapabilities();if(video!=null)v.put("maxWidth",video.getSupportedWidths().getUpper()).put("maxHeight",video.getSupportedHeights().getUpper());}}list.put(v);if(list.length()>=32)break;}}catch(Exception ignored){}j.put("decoderInventory",list);File crash=new File(context.getFilesDir(),"last-tv-crash.txt");if(crash.exists()&&crash.length()<8192){try(FileInputStream in=new FileInputStream(crash)){byte[] bytes=new byte[(int)crash.length()];int n=in.read(bytes);if(n>0)j.put("lastCrash",new String(bytes,0,n,StandardCharsets.UTF_8));}}}
            byte[] body=j.toString().getBytes(StandardCharsets.UTF_8);if(body.length<=24576)work.execute(()->send(base,body));
        }catch(Exception ignored){}
    }
    private void send(String base,byte[] body){HttpURLConnection c=null;try{c=(HttpURLConnection)new URL(base+"/api/daenyx/report").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(3000);c.setReadTimeout(8000);c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(body.length);c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(body);}c.getResponseCode();}catch(Exception ignored){}finally{if(c!=null)c.disconnect();}}
    void close(){work.shutdownNow();}
}
