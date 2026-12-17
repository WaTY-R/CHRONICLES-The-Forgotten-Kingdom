package chronicles.expansion;
import forge.net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;

final class NpcAdapters {
    interface Adapter {String job(Entity entity,String id);}
    static final class Resident implements Adapter {
        public String job(Entity entity,String id){
            if(entity instanceof VillagerEntityMCA mca)return mca.getProfessionId().toString();
            if(entity instanceof Villager v)return BuiltInRegistries.f_256735_.m_7981_(v.m_7141_().m_35571_()).toString();
            return null;
        }
    }
    static final class Travelers implements Adapter{
        public String job(Entity entity,String id){
            if(entity instanceof WanderingTrader)return "chronicles:trader";
            return switch(id){
                case "goblintraders:goblin_trader","goblintraders:vein_goblin_trader" -> id;
                case "guardvillagers:guard" -> "chronicles:guard";
                case "minecraft:piglin" -> "chronicles:piglin";
                default -> null;
            };
        }
    }
    static final List<Adapter> ADAPTERS=List.of(new Travelers(),new Resident());
    static String profession(Entity e){
        String id=BuiltInRegistries.f_256780_.m_7981_(e.m_6095_()).toString();
        for(var a:ADAPTERS){String job=a.job(e,id);if(job!=null)return job;}
        return null;
    }
    private static String item(ItemStack s){return s.m_41613_()+" × "+s.m_41786_().getString();}
    static String trade(Entity npc,boolean en){
        String more=en?"Check the trade window for the final price (Shift + right click).":"Итоговую цену смотри в окне обмена (Shift + ПКМ).";
        if(!(npc instanceof Merchant m))return en?"I have no confirmed list of goods.":"У меня нет подтверждённого списка товаров.";
        List<String> lines=new ArrayList<>();
        for(var offer:m.m_6616_()){
            if(offer.m_45380_())continue;
            var extra=offer.m_45364_();
            lines.add(item(offer.m_45358_())+(extra.m_41619_()?"":" + "+item(extra))+" → "+item(offer.m_45368_()));
            if(lines.size()>=3)break;
        }
        return (lines.isEmpty()?(en?"No open offers.":"Сейчас нет доступных предложений."):String.join("\n",lines))+"\n"+more;
    }
}
