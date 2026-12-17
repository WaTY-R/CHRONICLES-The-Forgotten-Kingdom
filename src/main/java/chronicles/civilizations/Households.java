// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;
import chronicles.civilizations.Realm.Town;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import java.util.*;

final class Households {
    static void census(Realm r,Town t,ServerLevel l,List<Villager> villagers){
        var bread=BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation("minecraft","bread"));
        int fed=0;
        long now=l.m_46467_();
        int oldAdults=t.people.adults,oldKin=t.people.kin,oldChildren=t.children;
        Residents.survey(t,l,villagers);
        boolean meal=(t.built==Blueprint.pieces.size()||t.district.furnished)&&t.people.free>0&&t.v.people>=2&&t.v.people<96&&t.v.food>=t.v.people*3+6&&now>=t.nextMeal;
        int remaining=t.people.observed.size();
        for(var e:villagers){
            if(remaining==0)break;
            UUID id=e.m_20148_();
            if(!t.people.observed.containsKey(id))continue;
            remaining--;
            if(!t.members.contains(id)){
                for(Town previous:r.towns)if(previous!=t&&
                    (previous.people.remove(previous,id,false)||previous.members.remove(id))){
                    t.event(now,"Переселение из «"+previous.name+"»");
                    previous.event(now,"Переселение в «"+t.name+"»");
                    break;
                }
                if(t.members.size()>=96){
                    var it=t.members.iterator();
                    while(it.hasNext())if(!t.people.observed.containsKey(it.next())){it.remove();break;}
                }
                t.members.add(id);
            }
            if(e.m_6162_())continue;
            if(meal&&fed<2&&bread!=null&&e.m_35311_().m_18947_(bread)==0){
                ItemStack stack=new ItemStack(bread,3);
                int received=3-e.m_35311_().m_19173_(stack).m_41613_();
                t.v.food-=received;fed+=received>0?1:0;
            }
        }
        if(fed>0){t.nextMeal=now+24000;t.event(now,"Получателей хлеба: "+fed);}
        if(t.people.adults>oldAdults)t.event(now,"Повзрослело жителей: "+(t.people.adults-oldAdults));
        if(t.people.kin>oldKin)t.event(now,"Замечены новые родственные связи MCA");
        if(t.children>oldChildren)t.event(now,"В переписи появились дети: "+(t.children-oldChildren));
        Frontier.produce(l,t,now);
    }
}
