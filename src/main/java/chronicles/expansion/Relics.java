package chronicles.expansion;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.server.level.ServerPlayer;

public final class Relics {
    static final String[] ITEM={"brick","flint","amethyst_shard","prismarine_shard","echo_shard","nether_star","heart_of_the_sea"};
    static final String[] NAME={"Межевая плитка","Кремень переписчика","Ключ из лилового стекла","Обломок весов","Язык полуденного колокола","Звезда вычеркнутых","Сердце без короны"};
    static final String[] LORE={"Первая черта на ней отделяла пашню от общей дороги.","Им высекали имена на дверях Велены.","Открывает тайну двойной переписи.","На лёгкую чашу клали годы, на тяжёлую — хлеб.","Когда он замолк, люди снова узнали соседей.","В её лучах различимы имена исчезнувших деревень.","Последняя печать возвращена общинам. Теперь они помнят друг друга."};
    static final String[] RANK={"Обычный","Необычный","Редкий","Эпический","Легендарный","Мифический","Божественный"};
    static final String[] OPEN={"[ ","‹ ","◇ ","« ◆ ","✦ ─ ","✧ ◆ ✧ ","✦ ◇ ✦ "};
    static final String[] CLOSE={" ]"," ›"," ◇"," ◆ »"," ─ ✦"," ✧ ◆ ✧"," ✦ ◇ ✦"};
    static final int[] COLOR={0xffaaaaaa,0xff65c277,0xff619eef,0xffbe83fa,0xffffc14a,0xffe34558,0xffe7f3ff};
    // Only the mod constructor initializes Forge registries. Pure tests never bootstrap Minecraft.
    static final class Seals {
        static final net.minecraftforge.registries.DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            net.minecraftforge.registries.DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ITEMS, "chronicles_expansion");
        static final class Bound extends net.minecraft.world.item.Item {
            Bound(){super(new Properties().m_41487_(1).m_41486_());}
            public boolean onDroppedByPlayer(ItemStack stack,net.minecraft.world.entity.player.Player p){
                // The client predicts an empty selected slot before Forge can veto a drop.
                if(p instanceof ServerPlayer player){
                    var inv=player.m_150109_();
                    int slot=inv.f_35977_;
                    if(inv.m_8020_(slot).m_41720_()==this)sync(player,slot);
                }
                return false;
            }
        }
        static final List<net.minecraftforge.registries.RegistryObject<Bound>> ALL =
            java.util.stream.IntStream.range(0,7).mapToObj(i->ITEMS.register("seal_"+i,Bound::new)).toList();
    }
    static void register(net.minecraftforge.eventbus.api.IEventBus bus){
        Seals.ALL.size();
        Seals.ITEMS.register(net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
        bus.addListener(Relics::toss);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,Relics::drops);
    }
    static int earned(int chapter){return (1<<Math.min(7,Math.max(0,chapter)))-1;}
    static int due(int chapter,int pending,int held){return earned(chapter)&pending&~held;}
    static boolean matches(String key,int i){
        return i>=0&&i<7&&(key.equals("minecraft:"+ITEM[i])||key.equals("chronicles_expansion:seal_"+i));
    }
    static void sync(ServerPlayer p,int slot){
        p.f_8906_.m_9829_(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
            -2,0,slot,p.m_150109_().m_8020_(slot).m_41777_()));
    }
    static void toss(net.minecraftforge.event.entity.item.ItemTossEvent event){
        if(!(event.getPlayer() instanceof ServerPlayer p))return;
        var stack=event.getEntity().m_32055_();
        if(own(stack)<0||stack.m_41613_()!=1)return;
        // In Forge a cancelled toss does not put the stack back.
        var inv=p.m_150109_();
        for(int k=0;k<36;k++)if(inv.m_8020_(k).m_41619_()){
            inv.m_6836_(k,stack.m_41777_());sync(p,k);event.setCanceled(true);return;
        }
        // If dropping a cursor stack with a full inventory, leave the real entity in the world.
    }
    static void drops(net.minecraftforge.event.entity.living.LivingDropsEvent event){
        if(!(event.getEntity() instanceof ServerPlayer p)||event.isCanceled())return;
        var d=KingdomStory.book(p);
        for(var it=event.getDrops().iterator();it.hasNext();){
            var s=it.next().m_32055_();int i=own(s);
            if(i<0||s.m_41613_()!=1||!p.m_20148_().toString().equals(s.m_41783_().m_128461_("SealOwner")))continue;
            int bit=1<<i;
            if((due(d.m_128451_("chapter"),bit,d.m_128451_("pending"))&bit)==0)continue;
            it.remove();
            d.m_128405_("pending",d.m_128451_("pending")|bit);
        }
    }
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
        return matches(BuiltInRegistries.f_257033_.m_7981_(s.m_41720_()).toString(),i)?i:-1;
    }
    public static int rank(ItemStack s){
        int i=own(s);if(i>=0)return i;
        var n=s.m_41783_();return n==null?-1:tier(n.m_128469_("affix_data").m_128461_("rarity"));
    }
    static Component text(int i,String str){return Component.m_237113_(str).m_130938_(style->style.m_178520_(COLOR[i]&0xffffff));}
    static ItemStack seal(int i,ServerPlayer p,CompoundTag original){
        var s=new ItemStack(Seals.ALL.get(i).get());
        var tag=original==null?new CompoundTag():original.m_6426_();
        tag.m_128359_("SealOwner",p.m_20148_().toString());tag.m_128405_("ChroniclesSeal",i+1);s.m_41751_(tag);
        return s.m_41714_(text(i,NAME[i]));
    }
    static void tooltip(ItemTooltipEvent e){
        var s=e.getItemStack();int i=rank(s);if(i<0)return;
        var lines=e.getToolTip();
        lines.add(Math.min(1,lines.size()),text(i,OPEN[i]+RANK[i]+CLOSE[i]));
        if(own(s)>=0){
            lines.add(Component.m_237113_(LORE[i]));
            lines.add(Component.m_237113_("Печать летописи · сохраняется в памяти героя"));
        }
        else{
            int count=s.m_41783_().m_128469_("affix_data").m_128469_("affixes").m_128431_().size();
            if(count>0)lines.add(Component.m_237113_("Аффиксов на предмете: "+count));
        }
    }
    static boolean acceptsOwner(String recorded,String player,boolean legacy){
        return recorded.equals(player) || (legacy && recorded.isEmpty());
    }
    static void deliver(ServerPlayer p,CompoundTag d){
        int ch=d.m_128451_("chapter"),held=0;
        var inventory=p.m_150109_();
        for(int j=0;j<inventory.m_6643_();j++){
            var old=inventory.m_8020_(j);int i=own(old);
            if(i<0||old.m_41613_()!=1||(earned(ch)&(1<<i))==0)continue;
            boolean legacy=old.m_41720_()!=Seals.ALL.get(i).get();
            if(!acceptsOwner(old.m_41783_().m_128461_("SealOwner"),p.m_20148_().toString(),legacy))continue;
            if(legacy)inventory.m_6836_(j,seal(i,p,old.m_41783_()));
            held|=1<<i;
        }
        int pending=due(ch,d.m_128451_("pending"),held);
        if(pending!=d.m_128451_("pending"))d.m_128405_("pending",pending);
        if(pending==0)return;
        for(int i=0;i<7;i++)if((pending&(1<<i))!=0){
            var inv=p.m_150109_();
            // Empty storage slot required even in creative, where vanilla add() may discard overflow.
            for(int j=0;j<36;j++)if(inv.m_8020_(j).m_41619_()){
                inv.m_6836_(j,seal(i,p,null));d.m_128405_("pending",pending&~(1<<i));return;
            }
            return;
        }
    }
}
