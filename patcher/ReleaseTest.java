package dev.zmihasil.moonpatcher;

import java.util.zip.*;
import java.util.Scanner;
import java.io.*;

public class ReleaseTest {
 static String read(String v)throws Exception{
  try(ZipFile a=new ZipFile("build/Moontok-"+v+".apk");ZipInputStream in=new ZipInputStream(a.getInputStream(a.getEntry("assets/moontok/source.zip")))){
   ZipEntry e;
   while((e=in.getNextEntry())!=null)if(e.getName().equals("VERSION"))return new Scanner(in).nextLine().trim();
   throw new AssertionError();
  }
 }
 public static void main(String[] args)throws Exception{
  String v=read("1.0.10"),prior=read("1.0.9"),t="v"+v,n="Moontok-"+v+".apk",u=MoonRelease.REPO+t+"/"+n,d="sha256:06d4d671e316c0cc0bbcacbedb92679e4c4ae4513e3d5a27edefba8f5b4f47e7";
  long size=new File("build/"+n).length();
  assert v.equals("1.0.10")&&prior.equals("1.0.9");
  assert MoonRelease.rank(v)>MoonRelease.rank(prior);
  assert MoonRelease.rank(t)==MoonRelease.rank(v);
  assert MoonRelease.rank("1.0.10-beta")==-1;
  assert MoonRelease.valid(t,n,u,d,size);
  assert !MoonRelease.valid(t,n,u.replace("zmihasil-dev","other"),d,size);
  assert !MoonRelease.valid(t,n,u,"",size);
  assert !MoonRelease.valid(t,n,u,d,0);
  assert !MoonRelease.valid(t,n,u,d,Long.MAX_VALUE);
  assert !MoonRelease.valid(t,"Moon-Patcher-1.0.0.apk",u,d,size);
  assert !MoonRelease.valid("v1.0.9",n,u,d,size);
  System.out.println("OK "+prior+" -> "+v+", tags, file, repository, digest and size checks");
 }
}
