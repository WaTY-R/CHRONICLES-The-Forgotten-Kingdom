// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import chronicles.civilizations.Realm.Town;

/** Read-only server snapshot. There is no client-to-server mutation channel. */
final class Ledger {
    static final SimpleChannel network=NetworkRegistry.newSimpleChannel(new ResourceLocation("chronicles_civilizations","ledger"),()->"1","1"::equals,"1"::equals);
    record Page(String title,String overview,String sites,String trade,String history){
        void write(FriendlyByteBuf b){for(String value:List.of(title,overview,sites,trade,history))b.m_130072_(value,8192);}
        static Page read(FriendlyByteBuf b){return new Page(b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192));}
    }
    static void register(){
        network.registerMessage(0,Page.class,Page::write,Page::read,(page,ctx)->{
            var c=ctx.get();c.enqueueWork(()->LedgerScreen.open(page));c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static int show(ServerPlayer player,Realm r,Town t){
        var v=t.v;District d=t.district;
        String overview="§"+v.stage()+" · "+Markets.specialization(t)+"\nЖителей по последней переписи   "+v.people+"     Дети   "+t.children+
            "\nПрофессии   "+t.professions.replace("{","").replace("}","").replace("=", " × ")+
            "\n§Запасы\nПища   "+v.food+"     Материалы   "+v.materials+"     Казна   "+v.reserve+
            "\n§Развитие\n"+(v.paused?"Остановлено":"Период   "+t.period+" тиков")+"     Циклов   "+v.cycles+"\n"+t.people.summary()+"\n"+t.event;
        overview+="\n"+t.guild.summary();
        String sites=t.planner.summary(t)+"§Пределы застройки\nРадиус   "+District.buildRadius(t)+" блоков\n"+
            (t.built>0?"Первая мастерская   "+t.built+"/22\n":"")+(d.designated?
            "Зона 17 × 17     "+d.x+", "+d.y+", "+d.z+(d.enabled?"    Активна":"    Остановлена"):"Зона пока не выделена")+"\n§Строительный журнал";
        for(var job:d.projects)sites+="\n"+job.status()+"   ·   "+d.cx(job.slot)+", "+d.cz(job.slot);
        if(d.projects.isEmpty())sites+="\nНет новых проектов";
        sites+="\n§Отдельные участки";
        if(t.annex.locked())sites+="\nОшибка данных. Объекты заблокированы.";
        else for(var kind:Annex.Design.values()){
            var site=t.annex.plots.get(kind);
            sites+="\n"+kind.label+" · "+(site==null?"материалы "+kind.cost+" · стадия "+(kind.rank+1):
                site.placed+"/"+site.plan.size()+" · "+site.x+", "+site.y+", "+site.z+
                (site.complete()?" · готово":site==t.annex.active?" · работы":" · нужно разрешение"));
        }
        var trade=new StringBuilder("§Рейсы");
        boolean route=false;
        for(var leg:r.exchange.trips.values())if(leg.origin.equals(t.id)||leg.target.equals(t.id)){
            Town from=r.exchange.find(r,leg.origin),to=r.exchange.find(r,leg.target);
            if(from!=null&&to!=null){
                trade.append("\n").append(from.name).append(" → ").append(to.name).append(leg.back?"   Возвращение":"   В пути");route=true;
            }
        }
        if(!route)trade.append("\nНет активных рейсов");
        trade.append("\n§Соседи");
        int count=0;
        for(var other:r.towns)if(other!=t&&t.distance(other.x,other.z)<=512*512){
            if(count++>=32){trade.append("\nПоказаны первые 32 поселения");break;}
            trade.append("\n№").append(r.towns.indexOf(other)+1).append("  ").append(other.name).append("   ·   ").append(Exchange.relationship(t,other));
            Town seller=t.v.materials>=other.v.materials?t:other;
            Town buyer=seller==t?other:t;
            if(Exchange.eligible(t,other,player.m_284548_().m_46467_()))
                trade.append("\nМатериал из «").append(seller.name).append("» · цена в пище ").append(seller.guild.price(seller.v,buyer.v));
            String recent=t.book.with(other).history();
            if(!recent.isBlank()&&trade.length()+recent.length()<5500)trade.append("\n").append(recent);
        }
        if(count==0)trade.append("\nПоблизости нет известных поселений");
        String events="§Из летописи\n"+t.history.replace(" / ","\n");
        network.send(PacketDistributor.PLAYER.with(()->player),new Page(t.name,overview,sites,trade.toString(),events));
        return 1;
    }
}
