package chronicles.civilizations;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.District.*;
public class HousingTest{
 public static void main(String[] args){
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
