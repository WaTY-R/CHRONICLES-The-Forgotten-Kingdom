// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Overworld domain. Never calls a level, loads a chunk or simulates wall time. */
final class Realm {
    static final int MAX=256, RADIUS=32;
    final List<Town> towns=new ArrayList<>();
    final Exchange exchange=new Exchange();
    private CompoundTag damaged;
    private final CompoundTag extra=new CompoundTag();
    private static final Set<String> TOWN_KEYS=Set.of(("id name x y z history event professions children deals nextMeal nextTrade "+
        "partner closed members built px py pz owner period paused last people jobs farmers artisans food materials reserve cycles "+
        "planner1 homes1 annex1 district1 guild1 census1 markets1").split(" "));
    int cursor;
    static final String[] NAMES={"Дозорный Предел","Серебряная Заводь","Пепельный Брод","Воронья Гряда","Долина Свечей","Янтарный Двор","Седая Застава","Лунная Межа"};
    static class Town {
        final CompoundTag extra=new CompoundTag();
        final Homes homes=new Homes();
        final CivilizationPlanner planner=new CivilizationPlanner();
        final Annex annex=new Annex();
        final Guild guild=new Guild();
        final Markets book=new Markets();
        final People people=new People();
        District district=new District();
        UUID id=UUID.randomUUID();
        String name="",history="",event="",professions="перепись ожидается";
        int x,y,z,px,py,pz,built;
        int children,deals;
        final LinkedHashSet<UUID> members=new LinkedHashSet<>();
        long nextMeal,nextTrade;
        String partner="";
        boolean closed;
        String owner="";
        final Village v=new Village();
        long period=6000;
        double distance(int px,int pz){
            double dx=(double)px-x,dz=(double)pz-z;
            return dx*dx+dz*dz;
        }
        boolean contains(int px,int py,int pz){return Math.abs((long)y-py)<=32&&distance(px,pz)<=RADIUS*RADIUS;}
        void event(long now,String text){
            event=text;
            String[] old=history.split(" / ");
            StringBuilder b=new StringBuilder();
            if(!history.isEmpty()){
                b.append(old[0]).append(" / ");
                for(int i=Math.max(1,old.length-2);i<old.length;i++)b.append(old[i]).append(" / ");
            }
            history=b.append("День ").append(now/24000+1).append(". ").append(text).toString();
        }
        void configure(long now,long interval,boolean paused){
            period=Math.max(200,Math.min(96000,interval));
            v.paused=paused;v.last=now;
            event(now,paused?"Развитие остановлено":"Период развития "+period+" тиков");
        }
        boolean step(long now){
            if(v.paused || now<v.last || now-v.last<period)return false;
            int rank=v.rank();
            v.advance(now,period);
            if(v.rank()!=rank)event(now,"Статус изменён на «"+v.stage()+"»");
            return true;
        }
    }
    Town at(int x,int y,int z){
        for(Town t:towns)if(t.contains(x,y,z))return t;
        return null;
    }
    Town register(int x,int y,int z,long tick){
        if(damaged!=null||towns.size()>=MAX)return null;
        for(Town t:towns)if(t.distance(x,z)<=4*RADIUS*RADIUS)return null;
        Town t=new Town();
        int i=towns.size();
        t.name=NAMES[i%NAMES.length]+(i<NAMES.length?"":" №"+(i/NAMES.length+1));
        t.x=x;t.y=y;t.z=z;t.v.registered=true;t.v.last=tick;
        t.event(tick,"В летопись внесено поселение «"+t.name+"»");
        towns.add(t);return t;
    }
    // Only the search budget varies. Never run several expensive censuses in one tick.
    Town due(long now,int checks){
        for(int i=0;i<Math.min(towns.size(),checks);i++){
            Town t=next();
            if(!t.v.paused&&now>=t.v.last&&now-t.v.last>=t.period)return t;
        }
        return null;
    }
    Town next(){return towns.isEmpty()?null:towns.get(Math.floorMod(cursor++,towns.size()));}
    static Town readTown(CompoundTag n){
        Town t=new Town();
        String id=n.m_128461_("id");
        if(!id.isEmpty())t.id=UUID.fromString(id);
        t.x=n.m_128451_("x");t.y=n.m_128451_("y");t.z=n.m_128451_("z");
        t.district=District.read(n);t.annex.read(n,t);t.homes.read(n,t);t.planner.read(n,t);t.people.read(n);
        t.name=n.m_128461_("name");t.history=n.m_128461_("history");
        t.event=n.m_128461_("event");t.professions=n.m_128461_("professions");
        t.children=Village.bound(n.m_128451_("children"),96);t.deals=Village.bound(n.m_128451_("deals"),10000);
        t.nextMeal=n.m_128454_("nextMeal");t.nextTrade=n.m_128454_("nextTrade");
        t.partner=n.m_128461_("partner");t.closed=n.m_128471_("closed");
        t.book.read(n,t);t.guild.read(n);
        for(String member:n.m_128461_("members").split(",")){
            if(t.members.size()>=96)break;
            if(!member.isEmpty())try{t.members.add(UUID.fromString(member));}catch(IllegalArgumentException invalid){}
        }
        t.built=Village.bound(n.m_128451_("built"),Blueprint.pieces.size());
        t.px=n.m_128451_("px");t.py=n.m_128451_("py");t.pz=n.m_128451_("pz");
        try{t.owner=UUID.fromString(n.m_128461_("owner")).toString();}catch(IllegalArgumentException invalid){t.owner="";}
        t.period=n.m_128454_("period");
        if(t.period<200||t.period>96000)t.period=6000;
        Village v=t.v;
        v.registered=true;v.paused=n.m_128471_("paused");v.last=Math.max(0,n.m_128454_("last"));
        v.census(n.m_128451_("people"),n.m_128451_("jobs"),n.m_128451_("farmers"),n.m_128451_("artisans"));
        v.food=Village.bound(n.m_128451_("food"),Village.CAP);
        v.materials=Village.bound(n.m_128451_("materials"),Village.CAP);
        v.reserve=Village.bound(n.m_128451_("reserve"),Village.CAP);
        v.cycles=Village.bound(n.m_128451_("cycles"),1_000_000);
        return t;
    }
    static Realm read(CompoundTag n){
        try{return decode(n);}
        catch(IllegalArgumentException bad){
            Realm locked=new Realm();
            locked.damaged=n.m_6426_();
            System.getLogger("Chronicles").log(System.Logger.Level.ERROR,
                "Settlement data locked. Restore a known good backup before continuing.",bad);
            return locked;
        }
    }
    private static Realm decode(CompoundTag n){
        Realm r=new Realm();
        int count=n.m_128451_("count");
        if(count<0||count>MAX||n.m_128441_("town"+count)||((n.m_128441_("count")||n.m_128441_("schema")||n.m_128441_("town0"))&&!n.m_128425_("count",3))
                ||(n.m_128441_("schema")&&(!n.m_128425_("schema",3)||n.m_128451_("schema")<0||n.m_128451_("schema")>2)))
            throw new IllegalArgumentException("Unsupported settlement header");
        for(int i=0;i<count;i++){
            var raw=n.m_128469_("town"+i);
            if(n.m_128451_("schema")==2 && (!raw.m_128425_("x",3)||!raw.m_128425_("y",3)||!raw.m_128425_("z",3)
                    ||!UUID.fromString(raw.m_128461_("id")).toString().equalsIgnoreCase(raw.m_128461_("id"))))
                throw new IllegalArgumentException("Damaged settlement coordinates or ID");
            Town t=readTown(raw);
            for(String key:raw.m_128431_())if(!TOWN_KEYS.contains(key))t.extra.m_128365_(key,raw.m_128423_(key).m_6426_());
            if(t.name.isEmpty()||r.towns.stream().anyMatch(other->other.id.equals(t.id)))throw new IllegalArgumentException("Damaged settlement record "+i);
            r.towns.add(t);
        }
        if(count==0&&n.m_128471_("registered")){
            long pos=n.m_128454_("position");
            Town t=readTown(n);
            t.x=(int)(pos>>38);t.y=(int)(pos<<52>>52);t.z=(int)(pos<<26>>38);
            t.name=NAMES[0];t.professions="ожидается перепись";
            t.event(t.v.last,"Дозорный Предел перенесён из старой летописи");
            r.towns.add(t);
        }
        for(String key:n.m_128431_())if(!key.equals("schema")&&!key.equals("count")&&!key.equals("journeys")&&
            !key.matches("town[0-9]+"))r.extra.m_128365_(key,n.m_128423_(key).m_6426_());
        r.exchange.read(n);return r;
    }
    CompoundTag save(CompoundTag root){
        if(damaged!=null)return damaged.m_6426_();
        for(String key:extra.m_128431_())root.m_128365_(key,extra.m_128423_(key).m_6426_());
        root.m_128405_("schema",2);root.m_128405_("count",towns.size());
        exchange.save(root);int i=0;
        for(Town t:towns){
            Village v=t.v;CompoundTag n=t.extra.m_6426_();
            t.homes.write(n);t.planner.write(n,t);t.annex.write(n);t.guild.write(n);t.book.write(n);t.district.write(n);t.people.write(n);n.m_128359_("id",t.id.toString());n.m_128359_("name",t.name);
            n.m_128405_("x",t.x);n.m_128405_("y",t.y);n.m_128405_("z",t.z);
            n.m_128405_("children",t.children);n.m_128405_("deals",t.deals);
            n.m_128356_("nextMeal",t.nextMeal);n.m_128356_("nextTrade",t.nextTrade);
            n.m_128359_("partner",t.partner);n.m_128379_("closed",t.closed);
            n.m_128359_("members",String.join(",",t.members.stream().map(UUID::toString).toList()));
            n.m_128405_("built",t.built);n.m_128359_("owner",t.owner);
            n.m_128405_("px",t.px);n.m_128405_("py",t.py);n.m_128405_("pz",t.pz);
            n.m_128359_("event",t.event);n.m_128359_("history",t.history);
            n.m_128359_("professions",t.professions);n.m_128356_("period",t.period);
            n.m_128379_("paused",v.paused);n.m_128356_("last",v.last);
            n.m_128405_("people",v.people);n.m_128405_("jobs",v.jobs);
            n.m_128405_("farmers",v.farmers);n.m_128405_("artisans",v.artisans);
            n.m_128405_("food",v.food);n.m_128405_("materials",v.materials);
            n.m_128405_("reserve",v.reserve);n.m_128405_("cycles",v.cycles);
            root.m_128365_("town"+i++,n);
        }
        return root;
    }
}
