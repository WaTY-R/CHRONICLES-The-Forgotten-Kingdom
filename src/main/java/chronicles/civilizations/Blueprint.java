// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;
import java.util.*;

/** One 3x4x3 roofed village workbench, no excavations or inventories. */
final class Blueprint {
    record Piece(int x,int y,int z,String name){}
    static final List<Piece> pieces=plan();
    static final Set<String> BASE=Set.of("minecraft:stone","minecraft:smooth_stone","minecraft:dirt","minecraft:grass_block","minecraft:cobblestone","minecraft:stone_bricks");
    static List<Piece> plan(){
        var p=new ArrayList<Piece>();
        for(int y=0;y<=2;y++)for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})p.add(new Piece(x,y,z,"minecraft:dark_oak_log"));
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)p.add(new Piece(x,3,z,"minecraft:deepslate_tiles"));
        p.add(new Piece(0,0,0,"minecraft:crafting_table"));
        return List.copyOf(p);
    }
    interface Inspector {String get(int x,int y,int z);}
    static boolean valid(Realm.Town t,int x,int y,int z,int built,Inspector site){
        if(built<0||built>pieces.size())return false;
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            if(!t.contains(x+i,y-1,z+j)||!t.contains(x+i,y+3,z+j)||!BASE.contains(site.get(x+i,y-1,z+j)))return false;
            for(int k=0;k<=3;k++){
                String expected="minecraft:air";
                for(int c=0;c<built;c++){
                    Piece p=pieces.get(c);
                    if(p.x==i&&p.y==k&&p.z==j){expected=p.name;break;}
                }
                if(!expected.equals(site.get(x+i,y+k,z+j)))return false;
            }
        }
        return true;
    }
}
