import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.util.Random;
class Mist {
 static double ease(double x){return x*x*(3-2*x);}
 static double mix(double a,double b,double t){return a+(b-a)*ease(t);}
 public static void main(String[] args)throws Exception{
    var rng=new Random(950); var out=new BufferedImage(768,192,2);
    double[][] field=new double[768][192];
    for(int octave=0;octave<7;octave++){
      int d=128>>octave;
      double[][] v=new double[768/d+2][384/d+2];
      for(var row:v)for(int i=0;i<row.length;i++)row[i]=rng.nextDouble()-.48;
      for(int x=0;x<768;x++)for(int y=0;y<192;y++){
        int i=x/d,j=2*y/d;double a=(x%d)/(double)d,b=((2*y)%d)/(double)d;
        field[x][y]+=Math.pow(.59,octave)*mix(mix(v[i][j],v[i+1][j],a),mix(v[i][j+1],v[i+1][j+1],a),b);
      }
    }
    for(int x=0;x<768;x++)for(int y=0;y<192;y++){
      double k=Math.max(0,field[x][y]+.19)*Math.pow(Math.sin(Math.PI*y/192),2);
      out.setRGB(x,y,((int)Math.min(90,k*110)<<24)|0xb1bbcd);
    }
    ImageIO.write(out,"png",new File(args[0]));
 }
}
