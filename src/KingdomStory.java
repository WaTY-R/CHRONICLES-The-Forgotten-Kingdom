package chronicles.expansion;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.ModList;
import chronicles.civilizations.Frontier;
import chronicles.civilizations.Province;

final class KingdomStory {
 static final String[] MAIN={"Стёртая межа","Имена на дверях","Счёт мёртвых","Второй полдень","Плата за тишину","Встречная грамота","Совет без короны"};
 static final String[] GOAL={"Открой первую область.","Войди в поселение из летописи.","Исследуй развалины или подземелье.","Открой ещё одну область за межой.","Победи горгону, гидру или иссушителя. Мирный путь — исследуй две разные руины и помоги общине.","Посети два разных поселения.","Помоги общине припасами или заслужи доверие жителя MCA. Вернись в поселение и выбери устав на вкладке «Кампания»."};
 static final String[] PLOT={
 "Велена платила за мир одной строкой из переписи. К полудню целый город забывал, кому ещё вчера возил хлеб.",
 "На уцелевших дверях два имени. Переписчики вырезали второе втайне от казначеев соседней Талмы.",
 "Под камнями обнаружена вторая книга. Корона покупала вечную жизнь, отдавая чудовищам чужие воспоминания.",
 "На разных сторонах межи один день записан дважды. Безгласные остановили звон, но не сумели разорвать договор.",
 "Печать стража треснула. Внутри вместо царского имени оказалось пустое место для подписи любого наследника.",
 "Грамоты двух общин совпадают до последней буквы. Значит, новую летопись можно хранить сразу в нескольких местах.",
 "Жители переписали книгу от руки и обменялись копиями. У трона больше нет единственного списка, который можно сжечь."};
 static final String[] CHARTERS={"Общая книга","Союз дорог","Живые имена"};
 static final String[] ENDINGS={
    "Ни один правитель больше не владеет всей переписью. На площади читают имена пропавших. За каждого отвечает соседняя община.",
    "Письма путешествуют с каждым обозом. Впервые за сто зим герб на воротах означает, что здесь примут чужую грамоту.",
    "Ужин в домах Велены начинается с рассказа о том, кого едва не забыли. Теперь летопись хранят семьи, а не королевская стража."};
 static final String PEACE="В двух архивах нашлись половины договора. Жители сопоставили списки и отказались платить чужими именами. Страж остался без дани.";
 static int reputation(int side){
    return Integer.bitCount(side&7)*2+((side&8)!=0?2:0)+((side&128)!=0?3:0);
 }
 static boolean aid(CompoundTag d){return d.m_128471_("helped")||(d.m_128451_("side")&131)!=0;}
 static boolean peace(CompoundTag d){return section(d,"archives").m_128431_().size()>=2&&aid(d);}
 static boolean archive(CompoundTag d,String type,int x,int z){
    var sites=section(d,"archives");String id=type+"@"+x+"_"+z;
    if(sites.m_128441_(id)||sites.m_128431_().size()>=64)return false;
    sites.m_128379_(id,true);return true;
 }
 static int mandates(CompoundTag d,boolean inTown){
    if(!inTown||d.m_128451_("chapter")!=6||!aid(d)||d.m_128441_("charter"))return 0;
    int side=d.m_128451_("side");
    return 1|((side&8)!=0?2:0)|((side&128)!=0?4:0);
 }
 static boolean choose(CompoundTag d,int choice,boolean inTown){
    if(choice<0||choice>=3||(mandates(d,inTown)&(1<<choice))==0)return false;
    d.m_128405_("charter",choice+1);return true;
 }
 static String outcome(CompoundTag d){
    int i=d.m_128451_("charter")-1;
    return i>=0&&i<3?CHARTERS[i]+" · "+ENDINGS[i]:"Общины вернули имена в летопись.";
 }
 static void convene(ServerPlayer p,int choice){
    if(!Fieldwork.survival(p))return;
    var t=Frontier.inspect(p);var d=book(p);
    if(!choose(d,choice,t!=null)){say(p,"Для совета вернись в поселение и проверь условия устава.");return;}
    d.m_128359_("signedAt",t.name());
    token(p,d,6);Relics.deliver(p,d);
    p.f_8906_.m_9829_(new ClientboundSetTitleTextPacket(Relics.text(6,CHARTERS[choice])));
    chime(p,"council");say(p,ENDINGS[choice]);
 }
 static final String[] SIDE={"Голодная зима","Починка ворот","Новая крыша","Обозный лист","Свидетель камня","След древних","Зов межи","Соседи","Последний дракон"};
 static final String[] SID={"bread","iron","growth","road","ruin","find","region","trust","dragon"};
 static final Set<String> BOSS=Set.of("iceandfire:gorgon","iceandfire:hydra","minecraft:wither","minecraft:ender_dragon");
 static final Map<String,String> RUINS=Map.ofEntries(
  Map.entry("minecraft:stronghold","Крепость"),Map.entry("minecraft:ancient_city","Древний город"),
  Map.entry("minecraft:desert_pyramid","Пирамида"),Map.entry("minecraft:mineshaft","Заброшенная шахта"),
  Map.entry("minecraft:ruined_portal","Разрушенный портал"),Map.entry("minecraft:jungle_pyramid","Храм джунглей"),
  Map.entry("dungeons_enhanced:black_citadel","Чёрная цитадель"),Map.entry("dungeons_enhanced:deep_crypt","Глубокий склеп"),
  Map.entry("dungeons_enhanced:castle","Старый замок"),Map.entry("dungeons_enhanced:desert_tomb","Гробница в песках"),
  Map.entry("dungeons_enhanced:large_dungeon","Большое подземелье"));
 static CompoundTag book(ServerPlayer p){
    var data=TravelBook.data(p);if(!data.m_128441_("story1"))data.m_128365_("story1",new CompoundTag());
    return data.m_128469_("story1");
 }
 static CompoundTag section(CompoundTag d,String key){
    if(!d.m_128441_(key))d.m_128365_(key,new CompoundTag());return d.m_128469_(key);
 }
 static void say(ServerPlayer p,String s){p.m_213846_(Component.m_237113_(s));}
 private static final java.util.Map<ServerPlayer,long[]> cues=new java.util.WeakHashMap<>();
 static void play(ServerPlayer p,int index){chime(p,"border_"+index);}
 static void chime(ServerPlayer p,String cue){
    int group=cue.startsWith("border_")?0:1;
    long[] limits=cues.computeIfAbsent(p,key->new long[2]);
    long now=p.m_284548_().m_46467_();
    if(limits[group]>now)return;
    limits[group]=now+(group==0?660:50);
    var event=SoundEvent.m_262824_(new ResourceLocation("chronicles_ui",cue));
    p.f_8906_.m_9829_(new ClientboundSoundPacket(Holder.m_205709_(event),SoundSource.AMBIENT,p.m_20185_(),p.m_20186_(),p.m_20189_(),0.40f,1f,0));
 }
 static void advancement(ServerPlayer p,String id){
    var adv=p.m_20194_().m_129889_().m_136041_(new ResourceLocation("chronicles_expansion","oath/"+id));
    if(adv!=null)p.m_8960_().m_135988_(adv,"witness");
 }
 static boolean finish(CompoundTag d,int i){
    int mask=1<<i;if((d.m_128451_("side")&mask)!=0)return false;
    d.m_128405_("side",d.m_128451_("side")|mask);return true;
 }
 static void side(ServerPlayer p,CompoundTag d,int i){
    if(!finish(d,i))return;
    advancement(p,SID[i]);int xp=i==8?100:15;
    p.m_6756_(xp);chime(p,"quest");say(p,"Завершено «"+SIDE[i]+"» · опыт Minecraft +"+xp);
 }
 static void token(ServerPlayer p,CompoundTag d,int chapter){
    if(chapter<0||chapter>=7||chapter!=d.m_128451_("chapter"))return;
    if(chapter==4&&!d.m_128471_("boss"))d.m_128379_("truce",true);
    d.m_128405_("chapter",chapter+1);d.m_128405_("pending",d.m_128451_("pending")|(1<<chapter));
    advancement(p,"seal"+chapter);
    chime(p,"relic");say(p,"Глава "+(chapter+1)+" · "+MAIN[chapter]+" — "+Relics.NAME[chapter]);
    if(chapter>=2&&chapter<6){
        say(p,chapter==4&&d.m_128471_("truce")?PEACE:PLOT[chapter]);
        say(p,next(d));
    }
 }
 static boolean met(int ch,int count,int places,boolean ruins,boolean boss,boolean helped){
    return switch(ch){case 0->count>=1;case 1->places>=1;case 2->ruins;case 3->count>=2;case 4->boss;case 5->places>=2;case 6->helped;default->false;};
 }
 static Province here(ServerPlayer p){
    var b=p.m_20183_();return Province.at(p.m_284548_().m_7328_(),b.m_123341_(),b.m_123343_());
 }
 static void marker(ServerPlayer p,CompoundTag d,Province area){
    if(!ModList.get().isLoaded("antiqueatlas"))return;
    var marks=section(d,"atlas");
    if(marks.m_128431_().size()>=1024)return;
    for(int id:hunternif.mc.api.AtlasAPI.getPlayerAtlases(p)){
        String key=id+"_"+area.key();if(id<0||marks.m_128471_(key))continue;
        var result=hunternif.mc.api.AtlasAPI.getMarkerAPI().putMarker(p.m_284548_(),false,id,
            new ResourceLocation("antiqueatlas","scroll"),Component.m_237113_(area.name()),area.west()+256,area.north()+256);
        if(result!=null)marks.m_128379_(key,true);
    }
 }
 static void survey(ServerPlayer p,CompoundTag d,Province area){
    var cells=section(d,"cells");var b=p.m_20183_();
    if(!cells.m_128441_(area.key())&&cells.m_128431_().size()<1024){
        String biome=p.m_284548_().m_204166_(b).m_203543_().map(k->k.m_135782_().toString()).orElse("?");
        cells.m_128359_(area.key(),area.name()+" · "+Component.m_237115_("biome."+biome.replace(':','.')).getString());
        p.f_8906_.m_9829_(new ClientboundSetTitlesAnimationPacket(12,48,18));
        p.f_8906_.m_9829_(new ClientboundSetSubtitleTextPacket(Component.m_237113_(area.faction())));
        p.f_8906_.m_9829_(new ClientboundSetTitleTextPacket(Relics.text(6,area.name())));
        play(p,area.theme());
        if(cells.m_128431_().size()==1)say(p,"Ж — личный журнал. Открой «Кампания». F4 — навыки. Местная история записана в «Землях».");
        if(cells.m_128431_().size()>=2)side(p,d,6);
    }
    marker(p,d,area);
    var l=p.m_284548_();if(!l.m_46805_(b))return;
    var si=l.m_215010_();var types=l.m_9598_().m_175515_(Registries.f_256944_);
    for(var entry:si.m_220522_(b).entrySet()){
        var id=types.m_7981_(entry.getKey());if(id==null||!RUINS.containsKey(id.toString())||entry.getValue().size()>8)continue;
        boolean loaded=true;
        for(long ref:entry.getValue()){
            ChunkPos c=new ChunkPos(ref);
            if(!l.m_46805_(new BlockPos(c.f_45578_*16,b.m_123342_(),c.f_45579_*16))){loaded=false;break;}
        }
        if(!loaded)continue;
        var start=si.m_220494_(b,entry.getKey());
        if(start.m_73603_()&&start.m_73602_().stream().anyMatch(piece->piece.m_73547_().m_71051_(b))){
            ChunkPos origin=start.m_163625_();
            if(archive(d,id.toString(),origin.f_45578_,origin.f_45579_)){
                int n=section(d,"archives").m_128431_().size();
                say(p,"Архив "+n+" · "+RUINS.get(id.toString())+" · "+(n==1?"На полях книги — вторая подпись. Найди ещё одни руины.":n==2?"Две записи совпали. Общины могут оспорить дань без боя.":"Найден ещё один список должников."));
                play(p,4);
            }
            String site=RUINS.get(id.toString())+" · "+b.m_123341_()+", "+b.m_123343_();
            var sights=section(d,"sights");String key=id+"@"+origin.f_45578_+"_"+origin.f_45579_;
            if(!sights.m_128441_(key)&&sights.m_128431_().size()<64)sights.m_128359_(key,site);
            side(p,d,4);break;
        }
    }
 }
 static void contract(ServerPlayer p,CompoundTag d,Frontier.View t){
    var places=section(d,"towns");
    if(!places.m_128441_(t.id()))places.m_128359_(t.id(),t.name()+" · "+t.house());
    var jobs=section(d,"work");var job=section(jobs,t.id());
    if(!job.m_128441_("build"))job.m_128405_("build",t.buildings());
    if(t.buildings()>job.m_128451_("build"))side(p,d,2);
    if(job.m_128441_("food")&&t.gifts()>job.m_128451_("food"))side(p,d,0);
    if(job.m_128441_("ore")&&t.iron()>job.m_128451_("ore"))side(p,d,1);
    if(t.warehouse()&&t.food()<t.people()*3&&!job.m_128441_("food"))job.m_128405_("food",t.gifts());
    if(t.warehouse()&&t.materials()<10&&!job.m_128441_("ore"))job.m_128405_("ore",t.iron());
    if(t.gifts()+t.iron()>0)d.m_128379_("helped",true);
    if((d.m_128451_("side")&8)!=0)return;
    String from=d.m_128461_("from"),dest=d.m_128461_("dest");
    if(!dest.isEmpty()){
        if(Frontier.routeActive(p,from,dest)){
            if(dest.equals(t.id()))side(p,d,3);
            return;
        }
        d.m_128473_("dest");d.m_128473_("from");d.m_128473_("route");
        say(p,"Договор расторгнут. Новый маршрут можно взять у действующего торгового партнёра.");
    }
    if(!t.neighbor().isEmpty()&&d.m_128461_("dest").isEmpty()){
        d.m_128359_("dest",t.partner());d.m_128359_("from",t.id());
        d.m_128359_("route",t.name()+" → "+t.neighbor()+" ("+t.nx()+", "+t.nz()+")");
    }
 }
 static void memory(ServerPlayer p,LivingEntity npc,int hearts){
    if(!Fieldwork.survival(p))return;
    var d=book(p);var m=section(d,"relations");String id=npc.m_20148_().toString();
    if(!m.m_128441_(id)&&m.m_128431_().size()<128)m.m_128405_(id,hearts);
    else if(m.m_128441_(id)&&hearts>m.m_128451_(id)&&hearts>=0){
        if((d.m_128451_("side")&128)==0)d.m_128359_("witness",npc.m_7755_().getString());
        side(p,d,7);d.m_128379_("helped",true);
    }
 }
 static String type(LivingEntity e){return BuiltInRegistries.f_256780_.m_7981_(e.m_6095_()).toString();}
 static void death(LivingDeathEvent event){
    if(event.isCanceled()||!(event.getSource().m_7639_() instanceof ServerPlayer p)||!Fieldwork.survival(p))return;
    String id=type(event.getEntity());if(!BOSS.contains(id))return;
    var d=book(p);
    if(id.equals("minecraft:ender_dragon"))side(p,d,8);
    else if(!d.m_128471_("boss")){
        d.m_128379_("boss",true);d.m_128359_("bossName",event.getEntity().m_7755_().getString());
        p.m_6756_(id.equals("minecraft:wither")?75:50);say(p,"Печать стража сломана. Победа записана в журнал.");
    }
 }
 static void tick(TickEvent.PlayerTickEvent event){
    if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p)||!Fieldwork.survival(p)||p.f_19797_%60!=0)return;
    var l=p.m_284548_();var d=book(p);long now=l.m_46467_();
    if(l==p.m_20194_().m_129783_()){
        var region=here(p);survey(p,d,region);
        var town=Frontier.inspect(p);if(town!=null)contract(p,d,town);
        if(l.m_46471_()&&now>d.m_128454_("echo")){
            d.m_128356_("echo",now+24000);
            say(p,"Дождь над областью «"+region.name()+"». "+region.story());play(p,region.theme());
        }
    }
    if((d.m_128451_("side")&32)==0)for(int i=0;i<36;i++){
        var s=p.m_150109_().m_8020_(i);if(s.m_41619_()||Relics.own(s)>=0)continue;
        String id=BuiltInRegistries.f_257033_.m_7981_(s.m_41720_()).toString();
        if(id.equals("minecraft:echo_shard")||id.equals("minecraft:heart_of_the_sea")||Relics.rank(s)>=3){
            d.m_128359_("discovery",s.m_41786_().getString());side(p,d,5);break;
        }
    }
    int ch=d.m_128451_("chapter");
    if(ch<6&&met(ch,section(d,"cells").m_128431_().size(),section(d,"towns").m_128431_().size(),
        (d.m_128451_("side")&16)!=0,d.m_128471_("boss")||peace(d),aid(d)))token(p,d,ch);
    if(d.m_128451_("chapter")==6&&aid(d)&&!d.m_128471_("invitation")&&Frontier.inspect(p)!=null){
        say(p,"Совет созван. Открой Ж → Кампания и утверди устав королевства.");
        play(p,2);d.m_128379_("invitation",true);
    }
    Relics.deliver(p,d);
    if(p.f_19797_%180==0&&now>=d.m_128454_("alert")){
        var bosses=l.m_6443_(LivingEntity.class,new AABB(p.m_20183_()).m_82400_(48),e->e.m_6084_()&&BOSS.contains(type(e)));
        if(!bosses.isEmpty()){
            var e=bosses.get(0);
            if(!d.m_128461_("seenBoss").equals(e.m_20148_().toString())){
                say(p,"Дозор сообщает · "+e.m_7755_().getString()+" · "+(type(e).startsWith("minecraft:")?"угроза III":"угроза II"));
                play(p,7);d.m_128359_("seenBoss",e.m_20148_().toString());d.m_128356_("alert",now+1200);
            }
        }
    }
 }
 static String next(CompoundTag d){int k=d.m_128451_("chapter");return k>=7?outcome(d):MAIN[Math.max(0,k)]+". "+GOAL[k];}
 static String tasks(ServerPlayer p){
    var d=book(p);var t=Frontier.inspect(p);var s=new StringBuilder("§Семь печатей · "+d.m_128451_("chapter")+"/7\n"+next(d));
    int ch=d.m_128451_("chapter"),flags=d.m_128451_("side");
    s.append("\nСлава в общинах · "+reputation(flags)+" / 11");
    if(ch==2||ch==4)s.append("\nАрхивы · "+section(d,"archives").m_128431_().size()+" / 2. Ищи залы заброшенных шахт, храмов и склепов.");
    if(ch==3&&p.m_284548_()==p.m_20194_().m_129783_())s.append("\nПокинь пределы "+here(p).bounds());
    if(ch==6){
        s.append("\nУстав выбирается один раз. Общая книга — для всех. Союз дорог — за обозный лист. Живые имена — за доверие жителя.");
        if(!aid(d))s.append("\nНужен хотя бы один взнос на склад или рост доверия жителя до нейтрального отношения.");
    }
    if(d.m_128451_("pending")!=0)s.append("\nОсвободи место в рюкзаке для печати.");
    s.append("\n§Поручения · 15 опыта, за дракона 100");
    var job=t==null?new CompoundTag():section(d,"work").m_128469_(t.id());
    String[] hints={job.m_128441_("food")?"Сдай хлеб или ягоды на склад.":"",job.m_128441_("ore")?"Сдай железный слиток на склад.":"",
     t==null?"":"Вернись в "+t.name()+" после завершения нового здания.",d.m_128461_("route"),
     "Войди в склеп, цитадель, древний город или развалины портала.","Найди осколок эха, сердце моря или предмет Apotheosis от эпического.",
     "Перейди границу области.","Улучши отношение жителя MCA и заговори с ним снова.","Победи дракона Края."};
    for(int i=0;i<hints.length;i++)if((d.m_128451_("side")&(1<<i))!=0)s.append("\n✓ "+SIDE[i]);
      else if(!hints[i].isBlank())s.append("\n"+SIDE[i]+" · "+hints[i]);
    if(t!=null&&t.warehouse())s.append("\nСдать один предмет из руки — /chronicles settlement supply");
    return s.append("\n").toString();
 }
 static String geography(ServerPlayer p){
    var d=book(p);var s=new StringBuilder();
    if(p.m_284548_()==p.m_20194_().m_129783_()){
        var r=here(p);s.append("§").append(r.name()).append("\n").append(r.bounds()).append("\n").append(r.faction()).append(" · ").append(r.trait()).append("\n").append(r.story());
    }
    for(var v:List.of("sights","cells")){
        var records=section(d,v);s.append(v.equals("cells")?"\n§Карта областей":"\n§Достопримечательности");
        for(String k:records.m_128431_().stream().sorted().limit(48).toList())if(s.length()<4800)s.append("\n").append(records.m_128461_(k));
    }
    return s.append("\n").toString();
 }
 static String lore(ServerPlayer p){
    var d=book(p);var s=new StringBuilder("§Летопись печатей");
    if(d.m_128441_("signedAt"))s.append("\n§Совет · "+d.m_128461_("signedAt")+"\n"+outcome(d));
    if(d.m_128441_("witness"))s.append("\nПоручитель · "+d.m_128461_("witness"));
    for(int i=0;i<Math.min(7,d.m_128451_("chapter"));i++)s.append("\n§").append(Relics.NAME[i]).append("\n").append(i==4&&d.m_128471_("truce")?PEACE:PLOT[i]).append(" ").append(Relics.LORE[i]);
    if(d.m_128441_("discovery"))s.append("\nНаходка · ").append(d.m_128461_("discovery"));
    if(d.m_128441_("bossName"))s.append("\nПобеждённый страж · ").append(d.m_128461_("bossName"));
    return s.append("\n").toString();
 }
}
