// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import chronicles.civilizations.District.*;
import chronicles.civilizations.Realm.Town;

/** No automated container reads, block writes or item spawning. */
final class Industry {
    static boolean ready(ServerLevel l,Town t,Kind k,String id){
        var d=t.district;
        for(var j:d.projects)if(j.state==State.COMPLETE&&j.kind==k){
            var b=new BlockPos(d.cx(j.slot)+(k==Kind.STORE?1:-1),d.y,d.cz(j.slot)-1);
            if(l.m_46805_(b)&&BuiltInRegistries.f_256975_.m_7981_(l.m_8055_(b).m_60734_()).toString().equals("minecraft:"+id))return true;
        }
        return false;
    }
    // Only use the workstation in a completed plan, never a nearby player workstation.
    static boolean facility(ServerLevel level,Town town,Annex.Design kind,int dx,int dy,int dz,String expected){
        var site=town.annex.plots.get(kind);
        if(site==null||!site.complete())return false;
        var pos=new BlockPos(site.x+dx,site.y+dy,site.z+dz);
        return level.m_46805_(pos)&&BuiltInRegistries.f_256975_.m_7981_(level.m_8055_(pos).m_60734_())
                .toString().equals("minecraft:"+expected);
    }
    static String donate(ServerLevel l,ServerPlayer p,Town t){
        var d=t.district;var v=t.v;
        if(p.m_7500_()||p.m_5833_()||!p.m_6084_()||!d.enabled||v.paused||!ready(l,t,Kind.STORE,"barrel"))
            return "Нужен действующий склад и режим выживания.";
        var stack=p.m_21205_();
        if(stack.m_41619_()||stack.m_41782_())return "Возьми обычные ягоды, хлеб или железный слиток в основную руку.";
        int value=switch(BuiltInRegistries.f_257033_.m_7981_(stack.m_41720_()).toString()){
            case "minecraft:sweet_berries"->1;case "minecraft:bread"->3;case "minecraft:iron_ingot"->-2;default->0;
        };
        if(value==0)return "Склад принимает ягоды, хлеб и железо.";
        if(value<0&&v.artisans>0&&ready(l,t,Kind.SHOP,"smithing_table"))value=-3;
        if(value>0?v.food+value>Village.CAP:v.materials-value>Village.CAP)return "Склад заполнен.";
        stack.m_41774_(1);Frontier.delivered(p,t,value<0);
        if(value>0)v.food+=value;else v.materials-=value;
        t.event(l.m_46467_(),value>0?"На склад сдано пищи: "+value:"Железо переработано в материалы: "+(-value));return t.event;
    }
    static void harvest(PlayerInteractEvent.RightClickBlock event){
        if(event.isCanceled()||!(event.getEntity() instanceof ServerPlayer p)||p.m_7500_()||p.m_5833_()||
            event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND)return;
        var l=p.m_284548_();var pos=event.getPos().m_7949_();
        if(l!=p.m_20194_().m_129783_()||!l.m_46805_(pos)||p.m_20183_().m_123331_(pos)>64)return;
        var ripe=l.m_8055_(pos);
        if(!(ripe.m_60734_() instanceof SweetBerryBushBlock)||ripe.m_61143_(SweetBerryBushBlock.f_57244_)!=3)return;
        var c=Civilizations.data(l);Town t=Civilizations.at(c.realm,pos);if(t==null)return;
        var d=t.district;
        if(!d.enabled||t.v.paused||t.v.farmers==0||pos.m_123342_()!=d.y+1||d.projects.stream().noneMatch(j->
          j.kind==Kind.FARM&&j.state==State.COMPLETE&&Math.abs(pos.m_123341_()-d.cx(j.slot))==2&&Math.abs(pos.m_123343_()-d.cz(j.slot))<=2))return;
        l.m_7654_().m_6937_(new net.minecraft.server.TickTask(l.m_7654_().m_129921_()+1,()->{
            if(!d.enabled||t.v.paused||!l.m_46805_(pos)||t.v.food>=Village.CAP||l.m_46467_()<d.nextHarvest)return;
            var now=l.m_8055_(pos);
            if(now.m_60734_()!=ripe.m_60734_()||now.m_61143_(SweetBerryBushBlock.f_57244_)!=1)return;
            t.v.food++;d.nextHarvest=l.m_46467_()+200;
            t.event(l.m_46467_(),"Фермер заготовил пищу после сбора спелых ягод: +1");c.m_77762_();
        }));
    }
}
