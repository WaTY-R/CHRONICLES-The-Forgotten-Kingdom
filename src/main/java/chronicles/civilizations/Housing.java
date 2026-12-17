// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import chronicles.civilizations.District.*;
import chronicles.civilizations.Realm.Town;

/** Furniture is a separate owner transaction, never a change to a saved plan. */
final class Housing {
    static String manage(ServerLevel l,ServerPlayer p,Town t,boolean resume){
        return manage(l,p,t,resume,false);
    }
    static String manage(ServerLevel l,ServerPlayer p,Town t,boolean resume,boolean auto){
        District d=t.district;
        var base=new BlockPos(d.x,d.y,d.z);
        if(t.homes.locked()||t.planner.locked()||t.annex.locked()||!d.designated||!Zoning.owner(p,l)||!p.m_20148_().equals(d.owner)||
           (auto?!t.planner.allows(t,p.m_20148_(),false):p.m_20183_().m_123331_(base)>48*48)||
           !Civilizations.loaded(l,base))return "Нужен владелец с правами оператора рядом с загруженной зоной.";
        long now=l.m_46467_();
        if(resume){
            if(d.enabled||d.active()!=null||!t.owner.isEmpty())return "Зона уже активна или занята.";
            if(!d.resume(j->Zoning.valid(l,p,t,d,j)))
                return "Участок изменён или защищён. Разрешение не выдано.";
            t.planner.owner=d.owner;t.planner.build=true;t.planner.next=0;
            t.event(now,"Владелец вновь разрешил застройку");return t.event;
        }
        Project house=d.projects.stream().filter(j->j.kind==Kind.COTTAGE&&j.state==State.COMPLETE).findFirst().orElse(null);
        if(!d.enabled||house==null||d.furnished||!d.fits(t,house.slot))return "Нужен завершённый необставленный дом в разрешённой зоне.";
        int x=d.cx(house.slot),y=d.y,z=d.cz(house.slot);
        return furnish(l,p,t,house,x,y,z,null);
    }
    static String furnish(ServerLevel l,ServerPlayer p,Town t,Project house,int x,int y,int z,Homes.Home extra){
        long now=l.m_46467_();
        // Visual Workbench attaches a block entity. Only inspect the type at its exact plan position.
        if(!District.test(house,x,y,z,(a,b,c)->{
            var at=new BlockPos(a,b,c);
            if(a==x-1&&b==y&&c==z-1&&l.m_7966_(p,at)&&l.m_6857_().m_61937_(at))
                return BuiltInRegistries.f_256975_.m_7981_(l.m_8055_(at).m_60734_()).toString();
            return Zoning.inspect(l,p,a,b,c);
        }))return "Дом изменён или защищён. Оставьте свободным весь интерьер.";
        if(!l.m_45976_(net.minecraft.world.entity.Entity.class,new AABB(x-1,y,z-1,x+2,y+2,z+2)).isEmpty())
            return "Сначала освободите дом.";
        var bed=BuiltInRegistries.f_256975_.m_7745_(new ResourceLocation("minecraft:red_bed"));
        if(!(bed instanceof BedBlock))return "Кровать недоступна.";
        var positions=new ArrayList<BlockPos>();var states=new ArrayList<BlockState>();
        var snaps=new ArrayList<BlockSnapshot>();
        for(int dx:new int[]{-1,1})for(int offset=1;offset>=0;offset--){
            var at=new BlockPos(x+dx,y,z+offset);
            positions.add(at);snaps.add(BlockSnapshot.create(l.m_46472_(),l,at));
            states.add(bed.m_49966_().m_61124_(BedBlock.f_54117_,Direction.NORTH)
                .m_61124_(BedBlock.f_49440_,offset==1?BedPart.FOOT:BedPart.HEAD));
        }
        boolean accepted=false;
        int written=0;
        try{
            for(int i=0;i<4;i++){
                var at=positions.get(i);
                if(!"minecraft:air".equals(Zoning.inspect(l,p,at.m_123341_(),y,at.m_123343_()))||
                   !l.m_7731_(at,states.get(i),18))return "Установка отменена.";
                written++;
            }
            if(ForgeEventFactory.onMultiBlockPlace(p,List.copyOf(snaps),Direction.UP))return "Установка запрещена защитой.";
            for(int i=0;i<4;i++)if(l.m_8055_(positions.get(i))!=states.get(i)||!l.m_7966_(p,positions.get(i)))
                return "Установка прервана.";
            accepted=true;
        }catch(RuntimeException failure){
            System.getLogger("chronicles").log(System.Logger.Level.WARNING,"Furniture placement failed",failure);
            return "Установка прервана защитой.";
        }finally{
            if(!accepted)for(int i=written-1;i>=0;i--)if(l.m_8055_(positions.get(i))==states.get(i))snaps.get(i).restore(true,false);
        }
        if(extra==null)t.district.furnished=true;else extra.furnished=true;
        t.event(now,"В доме установлены две кровати. Заселение зависит от жителей.");return t.event;
    }
}
