// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.common.extensions.IForgeEntity;
import chronicles.civilizations.Realm.Town;

/** Server assignment only. Never changes MCA brains, paths, jobs or families. */
final class Builders {
    static boolean free(Villager v){
        return v.m_6084_()&&!v.m_6162_()&&!v.m_8077_()&&v.m_7962_()==null&&
            !v.m_21525_()&&!v.m_21523_()&&!v.m_20159_()&&!v.m_5803_();
    }
    static boolean assign(ServerLevel level,Town t,long now){
        var plan=t.planner;
        int best=-1;
        for(var entry:t.people.observed.entrySet()){
            var id=entry.getKey();
            if(!(level.m_8791_(id) instanceof Villager v)||!free(v))continue;
            var at=v.m_20183_();
            if(!t.contains(at.m_123341_(),at.m_123342_(),at.m_123343_()))continue;
            var role=BuiltInRegistries.f_256735_.m_7981_(v.m_7141_().m_35571_()).toString();
            if(!role.equals(entry.getValue()))continue;
            var tag=((IForgeEntity)(Object)v).getPersistentData();
            if(!Guild.available(tag,now))continue;
            int sector=Guild.sector(role);
            int score=sector==1||sector==2?100+Guild.practice(tag,sector):role.endsWith(":none")?80:0;
            if(score>best||score==best&&id.compareTo(plan.worker)<0){
                best=score;plan.worker=id;plan.assignment=role;
            }
        }
        return best>=0;
    }
}
