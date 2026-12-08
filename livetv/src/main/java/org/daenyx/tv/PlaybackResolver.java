package org.daenyx.tv;

import android.net.Uri;
import androidx.media3.common.*;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Uses the server's observed watch/streams and watch/stream interfaces, with IPTV fallback. */
public final class PlaybackResolver {
    public static final class Track {
        public String id, language, title, url, codec;
        public boolean image, selected;
    }
    public static final class Result {
        public MediaItem item;
        public boolean enhanced;
        public boolean direct;
        public long startPositionMs;
        public String sourceVideoCodec="";
        public String burnedSubtitleId;
        public String note = "Continuous IPTV stream";
        public final List<Track> audio = new ArrayList<>(), subtitles = new ArrayList<>();
    }
    public static Result resolve(Feeds.Channel c, String base, boolean enhanced,
                                 String audioLanguage, String manualAudio,String imageSubtitle) throws Exception {
        return resolve(c,base,enhanced,audioLanguage,manualAudio,imageSubtitle,"en",false);
    }
    public static Result resolve(Feeds.Channel c, String base, boolean enhanced,
                                 String audioLanguage, String manualAudio,String imageSubtitle,String subtitleLanguage,boolean autoImage) throws Exception {
        return resolve(c,base,enhanced,audioLanguage,manualAudio,imageSubtitle,subtitleLanguage,autoImage,false);
    }
    public static Result resolve(Feeds.Channel c, String base, boolean enhanced,
                                 String audioLanguage, String manualAudio,String imageSubtitle,String subtitleLanguage,boolean autoImage,boolean serverCaptions) throws Exception {
        return resolve(c,base,enhanced,audioLanguage,manualAudio,imageSubtitle,subtitleLanguage,autoImage,serverCaptions,false,"h264,aac",false);
    }
    public static Result resolve(Feeds.Channel c, String base, boolean enhanced,
                                 String audioLanguage, String manualAudio,String imageSubtitle,String subtitleLanguage,boolean autoImage,boolean serverCaptions,boolean original,String caps,boolean allowDirect) throws Exception {
        return resolve(c,base,enhanced,audioLanguage,manualAudio,imageSubtitle,subtitleLanguage,autoImage,serverCaptions,original,caps,allowDirect,false,null);
    }
    public static Result resolve(Feeds.Channel c, String base, boolean enhanced,
                                 String audioLanguage, String manualAudio,String imageSubtitle,String subtitleLanguage,boolean autoImage,boolean serverCaptions,boolean original,String caps,boolean allowDirect,boolean tvSafe,String viewer) throws Exception {
        return resolve(c,base,enhanced,audioLanguage,manualAudio,imageSubtitle,subtitleLanguage,autoImage,serverCaptions,original,caps,allowDirect,tvSafe,viewer,false);
    }
    public static Result resolve(Feeds.Channel c,String base,boolean enhanced,String audioLanguage,String manualAudio,String imageSubtitle,String subtitleLanguage,boolean autoImage,boolean serverCaptions,boolean original,String caps,boolean allowDirect,boolean tvSafe,String viewer,boolean serverStereo)throws Exception{
        Result result=new Result();result.item=MediaItem.fromUri(c.url);
        Uri stream=Uri.parse(c.url), server=Uri.parse(base);
        String path=stream.getPath();
        if(!enhanced || !Objects.equals(stream.getHost(),server.getHost()) || path==null || !path.startsWith("/stream/"))return result;
        String stable=path.substring("/stream/".length());
        if(stable.isEmpty() || stable.contains("/"))return result;
        Uri.Builder query=Uri.parse(base+"/api/watch/streams/"+Uri.encode(stable)).buildUpon()
            .appendQueryParameter("audioLanguage",audioLanguage).appendQueryParameter("subtitleMode","off");
        // Preserve an explicitly selected profile from the playlist.
        String profile=stream.getQueryParameter("profileId");
        if(profile!=null)query.appendQueryParameter("profileId",profile);
        try{
            JSONObject tracks=new JSONObject(new String(Feeds.download(query.build().toString(),1024*1024,3000,4000),StandardCharsets.UTF_8));
            readTracks(tracks.optJSONArray("audio"),result.audio,base);
            readTracks(tracks.optJSONArray("subtitles"),result.subtitles,base);
        }catch(Exception error){android.util.Log.w("DaenyxTV","Source track enumeration failed; retaining source playback",error);}
        if(original&&allowDirect&&!serverCaptions&&!tvSafe&&!serverStereo){
            try{
                String fileLanguage=audioLanguage;for(Track t:result.audio)if(!t.language.isEmpty()){fileLanguage=t.language;if(t.title.toLowerCase(Locale.ROOT).contains("default"))break;}
                Uri.Builder probe=Uri.parse(base+"/api/watch/direct/"+Uri.encode(stable)).buildUpon()
                    .appendQueryParameter("caps",caps).appendQueryParameter("subtitleMode","off").appendQueryParameter("audioTrackSelection","file_default").appendQueryParameter("audioLanguage",fileLanguage);
                if(profile!=null)probe.appendQueryParameter("profileId",profile);
                JSONObject direct=new JSONObject(new String(Feeds.download(probe.build().toString(),1024*1024,3000,4000),StandardCharsets.UTF_8));
                String url=direct.optString("url","");
                if(direct.optBoolean("compatible")&&!url.isEmpty()){
                    String resolved=Feeds.resolve(base+"/",url);Uri target=Uri.parse(resolved);
                    // Only accept the server's own opaque media proxy, never saved upstream credentials.
                    if(Objects.equals(target.getHost(),server.getHost())&&Objects.equals(target.getScheme(),server.getScheme())&&target.getPort()==server.getPort()){
                        List<MediaItem.SubtitleConfiguration> external=new ArrayList<>();
                        for(Track t:result.subtitles)if(!t.image&&!t.url.isEmpty()&&t.title.toLowerCase(Locale.ROOT).contains("external"))external.add(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(t.url)).setId("server-sub-"+t.id).setLabel(t.title).setLanguage(t.language).setMimeType(MimeTypes.TEXT_VTT).build());
                        result.item=new MediaItem.Builder().setUri(resolved).setSubtitleConfigurations(external).build();
                        result.direct=true;result.enhanced=true;result.sourceVideoCodec=direct.optString("videoCodec","");result.startPositionMs=Math.max(0,Math.round(direct.optDouble("offsetSec",0)*1000));
                        result.note="Original file • native audio + subtitles";return result;
                    }
                }
            }catch(Exception error){android.util.Log.w("DaenyxTV","Direct source unavailable; trying source-resolution HLS");}
        }
        if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException("Tune cancelled");
        // Bitmap-only programmes have no native text track to select. Request server rendering.
        if(imageSubtitle==null&&autoImage){boolean text=false;Track image=null,preferred=null;for(Track t:result.subtitles){boolean language=languageMatches(t.language,subtitleLanguage);if(language&&!t.image&&!t.url.isEmpty())text=true;if(language&&(preferred==null||captionScore(t)>captionScore(preferred)))preferred=t;if(language&&t.image&&(image==null||captionScore(t)>captionScore(image)))image=t;}if(serverCaptions&&preferred!=null)imageSubtitle=preferred.id;else if(!text&&image!=null)imageSubtitle=image.id;}
        Uri.Builder media=Uri.parse(base+"/api/watch/stream/"+Uri.encode(stable)).buildUpon()
            .appendQueryParameter("subtitleMode",imageSubtitle==null?"off":"on").appendQueryParameter("subtitleStreamID",imageSubtitle==null?"0":imageSubtitle)
            .appendQueryParameter("caps",tvSafe?"h264,aac":original?caps:"h264,aac").appendQueryParameter("transcodeResolution",original?(tvSafe?"daenyx_tv_full":"original"):"720p_4000").appendQueryParameter("remoteTranscodeResolution",original?(tvSafe?"daenyx_tv_full":"original"):"720p_4000").appendQueryParameter("audioCodec","aac").appendQueryParameter("surroundSound","stereo");
        if(viewer!=null&&!viewer.isEmpty())media.appendQueryParameter("viewer",viewer);
        if(profile!=null)media.appendQueryParameter("profileId",profile);
        if(manualAudio!=null)media.appendQueryParameter("audioStreamID",manualAudio);
        else if(!audioLanguage.isEmpty())media.appendQueryParameter("audioLanguage",audioLanguage);
        List<MediaItem.SubtitleConfiguration> captions=new ArrayList<>();
        for(Track t:result.subtitles)if(imageSubtitle==null && !t.image && !t.url.isEmpty())captions.add(
            new MediaItem.SubtitleConfiguration.Builder(Uri.parse(t.url)).setId("server-sub-"+t.id)
                .setLabel(t.title).setLanguage(t.language).setMimeType(MimeTypes.TEXT_VTT).build());
        result.item=new MediaItem.Builder().setUri(media.build()).setMimeType(MimeTypes.APPLICATION_M3U8)
            .setSubtitleConfigurations(captions).build();
        result.burnedSubtitleId=imageSubtitle;
        result.enhanced=true;result.note=tvSafe?(imageSubtitle==null?"TV-safe H.264 • native captions":"TV-safe H.264 • rendered captions"):imageSubtitle==null?"Source audio + native captions":"Source audio + server-rendered subtitles";return result;
    }
    private static void readTracks(JSONArray array,List<Track> out,String base)throws Exception{
        if(array==null)return;
        for(int i=0;i<Math.min(array.length(),64);i++){
            JSONObject value=array.getJSONObject(i);Track t=new Track();t.id=value.optString("id");
            t.language=value.optString("languageCode",value.optString("language",""));
            t.title=value.optString("title",t.language);t.codec=value.optString("codec","");
            t.image=value.optBoolean("imageFormat")||isImageCodec(t.codec);t.selected=value.optBoolean("selected");
            String url=value.optString("url","");t.url=url.isEmpty()?"":Feeds.resolve(base+"/",url);out.add(t);
        }
    }
    static boolean isImageCodec(String codec){String c=codec.toLowerCase(Locale.ROOT);return c.contains("pgs")||c.contains("vobsub")||c.equals("dvd_subtitle")||c.equals("dvdsub")||c.equals("dvb_subtitle")||c.equals("dvbsub")||c.equals("xsub");}
    private static boolean languageMatches(String a,String b){if(a.equalsIgnoreCase(b))return true;try{return new Locale(a).getISO3Language().equalsIgnoreCase(new Locale(b).getISO3Language());}catch(Exception e){return false;}}
    private static int captionScore(Track t){String label=t.title.toLowerCase(Locale.ROOT);return (label.contains("full")||label.contains("dialogue")?8:0)+(label.contains("default")?2:0)-(label.contains("external")?4:0)-(label.contains("forced")||label.contains("sign")||label.contains("song")?12:0);}
}



