// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import chronicles.civilizations.Realm.Town;

@Mod("chronicles_civilizations")
public final class Civilizations {
    public Civilizations(){ Ledger.register();MinecraftForge.EVENT_BUS.addListener(Residents::leave);
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,Industry::harvest);
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        MinecraftForge.EVENT_BUS.addListener(this::tick);
    }
    static final class Census extends SavedData {
        Realm realm=new Realm();
        int player,scan,site,trade;
        static Census from(CompoundTag n){
            Census c=new Census();c.realm=Realm.read(n);
            if(n.m_128471_("registered"))c.m_77762_();
            return c;
        }
        @Override public CompoundTag m_7176_(CompoundTag n){return realm.save(n);}
    }
    static Census data(ServerLevel l){return l.m_8895_().m_164861_(Census::from,Census::new,"chronicles_civilizations_v1");}
    static Town at(Realm r,BlockPos p){return r.at(p.m_123341_(),p.m_123342_(),p.m_123343_());}
    static BlockPos center(Town t){return new BlockPos(t.x,t.y,t.z);}
    static boolean loaded(ServerLevel l,BlockPos p){return l.m_46832_(p.m_7918_(-32,0,-32),p.m_7918_(32,0,32));}
    // MCA villagers inherit Villager. Only count living entities inside the circular boundary.
    static void scan(ServerLevel l,Town t){
        var residents=l.m_6443_(Villager.class,new AABB(center(t)).m_82400_(32),e->e.m_6084_());
        int old=t.v.people,rank=t.v.rank();
        if(t.v.registered)Households.census(data(l).realm,t,l,residents);
        else People.summarize(t,Residents.snapshot(t,residents));
        if(old!=t.v.people)t.event(l.m_46467_(),"Перепись: "+t.v.people+" жителей");
        if(rank!=t.v.rank())t.event(l.m_46467_(),"Статус: "+t.v.stage());
    }
    static Town register(ServerLevel l,Census c,BlockPos pos,boolean manual){
        if(!loaded(l,pos))return null;
        Town candidate=new Town();
        candidate.x=pos.m_123341_();candidate.y=pos.m_123342_();candidate.z=pos.m_123343_();
        scan(l,candidate);
        if(candidate.v.people<2||(!manual && !l.m_8802_(pos) && (candidate.v.people<3||candidate.v.jobs<2)))return null;
        Town t=c.realm.register(candidate.x,candidate.y,candidate.z,l.m_46467_());
        if(t!=null){
            t.v.census(candidate.v.people,candidate.v.jobs,candidate.v.farmers,candidate.v.artisans);
            t.children=candidate.children;t.professions=candidate.professions;c.m_77762_();
        }
        return t;
    }
    static void discover(ServerLevel l,Census c){
        var players=l.m_6907_();
        if(players.isEmpty()||c.realm.towns.size()>=Realm.MAX)return;
        var p=players.get(Math.floorMod(c.player++,players.size()));
        var list=l.m_6443_(Villager.class,new AABB(p.m_20183_()).m_82377_(96,48,96),e->e.m_6084_()&&!e.m_6162_());
        if(list.isEmpty())return;
        for(int i=0;i<Math.min(8,list.size());i++){
            BlockPos b=list.get(Math.floorMod(c.scan++,list.size())).m_20183_();
            if(at(c.realm,b)!=null)continue;
            Town t=register(l,c,b,false);
            if(t!=null)tell(p,"В летопись внесено поселение «"+t.name+"»");
            break;
        }
    }
    void tick(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        ServerLevel l=e.getServer().m_129783_();long now=l.m_46467_();
        Census c=data(l);
        if(now%2==1&&Routes.advance(c.realm,l,now))c.m_77762_();
        if(now%SimulationBudget.LIVE.discoveryTicks()==0){discover(l,c);return;}
        if(now%40==2&&!c.realm.towns.isEmpty()){
            Town market=c.realm.towns.get(Math.floorMod(c.trade++,c.realm.towns.size()));
            if(market.people.when<0&&loaded(l,center(market))&&l.m_6907_().stream().anyMatch(p->p.m_20183_().m_123331_(center(market))<6400)){
                scan(l,market);c.m_77762_();
            }
            if(Routes.offer(c.realm,market,l,now))c.m_77762_();
            return;
        }
        if(now%5==1&&!c.realm.towns.isEmpty()){
            Town site=c.realm.towns.get(Math.floorMod(c.site++,c.realm.towns.size()));
            if(Worksite.tick(l,site,now)||Zoning.tick(l,site,now))c.m_77762_();
        }
        Town t=c.realm.due(now,SimulationBudget.LIVE.townChecks());
        if(t==null)return;
        BlockPos b=center(t);
        if((t.planner.build||l.m_6907_().stream().anyMatch(p->p.m_20183_().m_123331_(b)<6400))&&loaded(l,b))scan(l,t);
        if(t.step(now))c.m_77762_();
    }
    static String facts(ServerLevel l,Realm r,Town t){
        Town nearest=null;double best=512*512;
        for(Town n:r.towns)if(n!=t&&n.distance(t.x,t.z)<best){best=n.distance(t.x,t.z);nearest=n;}
        return "Рейсов в пути: "+r.exchange.trips.values().stream().filter(f->f.origin.equals(t.id)||f.target.equals(t.id)).count()+". "+t.name+" · "+Markets.specialization(t)+" · "+t.v.summary()+", детей "+t.children+". Община: "+Frontier.house(l,t)+". Последняя перепись: "+t.professions+
            ". "+(t.built==Blueprint.pieces.size()?"Мастерская с верстаком. ":"")+t.district.summary()+". "+t.people.summary()+" Событие: "+t.event+". Летопись: "+t.history+". "+
            (nearest==null?"Соседи в радиусе 512 не зарегистрированы.":"Сосед: "+nearest.name+". Отношения: "+Exchange.relationship(t,nearest)+".");
    }
    public static String visited(ServerPlayer p){
        var l=p.m_284548_();
        if(l!=p.m_20194_().m_129783_())return "";
        Town t=at(data(l).realm,p.m_20183_());return t==null?"":t.name;
    }
    public static String localSettlement(LivingEntity npc){
        if(!(npc.m_9236_() instanceof ServerLevel l)||l!=l.m_7654_().m_129783_()||!l.m_7654_().m_18695_())return "";
        Town t=at(data(l).realm,npc.m_20183_());
        return t==null?"":t.name;
    }
    /** A read-only observation on the server thread. Never infer a road from a nearby town. */
    public static String report(LivingEntity npc,String topic,boolean en){
        String unknown=en?"I have no census record for this place.":"В летописи нет записи об этой местности.";
        if(!(npc.m_9236_() instanceof ServerLevel l)||l!=l.m_7654_().m_129783_()||!l.m_7654_().m_18695_())return unknown;
        Realm r=data(l).realm;
        Town t=at(r,npc.m_20183_());
        if(t==null)return unknown;
        String heading=(en?"Settlement: ":"Поселение — ")+t.name+". ";
        if("NAME".equals(topic))return heading.strip();
        int count=t.v.people;
        String noun=count%100>=11&&count%100<=14?" жителей":switch(count%10){case 1->" житель";case 2,3,4->" жителя";default->" жителей";};
        String census=(en?"Last census: ":"Последняя перепись — ")+t.v.people+
            (en?". Occupations: ":noun+". Занятия — ")+t.professions.replace("{","").replace("}","").replace("="," × ")+". ";
        if("CENSUS".equals(topic))return heading+census.strip();
        if("STORES".equals(topic))return heading+(en?"Food: ":"Пища — ")+t.v.food+
            (en?", materials: ":", материалы — ")+t.v.materials+(en?", treasury: ":", казна — ")+t.v.reserve+".";
        if("BUILDINGS".equals(topic))return heading+(t.built==Blueprint.pieces.size()?
            (en?"Workshop completed. ":"Мастерская завершена. "):"")+t.district.summary();
        if("ROUTES".equals(topic)){
            long n=r.exchange.trips.values().stream().filter(f->f.origin.equals(t.id)||f.target.equals(t.id)).count();
            return heading+census+(en?"Trips in progress: ":"Рейсов в пути — ")+n+
                (en?". The register does not confirm road conditions.":". О состоянии дорог у меня нет достоверных сведений.");
        }
        return (en?"Chronicle record: ":"Из летописи. ")+facts(l,r,t);
    }
    public static String nearbySummary(LivingEntity npc){
        if(!(npc.m_9236_() instanceof ServerLevel l)||l!=l.m_7654_().m_129783_()||!l.m_7654_().m_18695_())return "";
        Realm r=data(l).realm;Town t=at(r,npc.m_20183_());return t==null?"":facts(l,r,t);
    }
    void commands(RegisterCommandsEvent e){
        var root=Commands.m_82127_("settlement");
        for(String verb:new String[]{"buildcore","buildoff","expand32","noexpand","found","status","pause","resume","list","revoke","isolate","open","delegate","supervise","cancelzone","resumezone","furnish","supply","projects","journal"}){
            root.then(Commands.m_82127_(verb).requires(s->verb.equals("supply")||verb.equals("status")||verb.equals("projects")||verb.equals("journal")||s.m_6761_(2))
                .executes(c->action(c.getSource().m_81375_(),verb,0)));
        }
        for(var design:Annex.Design.values()){
            root.then(Commands.m_82127_(design.name().toLowerCase(Locale.ROOT)).requires(s->s.m_6761_(2))
                .then(Commands.m_82129_("dx",IntegerArgumentType.integer(-30,30))
                .then(Commands.m_82129_("dz",IntegerArgumentType.integer(-30,30)).executes(ctx->{
                    var player=ctx.getSource().m_81375_();var level=player.m_284548_();
                    if(level!=player.m_20194_().m_129783_())return tell(player,"Только в обычном мире.");
                    var registry=data(level);var town=at(registry.realm,player.m_20183_());
                    if(town==null)return tell(player,"Вне поселения.");
                    var plot=player.m_20183_().m_7918_(IntegerArgumentType.getInteger(ctx,"dx"),0,IntegerArgumentType.getInteger(ctx,"dz"));
                    String result=Zoning.authorizeAnnex(level,town,player,design,plot);
                    registry.m_77762_();return tell(player,result);
                }))));
        }
        for(String permit:new String[]{"permit","zone"})root.then(Commands.m_82127_(permit).requires(s->s.m_6761_(2))
            .then(Commands.m_82129_("dx",IntegerArgumentType.integer(-30,30))
            .then(Commands.m_82129_("dz",IntegerArgumentType.integer(-30,30)).executes(c->{
                ServerPlayer p=c.getSource().m_81375_();ServerLevel l=p.m_284548_();
                if(l!=p.m_20194_().m_129783_())return tell(p,"Только в обычном мире.");
                Census registry=data(l);Town t=at(registry.realm,p.m_20183_());
                if(t==null)return tell(p,"Вне границ поселения.");
                BlockPos plot=p.m_20183_().m_7918_(IntegerArgumentType.getInteger(c,"dx"),0,IntegerArgumentType.getInteger(c,"dz"));
                String result=permit.equals("zone")?Zoning.authorize(t,l,p,plot):Worksite.permit(l,t,p,plot);registry.m_77762_();return tell(p,result);
            }))));
        for(String name:new String[]{"embargo","restoretrade"})root.then(Commands.m_82127_(name).requires(s->s.m_6761_(2))
            .then(Commands.m_82129_("index",IntegerArgumentType.integer(1,Realm.MAX)).executes(c->{
                var p=c.getSource().m_81375_();var l=p.m_284548_();
                if(l!=p.m_20194_().m_129783_())return tell(p,"Только в обычном мире.");
                var census=data(l);var r=census.realm;Town a=at(r,p.m_20183_());
                int i=IntegerArgumentType.getInteger(c,"index")-1;
                if(a==null||i>=r.towns.size()||r.towns.get(i)==a)return tell(p,"Выбери соседнее поселение по номеру из летописи.");
                var b=r.towns.get(i);if(a.distance(b.x,b.z)>512*512)return tell(p,"Это поселение слишком далеко.");
                Markets.embargo(a,b,name.equals("embargo"),l.m_46467_());census.m_77762_();return tell(p,a.event);
            })));
        root.then(Commands.m_82127_("period").requires(s->s.m_6761_(2)).then(Commands.m_82129_("ticks",IntegerArgumentType.integer(200,96000))
            .executes(c->action(c.getSource().m_81375_(),"period",IntegerArgumentType.getInteger(c,"ticks")))));
        e.getDispatcher().register(Commands.m_82127_("chronicles").then(root));
    }
    static int action(ServerPlayer p,String verb,int interval){
        ServerLevel l=p.m_20194_().m_129783_();
        if(l!=p.m_284548_())return tell(p,"Только в обычном мире.");
        Census c=data(l);Realm r=c.realm;
        if(verb.equals("list")){
            for(Town n:r.towns.stream().limit(20).toList())tell(p,n.name+" · "+n.id+" · "+n.x+", "+n.z);
            return tell(p,"Поселений: "+r.towns.size());
        }
        Town t=at(r,p.m_20183_());
        if(t==null&&verb.equals("found"))t=register(l,c,p.m_20183_(),true);
        if(t==null)return tell(p,"Вне границ поселения. Для основания нужны два жителя, загруженная местность и свободный участок.");
        if(verb.equals("buildcore")||verb.equals("buildoff")||verb.equals("expand32")||verb.equals("noexpand")){
            var plan=t.planner;
            if(!Zoning.owner(p,l)||t.homes.locked()||plan.locked()||t.district.quarantined()||t.annex.locked()||
               plan.owner!=null&&!p.m_20148_().equals(plan.owner)||t.district.designated&&!p.m_20148_().equals(t.district.owner))
                return tell(p,"Нужны владелец мира и исправные записи участков.");
            plan.owner=p.m_20148_();plan.next=0;
            switch(verb){
                case "buildcore"->plan.build=true;
                case "buildoff"->{plan.stop();t.annex.active=null;}
                case "expand32"->plan.expand=true;
                case "noexpand"->{plan.expand=false;t.annex.active=null;}
            }
            plan.status="Настройки изменены";
            t.event(l.m_46467_(),"Стройка "+(plan.build?"вкл":"выкл")+" · расширение "+(plan.expand?"до 32":"выкл"));
            c.m_77762_();return tell(p,t.event);
        }
        if(verb.equals("supply")){
            String s=Industry.donate(l,p,t);c.m_77762_();return tell(p,s);
        }
        if(verb.equals("isolate")||verb.equals("open")){
            t.closed=verb.equals("isolate");t.event(l.m_46467_(),t.closed?"Торговля остановлена":"Торговля открыта");c.m_77762_();
        }
        if(verb.equals("journal"))return Ledger.show(p,r,t);if(verb.equals("projects"))return tell(p,"Радиус застройки "+District.buildRadius(t)+". "+t.district.summary());
        if(verb.equals("resumezone")||verb.equals("furnish")){
            String s=Housing.manage(l,p,t,verb.equals("resumezone"));c.m_77762_();return tell(p,s);
        }
        if(verb.equals("delegate")||verb.equals("supervise")){
            District d=t.district;
            var base=new BlockPos(d.x,d.y,d.z);
            if(!Zoning.owner(p,l)||!d.delegate(p.m_20148_(),verb.equals("delegate"),p.m_20183_().m_123331_(base)))
                return tell(p,"Нужна активная зона и её владелец рядом.");
            return tell(p,d.summary());
        }
        if(verb.equals("cancelzone")){
            if(!Zoning.owner(p,l)||!p.m_20148_().equals(t.district.owner))return tell(p,"Управлять участком может его владелец.");
            t.planner.stop();t.annex.active=null;t.district.cancel();t.event(l.m_46467_(),"Застройка прекращена владельцем");c.m_77762_();
        }
        if(verb.equals("revoke")&&!t.owner.isEmpty()){Worksite.suspend(t,l.m_46467_(),"Разрешение отозвано");c.m_77762_();}
        if(interval>0||verb.equals("pause")||verb.equals("resume")){
            t.configure(l.m_46467_(),interval>0?interval:t.period,interval>0?t.v.paused:verb.equals("pause"));c.m_77762_();
        }
        return tell(p,facts(l,r,t));
    }
    static int tell(ServerPlayer p,String s){p.m_213846_(Component.m_237113_(s));return 1;}
}
