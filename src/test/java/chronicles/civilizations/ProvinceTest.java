package chronicles.civilizations;
import java.util.*;
public class ProvinceTest{
 public static void main(String[]args){
    Set<String> names=new HashSet<>();Set<Integer> themes=new HashSet<>();
    for(int x=-40;x<=40;x++)for(int z=-40;z<=40;z++){
        var p=Province.at(29873,x*512,z*512);
        assert p.equals(Province.at(29873,x*512+511,z*512+511));
        assert !p.equals(Province.at(29873,x*512-1,z*512));
        assert !p.equals(Province.at(29873,x*512,z*512-1));
        assert names.add(p.name());themes.add(p.theme());
    }
    assert themes.size()==8;
    var west=Province.at(0,-1,0);
    assert west.contains(-512,511)&&!west.contains(0,0)&&!west.contains(-513,0);
    assert Province.landscape("example:desert")==Province.Landscape.OTHER;
    assert Province.landscape("minecraft:desert").extra==2;
    assert Province.landscape("minecraft:snowy_plains").style==0;
    assert Province.landscape("minecraft:forest").style==1;
    assert Province.landscape("minecraft:river").extra==0;
    System.out.println("PASS 6561 distinct names, 8 themes, edge ownership including negative coordinates");
 }
}
