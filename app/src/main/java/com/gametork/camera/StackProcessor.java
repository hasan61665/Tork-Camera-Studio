package com.gametork.camera;
import android.graphics.*;
import java.io.*;
import java.util.*;
/** Local multi-frame fusion. Rejects motion-heavy frames; no AI claims. */
final class StackProcessor {
 static int lum(int p){return (77*Color.red(p)+150*Color.green(p)+29*Color.blue(p))>>8;}
 static Bitmap decode(File f)throws IOException{return ImageDecoder.decodeBitmap(ImageDecoder.createSource(f),(d,i,s)->{d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int m=Math.max(i.getSize().getWidth(),i.getSize().getHeight());if(m>3072)d.setTargetSampleSize((m+3071)/3072);});}
 static Bitmap merge(List<File> files,boolean hdr)throws IOException{
  Bitmap ref=decode(files.get(hdr?files.size()/2:0));int w=ref.getWidth(),h=ref.getHeight();int[] base=new int[w*h];ref.getPixels(base,0,w,0,0,w,h);ref.recycle();
  ArrayList<int[]> frames=new ArrayList<>();frames.add(base);ArrayList<int[]> shifts=new ArrayList<>();shifts.add(new int[]{0,0});
  for(int k=0;k<files.size();k++){if(k==(hdr?files.size()/2:0))continue;Bitmap b=decode(files.get(k));if(b.getWidth()!=w||b.getHeight()!=h){b.recycle();continue;}int[] p=new int[w*h];b.getPixels(p,0,w,0,0,w,h);b.recycle();int[] shift=align(base,p,w,h);if(shift!=null){frames.add(p);shifts.add(shift);}}
  int[] out=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x,anchor=base[i],l=lum(anchor);double r=0,g=0,b=0,total=0;for(int k=0;k<frames.size();k++){int[] shift=shifts.get(k);int xx=x+shift[0],yy=y+shift[1];if(xx<0||xx>=w||yy<0||yy>=h)continue;int q=frames.get(k)[yy*w+xx],v=lum(q);double weight=hdr?Math.max(.03,1-Math.abs(v-128)/128.0):Math.abs(v-l)>45&&k>0?.05:1;r+=Color.red(q)*weight;g+=Color.green(q)*weight;b+=Color.blue(q)*weight;total+=weight;}double gain=hdr?1:1+0.65*(1-l/255.0);out[i]=Color.rgb(clamp(r/total*gain),clamp(g/total*gain),clamp(b/total*gain));}return Bitmap.createBitmap(out,w,h,Bitmap.Config.ARGB_8888);
 }
 static int clamp(double v){return (int)Math.max(0,Math.min(255,Math.round(v)));}
 static int[] align(int[] a,int[] b,int w,int h){int bestX=0,bestY=0;double best=Double.MAX_VALUE;int step=Math.max(12,Math.min(w,h)/75);for(int dy=-16;dy<=16;dy+=4)for(int dx=-16;dx<=16;dx+=4){double error=0;int n=0;for(int y=24;y<h-24;y+=step)for(int x=24;x<w-24;x+=step){int i=y*w+x,j=(y+dy)*w+x+dx;int va=lum(a[i+3])-lum(a[i-3]),vb=lum(b[j+3])-lum(b[j-3]);error+=Math.abs(va-vb);n++;}if(n>0&&error/n<best){best=error/n;bestX=dx;bestY=dy;}}return best>35?null:new int[]{bestX,bestY};}
}