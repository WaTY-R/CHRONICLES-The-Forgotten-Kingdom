// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.SkillsAPI;

final class Fieldwork {
    static boolean survival(ServerPlayer p){return p.m_6084_()&&!p.m_7500_()&&!p.m_5833_();}
    static void grant(ServerPlayer p,String branch,int amount){
        SkillsAPI.getCategory(new ResourceLocation("veil_chronicles",branch))
            .flatMap(Category::getExperience).ifPresent(x->x.addTotal(p,amount));
    }
    static void harvest(BlockEvent.BreakEvent e){
        if(e.isCanceled()||!(e.getPlayer() instanceof ServerPlayer p)||!survival(p))return;
        var state=e.getState();
        if(!(state.m_60734_() instanceof CropBlock crop)||!crop.m_52307_(state))return;
        var level=p.m_284548_();var pos=e.getPos().m_7949_();
        // Award only after the server has actually removed the ripe block.
        level.m_7654_().m_6937_(new net.minecraft.server.TickTask(level.m_7654_().m_129921_()+1,()->{
            if(p.m_284548_()==level&&survival(p)&&level.m_46805_(pos)&&level.m_8055_(pos)!=state)grant(p,"farming",3);
        }));
    }
    static void furnace(PlayerEvent.ItemSmeltedEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!survival(p))return;
        var out=e.getSmelting();
        int value=switch(BuiltInRegistries.f_257033_.m_7981_(out.m_41720_()).toString()){
            case "minecraft:iron_ingot"->7;case "minecraft:copper_ingot"->4;default->0;
        };
        if(value>0&&!out.m_41619_())grant(p,"smithing",value*Math.min(64,out.m_41613_()));
    }
}
