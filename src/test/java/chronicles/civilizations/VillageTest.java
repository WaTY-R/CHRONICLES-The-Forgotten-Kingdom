package chronicles.civilizations;
public class VillageTest {
    public static void main(String[] args) {
        if (!VillageTest.class.desiredAssertionStatus()) throw new IllegalStateException("Run with java -ea");
        Village family=new Village();
        family.census(3,1,1,0);family.food=15;
        assert !family.canFeed(2,1)&&!family.canFeed(0,0)&&family.canFeed(1,1);
        family.food--;assert !family.canFeed(1,1);
        Village v=new Village();
        v.census(8,3,2,2);v.advance(6000);assert v.food==0;
        v.registered=true; v.advance(5999); assert v.food==0;
        v.advance(6000); assert v.food==8 && v.materials==6;
        v.advance(6000);assert v.food==8;
        v.paused=true;v.advance(60000);assert v.cycles==1;
        v.paused=false;v.last=60000;v.advance(61000);assert v.cycles==1;
        v.advance(60000000);assert v.cycles==5;
        v.advance(60000000);assert v.cycles==5;
        v.census(80,10,23,20);
        int mask=1;
        for(int i=0;i<10000;i++){v.advance(v.last+6000);mask|=1<<v.rank();}
        assert (mask & 16)>0 && v.reserve<=4096 && v.food<=4096 && v.materials<=4096;
        v.census(0,0,0,0);int previous=v.food;v.advance(v.last+6000);assert previous==v.food;
        v.census(999,400,200,999);assert v.people==96 && v.artisans==0;
        System.out.println("PASS: no anchor, cadence, food, materials, pause, bounded catch-up, caps, empty census, population, top rank");
    }
}
