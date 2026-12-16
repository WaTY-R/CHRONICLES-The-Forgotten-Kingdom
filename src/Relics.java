package chronicles.expansion;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.server.level.ServerPlayer;

final class Relics {
    static final String[] ITEM={"brick","flint","amethyst_shard","prismarine_shard","echo_shard","nether_star","heart_of_the_sea"};
    static final String[] NAME={"Межевая плитка","Кремень переписчика","Ключ из лилового стекла","Обломок весов","Язык полуденного колокола","Звезда вычеркнутых","Сердце без короны"};
    static final String[] LORE={"Первая черта на ней отделяла пашню от общей дороги.","Им высекали имена на дверях Велены.","Открывает тайну двойной переписи.","На лёгкую чашу клали годы, на тяжёлую — хлеб.","Когда он замолк, люди снова узнали соседей.","В её лучах различимы имена исчезнувших деревень.","Последняя печать возвращена общинам. Теперь они помнят друг друга."};
    static final String[] RANK={"Обычный","Необычный","Редкий","Эпический","Легендарный","Мифический","Божественный"};
    static final String[] OPEN={"[ ","‹ ","◇ ","« ◆ ","✦ ─ ","✧ ◆ ✧ ","✦ ◇ ✦ "};
    static final String[] CLOSE={" ]"," ›"," ◇"," ◆ »"," ─ ✦"," ✧ ◆ ✧"," ✦ ◇ ✦"};
    static final int[] COLOR={0xffaaaaaa,0xff65c277,0xff619eef,0xffbe83fa,0xffffc14a,0xffe34558,0xffe7f3ff};
    static int tier(String raw){
        return switch(raw){
            case "apotheosis:common","common"->0;case "apotheosis:uncommon","uncommon"->1;
            case "apotheosis:rare","rare"->2;case "apotheosis:epic","epic"->3;
            case "apotheosis:mythic","mythic"->5;case "apotheosis:ancient","ancient"->6;default->-1;
        };
    }
    static int own(ItemStack s){
        var n=s.m_41783_();if(n==null||!n.m_128441_("ChroniclesSeal"))return -1;
        int i=n.m_128451_("ChroniclesSeal")-1;
        return i>=0&&i<7&&BuiltInRegistries.f_257033_.m_7981_(s.m_41720_()).toString().equals("minecraft:"+ITEM[i])?i:-1;
    }
    static int rank(ItemStack s){
        int i=own(s);if(i>=0)return i;
        var n=s.m_41783_();return n==null?-1:tier(n.m_128469_("affix_data").m_128461_("rarity"));
    }
    static Component text(int i,String str){return Component.m_237113_(str).m_130938_(style->style.m_178520_(COLOR[i]&0xffffff));}
    static ItemStack seal(int i){
        var s=new ItemStack(BuiltInRegistries.f_257033_.m_7745_(new ResourceLocation("minecraft",ITEM[i])));
        var tag=new CompoundTag();tag.m_128405_("ChroniclesSeal",i+1);s.m_41751_(tag);
        return s.m_41714_(text(i,NAME[i]));
    }
    static void tooltip(ItemTooltipEvent e){
        var s=e.getItemStack();int i=rank(s);if(i<0)return;
        var lines=e.getToolTip();
        lines.add(Math.min(1,lines.size()),text(i,OPEN[i]+RANK[i]+CLOSE[i]));
        if(own(s)>=0)lines.add(Component.m_237113_(LORE[i]));
        else{
            int count=s.m_41783_().m_128469_("affix_data").m_128469_("affixes").m_128431_().size();
            if(count>0)lines.add(Component.m_237113_("Аффиксов на предмете: "+count));
        }
    }
    static void deliver(ServerPlayer p,CompoundTag d){
        int pending=d.m_128451_("pending");
        for(int i=0;i<7;i++)if((pending&(1<<i))!=0){
            var inv=p.m_150109_();
            // Empty storage slot required even in creative, where vanilla add() may discard overflow.
            for(int j=0;j<36;j++)if(inv.m_8020_(j).m_41619_()){
                inv.m_6836_(j,seal(i));d.m_128405_("pending",pending&~(1<<i));return;
            }
            return;
        }
    }
}
