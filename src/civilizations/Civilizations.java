package chronicles.civilizations;

import java.util.HashSet;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("chronicles_civilizations")
public final class Civilizations {
    public Civilizations(){
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        MinecraftForge.EVENT_BUS.addListener(this::tick);
    }
    static final class Census extends SavedData {
        final Village v=new Village();
        static Census from(CompoundTag n){
            Census c=new Census();
            Village v=c.v;
            v.registered=n.m_128471_("registered");
            v.paused=n.m_128471_("paused");
            v.position=n.m_128454_("position");
            v.last=Math.max(0,n.m_128454_("last"));
            v.census(n.m_128451_("people"),n.m_128451_("jobs"),n.m_128451_("farmers"),n.m_128451_("artisans"));
            v.food=Village.bound(n.m_128451_("food"),Village.CAP);
            v.materials=Village.bound(n.m_128451_("materials"),Village.CAP);
            v.reserve=Village.bound(n.m_128451_("reserve"),Village.CAP);
            v.cycles=Village.bound(n.m_128451_("cycles"),1_000_000);
            return c;
        }
        @Override public CompoundTag m_7176_(CompoundTag n){
            n.m_128379_("registered",v.registered);
            n.m_128379_("paused",v.paused);
            n.m_128356_("position",v.position);
            n.m_128356_("last",v.last);
            n.m_128405_("people",v.people);
            n.m_128405_("jobs",v.jobs);
            n.m_128405_("farmers",v.farmers);
            n.m_128405_("artisans",v.artisans);
            n.m_128405_("food",v.food);
            n.m_128405_("materials",v.materials);
            n.m_128405_("reserve",v.reserve);
            n.m_128405_("cycles",v.cycles);
            return n;
        }
    }
    static Census data(ServerLevel l) {
        return l.m_8895_().m_164861_(Census::from,Census::new,"chronicles_civilizations_v1");
    }
    static void scan(ServerLevel l,BlockPos pos,Village v){
        var residents=l.m_6443_(Villager.class,new AABB(pos).m_82400_(32),e->e.m_6084_());
        var jobs=new HashSet<String>();
        int farm=0, craft=0;
        for(var e:residents){
            if(e.m_6162_())continue;
            var job=BuiltInRegistries.f_256735_.m_7981_(e.m_7141_().m_35571_()).toString();
            if(job.equals("minecraft:none")||job.equals("minecraft:nitwit"))continue;
            jobs.add(job);
            switch(job){
                case "minecraft:farmer","minecraft:fisherman" -> farm++;
                case "minecraft:mason","minecraft:toolsmith","minecraft:armorer","minecraft:weaponsmith" -> craft++;
            }
        }
        v.census(residents.size(),jobs.size(),farm,craft);
    }
    void tick(TickEvent.ServerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END)return;
        var l=e.getServer().m_129783_();
        long now=l.m_46467_();
        if(now%200!=0)return;
        Census c=data(l);
        Village v=c.v;
        if(!v.registered||v.paused||now-v.last<Village.PERIOD)return;
        var pos=BlockPos.m_122022_(v.position);
        if(l.m_6907_().stream().anyMatch(p->new AABB(pos).m_82400_(48).m_82390_(p.m_20182_()))
            &&l.m_46832_(pos.m_7918_(-32,0,-32),pos.m_7918_(32,0,32)))scan(l,pos,v);
        v.advance(now);
        c.m_77762_();
    }
    void commands(RegisterCommandsEvent e){
        var root=Commands.m_82127_("settlement");
        for(String verb:new String[]{"found","status","pause","resume"}) {
            root.then(Commands.m_82127_(verb).requires(s->verb.equals("status")||s.m_6761_(2))
                .executes(c->action(c.getSource().m_81375_(),verb)));
        }
        e.getDispatcher().register(Commands.m_82127_("chronicles").then(root));
    }
    static int action(ServerPlayer p,String verb){
        ServerLevel l=p.m_20194_().m_129783_();
        Census c=data(l); Village v=c.v;
        if(verb.equals("found")&&!v.registered){
            if(l!=p.m_284548_())return tell(p,"Основание доступно в обычном мире.");
            BlockPos pos=p.m_20183_();
            scan(l,pos,v);
            if(v.people<2)return tell(p,"В пределах 32 блоков нужны хотя бы два жителя.");
            v.registered=true;v.position=pos.m_121878_();v.last=l.m_46467_();
            c.m_77762_();
        }
        if(!v.registered)return tell(p,"Поселение ещё не зарегистрировано.");
        if(verb.equals("pause")||verb.equals("resume")){
            boolean pause=verb.equals("pause");
            if(pause!=v.paused){v.paused=pause;v.last=l.m_46467_();c.m_77762_();}
        }
        return tell(p,"Дозорный предел · "+v.summary());
    }
    static int tell(ServerPlayer p,String s){p.m_213846_(Component.m_237113_(s));return 1;}
}
