package dev.zmihasil.moonpatcher;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class Home extends Activity {
 static final int MINT=0xff87eddb,WHITE=0xfff6fbfb,SOFT=0xffb0bfc9,BG=0xff091217;
 TextView status,current,action;LinearLayout root;
 boolean busy,permission;
 String ready="";
 int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color,int r){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;}
 TextView text(String s,int size,int color,int margin){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
  if(size>=20)v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);root.addView(v,lp);return v;
 }
 void toggle(String key,String title,boolean def){
  Switch s=new Switch(this);s.setText(title);s.setTextSize(16);s.setTextColor(WHITE);
  s.setMinHeight(dp(58));s.setChecked(Updates.prefs(this).getBoolean(key,def));
  s.setOnCheckedChangeListener((v,on)->{Updates.prefs(this).edit().putBoolean(key,on).apply();Check.schedule(this);});
  root.addView(s,-1,-2);
 }
 public void onCreate(Bundle b){
  super.onCreate(b);
  ScrollView sc=new ScrollView(this);sc.setBackgroundColor(BG);sc.setFitsSystemWindows(true);
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(24),dp(32),dp(24),dp(48));
  sc.addView(root);setContentView(sc);
  ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.moon);root.addView(icon,dp(72),dp(72));
  text("Moon Patcher",32,WHITE,20);
  current=text("Определяем версию…",17,MINT,6);
  status=text("Проверка обновлений",16,WHITE,28);status.setPadding(dp(18),dp(20),dp(18),dp(20));status.setBackground(bg(0xff17262f,18));
  action=text("Проверить и скачать",17,BG,14);action.setGravity(Gravity.CENTER);action.setMinHeight(dp(58));action.setBackground(bg(MINT,28));
  action.setOnClickListener(v->{
   if(busy)return;
   if(!ready.isEmpty()){install();return;}
   if(Updates.wifi(this))runCheck();
   else new AlertDialog.Builder(this).setTitle("Скачать без Wi-Fi?").setMessage("Размер обновления около 500 МБ. Может расходоваться мобильный трафик.")
    .setNegativeButton("Отмена",null).setPositiveButton("Продолжить",(d,w)->runCheck()).show();
  });
  text("Обновления",21,WHITE,32);
  toggle("auto","Автозагрузка по Wi-Fi",true);
  toggle("beta","Предварительные версии",false);
  text("Фоновая проверка примерно каждые 6 часов. Android может отложить её. Для установки откройте уведомление и подтвердите обновление.",15,SOFT,8);
  text("GitHub  ↗  zmihasil-dev / Moontok",15,MINT,26).setOnClickListener(v->{
   try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/zmihasil-dev/Moontok/releases")));}catch(Exception ignored){}
  });
  Check.schedule(this);
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&!Updates.prefs(this).getBoolean("asked",false)){
   Updates.prefs(this).edit().putBoolean("asked",true).apply();
   requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
  }
 }
 protected void onResume(){
  super.onResume();
  if(permission){permission=false;if(getPackageManager().canRequestPackageInstalls()){install();return;}}
  if(!busy)refresh(null);
 }
 void show(String s){runOnUiThread(()->status.setText(s));}
 void lock(boolean b){busy=b;action.setEnabled(!b);action.setAlpha(b?.55f:1f);}
 void refresh(String note){
  lock(true);
  new Thread(()->{
   try{
    String v=Updates.installed(this),r=Updates.ready(this,v);
    runOnUiThread(()->{
     ready=r;current.setText(v.isEmpty()?"Moontok не установлен":"Установлен Moontok "+v);
     action.setText(r.isEmpty()?"Проверить и скачать":"Установить Moontok "+r);
     status.setText(note!=null?note:!r.isEmpty()?"APK проверен и готов к установке":"Источник обновлений — GitHub Releases");
     lock(false);
    });
   }catch(Exception ex){runOnUiThread(()->{current.setText("Версия не определена");status.setText("Проверьте, что установлен именно Moontok с подписью разработчика.");busy=false;});}
  }).start();
 }
 void runCheck(){
  lock(true);show("Проверяем выпуски…");
  new Thread(()->{
   try{String result=Updates.check(this,false,this::show);runOnUiThread(()->refresh(result));}
   catch(Exception ex){runOnUiThread(()->refresh("Не удалось загрузить или проверить обновление. Попробуйте позже."));}
  }).start();
 }
 void install(){
  if(!getPackageManager().canRequestPackageInstalls()){
   try{permission=true;startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
   catch(Exception ex){permission=false;show("Разрешите установку из Moon Patcher в настройках Android.");}return;
  }
  lock(true);show("Проверяем файл перед установкой…");
  new Thread(()->{
   try{
    Updates.verify(this);
    runOnUiThread(()->{
     lock(false);
     try{startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Archive.URI,Archive.TYPE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));}
     catch(Exception e){show("Не удалось открыть установщик Android");}
    });
   }catch(Exception e){runOnUiThread(()->{Updates.apk(this).delete();refresh("Файл устарел или повреждён. Повторите проверку.");});}
  }).start();
 }
}
