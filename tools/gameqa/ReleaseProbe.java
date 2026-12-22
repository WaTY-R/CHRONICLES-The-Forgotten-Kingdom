package chronicles.qa;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.world.inventory.*;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import java.nio.file.*;
@Mod("astra_probe")
public class ReleaseProbe {
 final Path root=Path.of("").toAbsolutePath().normalize();
 String run,world;int t; boolean loaded,loading;
 public ReleaseProbe() throws Exception{
  if(!root.getParent().endsWith("ChroniclesStabilityQA"))return;
  run=Files.readString(root.resolve("stability-mode.txt")).strip();
  world="Stability Seals";
  if(!java.util.Set.of("life","restart").contains(run)||!Files.exists(root.resolve("saves/"+world+"/stability-test-only")))return;
  MinecraftForge.EVENT_BUS.addListener(this::tick);
  MinecraftForge.EVENT_BUS.addListener(this::frame);
  MinecraftForge.EVENT_BUS.addListener(this::server);log("begin "+run);
 }
 void log(String s){try{Files.writeString(root.resolve("realm-evidence.txt"),java.time.Instant.now()+" "+s+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(Exception e){throw new RuntimeException(e);}}
 void shot(Minecraft m,String name){
   var s=m.f_91080_;log(name+" "+(s==null?"world":s.getClass().getSimpleName()+" "+s.f_96543_+"x"+s.f_96544_));
   Screenshot.m_92295_(root.toFile(),"Release-"+run+"-"+name+".png",m.m_91385_(),c->{});
 }
 void press(Screen s,String label){
  if(s!=null)for(var el:s.m_6702_())if(el instanceof net.minecraft.client.gui.components.Button b&&b.f_93623_&&label.equals(b.m_6035_().getString())){log("button "+label);b.m_5691_();return;}
 }
 void key(Minecraft m,int key){for(int n:new int[]{1,0})m.f_91068_.m_90893_(m.m_91268_().m_85439_(),key,0,n,0);}
 void scale(Minecraft m,int n){m.f_91066_.m_231928_().m_231514_(n);m.m_5741_();}
 TitleScreen title;
 volatile boolean measure;
 long last,begin;
 final java.util.List<Long> frames=new java.util.ArrayList<>();
 final java.util.List<Long> ticks=new java.util.concurrent.CopyOnWriteArrayList<>();
 void frame(TickEvent.RenderTickEvent e){
  if(!measure||e.phase!=TickEvent.Phase.END)return;
  long cur=System.nanoTime();
  if(last!=0)frames.add(cur-last);
  last=cur;
 }
 void server(TickEvent.ServerTickEvent e){
  if(!measure)return;
  if(e.phase==TickEvent.Phase.START)begin=System.nanoTime();
  else if(begin!=0){ticks.add(System.nanoTime()-begin);begin=0;}
 }
 void finish(Minecraft m){
  measure=false;
  log("HEAP "+(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())+" limit "+Runtime.getRuntime().maxMemory()+" focus "+m.m_91396_());
  try{Files.writeString(root.resolve(run+"-times.json"),"{\"frame_ns\":"+frames+",\"tick_ns\":"+ticks+"}");}catch(Exception ex){throw new RuntimeException(ex);}
 }
 int since=0;boolean opened;String lastScreen="";
 void checkWorkstations(){
  try{
   Class<?> h=Class.forName("jeresources.util.VillagersHelper");
   var poi=h.getMethod("getPoiBlocks",java.util.function.Predicate.class);
   var jobs=net.minecraft.core.registries.BuiltInRegistries.f_256735_;
   var types=net.minecraft.core.registries.BuiltInRegistries.f_256941_;
   int count=0,empty=0,mismatch=0;
   for(var job:jobs){
    var test=job.f_219628_();
    var match=types.m_203611_().filter(test).findFirst();
    var expected=match.map(t->t.m_203334_().f_27325_()).orElse(java.util.Set.of());
    String id=jobs.m_7981_(job).toString();
    if(match.isEmpty()){empty++;log("no POI "+id);}
    try{
     if(!expected.equals(poi.invoke(null,test))){mismatch++;log("wrong POI "+id);}
    }catch(ReflectiveOperationException ex){mismatch++;log("failed POI "+id+" "+ex.getCause());}
    count++;
   }
   log("JER jobs="+count+" no-site="+empty+" errors="+mismatch);
  }catch(Exception ex){log("JER test failed "+ex);}
 }
 net.minecraft.world.phys.Vec3 start;
 void seals(String stage,int action){
  var mc=Minecraft.m_91087_();var server=mc.m_91092_();var id=mc.f_91074_.m_20148_();
  server.execute(()->{
   var p=server.m_6846_().m_11259_(id);
   if(p==null||server.m_6846_().m_11314_().size()!=1
     ||!server.m_129843_(net.minecraft.world.level.storage.LevelResource.f_78182_).toAbsolutePath().normalize().equals(root.resolve("saves/"+world)))return;
   p.m_20331_(action!=1);
   var nbt=((net.minecraftforge.common.extensions.IForgeEntity)p).getPersistentData().m_128469_("PlayerPersisted");
   var book=nbt.m_128469_("Travel080").m_128469_("story1");
   int[] count=new int[7];int foreign=0;
   for(int n=0;n<p.m_150109_().m_6643_();n++){
    var item=p.m_150109_().m_8020_(n);var tag=item.m_41783_();
    if(tag!=null&&tag.m_128441_("ChroniclesSeal")){
     int i=tag.m_128451_("ChroniclesSeal")-1;
     if(i>=0&&i<7){count[i]+=item.m_41613_();if(!id.toString().equals(tag.m_128461_("SealOwner")))foreign++;}
    }
   }
   log(stage+" seals="+java.util.Arrays.toString(count)+" foreign="+foreign+" pending="+book.m_128451_("pending")+" chapter="+book.m_128451_("chapter")+" charter="+book.m_128451_("charter")+" dim="+p.m_284548_().m_46472_().m_135782_());
   if(action==4){
    var inv=p.m_150109_();int free=-1;
    for(int n=0;n<36;n++)if(inv.m_8020_(n).m_41619_()){free=n;break;}
    if(free<0){log("foreign test BLOCKED full inventory");return;}
    net.minecraft.world.item.ItemStack borrowed=null;
    for(int n=0;n<36;n++){
     var item=inv.m_8020_(n);var tag=item.m_41783_();
     if(tag!=null&&tag.m_128451_("ChroniclesSeal")==1){borrowed=item.m_41777_();break;}
    }
    if(borrowed==null){log("foreign test BLOCKED no seal");return;}
    var owner=new java.util.UUID(0,1).toString();borrowed.m_41783_().m_128359_("SealOwner",owner);
    inv.m_6836_(free,borrowed);
    try{
     var f=Class.forName("chronicles.expansion.Relics").getDeclaredMethod("deliver",net.minecraft.server.level.ServerPlayer.class,net.minecraft.nbt.CompoundTag.class);
     f.setAccessible(true);f.invoke(null,p,book);
     log("foreign seal retained="+owner.equals(inv.m_8020_(free).m_41783_().m_128461_("SealOwner")));
    }catch(Exception ex){log("foreign test ERROR "+ex);}
    finally{if(inv.m_8020_(free)==borrowed)inv.m_6836_(free,net.minecraft.world.item.ItemStack.f_41583_);}
   }
   if(action==1){start=p.m_20182_();p.m_6074_();log("controlled death");}
   if(action==2)p.m_8999_(server.m_129880_(net.minecraft.world.level.Level.f_46429_),0.5,129,0.5,0,0);
   if(action==3)p.m_8999_(server.m_129783_(),start.f_82479_,start.f_82480_,start.f_82481_,0,0);
  });
 }
 int warming;
 void tick(TickEvent.ClientTickEvent ev){
  if(ev.phase!=TickEvent.Phase.END||t<0)return;
  var m=Minecraft.m_91087_();var s=m.f_91080_;
  if(m.m_91265_()!=null)return;
  if(title==null){if(!(s instanceof TitleScreen))return;title=(TitleScreen)s;}
  if(loaded && warming++<700){if(s instanceof DeathScreen)m.f_91074_.m_7583_();if(warming%100==0)seals("recovery-wait",0);return;}
  t++;
  if(!loaded){
   if(t==50)m.m_231466_().m_233133_(title,world);
   if(t>50&&m.f_91074_!=null){loaded=true;t=0;log("world loaded");}
   if(t>5000){log("TIMEOUT");m.m_91395_();t=-1;}
   return;
  }
  if(m.f_91074_==null)return;
  if(s instanceof DeathScreen&&t>190&&t<1500){m.f_91074_.m_7583_();log("respawn requested");}
  if(t==100){shot(m,"before");seals("before",0);}
  if(t==175&&run.equals("restart"))seals("foreign-input",4);
  if(t==175&&true)seals("predeath",1);
  if(t==500)seals("respawn",0);
  if(t==550&&true)seals("depart",2);
  if(t==700)seals("nether",0);
  if(t==750&&true)seals("return",3);
  if(t==950){seals("overworld",0);shot(m,"returned");}
  if(t==1000){log("reload begin");m.m_91391_().whenComplete((v,e)->log("reload end "+e));}
  if(t==1400){seals("after-reload",0);shot(m,"reload");}
  if(t==1550){log("DONE "+run);t=-1;m.m_91395_();}
 }
}


