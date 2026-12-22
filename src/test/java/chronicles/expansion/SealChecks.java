package chronicles.expansion;
public class SealChecks {
 public static void main(String[] args){
    if(!SealChecks.class.desiredAssertionStatus())throw new IllegalStateException();
    for(int ch=0;ch<=7;ch++)for(int held=0;held<128;held++)for(int pending=0;pending<128;pending++){
        int grant=Relics.due(ch,pending,held);
        assert (grant&held)==0;
        assert (grant>>>ch)==0;
        assert Relics.due(ch,pending,held|grant)==0;
        for(int i=0;i<7;i++)assert ((grant&(1<<i))!=0)==(i<ch&&((pending&~held)&(1<<i))!=0);
    }
    for(int i=0;i<7;i++){
        assert Relics.matches("minecraft:"+Relics.ITEM[i],i);
        assert Relics.matches("chronicles_expansion:seal_"+i,i);
        assert !Relics.matches("minecraft:diamond",i);
    }
    assert !Relics.matches("minecraft:brick",-1);
    for(boolean legacy:new boolean[]{true,false}){
        assert !Relics.acceptsOwner("other","player",legacy);
        assert Relics.acceptsOwner("player","player",legacy);
        assert Relics.acceptsOwner("","player",legacy)==legacy;
    }
    System.out.println("PASS 131072 pending/held/chapter combinations, legacy and dedicated seal IDs");
 }
}
