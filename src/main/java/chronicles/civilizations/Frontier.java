// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;
import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraftforge.common.extensions.IForgeEntity;
import chronicles.civilizations.District.*;
import chronicles.civilizations.Realm.Town;

/** Read-only bridge. The dialogue layer receives strings, never a mutable Town. */
public final class Frontier {
 public record View(String id,String name,int x,int z,int stage,int buildings,int people,int food,int materials,
                    int trades,boolean shop,boolean warehouse,int gifts,int iron,String partner,String neighbor,int nx,int nz,int shared,String house){}
 static Province.Landscape terrain(ServerLevel level,BlockPos pos){
    return level.m_204166_(pos).m_203543_().map(key->Province.landscape(key.m_135782_().toString())).orElse(Province.Landscape.OTHER);
 }
 public static String localNotes(ServerPlayer player,Province region){
    var level=player.m_284548_();
    if(level!=player.m_20194_().m_129783_())return "";
    var zone=terrain(level,player.m_20183_());
    var text=new StringBuilder("\nЗдесь · ").append(zone.climate);
    if(zone!=Province.Landscape.OTHER)text.append("\nЗодчество · ").append(zone.building)
        .append("\nТипичные ресурсы · ").append(zone.resources);
    int count=0;
    for(var town:Civilizations.data(level).realm.towns){
        if(!region.contains(town.x,town.z))continue;
        if(count++==0)text.append("\n§Поселения области");
        if(count>8){text.append("\n…");break;}
        text.append("\n").append(town.name).append(" · ").append(town.v.stage());
    }
    return text.toString();
 }
 public static String training(net.minecraft.world.entity.LivingEntity npc,String role,boolean english){
    if(role==null||!(npc instanceof net.minecraft.world.entity.npc.Villager villager)||villager.m_6162_())return "";
    int i=Guild.sector(role);
    if(i<0)return "";
    int xp=Guild.practice(((IForgeEntity)(Object)npc).getPersistentData(),i);
    if(xp==0)return "";
    String title=switch(Guild.tier(xp)){
        case 2->english?"master":"мастер";
        case 1->english?"journeyman":"подмастерье";
        default->english?"apprentice":"ученик";
    };
    return " · "+title+" ("+xp+"/60)";
 }
 static String house(ServerLevel l,Town t){return Province.at(l.m_7328_(),t.x,t.z).faction();}
 static net.minecraft.nbt.CompoundTag supplies(ServerPlayer p,Town t){
    var root=((IForgeEntity)(Object)p).getPersistentData();
    var d=root.m_128469_("PlayerPersisted");root.m_128365_("PlayerPersisted",d);
    String id="supply_"+t.id;var data=d.m_128469_(id);d.m_128365_(id,data);return data;
 }
 static void delivered(ServerPlayer p,Town t,boolean metal){
    var a=supplies(p,t);String key=metal?"iron":"food";a.m_128405_(key,Math.min(1000000,a.m_128451_(key)+1));
 }
 public static boolean routeActive(ServerPlayer p,String from,String to){
    var l=p.m_284548_();
    if(l!=p.m_20194_().m_129783_()||from.equals(to))return false;
    Town a=null,b=null;
    for(var t:Civilizations.data(l).realm.towns){
        if(t.id.toString().equals(from))a=t;
        if(t.id.toString().equals(to))b=t;
    }
    return a!=null&&b!=null&&!a.closed&&!b.closed&&!Markets.blocked(a,b)&&Markets.count(a,b)>0;
 }
 public static View inspect(ServerPlayer p){
    var l=p.m_284548_();if(l!=p.m_20194_().m_129783_())return null;
    var realm=Civilizations.data(l).realm;var t=Civilizations.at(realm,p.m_20183_());if(t==null)return null;
    var d=t.district;var v=t.v;int n=0;
    for(var j:d.projects)if(j.state==State.COMPLETE)n++;
    Town best=null;
    for(var other:realm.towns)if(t!=other&&!other.closed&&!t.closed&&!Markets.blocked(t,other)&&
        Markets.count(t,other)>0&&(best==null||t.distance(other.x,other.z)<t.distance(best.x,best.z)))best=other;
    var a=supplies(p,t);
    return new View(t.id.toString(),t.name,t.x,t.z,v.rank(),n,v.people,v.food,v.materials,
        t.book.links.values().stream().mapToInt(Markets.Link::deals).sum(),Industry.ready(l,t,Kind.SHOP,"smithing_table"),
        d.enabled&&!v.paused&&Industry.ready(l,t,Kind.STORE,"barrel"),a.m_128451_("food"),a.m_128451_("iron"),
        best==null?"":best.id.toString(),best==null?"":best.name,best==null?0:best.x,best==null?0:best.z,best==null?0:Markets.count(t,best),house(l,t));
 }
 static int[] output(int ripe,int farmers,int artisans,boolean shop,boolean warehouse,int food,int materials){
    if(!warehouse)return new int[]{0,0};
    int meal=Math.min(Math.max(0,Village.CAP-food),Math.min(ripe/2,farmers*2));
    int made=shop&&artisans>0&&food+meal>=6&&materials<Village.CAP?1:0;
    return new int[]{meal-made,made};
 }
 // Bounded economic yield based on inspected workstations and ripe rows. Never harvest blocks or access inventories.
 static void produce(ServerLevel l,Town t,long now,List<net.minecraft.world.entity.npc.Villager> villagers){
    var d=t.district;var v=t.v;
    if(!d.enabled||v.paused||now<d.nextShift||!Civilizations.loaded(l,new BlockPos(d.x,d.y,d.z)))return;
    d.nextShift=now+6000;
    int ripe=0;
    for(var j:d.projects)if(j.kind==Kind.FARM&&j.state==State.COMPLETE){
        for(int a:new int[]{-2,2})for(int b=-2;b<=2;b++){
            var pos=new BlockPos(d.cx(j.slot)+a,d.y+1,d.cz(j.slot)+b);
            if(!l.m_46805_(pos))continue;
            var s=l.m_8055_(pos);
            if(s.m_60734_() instanceof SweetBerryBushBlock&&s.m_61143_(SweetBerryBushBlock.f_57244_)==3)ripe++;
        }
    }
    boolean warehouse=Industry.ready(l,t,Kind.STORE,"barrel");
    boolean shop=Industry.ready(l,t,Kind.SHOP,"smithing_table")||
        Industry.facility(l,t,Annex.Design.CASTLE,0,0,-3,"smithing_table");
    var gain=output(ripe,v.farmers,v.artisans,shop,warehouse,v.food,v.materials);
    v.food+=gain[0];v.materials+=gain[1];
    if(warehouse&&!t.guild.locked()&&!villagers.isEmpty()){
        boolean water=terrain(l,Civilizations.center(t))==Province.Landscape.WATER||
            (Industry.facility(l,t,Annex.Design.PORT,-2,1,2,"cartography_table")&&
             Industry.facility(l,t,Annex.Design.PORT,0,-1,-2,"water"));
        boolean archive=Industry.facility(l,t,Annex.Design.CATHEDRAL,0,0,-3,"bookshelf");
        boolean tavern=Industry.facility(l,t,Annex.Design.TAVERN,2,0,-2,"composter");
        int size=villagers.size();
        record Shift(int index,int sector,int score,net.minecraft.nbt.CompoundTag data){}
        var queue=new ArrayList<Shift>();
        boolean library=archive||Industry.ready(l,t,Kind.LIBRARY,"bookshelf");
        for(int i=0;i<Math.min(96,size);i++){
            int index=(t.guild.cursor+i)%size;
            var npc=villagers.get(index);
            String role=t.people.observed.get(npc.m_20148_());
            if(role==null||npc.m_20148_().equals(t.planner.worker)||!Builders.free(npc))continue;
            int sector=Guild.sector(role);
            if(sector<0||sector==7&&!library)continue;
            var data=((IForgeEntity)(Object)npc).getPersistentData();
            if(!Guild.available(data,now))continue;
            int score=t.guild.need(v,sector)*4+Guild.tier(Guild.practice(data,sector));
            queue.add(new Shift(index,sector,score,data));
        }
        queue.sort(Comparator.comparingInt(Shift::score).reversed());
        for(var shift:queue){
            if(t.guild.work(v,shift.data(),shift.sector(),now,shop,water)){
                t.guild.cursor=(shift.index()+1)%size;
                break;
            }
        }
        if(t.guild.relief(v,tavern))t.event(now,"Таверна · зерно и улов обменены на две единицы пищи");
        else if(t.guild.order(v))t.event(now,"Склад выполнил заказ · казна +1");
    }
    if(gain[0]!=0||gain[1]!=0)t.event(now,"Смена на складе. Пища "+gain[0]+", материалы +"+gain[1]);
 }
}
