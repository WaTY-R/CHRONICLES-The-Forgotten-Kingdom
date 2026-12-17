package chronicles.expansion;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.puffish.skillsmod.api.*;
import dev.ftb.mods.ftbquests.quest.*;

final class TravelBook {
    static final String[] IDS={"combat","magic","farming","smithing","mining","survival","none"};
    static final String[] PATHS={"Воин","Маг","Следопыт","Кузнец","Шахтёр","Путешественник","Без специализации"};
    static final String[] BRANCH={"Бой","Магия","Фермерство","Кузнечное дело","Шахтёрство","Выживание","Без бонуса"};
    static final String[] RANK={"apprentice","journeyman","master"};
    static final String[] NODE={"Начальная стойка|Железные клинки|Алмазные клинки","Тайные письмена|Сила заклинателя|Хранитель рун","Грядки|Железная мотыга|Плодородные земли","Ученик кузнеца|Железная броня|Алмазная броня","Каменные инструменты|Железные инструменты|Глубинная добыча","Первый привал|Второе дыхание|Бывалый путник"};
    static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation("chronicles_expansion","travel"),()->"2","2"::equals,"2"::equals);
    record Page(String title,String overview,String sites,String trade,String history,boolean choose,int mandates){
        void write(FriendlyByteBuf b){for(var s:List.of(title,overview,sites,trade,history))b.m_130072_(s,8192);b.writeBoolean(choose);b.writeByte(mandates);}
        static Page read(FriendlyByteBuf b){return new Page(b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192),b.m_130136_(8192),b.readBoolean(),b.readUnsignedByte());}
    }
    record Request(int choice){}
    static void register(){
        CHANNEL.registerMessage(0,Page.class,Page::write,Page::read,(msg,c)->{
            var ctx=c.get();ctx.enqueueWork(()->TravelScreen.open(msg));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1,Request.class,(m,b)->b.writeByte(m.choice),b->new Request(b.readByte()),(msg,c)->{
            var ctx=c.get();var p=ctx.getSender();
            if(p!=null)ctx.enqueueWork(()->{
                if(msg.choice>=-13&&msg.choice<=-11)KingdomStory.convene(p,-11-msg.choice);
                else show(p,msg.choice);
            });ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static CompoundTag data(ServerPlayer p){
        var root=((IForgeEntity)(Object)p).getPersistentData();
        if(!root.m_128441_("PlayerPersisted"))root.m_128365_("PlayerPersisted",new CompoundTag());
        var profile=root.m_128469_("PlayerPersisted");
        if(!profile.m_128441_("Travel080"))profile.m_128365_("Travel080",new CompoundTag());
        return profile.m_128469_("Travel080");
    }
    static void note(CompoundTag d,String folder,String key,String value){
        var section=d.m_128469_(folder);
        if(!section.m_128441_(key)&&section.m_128431_().size()>=48)return;
        String s=value.replaceAll("[\\p{Cntrl}§]"," ");
        section.m_128359_(key,s.substring(0,Math.min(135,s.length())));d.m_128365_(folder,section);
    }
    static String lines(CompoundTag d,String name){
        var group=d.m_128469_(name);
        return group.m_128431_().stream().map(group::m_128461_).sorted().reduce((a,b)->a+"\n"+b).orElse("Пока нет записей.");
    }
    static void pulse(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.f_19797_%100!=0)return;
        var d=data(p);var level=p.m_284548_();
        if(SkillBonus.newPeak(d,p.f_36078_))
            p.m_5661_(Component.m_237113_("Новый рекорд уровня · "+p.f_36078_+"   Ж → Путь → Уровень"),true);
        level.m_204166_(p.m_20183_()).m_203543_().ifPresent(k->{
            var id=k.m_135782_();String name=Component.m_237115_("biome."+id.m_135827_()+"."+id.m_135815_()).getString();
            if(name.startsWith("biome."))name=id.toString();
            note(d,"regions",id.toString(),name);
        });
        if(net.minecraftforge.fml.ModList.get().isLoaded("chronicles_civilizations")){
            String name=chronicles.civilizations.Civilizations.visited(p);
            if(!name.isBlank())note(d,"places",name,name);
        }
        String id=d.m_128461_("path");
        int path=Arrays.asList(IDS).indexOf(id);
        if(path>=0&&path<6&&!id.equals("magic")&&Fieldwork.survival(p)){
            SkillsAPI.getCategory(new ResourceLocation("veil_chronicles",id)).flatMap(Category::getExperience).ifPresent(x->{
                int current=x.getTotal(p),last=SkillBonus.baseline(d);
                // High-water mark excludes pre-choice progress, refunded XP and the bonus itself.
                if(current<=last)return;
                int delta=SkillBonus.eligible(current,last,d.m_128451_("remainder"));
                d.m_128405_("remainder",delta%5);
                if(delta>=5)x.addTotal(p,delta/5);
                d.m_128405_("baseline",x.getTotal(p));
            });
        }
    }
    static String quests(ServerPlayer p){
        var file=ServerQuestFile.INSTANCE;
        if(file==null)return "Книга FTB ещё загружается.";
        var team=TeamData.get(p);if(team==null)return "Нет данных команды.";
        var todo=new StringBuilder("§В работе");var done=new StringBuilder("§Завершены");
        file.forAllQuests(q->{
            if(!q.isVisible(team))return;
            var dst=team.isCompleted(q)?done:team.isStarted(q)?todo:null;
            if(dst!=null&&dst.length()<3000){
                String s=q.getTitle().getString().replaceAll("[\\p{Cntrl}§]"," ");
                dst.append("\n").append(s,0,Math.min(120,s.length()));
            }
        });
        if(todo.indexOf("\n")<0)todo.append("\nНет начатых заданий.");
        if(done.indexOf("\n")<0)done.append("\nНет завершённых заданий.");
        return todo+"\n"+done+"\n§FTB Quests\nПолный список и награды доступны в книге заданий.";
    }
    static int show(ServerPlayer p,int choice){
        if(!p.m_6084_()||choice< -1||choice>=IDS.length)return 0;
        var d=data(p);long tick=p.m_284548_().m_46467_();
        if(choice==-1&&d.m_128441_("lastOpen")&&tick-d.m_128454_("lastOpen")>=0&&tick-d.m_128454_("lastOpen")<10)return 0;
        if(choice>=0){
            if(d.m_128441_("path"))return 0;
            if(choice<6){
                var xp=SkillsAPI.getCategory(new ResourceLocation("veil_chronicles",IDS[choice])).flatMap(Category::getExperience);
                if(xp.isEmpty())return 0;
                d.m_128405_("baseline",xp.get().getTotal(p));
            }
            d.m_128359_("path",IDS[choice]);d.m_128356_("chosen",tick);
        }
        d.m_128356_("lastOpen",tick);
        int index=Arrays.asList(IDS).indexOf(d.m_128461_("path"));
        int unlocked=0,masters=0;
        var skills=new StringBuilder("§Навыки F4");
        for(int i=0;i<6;i++){
            var category=SkillsAPI.getCategory(new ResourceLocation("veil_chronicles",IDS[i]));
            if(category.isEmpty()){skills.append("\n").append(BRANCH[i]).append(" — нет данных");continue;}
            var c=category.get();var names=NODE[i].split("\\|");
            skills.append("\n").append(BRANCH[i]).append(" · опыт ").append(c.getExperience().map(x->x.getTotal(p)).orElse(0)).append(" · свободно очков ").append(c.getPointsLeft(p));
            boolean next=true;
            for(int n=0;n<3;n++){
                var node=c.getSkill(RANK[n]);
                if(node.isEmpty())break;
                if(node.get().getState(p)==Skill.State.UNLOCKED){
                    skills.append("\n  ◆ ").append(names[n]);
                    unlocked++;if(n==2)masters++;
                }else if(next){
                    next=false;
                    int need=n+1;
                    skills.append("\n  → ").append(names[n]).append(" · цена ").append(need);
                    if(c.getPointsLeft(p)<need)skills.append(" · не хватает ").append(need-c.getPointsLeft(p));
                }
            }
        }
        var story=KingdomStory.book(p);
        int chapter=Math.max(0,Math.min(7,story.m_128451_("chapter")));
        int side=Integer.bitCount(story.m_128451_("side")&511);
        int peak=Math.max(p.f_36078_,d.m_128451_("peak"));
        String progress="Уровень опыта · "+p.f_36078_+"   Рекорд · "+peak+
            "\nИзучено навыков · "+unlocked+" / 18"+
            "\nМастерских ступеней · "+masters+" / 6"+
            "\nПечати · "+chapter+" / 7     Поручения · "+side+" / 9"+
            "\nБиомы · "+d.m_128469_("regions").m_128431_().size()+"     Знакомые · "+d.m_128469_("friends").m_128431_().size()+
            "\nОчки ветвей расходуются в F4";
        skills.insert(0,"§Достижения пути\n"+progress+"\n");
        String history="§Мой путь\n"+(index<0?"Выбери специализацию на первой вкладке.":PATHS[index]+" · день "+(1+d.m_128454_("chosen")/24000))+
            "\n§Поселения\n"+lines(d,"places")+"\n§Знакомые · последнее отношение\n"+lines(d,"friends");
        String regions="§Посещённые биомы\n"+lines(d,"regions");
        regions=KingdomStory.geography(p)+regions;
        history=KingdomStory.lore(p)+history;
        if(regions.length()>7900)regions=regions.substring(0,7900);
        if(history.length()>7900)history=history.substring(0,7900);
        var page=new Page(index<0?"Выбор пути":PATHS[index],skills.toString(),(KingdomStory.tasks(p)+quests(p)).codePoints().limit(3900).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString(),regions,history,index<0,KingdomStory.mandates(KingdomStory.book(p),Fieldwork.survival(p)&&chronicles.civilizations.Frontier.inspect(p)!=null));
        CHANNEL.send(PacketDistributor.PLAYER.with(()->p),page);return 1;
    }
}
