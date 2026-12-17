// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.Blueprint.Piece;
import chronicles.civilizations.Realm.Town;

/** Revision one uses independent plots. Never append to or renumber the original nine. */
final class Annex {
    enum Design {
        TAVERN("Таверна",1,16,3,3,5), BRIDGE("Мост",1,14,2,4,2),
        PORT("Порт",2,24,3,4,4), CATHEDRAL("Собор",3,44,3,4,8),
        CASTLE("Замок",4,64,4,4,8);
        final String label;
        final int rank,cost,rx,rz,height;
        Design(String name,int r,int c,int a,int b,int h){label=name;rank=r;cost=c;rx=a;rz=b;height=h;}
        boolean water(int z){return this==BRIDGE?Math.abs(z)<rz:this==PORT&&z<1;}
    }
    static final class Site {
        final Design kind;
        final int x,y,z,style;
        final List<Piece> plan;
        final int[][][] cells;
        int placed;
        Site(Design k,int x,int y,int z,int style){
            this.kind=k;this.x=x;this.y=y;this.z=z;this.style=style;
            cells=new int[2*k.rx+1][k.height][2*k.rz+1];
            var parts=new ArrayList<Piece>();
            String wood=style==0?"spruce_planks":"dark_oak_planks";
            String timber=style==0?"spruce_log":"dark_oak_log";
            for(int h=0;h<k.height;h++)for(int a=-k.rx;a<=k.rx;a++)for(int b=-k.rz;b<=k.rz;b++){
                int u=Math.abs(a),v=Math.abs(b);
                boolean edge=u==k.rx||v==k.rz,corner=u==k.rx&&v==k.rz;
                boolean door=b==k.rz&&u==0&&h<3;
                String block=switch(k){
                    case BRIDGE -> h==0?"stone_bricks":u==2?"deepslate_bricks":null;
                    case PORT -> h==0?wood:corner?timber:h==3&&b>=1?wood:
                        h==1&&a==-2&&b==2?"cartography_table":null;
                    case TAVERN -> h==4&&u<=1?"deepslate_tiles":h==3?"deepslate_tile_slab":
                        corner?timber:edge&&!door?(h==1&&(u==1||v==1)?"glass":wood):
                        h==0&&b==-1&&u<=1?"smooth_stone_slab":h==0&&b==-2&&a==2?"composter":null;
                    case CATHEDRAL -> h==7-u?"deepslate_tiles":
                        edge&&!door&&h<7-u?(u==3&&h>=1&&h<=3&&v%2==1?"red_stained_glass":"stone_bricks"):
                        h==0&&b==-3&&u<2?"bookshelf":h==0&&v==1&&u==2?"spruce_slab":null;
                    case CASTLE -> u>=3&&v>=3?(h<6?"deepslate_bricks":h==6&&(u+v)%2==0?"chiseled_stone_bricks":null):
                        edge&&!door&&(h<4||h==4&&(u+v)%2==0)?"stone_bricks":
                        h==0&&b==-3&&a==0?"smithing_table":null;
                };
                if(block!=null){
                    parts.add(new Piece(a,h,b,"minecraft:"+block));
                    cells[a+k.rx][h][b+k.rz]=parts.size();
                }
            }
            plan=List.copyOf(parts);
        }
        boolean complete(){return placed==plan.size();}
        boolean fits(Town t){
            if(Math.abs((long)x-t.x)>32||Math.abs((long)y-t.y)>32||Math.abs((long)z-t.z)>32)return false;
            for(int a:new int[]{-kind.rx,kind.rx})for(int b:new int[]{-kind.rz,kind.rz})
                if(!t.contains(x+a,y-1,z+b)||!t.contains(x+a,y+kind.height-1,z+b))return false;
            return true;
        }
        boolean clear(Blueprint.Inspector site){
            for(int a=-kind.rx;a<=kind.rx;a++)for(int b=-kind.rz;b<=kind.rz;b++){
                String base=site.get(x+a,y-1,z+b);
                if(kind.water(b)?!"minecraft:water".equals(base):!Blueprint.BASE.contains(base))return false;
                for(int h=0;h<kind.height;h++){
                    int index=cells[a+kind.rx][h][b+kind.rz];
                    String want=index==0||index>placed?"minecraft:air":plan.get(index-1).name();
                    if(!want.equals(site.get(x+a,y+h,z+b)))return false;
                }
            }
            return true;
        }
        boolean affordable(Village v){return !complete()&&(placed>0||v.materials>=kind.cost);}
        void advance(Village v){
            if(!affordable(v))throw new IllegalStateException();
            if(placed++==0)v.materials-=kind.cost;
        }
    }
    final Map<Design,Site> plots=new EnumMap<>(Design.class);
    private net.minecraft.nbt.Tag rejected;
    private CompoundTag source=new CompoundTag();
    boolean locked(){return rejected!=null;}
    boolean manual;
    Site active; // Session-only approval, requiring explicit revalidation after load.
    boolean space(Town t,Site s){
        District d=t.district;
        if(t.homes.locked()||!t.homes.open(s.x,s.z,s.kind.rx,s.kind.rz)||!s.fits(t)||!d.designated||Math.abs((long)d.x-s.x)<=8+s.kind.rx&&Math.abs((long)d.z-s.z)<=8+s.kind.rz)return false;
        for(Site o:plots.values())if(o!=s&&Math.abs((long)o.x-s.x)<=o.kind.rx+s.kind.rx&&Math.abs((long)o.z-s.z)<=o.kind.rz+s.kind.rz)return false;
        return true;
    }
    void write(CompoundTag tag){
        if(locked()){tag.m_128365_("annex1",rejected.m_6426_());return;}
        if(plots.isEmpty())return;
        var root=new CompoundTag();
        for(Site s:plots.values()){
            var n=source.m_128469_(s.kind.name()).m_6426_();
            n.m_128405_("x",s.x);n.m_128405_("y",s.y);n.m_128405_("z",s.z);
            n.m_128405_("style",s.style);n.m_128405_("placed",s.placed);
            root.m_128365_(s.kind.name(),n);
        }
        tag.m_128365_("annex1",root);
    }
    void read(CompoundTag tag,Town t){
        if(!tag.m_128441_("annex1"))return;
        if(!tag.m_128425_("annex1",10)){rejected=tag.m_128423_("annex1").m_6426_();return;}
        var root=tag.m_128469_("annex1");
        try{decode(root,t);source=root.m_6426_();}catch(IllegalArgumentException ex){
            plots.clear();rejected=root.m_6426_();
            System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"Annex construction locked",ex);
        }
    }
    private void decode(CompoundTag root,Town t){
        for(String name:root.m_128431_()){
            var k=Design.valueOf(name);
            var n=root.m_128469_(name);
            for(String key:new String[]{"x","y","z","style","placed"})
                if(!n.m_128425_(key,3))throw new IllegalArgumentException("Incomplete annex");
            var s=new Site(k,n.m_128451_("x"),n.m_128451_("y"),n.m_128451_("z"),n.m_128451_("style"));
            s.placed=n.m_128451_("placed");
            if(s.placed<0||s.placed>s.plan.size()||s.style<0||s.style>1||!space(t,s))throw new IllegalArgumentException("Invalid annex");
            plots.put(k,s);
        }
    }
}
