package chronicles.expansion;
import net.minecraft.nbt.CompoundTag;
public class Oath090 {
 public static void main(String[] args){
   if(!Oath090.class.desiredAssertionStatus())throw new IllegalStateException("Run with -ea");
   var d=new CompoundTag();
   for(int i=0;i<9;i++){
     assert KingdomStory.finish(d,i);
     d=d.m_6426_();
     assert !KingdomStory.finish(d,i);
   }
   assert d.m_128451_("side")==511;
   for(int i=0;i<7;i++){
      assert !KingdomStory.met(i,0,0,false,false,false);
      assert KingdomStory.met(i,2,2,true,true,true);
      assert Relics.COLOR[i]!=0;
   }
   assert !KingdomStory.met(7,3,3,true,true,true);
   assert !KingdomStory.met(5,2,1,true,true,true);
   assert !KingdomStory.met(4,2,2,true,false,true);
   assert Relics.tier("apotheosis:mythic")==5&&Relics.tier("ancient")==6&&Relics.tier("unknown")==-1;
   System.out.println("PASS seven gates, end condition, settlement and boss gates, 9 one-time flags across NBT copies, rarity");
 }
}
