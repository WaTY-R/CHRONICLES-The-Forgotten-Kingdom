package chronicles.civilizations;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.District.*;
public class HousingTest{
 public static void main(String[] args){
    District d=new District();d.owner=UUID.randomUUID();d.designated=d.enabled=true;
    Project p=new Project(Kind.COTTAGE,4,0);d.projects.add(p);p.placed=41;
    d.cancel();CompoundTag n=new CompoundTag();d.write(n);District copy=District.read(n);
    assert !copy.enabled&&copy.projects.get(0).state==State.CANCELLED&&copy.projects.get(0).placed==41;
    assert p.plan.size()==88;p.placed=88;p.state=State.COMPLETE;
    d.write(n);n.m_128469_("district1").m_128473_("furnished");assert !District.read(n).furnished;
    d.furnished=true;d.write(n);assert District.read(n).furnished;
    for(int dx:new int[]{-1,1})for(int z=0;z<=1;z++){
        int dz=z;assert p.plan.stream().noneMatch(b->b.x()==dx&&b.y()==0&&b.z()==dz);
    }
    System.out.println("PASS cancelled=41 legacy=88 furniture roundtrip, four clear cells");
 }
}
