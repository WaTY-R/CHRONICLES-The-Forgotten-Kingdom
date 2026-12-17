package chronicles.civilizations;
import net.minecraft.nbt.CompoundTag;
public class RealmTest {
    public static void main(String[] args){
        CompoundTag old=new CompoundTag();
        old.m_128379_("registered",true);old.m_128405_("food",36);
        old.m_128356_("position",(-89L<<38)|((-106L&0x3ffffffL)<<12)|(-14&4095));
        Realm r=Realm.read(old);
        var a=r.at(-89,-14,-106);
        assert a!=null&&a.v.food==36&&a.contains(-57,-14,-106)&&!a.contains(-56,-14,-106);
        assert r.register(-25,64,-106,0)==null;
        var b=r.register(12,64,3,0);
        assert !a.id.equals(b.id)&&!a.name.equals(b.name);
        a.configure(0,200,true);b.configure(0,200,false);b.v.census(80,10,23,20);
        int mask=1;
        for(int t=1;t<=60000;t++){
            Realm.Town item=r.next(); item.step(t);mask|=1<<b.v.rank();
        }
        assert mask==31&&a.v.food==36&&a.v.cycles==0&&b.v.cycles==300;
        assert b.v.food<=4096&&b.v.materials<=4096&&b.v.reserve<=4096;
        var copy=Realm.read(r.save(new CompoundTag()));
        assert copy.towns.size()==2 && copy.towns.get(0).id.equals(a.id)&&copy.towns.get(0).v.paused;
        assert copy.towns.get(1).history.equals(b.history)&&copy.towns.get(1).v.food==b.v.food;
        for(int i=2;i<Realm.MAX;i++)assert r.register(100*i,64,0,1)!=null;
        assert r.register(999999,0,3,1)==null;
        assert r.towns.stream().map(t->t.name).distinct().count()==256;
        Blueprint.Inspector empty=(x,y,z)->y==63?"minecraft:stone":"minecraft:air";
        assert Blueprint.valid(b,12,64,3,0,empty);
        assert !Blueprint.valid(b,44,64,3,0,empty);
        for(String hazard:new String[]{"minecraft:chest","minecraft:water","minecraft:glass","minecraft:torch","blocked"}){
            assert !Blueprint.valid(b,12,64,3,0,(x,y,z)->(x==12&&y==65&&z==3)?hazard:empty.get(x,y,z));
        }
        assert !Blueprint.valid(b,12,64,3,1,empty);
        assert Blueprint.valid(b,12,64,3,1,(x,y,z)->(x==11&&y==64&&z==2)?"minecraft:dark_oak_log":empty.get(x,y,z));
        b.built=1;b.owner=java.util.UUID.randomUUID().toString();b.px=12;
        var rebuilt=Realm.read(r.save(new CompoundTag())).towns.get(1);
        assert rebuilt.built==1&&rebuilt.owner.equals(b.owner)&&rebuilt.px==12;
        Realm routes=new Realm();var west=routes.register(0,60,0,0);var east=routes.register(80,61,0,0);
        west.v.census(5,2,1,1);east.v.census(5,2,2,0);west.v.materials=20;east.v.food=40;
        var trader=java.util.UUID.randomUUID();assert !routes.exchange.depart(trader,west,east,9,false)&&routes.exchange.trips.isEmpty();
        assert routes.exchange.depart(trader,west,east,10,true);
        var extra=routes.register(160,60,0,0);
        extra.v.census(3,1,1,0);extra.v.food=30;
        var pause=Realm.read(routes.save(new CompoundTag()));
        var leg=pause.exchange.trips.get(trader);
        assert leg.suspend(100);
        assert !leg.suspend(30100);
        assert !pause.exchange.arrive(trader,pause.towns.get(0),pause.towns.get(1),30200);
        var restored=Realm.read(pause.save(new CompoundTag()));
        leg=restored.exchange.trips.get(trader);
        assert !leg.expired(30200) && leg.expired(200000);
        assert !leg.expired(100+7*Exchange.JOURNEY);
        assert leg.expired(101+7*Exchange.JOURNEY) && leg.expired(99);
        leg.resume(30200);
        assert leg.start==30110 && !leg.expired(30200);
        assert restored.exchange.arrive(trader,restored.towns.get(0),restored.towns.get(1),30200);
        assert !restored.exchange.arrive(trader,restored.towns.get(0),restored.towns.get(1),30500);
        assert restored.towns.get(2).v.food==30&&restored.towns.get(2).deals==0;
        var legacy=routes.save(new CompoundTag());
        var tripNbt=legacy.m_128469_("journeys");
        String row=tripNbt.m_128461_(trader.toString());
        tripNbt.m_128359_(trader.toString(),row.substring(0,row.lastIndexOf(',')));
        assert Realm.read(legacy).exchange.trips.get(trader).suspended==-1;
        System.out.println("PASS suspended trip, restart, single exchange, third town isolated, legacy trip");
        for(String suffix:new String[]{",",",-2",",9",",999999",",0,0"}){
            tripNbt.m_128359_(trader.toString(),row.substring(0,row.lastIndexOf(','))+suffix);
            assert Realm.read(legacy).exchange.trips.isEmpty();
        }
        var delayed=Realm.read(routes.save(new CompoundTag()));
        var pending=delayed.exchange.trips.get(trader);
        pending.next=pending.start+Exchange.JOURNEY-1+Exchange.MAX_RETRY;
        var retry=Realm.read(delayed.save(new CompoundTag())).exchange.trips.get(trader);
        assert retry!=null && !retry.expired(24009) && retry.expired(retry.next);
        var home=restored.exchange.trips.get(trader);
        assert home.back && home.suspend(30400);
        var returning=Realm.read(restored.save(new CompoundTag()));
        returning.exchange.trips.get(trader).resume(60400);
        assert returning.exchange.arrive(trader,returning.towns.get(1),returning.towns.get(0),60400);
        assert returning.exchange.trips.isEmpty() && returning.towns.get(0).deals==1;
        assert returning.towns.get(1).v.food==38 && returning.towns.get(0).v.materials==19;
        System.out.println("PASS retry deadline, clock rollback, corrupt rows, suspended return without barter");
        var resumed=Realm.read(routes.save(new CompoundTag()));
        west=resumed.towns.get(0);east=resumed.towns.get(1);
        assert !resumed.exchange.arrive(trader,east,west,11);
        assert resumed.exchange.arrive(trader,west,east,200);
        var savedBack=Realm.read(resumed.save(new CompoundTag()));
        assert !savedBack.exchange.arrive(trader,west,east,400);
        assert savedBack.exchange.arrive(trader,savedBack.towns.get(1),savedBack.towns.get(0),401);
        assert savedBack.exchange.trips.isEmpty()&&savedBack.towns.get(0).deals==1;
        assert west.v.materials==19&&east.v.food==38&&west.deals==1;
        assert !Exchange.barter(west,east,201);
        west.closed=true;assert !Exchange.barter(west,east,7000);west.closed=false;
        assert Exchange.barter(east,west,7000)&&Exchange.barter(west,east,14000);
        assert Exchange.relationship(east,west).startsWith("торговый союз");
        assert west.v.food+east.v.food==40&&west.v.materials+east.v.materials==20;
        System.out.println("PASS persisted route, real arrival condition, no duplicates, cooldown, embargo, alliance, conservation");
        System.out.println("PASS boundaries, chest, water, glass, torch, occupied, missing prefix, partial template NBT");
        System.out.println("PASS migration negative XYZ, radius, overlap, pause, 2 independent towns, 300 cycles, 5 ranks, resource caps, UUID/history/NBT roundtrip, 256 unique names");
    }
}
