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
import java.util.UUID;
import chronicles.civilizations.Realm.Town;

final class Worksite {
    static boolean clear(ServerLevel l,Town t,int x,int y,int z,int prefix){
        BlockPos low=new BlockPos(x-1,y-1,z-1),high=new BlockPos(x+1,y+3,z+1);
        if(l.m_151570_(low)||l.m_151570_(high)||!l.m_6857_().m_61937_(low)||!l.m_6857_().m_61937_(high)||!l.m_46832_(low,high))return false;
        return Blueprint.valid(t,x,y,z,prefix,(a,b,c)->{
            BlockPos pos=new BlockPos(a,b,c);
            if(l.m_7702_(pos)!=null)return "blocked";
            var state=l.m_8055_(pos);
            if(!state.m_60819_().m_76178_())return "liquid";
            return BuiltInRegistries.f_256975_.m_7981_(state.m_60734_()).toString();
        });
    }
    static String permit(ServerLevel l,Town t,ServerPlayer p,BlockPos plot){
        if(t.district.quarantined()||t.district.enabled||t.built>0||!t.owner.isBlank())return "Площадка уже выделена или занята.";
        if(!clear(l,t,plot.m_123341_(),plot.m_123342_(),plot.m_123343_(),0))return "Отказ. Проверь границы, грунт и свободный объём 3×4×3.";
        t.px=plot.m_123341_();t.py=plot.m_123342_();t.pz=plot.m_123343_();
        t.owner=p.m_20148_().toString();t.event(l.m_46467_(),"Разрешена мастерская в "+t.px+", "+t.pz);
        return "Разрешена одна мастерская. Нужно 8 материалов, минимум два жителя и присутствие владельца разрешения.";
    }
    static void suspend(Town t,long now,String why){
        t.owner="";t.event(now,why);
    }
    // At most one placement. Recheck the entire footprint after each delay. Never remove prior blocks.
    static boolean tick(ServerLevel l,Town t,long now){
        if(t.owner.isEmpty()||t.v.paused||t.built>=Blueprint.pieces.size()||t.v.people<2||(t.built==0&&t.v.materials<8))return false;
        ServerPlayer p=l.m_7654_().m_6846_().m_11259_(UUID.fromString(t.owner));
        BlockPos site=new BlockPos(t.px,t.py,t.pz);
        if(p==null||p.m_284548_()!=l||!p.m_20310_(2)||p.m_20183_().m_123331_(site)>48*48||!Civilizations.loaded(l,site))return false;
        if(!clear(l,t,t.px,t.py,t.pz,t.built)){
            suspend(t,now,"Работы остановлены из-за изменения участка");return true;
        }
        var piece=Blueprint.pieces.get(t.built);
        var pos=site.m_7918_(piece.x(),piece.y(),piece.z());
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(pos)).isEmpty())return false;
        var block=BuiltInRegistries.f_256975_.m_7745_(new ResourceLocation(piece.name()));
        if(block==null||!l.m_7966_(p,pos)||!l.m_46859_(pos)){suspend(t,now,"Конфликт площадки");return true;}
        var snap=BlockSnapshot.create(l.m_46472_(),l,pos);
        if(!l.m_7731_(pos,block.m_49966_(),2)){suspend(t,now,"Размещение отклонено");return true;}
        boolean denied=true;
        try{denied=ForgeEventFactory.onBlockPlace(p,snap,Direction.UP);}
        catch(RuntimeException rejected){System.getLogger("chronicles").log(System.Logger.Level.WARNING,"Placement denied",rejected);}
        if(denied||!l.m_8055_(pos).m_60713_(block)){
            if(l.m_8055_(pos).m_60713_(block))snap.restore(true,false);
            suspend(t,now,"Защита территории остановила работы");return true;
        }
        if(t.built++==0){t.v.materials-=8;t.event(now,"Начато строительство мастерской");}
        if(t.built==Blueprint.pieces.size())suspend(t,now,"Открыта мастерская с верстаком");
        return true;
    }
}
