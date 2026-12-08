package org.daenyx.tv;

import android.net.Uri;
import androidx.media3.common.C;
import androidx.media3.datasource.*;
import java.io.*;
import java.util.*;
import java.util.function.Predicate;

/** Optional caption failures must not tear down an otherwise healthy video stream. */
@androidx.media3.common.util.UnstableApi
final class PlaybackDataSource implements DataSource {
    private final DataSource video;
    private final Predicate<Uri> optional;
    private final java.util.function.Consumer<Uri> captionFailure;
    private DataSource active;
    PlaybackDataSource(DataSource video,Predicate<Uri> optional,java.util.function.Consumer<Uri> captionFailure){this.video=video;this.optional=optional;this.captionFailure=captionFailure;active=video;}
    public void addTransferListener(TransferListener listener){video.addTransferListener(listener);}
    public long open(DataSpec spec)throws IOException{
        if(!optional.test(spec.uri)){active=video;return active.open(spec);}
        byte[] bytes;
        try{
            try{bytes=download(spec);}catch(IOException first){if(!transientFailure(first))throw first;android.util.Log.w("DaenyxTV","Retrying transient subtitle extraction failure");bytes=download(spec);}
        }catch(IOException error){
            // Media3 interrupts a discarded loader when switching tracks or seeking.
            // That is cancellation, not a broken subtitle and must not retune video.
            if(Thread.currentThread().isInterrupted()||cancelled(error))throw error;
            android.util.Log.w("DaenyxTV","Optional subtitle download failed",error);captionFailure.accept(spec.uri);bytes="WEBVTT\n\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        active=new ByteArrayDataSource(bytes);
        return active.open(spec.buildUpon().setPosition(Math.min(spec.position,bytes.length)).setLength(C.LENGTH_UNSET).build());
    }
    private static byte[] download(DataSpec spec)throws IOException{
        HttpDataSource caption=new DefaultHttpDataSource.Factory().setConnectTimeoutMs(10000).setReadTimeoutMs(25000).createDataSource();
        try{
            caption.open(spec.buildUpon().setPosition(0).setLength(C.LENGTH_UNSET).build());
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int count;
            while((count=caption.read(buffer,0,buffer.length))!=C.RESULT_END_OF_INPUT){if(out.size()+count>4*1024*1024)throw new IOException("Subtitle exceeds 4 MiB");out.write(buffer,0,count);}
            byte[] bytes=out.toByteArray();
            if(bytes.length==0)throw new IOException("Empty subtitle response");
            return bytes;
        }
        finally{try{caption.close();}catch(IOException ignored){}}
    }
    private static boolean transientFailure(IOException error){for(Throwable cause=error;cause!=null;cause=cause.getCause()){if(cause instanceof java.net.SocketTimeoutException||cause instanceof java.net.ConnectException)return true;if(cause instanceof HttpDataSource.InvalidResponseCodeException)return ((HttpDataSource.InvalidResponseCodeException)cause).responseCode>=500;}return false;}
    private static boolean cancelled(IOException error){for(Throwable cause=error;cause!=null;cause=cause.getCause())if(cause instanceof InterruptedIOException&&!(cause instanceof java.net.SocketTimeoutException)&&cause.getMessage()!=null&&cause.getMessage().toLowerCase(Locale.ROOT).contains("interrupt"))return true;return false;}
    public int read(byte[] b,int offset,int length)throws IOException{return active.read(b,offset,length);}
    public Uri getUri(){return active.getUri();}
    public Map<String,List<String>> getResponseHeaders(){return active.getResponseHeaders();}
    public void close()throws IOException{active.close();}
}

