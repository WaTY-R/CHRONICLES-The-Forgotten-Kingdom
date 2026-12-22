// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.Blueprint.Piece;
import chronicles.civilizations.Realm.Town;

/** One 17x17 owner-designated district. Durable slot index, immutable variant and append-only projects. */
final class District {
    enum Kind {
        COTTAGE("Дом",0,10), FARM("Ягодная ферма",0,6), STORE("Склад",0,8),
        WAY("Мощение",0,3), MARKET("Рынок",1,12), SHOP("Мастерская",1,10),
        LIBRARY("Читальня",2,14), HALL("Зал совета",3,18), COURT("Королевская площадь",4,20);
        final String label;final int rank,cost;
        Kind(String label,int rank,int cost){this.label=label;this.rank=rank;this.cost=cost;}
    }
    enum State {BUILDING,COMPLETE,BLOCKED,CANCELLED}
    static final class Project {
        final Kind kind;final int slot,style;
        final List<Piece> plan;
        int placed;
        State state=State.BUILDING;
        Project(Kind kind,int slot,int style){
            this(kind,slot,style,null);
        }
        Project(Kind kind,int slot,int style,String station){
            this.kind=kind;this.slot=slot;this.style=style;
            var parts=plan(kind,style);
            if(station==null){plan=parts;return;}
            if(kind!=Kind.COTTAGE)throw new IllegalArgumentException();
            var custom=new ArrayList<>(parts);
            custom.set(parts.size()-1,new Piece(-1,0,-1,"minecraft:"+station));
            plan=List.copyOf(custom);
        }
        String status(){
            return kind.label+" "+placed+"/"+plan.size()+" "+switch(state){
                case COMPLETE->"готово";case BUILDING->"стройка";case BLOCKED->"участок изменён";case CANCELLED->"отменено";
            };
        }
    }
    static List<Piece> plan(Kind k,int variant){
        String log=variant==0?"spruce_log":"dark_oak_log",wood=variant==0?"spruce_planks":"dark_oak_planks";
        String roof=variant==0?"deepslate_tiles":"deepslate_bricks";
        var list=new ArrayList<Piece>();
        class Place{void at(int x,int y,int z,String name){list.add(new Piece(x,y,z,"minecraft:"+name));}}
        Place p=new Place();
        if(k==Kind.WAY||k==Kind.COURT){
            int width=k==Kind.COURT?2:1;
            for(int z=-2;z<=2;z++)for(int x=-width;x<=width;x++)
                p.at(x,0,z,Math.abs(x)==width?"deepslate_tile_slab":"stone_brick_slab");
        }else if(k==Kind.FARM){
            for(int x:new int[]{-2,2})for(int z=-2;z<=2;z++)p.at(x,0,z,"dirt");
            for(int z:new int[]{-2,2})for(int x:new int[]{-1,1})p.at(x,0,z,log);
            p.at(0,0,-2,"composter");
            for(int x:new int[]{-2,2})for(int z=-2;z<=2;z++)p.at(x,1,z,"sweet_berry_bush");
        }else{
            boolean open=k==Kind.MARKET||k==Kind.SHOP;
            for(int y=0;y<3;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(Math.abs(x)==2&&Math.abs(z)==2)p.at(x,y,z,log);
                else if(!open&&(Math.abs(x)==2||Math.abs(z)==2)&&!(x==0&&z==2&&y<2)){
                    p.at(x,y,z,y==0?"stone_bricks":y==1&&(x==0||z==0)?"glass":wood);
                }
            }
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
                p.at(x,3,z,k==Kind.MARKET?(x%2==0?"red_wool":"gray_wool"):roof);
            if(!open)for(int x=-1;x<=1;x++)for(int z=-2;z<=2;z++)p.at(x,4,z,x==0?roof:"deepslate_tile_slab");
            // Visual Workbench attaches data to crafting tables. Always place that utility last.
            if(k!=Kind.STORE)p.at(1,0,-1,k==Kind.LIBRARY?"bookshelf":wood);
            p.at(-1,0,-1,switch(k){
                case STORE->wood;case SHOP->"smithing_table";case LIBRARY->"bookshelf";case MARKET->"cartography_table";
                case HALL->"chiseled_stone_bricks";default->"crafting_table";});
            if(k==Kind.STORE)p.at(1,0,-1,"barrel");
        }
        return List.copyOf(list);
    }
    int x,y,z,style,cursor;
    long nextAttempt,nextHarvest,nextShift;
    boolean designated,enabled,furnished;
    // Session consent never survives a reload or a blocked/cancelled project.
    private boolean delegated;
    boolean delegate(UUID actor,boolean on,double distanceSquared){
        if(!designated||!enabled||quarantined()||actor==null||!actor.equals(owner)||
           !(distanceSquared>=0&&distanceSquared<=48*48))return false;
        delegated=on;
        return true;
    }
    boolean withinPermit(double distanceSquared){
        return enabled&&designated&&distanceSquared>=0&&distanceSquared<=(delegated?128*128:48*48);
    }
    void suspend(){delegated=false;enabled=false;}
    private net.minecraft.nbt.Tag damaged;
    private CompoundTag source=new CompoundTag();
    boolean quarantined(){return damaged!=null;}
    boolean resume(java.util.function.Predicate<Project> safe){
        if(enabled||quarantined()||!designated)return false;
        Project pending=null;
        for(var j:projects)if(j.state!=State.COMPLETE){
            if(pending!=null||j.state==State.BUILDING||j.placed>=j.plan.size()||!safe.test(j))return false;
            pending=j;
        }
        if(pending!=null)pending.state=State.BUILDING;
        enabled=true;
        return true;
    }
    UUID owner;
    final List<Project> projects=new ArrayList<>();
    int cx(int i){return x+6*(i%3-1);}
    int cz(int i){return z+6*(i/3-1);}
    static int buildRadius(Town t){return 24+2*t.v.rank();}
    boolean fits(Town t,int slot){
        int radius=buildRadius(t);
        for(int dx:new int[]{-2,2})for(int dz:new int[]{-2,2})
            if(t.distance(cx(slot)+dx,cz(slot)+dz)>radius*radius||!t.contains(cx(slot)+dx,y+4,cz(slot)+dz)||!t.contains(cx(slot)+dx,y-1,cz(slot)+dz))return false;
        return true;
    }
    Project active(){for(var p:projects)if(p.state==State.BUILDING)return p;return null;}
    void cancel(){suspend();Project p=active();if(p!=null)p.state=State.CANCELLED;}
    String summary(){
        if(quarantined())return "Данные застройки повреждены. Восстановите резервную копию.";
        if(!designated)return "Зона не выделена";
        var parts=new StringJoiner(", ");
        for(var p:projects)parts.add(p.status());
        return (enabled?(delegated?"Застройка до 128 блоков до выхода":"Развитие разрешено"):"Развитие остановлено")+", участков "+projects.size()+"/9. "+(furnished?"Установлены две кровати. ":"")+parts;
    }
    static boolean test(Project p,int x,int y,int z,Blueprint.Inspector site){
        String[][][] expected=new String[5][5][5];
        for(int i=0;i<p.placed;i++){
            var b=p.plan.get(i);expected[b.x()+2][b.y()][b.z()+2]=b.name();
        }
        for(int a=-2;a<=2;a++)for(int c=-2;c<=2;c++){
            if(!Blueprint.BASE.contains(site.get(x+a,y-1,z+c)))return false;
            for(int h=0;h<=4;h++){
                String id=expected[a+2][h][c+2];
                if(!(id==null?"minecraft:air":id).equals(site.get(x+a,y+h,z+c)))return false;
            }
        }
        return true;
    }
    void write(CompoundTag n){
        if(quarantined()){n.m_128365_("district1",damaged.m_6426_());return;}
        if(!designated)return;
        CompoundTag d=source.m_6426_();
        d.m_128356_("nextShift",nextShift);d.m_128356_("nextHarvest",nextHarvest);d.m_128379_("furnished",furnished);d.m_128359_("owner",owner.toString());d.m_128379_("enabled",enabled);
        d.m_128405_("x",x);d.m_128405_("y",y);d.m_128405_("z",z);d.m_128405_("style",style);
        int i=0;for(var p:projects)d.m_128359_("s"+i++,p.slot+","+p.kind+","+p.placed+","+p.state);
        d.m_128405_("size",projects.size());n.m_128365_("district1",d);
    }
    static District read(CompoundTag n){
        District d=new District();
        if(!n.m_128441_("district1"))return d;
        CompoundTag raw=n.m_128469_("district1");
        try{return parse(raw);}
        catch(IllegalArgumentException bad){
            d.damaged=n.m_128423_("district1").m_6426_();
            System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"District isolated, construction disabled",bad);
            return d;
        }
    }
    private static District parse(CompoundTag raw){
        District d=new District();
        for(String key:new String[]{"x","y","z","style","size"})
            if(!raw.m_128425_(key,3))throw new IllegalArgumentException("Missing district integer");
        d.source=raw.m_6426_();
        d.nextShift=raw.m_128454_("nextShift");d.nextHarvest=raw.m_128454_("nextHarvest");d.furnished=raw.m_128471_("furnished");d.owner=UUID.fromString(raw.m_128461_("owner"));d.designated=true;d.enabled=raw.m_128471_("enabled");
        d.x=raw.m_128451_("x");d.y=raw.m_128451_("y");d.z=raw.m_128451_("z");d.style=raw.m_128451_("style");
        int size=raw.m_128451_("size");
        if(size<0||size>9||d.style<0||d.style>1)throw new IllegalArgumentException("Invalid district");
        Set<Integer> slots=new HashSet<>();
        Set<Kind> kinds=EnumSet.noneOf(Kind.class);
        for(int i=0;i<size;i++){
            String[] v=raw.m_128461_("s"+i).split(",",-1);
            if(v.length!=4)throw new IllegalArgumentException("Invalid project row");
            int slot=Integer.parseInt(v[0]);
            if(slot<0||slot>=9||!slots.add(slot))throw new IllegalArgumentException("Invalid plot");
            Project p=new Project(Kind.valueOf(v[1]),slot,d.style);
            if(!kinds.add(p.kind))throw new IllegalArgumentException("Duplicate project");
            p.placed=Integer.parseInt(v[2]);p.state=State.valueOf(v[3]);
            if((i<size-1&&p.state!=State.COMPLETE)||p.placed<0||p.placed>p.plan.size()||p.state==State.BUILDING&&(d.active()!=null||p.placed==p.plan.size())||
                p.state==State.COMPLETE&&p.placed!=p.plan.size())throw new IllegalArgumentException("Invalid project");
            d.projects.add(p);
        }
        return d;
    }
}
