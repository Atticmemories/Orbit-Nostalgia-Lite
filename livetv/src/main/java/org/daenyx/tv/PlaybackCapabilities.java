package org.daenyx.tv;

import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import java.util.*;

/** Advertise decoders actually present on this TV, rather than assuming HEVC support. */
@androidx.media3.common.util.UnstableApi
final class PlaybackCapabilities {
    static String caps(boolean software){
        List<String> caps=new ArrayList<>(Arrays.asList("h264","aac","mkv","webm"));
        String[][] optional={{"hevc","video/hevc"},{"vp9","video/x-vnd.on2.vp9"},{"av1","video/av01"},{"flac","audio/flac"},{"opus","audio/opus"},{"ac3","audio/ac3"},{"eac3","audio/eac3"},{"dts","audio/vnd.dts"}};
        for(String[] option:optional)try{for(MediaCodecInfo decoder:MediaCodecSelector.DEFAULT.getDecoderInfos(option[1],false,false))if(option[1].startsWith("video/")?(software?decoder.softwareOnly:decoder.hardwareAccelerated):true){caps.add(option[0]);break;}}catch(Exception ignored){}
        return String.join(",",caps);
    }
    static List<MediaCodecInfo> decoders(String mime,boolean secure,boolean tunneling,boolean software)throws androidx.media3.exoplayer.mediacodec.MediaCodecUtil.DecoderQueryException{
        List<MediaCodecInfo> all=MediaCodecSelector.DEFAULT.getDecoderInfos(mime,secure,tunneling);
        if(!mime.startsWith("video/"))return all;
        List<MediaCodecInfo> selected=new ArrayList<>();for(MediaCodecInfo codec:all)if(software?codec.softwareOnly:codec.hardwareAccelerated)selected.add(codec);
        // Virtual devices have no video hardware; keep emulator verification usable.
        if(!software&&selected.isEmpty()&&(android.os.Build.HARDWARE.equals("ranchu")||android.os.Build.HARDWARE.equals("goldfish")))return all;
        // Never quietly select the same broken hardware path in software mode.
        return selected;
    }
    static int bufferBytes(long heapBytes){return (int)Math.max(6*1024*1024L,Math.min(24*1024*1024L,heapBytes/8));}
}
