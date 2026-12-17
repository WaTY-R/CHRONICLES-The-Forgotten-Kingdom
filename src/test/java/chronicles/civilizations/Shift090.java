package chronicles.civilizations;
import java.util.Arrays;
public final class Shift090{
 public static void main(String[] args){
    for(int stock:new int[]{0,4,5,6,4095,4096})for(int mat:new int[]{0,4095,4096})
     for(int crop=0;crop<=10;crop++)for(int farmers=0;farmers<=3;farmers++)
      for(int craft=0;craft<2;craft++)for(int flags=0;flags<4;flags++){
       int[] r=Frontier.output(crop,farmers,craft,(flags&1)>0,(flags&2)>0,stock,mat);
       assert r[0]+stock>=0&&r[0]+stock<=4096&&r[1]+mat<=4096;
       if(flags<2)assert Arrays.equals(r,new int[]{0,0});
       if(craft==0||flags!=3)assert r[1]==0;
       assert r[0]+r[1]<=Math.min(crop/2,farmers*2);
      }
    System.out.println("PASS 6336 production configurations, limits, worker and warehouse prerequisites");
 }
}
