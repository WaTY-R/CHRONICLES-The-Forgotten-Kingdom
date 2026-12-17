// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import chronicles.civilizations.Realm.Town;
import chronicles.civilizations.District.*;

final class Zoning {
    static boolean owner(ServerPlayer p,ServerLevel l){
        var profile=l.m_7654_().m_236731_();
        return p!=null&&p.m_6084_()&&p.m_284548_()==l&&p.m_20310_(2)&&profile!=null&&p.m_20148_().equals(profile.getId());
    }
    static String inspect(ServerLevel l,ServerPlayer p,int x,int y,int z){
        BlockPos pos=new BlockPos(x,y,z);
        if(l.m_151570_(pos)||!l.m_6857_().m_61937_(pos)||!l.m_7966_(p,pos)||l.m_7702_(pos)!=null)return "blocked";
        var state=l.m_8055_(pos);
        if(!state.m_60819_().m_76178_())return "liquid";
        return BuiltInRegistries.f_256975_.m_7981_(state.m_60734_()).toString();
    }
    static String authorize(Town t,ServerLevel l,ServerPlayer player,BlockPos center){
        if(!owner(player,l))return "Только владелец одиночного мира с правами оператора может выделить зону.";
        if(t.planner.locked()||t.annex.locked()||t.district.quarantined()||t.district.designated||!t.owner.isEmpty())return "В этом поселении уже есть зона или открытое разрешение.";
        District d=new District();
        d.x=center.m_123341_();d.y=center.m_123342_();d.z=center.m_123343_();
        if(!Civilizations.loaded(l,center))return "Зона не загружена целиком.";
        for(int x=d.x-8;x<=d.x+8;x++)for(int z=d.z-8;z<=d.z+8;z++){
            if(!t.contains(x,d.y-1,z)||!t.contains(x,d.y+4,z)||!Blueprint.BASE.contains(inspect(l,player,x,d.y-1,z)))return "Нужна ровная площадка 17×17 в пределах поселения.";
            for(int y=d.y;y<=d.y+4;y++)if(!inspect(l,player,x,y,z).equals("minecraft:air"))return "Участок занят или защищён. Нужно пять блоков свободной высоты.";
        }
        int local=Frontier.terrain(l,center).style;
        d.style=local<0?Math.floorMod(t.id.hashCode(),2):local;
        d.owner=player.m_20148_();t.planner.owner=d.owner;t.planner.build=true;d.enabled=d.designated=true;t.district=d;
        t.event(l.m_46467_(),"Разрешена застройка 17×17 вокруг "+d.x+", "+d.y+", "+d.z);
        return t.event;
    }
    static boolean valid(ServerLevel l,ServerPlayer p,Town t,District d,Project job){
        return d.fits(t,job.slot)&&District.test(job,d.cx(job.slot),d.y,d.cz(job.slot),(x,y,z)->inspect(l,p,x,y,z));
    }
    static boolean blocked(Town t,Project job,long now){
        job.state=State.BLOCKED;t.district.suspend();
        t.event(now,"Работы остановлены из-за изменения или защиты участка. "+job.status());
        return true;
    }
    static boolean place(ServerLevel l,ServerPlayer p,BlockPos pos,Blueprint.Piece part){
        var key=new ResourceLocation(part.name());
        var block=BuiltInRegistries.f_256975_.m_7745_(key);
        if(block==null||!key.equals(BuiltInRegistries.f_256975_.m_7981_(block))||!l.m_46859_(pos)||!l.m_7966_(p,pos))return false;
        var snap=BlockSnapshot.create(l.m_46472_(),l,pos);
        if(!l.m_7731_(pos,block.m_49966_(),2))return false;
        boolean denied=true;
        try{denied=ForgeEventFactory.onBlockPlace(p,snap,Direction.UP);}
        catch(RuntimeException e){System.getLogger("chronicles").log(System.Logger.Level.WARNING,"District place denied",e);}
        if(denied||!l.m_8055_(pos).m_60713_(block)){
            if(l.m_8055_(pos).m_60713_(block))snap.restore(true,false);
            return false;
        }
        return true;
    }
    private static boolean clear(ServerLevel l,ServerPlayer p,Annex.Site site){
        if(!Civilizations.loaded(l,new BlockPos(site.x,site.y,site.z)))return false;
        return site.clear((x,y,z)->{
            String value=inspect(l,p,x,y,z);
            if(y==site.y-1&&value.equals("liquid")){
                var state=l.m_8055_(new BlockPos(x,y,z));
                return BuiltInRegistries.f_256975_.m_7981_(state.m_60734_()).toString();
            }
            return value;
        });
    }
    static String authorizeAnnex(ServerLevel l,Town t,ServerPlayer p,Annex.Design kind,BlockPos pos){
        var d=t.district;var a=t.annex;
        if(!owner(p,l)||!p.m_20148_().equals(d.owner)||!d.enabled||a.locked()||t.v.paused||
            !t.owner.isEmpty()||d.active()!=null||a.active!=null||t.v.rank()<kind.rank)
            return "Нужны владелец, свободная активная зона и подходящая стадия.";
        var site=a.plots.get(kind);
        if(site==null)site=new Annex.Site(kind,pos.m_123341_(),pos.m_123342_(),pos.m_123343_(),d.style);
        if(!d.withinPermit(p.m_20183_().m_123331_(pos))||!pos.equals(new BlockPos(site.x,site.y,site.z))||!site.affordable(t.v)||!a.space(t,site)||!clear(l,p,site))
            return "Проверь материалы, координаты, основание и свободный объём. Завершённые объекты не повторяются.";
        a.plots.put(kind,site);a.active=site;
        t.event(l.m_46467_(),"Разрешено строительство · "+kind.label);return t.event;
    }
    private static boolean outlying(ServerLevel l,Town t,ServerPlayer p,long now){
        var s=t.annex.active;
        var center=new BlockPos(s.x,s.y,s.z);
        if(!s.affordable(t.v)||!Civilizations.loaded(l,center)||!t.district.withinPermit(p.m_20183_().m_123331_(center)))return false;
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(s.x-s.kind.rx,s.y,s.z-s.kind.rz,
                s.x+s.kind.rx+1,s.y+s.kind.height,s.z+s.kind.rz+1)).isEmpty())return false;
        var part=s.plan.get(s.placed);
        if(!t.annex.space(t,s)||!clear(l,p,s)||!place(l,p,center.m_7918_(part.x(),part.y(),part.z()),part)){
            t.annex.active=null;t.district.suspend();
            t.event(now,"Участок изменён или защищён · "+s.kind.label);return true;
        }
        s.advance(t.v);
        if(s.complete()){t.annex.active=null;t.event(now,"Завершено · "+s.kind.label);}
        return true;
    }
    static boolean tick(ServerLevel l,Town t,long now){
        District d=t.district;
        if(!d.enabled||t.v.paused||t.v.people<2||!t.owner.isEmpty())return false;
        var p=l.m_7654_().m_6846_().m_11259_(d.owner);
        var base=new BlockPos(d.x,d.y,d.z);
        if(!owner(p,l)||!d.withinPermit(p.m_20183_().m_123331_(base))||!Civilizations.loaded(l,base))return false;
        if(t.annex.active!=null)return outlying(l,t,p,now);
        var job=d.active();
        if(job==null){
            if(d.projects.size()>=9||now<d.nextAttempt)return false;
            Kind kind=Kind.values()[d.projects.size()];
            if(kind.rank>t.v.rank()||t.v.materials<kind.cost)return false;
            // Inspect only one candidate per turn. Prefer central reserve first.
            int slot=Math.floorMod((d.cursor++)+4,9);
            d.nextAttempt=now+20;
            if(d.projects.stream().anyMatch(b->b.slot==slot))return false;
            var candidate=new Project(kind,slot,d.style);
            if(!valid(l,p,t,d,candidate))return false;
            d.projects.add(candidate);t.event(now,"Выбрано место под проект «"+kind.label+"»");
            return true;
        }
        if(job.placed==0&&t.v.materials<job.kind.cost)return false;
        if(!valid(l,p,t,d,job))return blocked(t,job,now);
        int x=d.cx(job.slot),z=d.cz(job.slot);
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(x-2,d.y,z-2,x+3,d.y+5,z+3)).isEmpty())return false;
        var part=job.plan.get(job.placed);
        var pos=new BlockPos(x+part.x(),d.y+part.y(),z+part.z());
        if(!place(l,p,pos,part))return blocked(t,job,now);
        if(job.placed++==0)t.v.materials-=job.kind.cost;
        if(job.placed==job.plan.size()){
            job.state=State.COMPLETE;t.event(now,"Завершён проект «"+job.kind.label+"»");
        }
        return true;
    }
}
