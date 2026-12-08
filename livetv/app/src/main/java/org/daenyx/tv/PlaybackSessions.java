package org.daenyx.tv;

import android.net.Uri;
import java.net.*;
import java.util.concurrent.*;

/** Stop only this playback's encoder, including a late in-flight startup. */
final class PlaybackSessions {
    private final ScheduledThreadPoolExecutor work=new ScheduledThreadPoolExecutor(2);
    void stop(String base,String viewer){
        if(viewer==null||viewer.isEmpty())return;
        for(int delay:new int[]{0,3,12})try{work.schedule(()->post(base,viewer),delay,TimeUnit.SECONDS);}catch(RejectedExecutionException ignored){}
    }
    private void post(String base,String viewer){
        HttpURLConnection c=null;
        try{String url=Uri.parse(base+"/api/watch/live-stop").buildUpon().appendQueryParameter("viewer",viewer).build().toString();c=(HttpURLConnection)new URL(url).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(1500);c.setReadTimeout(2000);c.setFixedLengthStreamingMode(0);c.setDoOutput(true);c.getOutputStream().close();c.getResponseCode();}catch(Exception ignored){}finally{if(c!=null)c.disconnect();}
    }
    void close(){work.shutdown();}
}
