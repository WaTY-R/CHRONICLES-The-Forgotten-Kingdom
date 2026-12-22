// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
public class VillageBench {
    static long run(int n,int rounds){
        var towns=new Village[n];
        for(int i=0;i<n;i++){
            Village v=towns[i]=new Village();
            v.registered=true;v.census(6+i%80,8,i%20,i%7);
        }
        long sum=0;
        for(int tick=1;tick<=rounds;tick++)for(Village v:towns){
            v.advance(tick*6000L);
            sum+=v.rank()+v.stage().length()+v.food+v.materials+v.reserve;
        }
        return sum;
    }
    public static void main(String[] args){
        var bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        long id=Thread.currentThread().getId();
        for(int n:new int[]{2,10,32,100}){
            long check=run(n,20000);
            long[] time=new long[7],bytes=new long[7];
            for(int i=0;i<7;i++){
                long mem=bean.getThreadAllocatedBytes(id),start=System.nanoTime();
                if(run(n,20000)!=check)throw new AssertionError();
                time[i]=System.nanoTime()-start;bytes[i]=bean.getThreadAllocatedBytes(id)-mem;
            }
            Arrays.sort(time);Arrays.sort(bytes);
            System.out.println(n+" "+time[3]+" "+bytes[3]+" "+check);
        }
    }
}
