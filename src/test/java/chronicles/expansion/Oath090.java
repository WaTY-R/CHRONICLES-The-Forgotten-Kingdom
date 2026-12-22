package chronicles.expansion;
import net.minecraft.nbt.CompoundTag;
public class Oath090 {
 public static void main(String[] args){
   if(!Oath090.class.desiredAssertionStatus())throw new IllegalStateException("Run with -ea");
   var d=new CompoundTag();
   assert KingdomStory.delivered(d,"food",1)&&!KingdomStory.delivered(d,"food",0);
   d.m_128405_("ore",2);
   assert !KingdomStory.delivered(d,"ore",2)&&KingdomStory.delivered(d,"ore",3);
   for(int mask=0;mask<64;mask++){
      for(int ch=0;ch<7;ch++){
          int count=(mask&1)==0?0:((mask&8)==0?1:2);
          int towns=(mask&2)==0?0:((mask&32)==0?1:2);
          boolean expected=switch(ch){
              case 0->count>0;case 1->towns>0;case 2->(mask&4)!=0;
              case 3->count>1;case 4->(mask&16)!=0;case 5->towns>1;default->true;
          };
          assert KingdomStory.met(ch,count,towns,(mask&4)!=0,(mask&16)!=0,true)==expected;
      }
   }
   for(int start=0;start<512;start++)for(int side=0;side<9;side++){
       var state=new CompoundTag();state.m_128405_("side",start);
       assert KingdomStory.finish(state,side)==((start&(1<<side))==0);
       assert !KingdomStory.finish(state.m_6426_(),side);
       assert state.m_128451_("side")== (start|(1<<side));
   }
   for(int i:new int[]{-1,9,32,Integer.MIN_VALUE})assert !KingdomStory.finish(d,i);
   assert d.m_128451_("side")==0;
   d.m_128405_("chapter",-1);
   assert KingdomStory.next(d).startsWith(KingdomStory.MAIN[0]);
   assert !KingdomStory.met(-1,2,2,true,true,true);
   for(int used=0;used<=64;used++)for(int mode=0;mode<4;mode++)
       assert SkillBonus.magic(used,(mode&2)!=0,(mode&1)!=0)==Math.min(64-used,new int[]{5,6,8,9}[mode]);
   for(int gain=1;gain<=500;gain++)for(int carry=0;carry<5;carry++)
       assert SkillBonus.eligible(100+gain,100,carry)==gain+carry;
   var peak=new CompoundTag();
   assert !SkillBonus.newPeak(peak,8)&&SkillBonus.newPeak(peak,10);
   assert !SkillBonus.newPeak(peak,10)&&!SkillBonus.newPeak(peak,0);
   assert !SkillBonus.newPeak(peak.m_6426_(),9)&&SkillBonus.newPeak(peak.m_6426_(),11);
   var legacyXp=new net.minecraft.nbt.CompoundTag();
   assert SkillBonus.eligible(200,SkillBonus.baseline(legacyXp),4)==0;
   legacyXp.m_128359_("baseline","0");
   assert SkillBonus.eligible(200,SkillBonus.baseline(legacyXp),4)==0;
   legacyXp.m_128405_("baseline",195);
   assert SkillBonus.eligible(200,SkillBonus.baseline(legacyXp),0)==5;
   assert SkillBonus.eligible(105,100,4)==9;
   assert SkillBonus.eligible(100,105,4)==0;
   assert SkillBonus.eligible(101,100,Integer.MAX_VALUE)==1;
   assert SkillBonus.eligible(101,-1,0)==0;
   assert SkillBonus.eligible(Integer.MAX_VALUE,0,0)==0;
   assert SkillBonus.eligible(900,0,4)==504;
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
