package dev.zmihasil.moonpatcher;

import android.content.*;
import android.content.pm.*;
import android.net.*;
import java.util.zip.*;
import java.io.*;
import java.net.*;
import java.security.*;
import org.json.*;

final class Updates {
 static final String APP="com.zhiliaoapp.musically";
 static final String PIN="ef138bb3cacd3927fba90a138cbc18c1c5f402aa4c8f8fde52ced7fb8a0205ae";
 static final String API="https://api.github.com/repos/zmihasil-dev/Moontok/releases?per_page=30";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("updates",0);}
 static File apk(Context c){return new File(c.getFilesDir(),"Moontok.apk");}
 static String hex(byte[] b){
  StringBuilder s=new StringBuilder();
  for(byte v:b)s.append(Integer.toHexString((v&255)+256).substring(1));
  return s.toString();
 }
 static String read(InputStream is,int max)throws IOException{
  try(InputStream in=is;ByteArrayOutputStream o=new ByteArrayOutputStream()){
   byte[] b=new byte[8192];int n;
   while((n=in.read(b))!=-1){if(o.size()+n>max)throw new IOException();o.write(b,0,n);}
   return o.toString("UTF-8");
  }
 }
 static String inspect(Context c,File file)throws Exception{
  PackageManager pm=c.getPackageManager();
  PackageInfo p=file==null?pm.getPackageInfo(APP,64):pm.getPackageArchiveInfo(file.getPath(),64);
  if(p==null||!APP.equals(p.packageName)||p.signatures==null||p.signatures.length!=1||
     !PIN.equals(hex(MessageDigest.getInstance("SHA-256").digest(p.signatures[0].toByteArray()))))
   throw new IOException("Подпись не совпадает с Moontok");
  try(ZipFile zip=new ZipFile(file==null?p.applicationInfo.sourceDir:file.getPath());
      ZipInputStream in=new ZipInputStream(zip.getInputStream(zip.getEntry("assets/moontok/source.zip")))){
   ZipEntry e;
   while((e=in.getNextEntry())!=null)if("VERSION".equals(e.getName())){
    String result=MoonRelease.version(read(in,64).trim());
    if(!result.isEmpty())return result;
    break;
   }
  }
  throw new IOException("Не удалось определить версию Moontok");
 }
 static String installed(Context c)throws Exception{
  try{return inspect(c,null);}catch(PackageManager.NameNotFoundException ex){return "";}
 }
 static HttpURLConnection open(String url)throws Exception{
  for(int i=0;i<5;i++){
   URL u=new URL(url);
   if(!"https".equals(u.getProtocol())||!u.getHost().matches("api[.]github[.]com|github[.]com|release-assets[.]githubusercontent[.]com|objects[.]githubusercontent[.]com"))throw new IOException();
   HttpURLConnection h=(HttpURLConnection)u.openConnection();
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(15000);h.setReadTimeout(30000);
   h.setRequestProperty("User-Agent","MoonPatcher/1.0");h.setRequestProperty("Accept-Encoding","identity");
   int status=h.getResponseCode();
   if(status==200)return h;
   String next=h.getHeaderField("Location");h.disconnect();
   if(status<300||status>=400||next==null)throw new IOException("GitHub · HTTP "+status);
   url=new URL(u,next).toString();
  }
  throw new IOException();
 }
 static boolean wifi(Context c){
  ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
  NetworkCapabilities nc=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return nc!=null&&nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&!cm.isActiveNetworkMetered();
 }
 interface Progress {void show(String text);}
 static synchronized String check(Context c,boolean auto,Progress ui)throws Exception{
  SharedPreferences p=prefs(c);
  String current=installed(c);
  if(auto&&(!wifi(c)||current.isEmpty()||!p.getBoolean("auto",true)))return "Ожидаем Wi-Fi";
  if(!ready(c,current).isEmpty())return "Обновление готово";
  String best=current,url="",hash="";long size=0;
  HttpURLConnection api=open(API);JSONArray all;
  try{all=new JSONArray(read(api.getInputStream(),3000000));}finally{api.disconnect();}
  for(int i=0;i<all.length();i++){
   JSONObject r=all.getJSONObject(i);
   if(r.optBoolean("draft")||(r.optBoolean("prerelease")&&!p.getBoolean("beta",false)))continue;
   String tag=r.getString("tag_name"),v=MoonRelease.version(tag);
   if(MoonRelease.rank(v)<=MoonRelease.rank(best))continue;
   JSONArray assets=r.getJSONArray("assets");
   for(int j=0;j<assets.length();j++){
    JSONObject a=assets.getJSONObject(j);
    String u=a.optString("browser_download_url"),d=a.optString("digest");
    long n=a.optLong("size");
    if(MoonRelease.valid(tag,a.optString("name"),u,d,n)){
     best=v;url=u;hash=d.substring(7);size=n;break;
    }
   }
  }
  if(url.isEmpty())return "Новых подходящих выпусков нет";
  if(c.getFilesDir().getUsableSpace()<size+50000000)throw new IOException("Недостаточно места");
  File part=new File(c.getFilesDir(),"download.part.apk");
  MessageDigest sha=MessageDigest.getInstance("SHA-256");
  HttpURLConnection h=open(url);
  try{
   long total=0;int last=-1;
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(part)){
    byte[] buf=new byte[65536];int n;
    while((n=in.read(buf))!=-1){
     total+=n;if(total>size||Thread.currentThread().isInterrupted())throw new IOException();
     int percent=(int)(100*total/size);
     if(percent!=last){
      if(auto&&(!wifi(c)||!p.getBoolean("auto",true)))throw new InterruptedIOException();
      ui.show("Moontok "+best+"   ·   "+percent+" %");last=percent;
     }
     sha.update(buf,0,n);out.write(buf,0,n);
    }
   }
   ui.show("Проверяем подпись и файл…");
   if(total!=size||!hash.equals(hex(sha.digest()))||!best.equals(inspect(c,part))||
      MoonRelease.rank(best)<=MoonRelease.rank(installed(c)))throw new IOException("Проверка APK не пройдена");
   if(!part.renameTo(apk(c)))throw new IOException();
   p.edit().putString("ready",best).putString("sha",hash).putLong("size",size).commit();
   return "Готово к установке";
  }finally{h.disconnect();part.delete();}
 }
 static String ready(Context c,String current){
  SharedPreferences p=prefs(c);String v=p.getString("ready","");
  if(MoonRelease.rank(v)<=MoonRelease.rank(current)){
   if(!v.isEmpty()){apk(c).delete();p.edit().remove("ready").apply();}
   return "";
  }
  return apk(c).length()==p.getLong("size",-1)?v:"";
 }
 static synchronized void verify(Context c)throws Exception{
  String v=ready(c,installed(c));
  if(v.isEmpty()||!v.equals(inspect(c,apk(c))))throw new IOException();
  MessageDigest d=MessageDigest.getInstance("SHA-256");
  try(InputStream in=new FileInputStream(apk(c))){
   byte[] b=new byte[65536];int n;
   while((n=in.read(b))!=-1)d.update(b,0,n);
  }
  if(!hex(d.digest()).equals(prefs(c).getString("sha","")))throw new IOException();
 }
}
