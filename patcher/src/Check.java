package dev.zmihasil.moonpatcher;

import android.app.*;
import android.app.job.*;
import android.content.*;

public final class Check extends JobService {
 private volatile Thread task;
 static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  if(!Updates.prefs(c).getBoolean("auto",true)){js.cancel(10);return;}
  if(js.getPendingJob(10)==null)js.schedule(new JobInfo.Builder(10,new ComponentName(c,Check.class))
    .setPeriodic(6*3600000L).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).build());
 }
 public boolean onStartJob(JobParameters params){
  task=new Thread(()->{
   try{
    if(Updates.wifi(this)&&Updates.prefs(this).getBoolean("auto",true)){
     Updates.check(this,true,s->{});
     String v=Updates.ready(this,Updates.installed(this));
     if(!v.isEmpty()&&!v.equals(Updates.prefs(this).getString("notified",""))){
      NotificationManager m=getSystemService(NotificationManager.class);
      m.createNotificationChannel(new NotificationChannel("updates","Выпуски Moontok",NotificationManager.IMPORTANCE_DEFAULT));
      if(m.areNotificationsEnabled()){
       PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
       m.notify(10,new Notification.Builder(this,"updates").setSmallIcon(R.drawable.notice)
        .setContentTitle("Moontok "+v+" готов к установке").setContentText("Открыть Moon Patcher")
        .setContentIntent(open).setAutoCancel(true).addAction(new Notification.Action.Builder(
        android.graphics.drawable.Icon.createWithResource(this,R.drawable.notice),"Установить",open).build()).build());
       Updates.prefs(this).edit().putString("notified",v).apply();
      }
     }
    }
   }catch(Exception ignored){}finally{if(task==Thread.currentThread())jobFinished(params,false);}
  });
  task.start();return true;
 }
 public boolean onStopJob(JobParameters p){Thread t=task;task=null;if(t!=null)t.interrupt();return false;}
}
