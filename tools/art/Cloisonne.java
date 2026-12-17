import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import javax.imageio.ImageIO;
import java.io.*;
class Cloisonne {
 static void write(BufferedImage im,String name)throws Exception{
    File f=new File("overlay095/assets/"+name+".png");f.getParentFile().mkdirs();ImageIO.write(im,"png",f);
 }
 static Color tone(int rgb,float m){
    return new Color(Math.min(255,(int)((rgb>>16&255)*m)),Math.min(255,(int)((rgb>>8&255)*m)),Math.min(255,(int)((rgb&255)*m)));
 }
 static BufferedImage mount(int rgb,int shape,boolean node){
    int n=node?96:72;
    var out=new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);
    var g=out.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    g.translate(n*.5,n*.5);g.scale(n/72.,n/72.);
    var edge=new Path2D.Double();
    double bevel=node?18:4+shape%4, d=node?30:33.8;
    edge.moveTo(-d+bevel,-d);edge.lineTo(d-bevel,-d);edge.lineTo(d,-d+bevel);edge.lineTo(d,d-bevel);edge.lineTo(d-bevel,d);edge.lineTo(-d+bevel,d);edge.lineTo(-d,d-bevel);edge.lineTo(-d,-d+bevel);edge.closePath();
    g.setColor(new Color(10,8,13,node?245:95));g.fill(edge);
    g.setStroke(new BasicStroke(4));g.setColor(new Color(23,17,19));g.draw(edge);
    g.setPaint(new GradientPaint(-20,-32,tone(rgb,1.4f),1,-17,tone(rgb,.36f),true));
    g.setStroke(new BasicStroke(2.5f));g.draw(edge);
    g.setStroke(new BasicStroke(.8f));g.setColor(tone(rgb,1.6f));g.draw(edge);
    for(int i=0;i<4;i++){
        g.rotate(Math.PI/2);
        int y=node?-30:-33,s=node?6:3;
        var petal=new Polygon(new int[]{-16,-s,0,s,16,s,0,-s},new int[]{y,y-1,y-s,y-1,y,y+1,y+s,y+1},8);
        g.setPaint(new GradientPaint(0,y-s,tone(rgb,1.6f),0,y+s,tone(rgb,.22f)));g.fill(petal);
        g.setColor(tone(rgb,1.25f));g.fillPolygon(new int[]{0,s/2,0,-s/2},new int[]{y-s+1,y,y+s-1,y},4);
        for(int j=0;j<shape%4;j++){
           int k=10+j*4;
           g.fillRect(k,y-1,2,3);g.fillRect(-k-2,y-1,2,3);
        }
        if(node&&shape==3){g.setColor(new Color(0xffe499));g.drawArc(-27,-27,54,54,25,41);}
    }
    g.dispose();return out;
 }
 public static void main(String[] args)throws Exception {
    String gui="chronicles_ui/textures/gui/";
    int[] grades={0x978f88,0x70bb83,0x759ce9,0xb479ea,0xf7af48,0xe42e46,0xe3f4ff};
    for(int i=0;i<7;i++)write(mount(grades[i],i,false),gui+"rank_"+i);
    write(mount(0x948b85,0,false),gui+"steel");write(mount(0xb99174,1,false),gui+"bezel");write(mount(0xeab061,2,false),gui+"relic");
    String[] states={"locked","available","affordable","unlocked"};
    for(String branch:"combat magic farming smithing mining survival".split(" "))
       for(int i=0;i<4;i++)write(mount(new int[]{0x625959,0xb1c3d1,0xea4937,0xf9bc54}[i],i,true),"veil_chronicles/textures/frames/"+branch+"_"+states[i]);
    var bars=new BufferedImage(1024,1024,2);
    var g=bars.createGraphics();
    for(int row=0;row<7;row++){
        int color=new int[]{0xb14865,0x446aa1,0xb5202e,0x559859,0xc58b36,0x875191,0xb3b4bc}[row];
        for(int fill=0;fill<2;fill++){
           int y=row*40+fill*20;
           g.setColor(new Color(0x1c1114));g.fillRoundRect(0,y,728,20,20,20);
           g.setPaint(new GradientPaint(0,y,new Color(0xf5ddaf),0,y+9,new Color(0x523c36),true));
           g.drawRoundRect(1,y+1,725,17,15,15);g.drawRoundRect(2,y+2,723,15,14,14);
           if(fill==1){
             g.setPaint(new GradientPaint(0,y+3,tone(color,1.55f),0,y+17,tone(color,.43f)));g.fillRoundRect(5,y+4,718,12,12,12);
           }
        }
    }
    for(int i=0;i<4;i++)for(int k=0;k<2;k++){
        int m=new int[]{6,10,12,20}[i],y=320+i*40+k*20;
        for(int j=1;j<m;j++){
          g.setColor(new Color(0x201116));g.fillRect(728*j/m,y+2,4,16);
          g.setColor(new Color(0xc7a786));g.fillRect(728*j/m,y+2,1,16);
        }
    }
    g.dispose();write(bars,"minecraft/textures/gui/bars");
 }
}
