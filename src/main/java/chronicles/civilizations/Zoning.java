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
        if(!l.m_46805_(pos)||l.m_151570_(pos)||!l.m_6857_().m_61937_(pos)||!l.m_7966_(p,pos)||l.m_7702_(pos)!=null)return "blocked";
        var state=l.m_8055_(pos);
        if(!state.m_60819_().m_76178_())return "liquid";
        return BuiltInRegistries.f_256975_.m_7981_(state.m_60734_()).toString();
    }
    static String authorize(Town t,ServerLevel l,ServerPlayer player,BlockPos center){
        if(!owner(player,l))return "Только владелец одиночного мира с правами оператора может выделить зону.";
        if(t.homes.locked()||t.planner.locked()||t.annex.locked()||t.district.quarantined()||t.district.designated||!t.owner.isEmpty())return "В этом поселении уже есть зона или открытое разрешение.";
        District d=new District();
        d.x=center.m_123341_();d.y=center.m_123342_();d.z=center.m_123343_();
        if(!Civilizations.loaded(l,center))return "Зона не загружена целиком.";
        for(int x=d.x-8;x<=d.x+8;x++)for(int z=d.z-8;z<=d.z+8;z++){
            if(!t.contains(x,d.y-1,z)||!t.contains(x,d.y+4,z)||!Blueprint.BASE.contains(inspect(l,player,x,d.y-1,z)))return "Нужна ровная площадка 17×17 в пределах поселения.";
            for(int y=d.y;y<=d.y+4;y++)if(!inspect(l,player,x,y,z).equals("minecraft:air"))return "Участок занят или защищён. Нужно пять блоков свободной высоты.";
        }
        int local=Frontier.terrain(l,center).style;
        d.style=local<0?Math.floorMod(l.m_7328_()+31L*t.x+t.z,2):local;
        d.owner=player.m_20148_();t.planner.next=0;t.planner.owner=d.owner;t.planner.build=true;d.enabled=d.designated=true;t.district=d;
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
        if(!l.m_46805_(pos)||l.m_7702_(pos)!=null||block==null||!key.equals(BuiltInRegistries.f_256975_.m_7981_(block))||!l.m_46859_(pos)||!l.m_7966_(p,pos))return false;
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
        if(t.homes.locked()||t.planner.locked()||!owner(p,l)||!p.m_20148_().equals(d.owner)||!d.enabled||a.locked()||t.v.paused||
            !t.owner.isEmpty()||d.active()!=null||t.homes.active()!=null||a.active!=null||t.v.rank()<kind.rank)
            return "Нужны владелец, свободная активная зона и подходящая стадия.";
        var site=a.plots.get(kind);
        if(site==null)site=new Annex.Site(kind,pos.m_123341_(),pos.m_123342_(),pos.m_123343_(),d.style);
        if(!d.withinPermit(p.m_20183_().m_123331_(pos))||!pos.equals(new BlockPos(site.x,site.y,site.z))||!site.affordable(t.v)||!a.space(t,site)||!clear(l,p,site))
            return "Проверь материалы, координаты, основание и свободный объём. Завершённые объекты не повторяются.";
        a.plots.put(kind,site);a.active=site;a.manual=true;t.planner.next=0;
        t.event(l.m_46467_(),"Разрешено строительство · "+kind.label);return t.event;
    }
    private static boolean outlying(ServerLevel l,Town t,ServerPlayer p,long now){
        var s=t.annex.active;
        var center=new BlockPos(s.x,s.y,s.z);
        if(!s.affordable(t.v)||!Civilizations.loaded(l,center)||t.annex.manual&&!t.district.withinPermit(p.m_20183_().m_123331_(center)))return false;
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
    private static boolean home(ServerLevel l,Town t,ServerPlayer p,long now){
        var plan=t.planner;var homes=t.homes;
        if(!plan.allows(t,p.m_20148_(),true))return false;
        var h=homes.active();
        if(h==null){
            h=homes.candidate(t,l.m_7328_(),now);
            plan.status="Поиск жилого участка";
            if(homes.space(t,h)&&h.clear((x,y,z)->inspect(l,p,x,y,z))){
                homes.plots.add(h);t.event(now,"Жилой участок "+h.x+", "+h.z);
            }
            return true;
        }
        if(!h.paid()&&t.v.materials<h.job.kind.cost){plan.status="Не хватает материалов";return false;}
        if(h.job.placed==h.job.plan.size()){
            plan.status=Housing.furnish(l,p,t,h.job,h.x,h.y,h.z,h);
            if(h.furnished)homes.next=now+Math.max(6000,t.period);
            plan.next=now+600;
            return true;
        }
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(h.x-2,h.y,h.z-2,h.x+3,h.y+5,h.z+3)).isEmpty()){
            plan.status="Жилой участок занят";return false;
        }
        var b=h.job.plan.get(h.job.placed);
        if(!h.clear((x,y,z)->inspect(l,p,x,y,z))||!place(l,p,new BlockPos(h.x+b.x(),h.y+b.y(),h.z+b.z()),b)){
            t.district.suspend();plan.status="Жилой участок изменён или защищён";
            t.event(now,plan.status);return true;
        }
        h.advance(t.v);plan.next=now+10;plan.status="Дом · "+Homes.POI[h.role];return true;
    }
    static boolean tick(ServerLevel l,Town t,long now){
        var a=t.annex;
        var plan=t.planner;
        District d=t.district;
        if(now<plan.next&&plan.next-now<=600)return false;
        plan.next=now+40;
        plan.worker=null;
        boolean loaded=Civilizations.loaded(l,Civilizations.center(t));
        if(loaded)plan.extra=Frontier.terrain(l,Civilizations.center(t)).extra;
        var goal=plan.goal=plan.choose(t,now);
        boolean manual=a.active!=null&&a.manual;
        if(t.v.paused||!t.owner.isEmpty()||plan.locked()||t.homes.locked()||d.quarantined()||a.locked()){
            plan.status="Пауза, занятый участок или повреждение данных";return false;
        }
        if(!manual&&!plan.build){plan.status="Нет разрешения на автоматическую стройку";plan.next=now+600;return false;}
        if(t.v.people<2||t.children>=t.v.people){plan.status="Недостаточно жителей";return false;}
        var id=manual?d.owner:plan.owner;
        if(id==null||d.designated&&(!d.enabled||!id.equals(d.owner))){
            plan.status="Зона остановлена или сменился владелец";return false;
        }
        var p=l.m_7654_().m_6846_().m_11259_(id);
        if(!owner(p,l)){plan.status="Не подтверждены права владельца";return false;}
        if(!CivilizationPlanner.ready(t,loaded)){plan.status="Территория выгружена";return false;}
        if(!manual&&!plan.allows(t,id,false)){plan.status="Нет разрешения";return false;}
        if(goal==null&&!manual&&(!d.designated||d.furnished||now<plan.furniture||d.projects.stream().noneMatch(j->j.kind==Kind.COTTAGE&&j.state==State.COMPLETE))){
            plan.status="Нет доступных проектов";plan.next=now+200;return false;
        }
        if(!manual&&goal!=null&&goal.kind()!=null&&d.active()==null&&t.v.materials<goal.cost()&&(!d.designated||d.furnished)){
            plan.status="Не хватает материалов";return false;
        }
        if(!Builders.assign(l,t,now)){plan.status="Нет свободных взрослых";return false;}
        if(!d.designated){
            if(now<plan.retry[0]||goal==null){plan.status="Повтор поиска квартала позже";return false;}
            var b=plan.candidate(t,null,l.m_7328_(),now);
            plan.status="Поиск ровного квартала 17×17";
            if(t.distance(b.x(),b.z())<=144){
                authorize(t,l,p,new BlockPos(b.x(),b.y(),b.z()));
                if(t.district.designated){plan.retry[0]=0;plan.status="Участок согласован";}
            }
            return true;
        }
        var job=d.active();
        if(job==null&&!manual&&!d.furnished&&now>=plan.furniture&&d.projects.stream().anyMatch(j->j.kind==Kind.COTTAGE&&j.state==State.COMPLETE)){
            plan.furniture=now+1200;
            plan.status=Housing.manage(l,p,t,false,true);
            return true;
        }
        if(!manual&&goal!=null&&goal.home())return home(l,t,p,now);
        if(manual||goal!=null&&goal.design()!=null){
            var k=manual?a.active.kind:goal.design();
            if(!manual&&!plan.allows(t,id,true)){plan.status="Расширение запрещено";return false;}
            var s=a.plots.get(k);
            if(s==null){
                if(t.v.materials<k.cost){plan.status="Не хватает материалов";return false;}
                var point=plan.candidate(t,k,l.m_7328_(),now);
                plan.status="Поиск участка · "+k.label;
                if(k==Annex.Design.BRIDGE&&!CivilizationPlanner.crossing(t,point.x(),point.z()))return true;
                s=new Annex.Site(k,point.x(),point.y(),point.z(),d.style);
                if(!s.affordable(t.v)||!a.space(t,s)||!clear(l,p,s))return true;
                a.plots.put(k,s);a.manual=false;a.active=s;
                t.event(now,"Выбран участок · "+k.label);return true;
            }
            a.active=s;a.manual=manual;
            if(!s.affordable(t.v)){plan.status="Не хватает материалов";return false;}
            plan.status="Ожидание загрузки, допуска или освобождения участка";
            boolean changed=outlying(l,t,p,now);
            if(changed){plan.status=d.enabled?"Строительство · "+k.label:"Участок изменён или защищён";plan.next=now+(s.complete()?600:10);}
            return changed;
        }
        if(!Civilizations.loaded(l,new BlockPos(d.x,d.y,d.z))){plan.status="Квартал выгружен";return false;}
        if(job==null){
            if(goal==null){plan.status="Нет доступных проектов";return false;}
            Kind kind=goal.kind();
            if(t.v.materials<kind.cost){plan.status="Не хватает материалов";return false;}
            int slot=(plan.slot+4)%9;
            plan.slot=(plan.slot+1)%9;
            if(plan.slot==0)plan.retry[0]=now+1600;
            plan.status="Поиск свободного места в квартале";
            if(d.projects.stream().anyMatch(b->b.slot==slot))return true;
            var candidate=new Project(kind,slot,d.style);
            if(!valid(l,p,t,d,candidate))return true;
            plan.retry[0]=0;d.projects.add(candidate);t.event(now,"Выбрано место под проект «"+kind.label+"»");
            return true;
        }
        plan.status="Не хватает материалов";
        if(job.placed==0&&t.v.materials<job.kind.cost)return false;
        plan.status="Участок занят, изменён или защищён";
        if(!valid(l,p,t,d,job))return blocked(t,job,now);
        int x=d.cx(job.slot),z=d.cz(job.slot);
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(x-2,d.y,z-2,x+3,d.y+5,z+3)).isEmpty())return false;
        var part=job.plan.get(job.placed);
        var pos=new BlockPos(x+part.x(),d.y+part.y(),z+part.z());
        if(!place(l,p,pos,part))return blocked(t,job,now);
        plan.status="Идёт строительство";plan.next=now+10;
        if(job.placed++==0)t.v.materials-=job.kind.cost;
        if(job.placed==job.plan.size()){
            plan.next=now+600;job.state=State.COMPLETE;t.event(now,"Завершён проект «"+job.kind.label+"»");
        }
        return true;
    }
}
