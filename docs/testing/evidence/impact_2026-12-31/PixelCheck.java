import java.io.*;
import javax.imageio.ImageIO;
import java.util.*;
class PixelCheck {
 public static void main(String[] args) throws Exception {
  for (int t:new int[]{32,80,128,192,240,272,320,592,736}){
   var im=ImageIO.read(new File(args[0],"desktop-"+t+".png"));
   int count=0,delta=0,dim=0;
   long light=0,low=0;
   for(int y=0;y<180;y++)for(int x=0;x<180;x++){
    int miss=im.getRGB(x,y),phys=im.getRGB(x+180,y),muted=im.getRGB(x+540,y);
    if(miss!=phys)delta++;
    if((miss&0xffffff)!=0)count++;
    if((muted&0xffffff)!=0)dim++;
    light+=miss&255;low+=muted&255;
   }
   System.out.println(t+","+count+","+delta+","+dim+","+light+","+low);
  }
 }
}
