package chronicles.civilizations;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.District.*;
public class HousingTest{
 static void annexes(){
    for(var kind:Annex.Design.values())for(int style=0;style<=1;style++){
        var town=new Realm.Town();town.y=60;
        town.district.designated=true;
        var s=new Annex.Site(kind,16,60,0,style);
        assert town.annex.space(town,s)&&!town.annex.space(town,new Annex.Site(kind,0,60,0,style));
        town.annex.plots.put(kind,s);
        var world=new java.util.HashMap<String,String>();
        Blueprint.Inspector inspect=(x,y,z)->y==59?(kind.water(z)?"minecraft:water":"minecraft:stone"):
            world.getOrDefault(x+","+y+","+z,"minecraft:air");
        assert !s.clear((x,y,z)->x==16&&y==60&&z==0?"minecraft:chest":inspect.get(x,y,z));
        if(kind.water(0))assert !s.clear((x,y,z)->y==59?"minecraft:dirt":"minecraft:air");
        town.v.materials=kind.cost;
        while(!s.complete()){
            assert s.affordable(town.v)&&s.clear(inspect);
            var p=s.plan.get(s.placed);
            assert world.put((s.x+p.x())+","+(s.y+p.y())+","+(s.z+p.z()),p.name())==null;
            s.advance(town.v);
            if(s.placed==1){
                var tag=new CompoundTag();town.annex.write(tag);
                var read=new Annex();read.read(tag,town);
                assert !read.locked()&&read.active==null&&read.plots.get(kind).placed==1;
                assert read.plots.get(kind).affordable(town.v)&&read.plots.get(kind).clear(inspect);
                tag.m_128469_("annex1").m_128469_(kind.name()).m_128405_("placed",-1);
                var bad=new Annex();bad.read(tag,town);assert bad.locked()&&bad.plots.isEmpty();
                var retained=new CompoundTag();bad.write(retained);assert tag.equals(retained);
            }
        }
        assert town.v.materials==0&&!s.affordable(town.v)&&s.clear(inspect);
    }
    System.out.println("PASS 10 annex variants, water, player block, single charge, reload and quarantine");
 }
 public static void main(String[] args){
    annexes();
    District d=new District();d.owner=UUID.randomUUID();d.designated=d.enabled=true;
    assert d.withinPermit(48*48)&&!d.withinPermit(49*49);
    assert !d.delegate(UUID.randomUUID(),true,0)&&!d.delegate(d.owner,true,49*49);
    assert d.delegate(d.owner,true,0)&&d.withinPermit(128*128)&&!d.withinPermit(129*129);
    var permit=new CompoundTag();d.write(permit);
    assert !District.read(permit).withinPermit(49*49);
    assert d.delegate(d.owner,false,0)&&!d.withinPermit(49*49);
    assert d.delegate(d.owner,true,1);
    Project p=new Project(Kind.COTTAGE,4,0);d.projects.add(p);p.placed=41;
    d.cancel();CompoundTag n=new CompoundTag();d.write(n);District copy=District.read(n);
    assert !d.withinPermit(1)&&!d.delegate(d.owner,true,0);
    assert !copy.enabled&&copy.projects.get(0).state==State.CANCELLED&&copy.projects.get(0).placed==41;
    assert !copy.resume(j->false)&&!copy.enabled;
    assert copy.resume(j->true)&&copy.active().placed==41&&!copy.resume(j->true);
    copy.active().state=State.BLOCKED;copy.enabled=false;
    assert !copy.resume(j->false)&&copy.resume(j->true);
    var bad=n.m_6426_();
    bad.m_128469_("district1").m_128359_("s0","4,COTTAGE");
    var isolated=District.read(bad);
    assert isolated.quarantined()&&!isolated.resume(j->true);
    var retained=new CompoundTag();isolated.write(retained);
    assert bad.equals(retained);
    assert p.plan.size()==88;p.placed=88;p.state=State.COMPLETE;
    d.write(n);n.m_128469_("district1").m_128473_("furnished");assert !District.read(n).furnished;
    d.furnished=true;d.write(n);assert District.read(n).furnished;
    for(int dx:new int[]{-1,1})for(int z=0;z<=1;z++){
        int dz=z;assert p.plan.stream().noneMatch(b->b.x()==dx&&b.y()==0&&b.z()==dz);
    }
    System.out.println("PASS cancelled=41 legacy=88 furniture roundtrip, four clear cells");
 }
}
