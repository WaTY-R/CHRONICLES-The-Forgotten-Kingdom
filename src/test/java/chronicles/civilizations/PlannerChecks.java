// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.District.*;
import chronicles.civilizations.Annex.Design;

final class PlannerChecks {
    static void run(){
        var realm=new Realm();
        var t=realm.register(0,60,0,0);
        var v=t.v;var p=t.planner;var d=t.district;
        assert p.choose(t,0)==null;
        v.census(4,2,1,1);v.materials=100;
        assert p.choose(t,0).kind()==Kind.FARM;
        v.food=100;
        assert p.choose(t,0).kind()==Kind.COTTAGE;
        v.materials=0;
        assert p.choose(t,0).cost()>0;
        assert CivilizationPlanner.skill("minecraft:mason",30)>CivilizationPlanner.skill("minecraft:toolsmith",2);
        assert CivilizationPlanner.skill("minecraft:none",0)>CivilizationPlanner.skill("minecraft:farmer",60);
        assert !CivilizationPlanner.ready(t,false)&&CivilizationPlanner.ready(t,true);
        t.children=4;assert !CivilizationPlanner.ready(t,true);t.children=0;
        d.designated=d.enabled=true;d.y=60;
        d.owner=UUID.randomUUID();
        assert !p.allows(t,d.owner,false);
        p.build=true;p.owner=d.owner;
        assert p.allows(t,d.owner,false)&&!p.allows(t,d.owner,true)&&!p.allows(t,UUID.randomUUID(),false);
        p.expand=true;assert p.allows(t,d.owner,true);
        v.food=v.materials=1000;v.cycles=500;v.reserve=200;
        int[] residents={4,6,15,32,64};
        for(int i=0;i<5;i++){
            v.census(residents[i],8,1,2);
            assert v.rank()==i;
            for(int j=0;j<16;j++){
                var goal=p.choose(t,1);
                if(goal==null)break;
                if(goal.kind()!=null){
                    assert goal.kind().rank<=i;
                    var job=new Project(goal.kind(),d.projects.size(),0);
                    job.placed=job.plan.size();job.state=State.COMPLETE;d.projects.add(job);
                }else{
                    assert goal.design().rank<=i&&goal.design()!=Design.PORT;
                    if(goal.design()==Design.BRIDGE){p.retry[2]=100;continue;}
                    int x=switch(goal.design()){case TAVERN->16;case CASTLE->-18;default->0;};
                    var s=new Annex.Site(goal.design(),x,60,x==0?20:0,0);
                    assert t.annex.space(t,s);
                    s.placed=s.plan.size();t.annex.plots.put(s.kind,s);
                }
            }
            assert d.projects.size()==new int[]{4,6,7,8,9}[i];
            assert t.annex.plots.size()==new int[]{0,1,1,2,3}[i];
        }
        assert CivilizationPlanner.crossing(t,0,9)&&!CivilizationPlanner.crossing(t,9,9);
        t.people.observed.put(UUID.randomUUID(),"minecraft:fisherman");
        assert p.choose(t,50).design()==Design.PORT;
        var other=new CivilizationPlanner();
        for(int i=0;i<8;i++)assert p.candidate(t,Design.PORT,42,50).equals(other.candidate(t,Design.PORT,42,50));
        assert p.choose(t,51)==null&&p.choose(t,1650).design()==Design.PORT;
        var plot=new Annex.Site(Design.PORT,0,60,-16,0);
        assert !plot.clear((x,y,z)->y==59?"minecraft:stone":"minecraft:air");
        assert t.annex.space(t,plot);
        t.annex.plots.put(Design.PORT,plot);plot.advance(v);
        var n=realm.save(new CompoundTag());
        n.m_128359_("future","root");n.m_128469_("town0").m_128359_("future","town");
        var loaded=Realm.read(n);
        var next=loaded.towns.get(0);
        assert next.district.projects.size()==9&&next.planner.allows(next,d.owner,true);
        assert next.planner.choose(next,51).design()==Design.PORT;
        assert next.planner.candidate(next,Design.PORT,42,700).equals(p.candidate(t,Design.PORT,42,700));
        next.annex.plots.get(Design.PORT).advance(next.v);
        assert next.v.materials==v.materials;
        var copy=loaded.save(new CompoundTag());
        assert copy.m_128461_("future").equals("root")&&copy.m_128469_("town0").m_128461_("future").equals("town");
        var raw=n.m_128469_("town0");
        raw.m_128469_("planner1").m_128405_("flags",7);
        raw.m_128469_("guild1").m_128405_("g0",33);
        var bad=Realm.read(n);
        assert bad.towns.get(0).planner.locked()&&bad.towns.get(0).guild.locked();
        assert bad.save(new CompoundTag()).m_128469_("town0").m_128469_("planner1").equals(raw.m_128469_("planner1"));
        raw.m_128473_("planner1");
        var old=Realm.read(n).towns.get(0);
        assert !old.planner.build&&!old.planner.expand&&old.district.projects.size()==9;
        p.stop();assert !p.allows(t,d.owner,true);
        System.out.println("PASS planner ranks, consent, unload gate, priorities, retries, old slots, restart, quarantine and single payment");
        homes();
        freight();
        for(int count:new int[]{2,10,32,100})bench(count);
    }
    static void homes(){
        var r=new Realm();var t=r.register(0,60,0,0);
        var d=t.district;d.owner=UUID.randomUUID();d.enabled=d.designated=d.furnished=true;d.y=60;
        t.v.census(5,2,1,1);t.v.food=t.v.materials=100;t.people.when=1;
        var p=t.planner;p.owner=d.owner;p.build=true;
        assert !t.homes.wanted(t,50);
        p.expand=true;
        assert p.choose(t,50).home();
        t.people.free=2;assert !t.homes.wanted(t,50);t.people.free=0;
        for(int i=0;i<8;i++){
            var h=new Homes.Home(18,60,0,0,i);
            assert h.job.plan.get(h.job.plan.size()-1).name().equals("minecraft:"+Homes.POI[i]);
            assert h.clear((x,y,z)->y==59?"minecraft:grass_block":"minecraft:air");
            assert !h.clear((x,y,z)->y==59?"minecraft:grass_block":"minecraft:chest");
            assert !h.clear((x,y,z)->y==59&&x!=17?"minecraft:grass_block":"minecraft:air");
        }
        var h=new Homes.Home(18,60,0,0,t.homes.role(t));
        assert t.homes.space(t,h);
        t.homes.plots.add(h);
        assert !t.homes.space(t,h)&&!t.annex.space(t,new Annex.Site(Design.TAVERN,18,60,0,0));
        h.advance(t.v);assert t.v.materials==90;
        var saved=r.save(new CompoundTag());
        var copy=Realm.read(saved).towns.get(0);
        assert copy.planner.choose(copy,60).home();
        var resumed=copy.homes.active();assert resumed.paid();
        while(resumed.job.placed<resumed.job.plan.size())resumed.advance(copy.v);
        assert copy.v.materials==90;
        saved.m_128469_("town0").m_128469_("homes1").m_128359_("h0","bad");
        var broken=Realm.read(saved).towns.get(0);
        assert broken.homes.locked()&&!broken.planner.allows(broken,d.owner,true);
        System.out.println("PASS housing demand, eight workstation plans, uneven ground, overlap, restart payment, quarantine");
    }
    static void freight(){
        var r=new Realm();var a=r.register(0,0,0,0);var b=r.register(96,0,0,0);
        for(var town:r.towns){
            town.v.census(4,2,1,1);town.v.materials=100;town.v.food=100;
            for(int i=0;i<6;i++)assert town.guild.work(town.v,new CompoundTag(),town==a?0:1,i,false,false);
        }
        a.v.materials+=10;
        assert Exchange.barter(a,b,0)&&!Exchange.barter(a,b,1);
        assert a.guild.units(0)==5&&a.guild.units(1)==1&&b.guild.units(0)==1&&b.guild.units(1)==5;
        System.out.println("PASS bilateral freight conservation and duplicate arrival cooldown");
    }
    static void bench(int count){
        var r=new Realm();
        for(int i=0;i<count;i++)r.register(i*80,0,0,0).v.census(8,3,2,2);
        var runtime=Runtime.getRuntime();long before=runtime.totalMemory()-runtime.freeMemory(),start=System.nanoTime();
        int tasks=0;
        for(int step=1;step<=300;step++){
            long now=step*6000L;
            for(var t:r.towns){
                assert t.step(now);
                if(t.planner.choose(t,now)!=null)tasks++;
                assert t.v.food<=Village.CAP&&t.v.materials<=Village.CAP;
            }
            if(step==150)r=Realm.read(r.save(new CompoundTag()));
        }
        assert tasks==count*300&&r.towns.stream().allMatch(t->t.v.cycles==300);
        System.out.println("PASS synthetic planner towns="+count+" rounds=300 ns="+(System.nanoTime()-start)+
            " heapDeltaBytes="+(runtime.totalMemory()-runtime.freeMemory()-before));
    }
}
