package dev.zmihasil.moonpatcher;

import java.util.regex.*;

final class MoonRelease {
    static final String REPO="https://github.com/zmihasil-dev/Moontok/releases/download/";
    static final long LIMIT=1024L*1024*1024;
    private static final Pattern TAG=Pattern.compile("(?i)(?:moontok[-_ ]?)?v?([0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6})");
    static String version(String tag){
        Matcher m=TAG.matcher(tag);
        return m.matches()?m.group(1):"";
    }
    static long rank(String v){
        if(version(v).isEmpty())return -1;
        long value=0;
        for(String part:version(v).split("\\."))value=value*1000000+Integer.parseInt(part);
        return value;
    }
    static boolean valid(String tag,String name,String url,String digest,long bytes){
        String v=version(tag);
        return !v.isEmpty() && name.equalsIgnoreCase("Moontok-"+v+".apk")
                && url.equals(REPO+tag+"/"+name) && bytes>0 && bytes<=LIMIT
                && digest.matches("sha256:[0-9a-f]{64}");
    }
}

