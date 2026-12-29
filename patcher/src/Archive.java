package dev.zmihasil.moonpatcher;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

public final class Archive extends ContentProvider {
 static final Uri URI=Uri.parse("content://dev.zmihasil.moonpatcher.apk/Moontok.apk");
 static final String TYPE="application/vnd.android.package-archive";
 public boolean onCreate(){return true;}
 public String getType(Uri u){return URI.equals(u)?TYPE:null;}
 public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
  if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(Updates.apk(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){
  if(!URI.equals(u))return null;
  String[] keys=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
  MatrixCursor result=new MatrixCursor(keys);
  MatrixCursor.RowBuilder row=result.newRow();
  for(String k:keys){
   if(OpenableColumns.SIZE.equals(k))row.add(Updates.apk(getContext()).length());
   else if(OpenableColumns.DISPLAY_NAME.equals(k))row.add("Moontok.apk");
   else row.add(null);
  }
  return result;
 }
 public Uri insert(Uri u,ContentValues v){return null;}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
