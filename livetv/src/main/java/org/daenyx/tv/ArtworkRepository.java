package org.daenyx.tv;

import android.graphics.*;
import android.os.*;
import android.util.LruCache;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** Shared bounded image loading; a broken logo must not become a request storm. */
final class ArtworkRepository {
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(4*1024*1024){protected int sizeOf(String key,Bitmap bitmap){return bitmap.getAllocationByteCount();}};
    private static final Map<String,List<Consumer<Bitmap>>> pending=new HashMap<>();
    private static final Map<String,Long> failures=new LinkedHashMap<String,Long>(64,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,Long> entry){return size()>128;}};
    private static final ThreadPoolExecutor workers=new ThreadPoolExecutor(2,2,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(32));
    static {workers.allowCoreThreadTimeOut(true);}
    static Bitmap cached(String url){return cache.get(url);}
    static void clear(){cache.evictAll();failures.clear();}
    static void load(String url,Consumer<Bitmap> callback){
        if(url==null||url.isEmpty()){callback.accept(null);return;}
        Bitmap hit=cache.get(url);if(hit!=null){callback.accept(hit);return;}
        Long retry=failures.get(url);if(retry!=null&&SystemClock.elapsedRealtime()<retry){callback.accept(null);return;}
        List<Consumer<Bitmap>> waiting=pending.get(url);if(waiting!=null){if(waiting.size()<64)waiting.add(callback);return;}
        waiting=new ArrayList<>();waiting.add(callback);pending.put(url,waiting);
        try{workers.execute(()->{Bitmap image=null;try{
            byte[] bytes=Feeds.download(url,2*1024*1024,2000,3000);
            BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
            if(options.outWidth<=0||options.outHeight<=0)throw new java.io.IOException("Unsupported image");
            options.inSampleSize=1;while(options.outWidth/options.inSampleSize>256||options.outHeight/options.inSampleSize>256)options.inSampleSize*=2;
            options.inJustDecodeBounds=false;image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
        }catch(Exception ignored){}Bitmap result=image;main.post(()->finish(url,result));});}
        catch(RejectedExecutionException full){finish(url,null);}
    }
    private static void finish(String url,Bitmap image){
        if(image!=null){cache.put(url,image);failures.remove(url);}else failures.put(url,SystemClock.elapsedRealtime()+30000);
        List<Consumer<Bitmap>> waiting=pending.remove(url);if(waiting!=null)for(Consumer<Bitmap> callback:waiting)callback.accept(image);
    }
}
