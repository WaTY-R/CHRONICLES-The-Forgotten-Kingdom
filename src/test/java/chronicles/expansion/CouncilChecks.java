package chronicles.expansion;
import net.minecraft.nbt.CompoundTag;
public class CouncilChecks{
 public static void main(String[] args){
    if(!CouncilChecks.class.desiredAssertionStatus())throw new IllegalStateException();
    var d=new CompoundTag();
    assert KingdomStory.archive(d,"mineshaft",-40,3);
    assert !KingdomStory.archive(d,"mineshaft",-40,3);
    assert KingdomStory.archive(d,"mineshaft",-41,3);
    assert !KingdomStory.peace(d);
    d.m_128405_("side",2);
    assert KingdomStory.peace(d);
    assert KingdomStory.met(4,2,1,true,true,false);
    for(int flags=0;flags<512;flags++)for(int v=-1;v<4;v++){
       var m=new CompoundTag();m.m_128405_("side",flags);
       assert KingdomStory.reputation(flags)<=11;
       assert !KingdomStory.choose(m,v,true);
       m.m_128405_("chapter",6);
       assert !KingdomStory.choose(m,v,false);
       boolean allowed=(flags&131)!=0&&(v==0||v==1&&(flags&8)!=0||v==2&&(flags&128)!=0);
       assert KingdomStory.choose(m,v,true)==allowed;
       if(allowed){
           assert m.m_128451_("charter")==v+1;
           assert !KingdomStory.choose(m.m_6426_(),v,true);
           assert !KingdomStory.outcome(m).isBlank();
       }
    }
    System.out.println("PASS 2560 council cases, duplicate ruins, truce, saved outcome, reputation and invalid requests");
 }
}
