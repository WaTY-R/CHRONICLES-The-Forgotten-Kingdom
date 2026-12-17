package chronicles.expansion;
import java.nio.file.*;
import java.util.Properties;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;

final class Hardship {
    private int endurance,courage;
    private boolean enabled,hud;
    private float scale;
    private static int number(Properties cfg,String key,int fallback,int min,int max){
        try{return Math.max(min,Math.min(max,Integer.parseInt(cfg.getProperty(key))));}
        catch(NumberFormatException e){return fallback;}
    }
    void start(ServerStartingEvent event){
        var cfg=new Properties();
        Path file=Path.of("config","chronicles-survival.properties");
        if(Files.isRegularFile(file))try(var r=Files.newBufferedReader(file)){cfg.load(r);}
        catch(Exception ex){System.getLogger("chronicles").log(System.Logger.Level.WARNING,"Survival defaults",ex);}
        endurance=number(cfg,"sprintSeconds",120,15,1200);
        courage=number(cfg,"darkSeconds",60,15,600);
        scale=number(cfg,"exhaustionPercent",100,0,200)/100f;
        enabled=Boolean.parseBoolean(cfg.getProperty("enabled","true"));
        hud=Boolean.parseBoolean(cfg.getProperty("actionBar","true"));
    }
    private static boolean light(net.minecraft.world.item.ItemStack stack){
        return switch(net.minecraft.core.registries.BuiltInRegistries.f_257033_.m_7981_(stack.m_41720_()).toString()){
            case "minecraft:torch","minecraft:soul_torch","minecraft:lantern","minecraft:soul_lantern"->true;
            default->false;
        };
    }
    void tick(TickEvent.PlayerTickEvent e){
        if(!enabled||e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||
            p.f_19797_%20!=0||!Fieldwork.survival(p))return;
        var d=TravelBook.data(p);
        var state=new Strain(d.m_128451_("fatigue"),d.m_128451_("fear"));
        var level=p.m_284548_();var pos=p.m_20183_();
        boolean dark=level.m_46803_(pos)<=2;
        boolean torch=light(p.m_21205_())||light(p.m_21206_());
        boolean calm=torch||p.m_21023_(net.minecraft.world.effect.MobEffects.f_19611_);
        var after=state.next(p.m_20142_()&&!p.m_20159_(),p.m_20184_().m_165925_()<0.0001,p.m_5803_(),dark,calm,endurance,courage);
        d.m_128405_("fatigue",after.fatigue());d.m_128405_("fear",after.fear());
        float cost=after.cost(endurance,courage)*scale;
        if(cost>0)p.m_36399_(cost);
        if(hud&&p.f_19797_%120==0&&(p.m_6144_()||after.fear()*2>=courage||after.fatigue()*2>=endurance)){
            p.m_5661_(Component.m_237113_("Усталость "+after.fatigue()*100/endurance+"%  ·  Страх "+after.fear()*100/courage+"%"+
                (after.fear()*2>=courage?"  ·  Нужен свет":after.fatigue()*2>=endurance?"  ·  Передохни":"")),true);
        }
    }
}
