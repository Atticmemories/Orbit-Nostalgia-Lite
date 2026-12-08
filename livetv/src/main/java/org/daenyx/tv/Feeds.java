package org.daenyx.tv;

import android.util.Xml;
import org.xmlpull.v1.XmlPullParser;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;

/** Read-only M3U/XMLTV integration. No server configuration APIs are used. */
public final class Feeds {
    public static class Programme {
        public long start, stop;
        public String title = "", description = "", episode="", subtitle="", year="", category="", artwork="";
        public String details(){return String.join("  •  ",java.util.stream.Stream.of(episode,year.length()>=4?year.substring(0,4):year,category).filter(v->!v.isEmpty()).toArray(String[]::new));}
    }
    public static class Channel {
        public String id = "", number = "", name = "", logo = "", url = "";
        public final List<Programme> programmes = new ArrayList<>();
        public Programme now(long time) { for (Programme p : programmes) if (p.start <= time && p.stop > time) return p; return null; }
        public Programme next(long time) { for (Programme p : programmes) if (p.start > time) return p; return null; }
    }
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)=\"([^\"]*)\"");
    public static String resolve(String base, String value) throws Exception {
        URL u = new URL(new URL(base), value);
        if (!u.getProtocol().equals("http") && !u.getProtocol().equals("https")) throw new IOException("Only HTTP/HTTPS URLs are supported");
        return u.toString();
    }
    public static byte[] download(String url, int maximum) throws Exception {
        return download(url,maximum,8000,15000);
    }
    static byte[] download(String url, int maximum,int connectTimeout,int readTimeout) throws Exception {
        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Request cancelled");
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(connectTimeout); c.setReadTimeout(readTimeout);
        c.setRequestProperty("User-Agent", "DaenyxRetroTV/0.2");
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("Server returned HTTP " + code);
            try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) != -1) { if(Thread.currentThread().isInterrupted())throw new InterruptedIOException("Request cancelled"); if (out.size() + n > maximum) throw new IOException("Feed exceeds safe size limit"); out.write(buffer, 0, n); }
                return out.toByteArray();
            }
        } finally { c.disconnect(); }
    }
    public static List<Channel> playlist(byte[] bytes, String base) throws Exception {
        List<Channel> result = new ArrayList<>(); Channel pending = null;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(bytes), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("#EXTINF:")) {
                    pending = new Channel(); Map<String,String> attrs = new HashMap<>();
                    Matcher m = ATTRIBUTE.matcher(line); while(m.find()) attrs.put(m.group(1),m.group(2));
                    pending.id = attrs.getOrDefault("tvg-id", ""); pending.number = attrs.getOrDefault("tvg-chno", pending.id);
                    boolean quoted = false; int comma = -1;
                    for(int i=0;i<line.length();i++){ if(line.charAt(i)=='"') quoted=!quoted; if(line.charAt(i)==','&&!quoted){comma=i;break;} }
                    pending.name = comma >= 0 ? line.substring(comma+1) : attrs.getOrDefault("tvg-name",pending.id);
                    String logo = attrs.getOrDefault("tvg-logo", ""); pending.logo = logo.isEmpty() ? "" : resolve(base, logo);
                } else if (!line.isEmpty() && !line.startsWith("#") && pending != null) {
                    pending.url = resolve(base, line); result.add(pending); pending = null;
                    if(result.size()>2000) throw new IOException("Too many channels");
                }
            }
        }
        if(result.isEmpty()) throw new IOException("The playlist contains no playable channels");
        return result;
    }
    public static long timestamp(String value) {
        if(value==null) return 0;
        try {
            String s=value.trim(); SimpleDateFormat f=new SimpleDateFormat(s.length()>14 ? "yyyyMMddHHmmss Z" : "yyyyMMddHHmmss",Locale.US);
            f.setLenient(false); f.setTimeZone(TimeZone.getTimeZone("UTC")); return f.parse(s).getTime();
        } catch(Exception e) { return 0; }
    }
    public static void guide(byte[] data, List<Channel> channels) throws Exception {
        guide(data,channels,System.currentTimeMillis()-3600000,Long.MAX_VALUE);
    }
    public static void guide(byte[] data, List<Channel> channels,long cutoff,long horizon) throws Exception {
        Map<String,Channel> byId=new HashMap<>(); for(Channel c:channels)byId.put(c.id,c);
        XmlPullParser p=Xml.newPullParser(); p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,false);
        p.setInput(new ByteArrayInputStream(data),"UTF-8");
        Programme item=null; Channel channel=null;
        for(int event=p.getEventType();event!=XmlPullParser.END_DOCUMENT;event=p.next()) {
            if(event==XmlPullParser.DOCDECL)throw new IOException("XML entities are not supported");
            if(event==XmlPullParser.START_TAG){
                String tag=p.getName();
                if(tag.equals("programme")) { channel=byId.get(p.getAttributeValue(null,"channel")); item=new Programme(); item.start=timestamp(p.getAttributeValue(null,"start"));item.stop=timestamp(p.getAttributeValue(null,"stop")); }
                else if(item!=null && tag.equals("title"))item.title=p.nextText();
                else if(item!=null && tag.equals("icon")){String art=p.getAttributeValue(null,"src");if(art!=null&&(art.startsWith("http://")||art.startsWith("https://")))item.artwork=art;}
                else if(item!=null && tag.equals("sub-title"))item.subtitle=p.nextText();
                else if(item!=null && tag.equals("date"))item.year=p.nextText();
                else if(item!=null && tag.equals("category"))item.category=p.nextText();
                else if(item!=null && tag.equals("episode-num")){String system=p.getAttributeValue(null,"system"),value=p.nextText();if("onscreen".equals(system))item.episode=value;else if("xmltv_ns".equals(system)&&item.episode.isEmpty()){try{String[] n=value.split("\\.");item.episode="S"+(Integer.parseInt(n[0])+1)+"E"+(Integer.parseInt(n[1])+1);}catch(Exception ignored){}}}
                else if(item!=null && tag.equals("desc"))item.description=p.nextText();
            } else if(event==XmlPullParser.END_TAG && p.getName().equals("programme")) {
                if(channel!=null && item!=null && item.stop>cutoff && item.start<horizon && item.stop>item.start && channel.programmes.size()<500)channel.programmes.add(item);
                item=null;channel=null;
            }
        }
        for(Channel c:channels)c.programmes.sort(Comparator.comparingLong(v->v.start));
    }
}
