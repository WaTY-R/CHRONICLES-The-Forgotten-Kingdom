// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraft.world.entity.Entity.RemovalReason;
import chronicles.civilizations.Realm.Town;

final class Residents {
    static final Set<String> JOBS=Set.of("armorer","butcher","cartographer","cleric","farmer","fisherman","fletcher","leatherworker","librarian","mason","shepherd","toolsmith","weaponsmith");
    static void survey(Town t,ServerLevel l,List<Villager> villagers){
        People a=t.people;
        var center=Civilizations.center(t);
        var poi=l.m_8904_();
        ResourceLocation home=new ResourceLocation("minecraft","home");
        a.beds=(int)poi.m_27121_(h->h.m_203373_(home),center,32,Occupancy.ANY);
        a.free=(int)poi.m_27121_(h->h.m_203373_(home),center,32,Occupancy.HAS_SPACE);
        a.workplaces=(int)poi.m_27121_(h->h.m_203543_().map(k->JOBS.contains(k.m_135782_().m_135815_())).orElse(false),center,32,Occupancy.ANY);
        var live=snapshot(t,villagers);
        a.update(live,l.m_46467_());
        a.ties.clear();a.kin=0;
        a.familyKnown=net.minecraftforge.fml.ModList.get().isLoaded("mca");
        if(a.familyKnown)Families.related(l,a);
        People.summarize(t,live);
    }
    static Map<UUID,String> snapshot(Town t,List<Villager> villagers){
        Map<UUID,String> live=new LinkedHashMap<>();
        for(var e:villagers){
            var p=e.m_20183_();
            if(!e.m_6084_()||!t.contains(p.m_123341_(),p.m_123342_(),p.m_123343_()))continue;
            live.put(e.m_20148_(),e.m_6162_()?"child":BuiltInRegistries.f_256735_.m_7981_(e.m_7141_().m_35571_()).toString());
            if(live.size()>=96)break;
        }
        return live;
    }
    static final class Families {
        static void related(ServerLevel level,People people){
            var tree=forge.net.conczin.mca.server.world.data.FamilyTree.get(level);
            for(var id:people.observed.keySet()){
                var row=tree.getOrEmpty(id);
                if(row.isPresent())people.family(id,!row.get().children().isEmpty(),row.get().streamParents().findAny().isPresent());
            }

        }
    }
    static void leave(EntityLeaveLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel l)||l!=l.m_7654_().m_129783_()||
           !(event.getEntity() instanceof Villager v)||v.m_146911_()!=RemovalReason.KILLED)return;
        var census=Civilizations.data(l);
        for(Town t:census.realm.towns)if(t.people.remove(t,v.m_20148_(),true)){
            t.event(l.m_46467_(),"В поселении умер житель");
            census.m_77762_();
            break;
        }
    }
}
