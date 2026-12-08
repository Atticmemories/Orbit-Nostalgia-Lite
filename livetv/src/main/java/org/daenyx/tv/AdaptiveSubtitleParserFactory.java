package org.daenyx.tv;

import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.Consumer;
import androidx.media3.extractor.text.*;
import java.nio.charset.StandardCharsets;

/** The watch proxy may convert ASS to VTT while retaining the original codec label. */
@androidx.media3.common.util.UnstableApi
final class AdaptiveSubtitleParserFactory implements SubtitleParser.Factory {
    private final DefaultSubtitleParserFactory defaults=new DefaultSubtitleParserFactory();
    private boolean adaptive(Format f){return f.id!=null&&f.id.startsWith("server-sub-");}
    public boolean supportsFormat(Format f){return adaptive(f)||defaults.supportsFormat(f);}
    public int getCueReplacementBehavior(Format f){return defaults.getCueReplacementBehavior(f);}
    public SubtitleParser create(Format f){return adaptive(f)?new AdaptiveParser():defaults.create(f);}
    static @androidx.media3.common.util.UnstableApi
final class AdaptiveParser implements SubtitleParser {
        public int getCueReplacementBehavior(){return androidx.media3.extractor.text.webvtt.WebvttParser.CUE_REPLACEMENT_BEHAVIOR;}
        public void parse(byte[] data,int offset,int length,OutputOptions options,Consumer<CuesWithTiming> output){
            try{
                java.nio.charset.Charset charset=length>=2&&((data[offset]==(byte)0xFF&&data[offset+1]==(byte)0xFE)||(data[offset]==(byte)0xFE&&data[offset+1]==(byte)0xFF))?StandardCharsets.UTF_16:StandardCharsets.UTF_8;
                String text=new String(data,offset,length,charset).replace("\uFEFF","");
                SubtitleParser parser;
                if(text.trim().startsWith("WEBVTT")){
                    // Some server ASS-to-VTT conversions leave literal positioning/karaoke tags.
                    text=text.replaceAll("\\{\\\\[^}]*\\}","");
                    parser=new androidx.media3.extractor.text.webvtt.WebvttParser();
                }else if(text.contains("[Script Info]")||text.contains("[Events]")){
                    parser=new androidx.media3.extractor.text.ssa.SsaParser();
                }else if(text.contains("<tt ")||text.contains("<tt>")||text.contains("<tt:")){
                    parser=new androidx.media3.extractor.text.ttml.TtmlParser();
                }else if(text.contains("-->")){
                    parser=new androidx.media3.extractor.text.subrip.SubripParser();
                }else{android.util.Log.w("DaenyxTV","Subtitle response is not a supported text format");return;}
                byte[] bytes=text.getBytes(StandardCharsets.UTF_8);parser.parse(bytes,0,bytes.length,options,output);
            }catch(RuntimeException error){android.util.Log.w("DaenyxTV","Ignoring malformed optional subtitle instead of restarting video",error);}
        }
    }
}

