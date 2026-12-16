package chronicles.expansion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="chronicles_expansion",value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class TravelScreen extends Screen{
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void key(net.minecraftforge.client.event.InputEvent.Key event){
        var m=Minecraft.m_91087_();
        if(event.getAction()==1&&event.getKey()==59&&event.getModifiers()==0&&m.f_91080_==null&&m.f_91074_!=null)
            TravelBook.CHANNEL.sendToServer(new TravelBook.Request(-1));
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void border(net.minecraftforge.client.event.RenderTooltipEvent.Color e){
        int i=Relics.rank(e.getItemStack());
        if(i<0)return;
        e.setBorderStart(Relics.COLOR[i]);
        e.setBorderEnd(0xff000000|((Relics.COLOR[i]&0xfcfcfc)>>>2));
    }
    int selected=-1;
    static final ResourceLocation STONE=new ResourceLocation("chronicles_ui","textures/gui/obsidian.png");
    final TravelBook.Page page;
    final String[] labels={"Путь","Задания","Земли","Память"};
    record Line(FormattedCharSequence text,int color){}
    final List<Line> lines=new ArrayList<>();
    int x,y,w,h,tab,offset,rows;
    static void open(TravelBook.Page snapshot){
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_!=null&&mc.f_91073_!=null)mc.m_91152_(new TravelScreen(snapshot));
    }
    TravelScreen(TravelBook.Page p){super(Component.m_237113_("Личный журнал"));page=p;}
    void select(int i){
        if(i!=tab)confirm=-1;tab=i;offset=0;lines.clear();
        m_169413_();
        controls();
        if(tab==0&&page.choose()){
            int width=(w-36)/2;
            for(int n=0;n<7;n++){
                int idx=n;button(x+14+(n%2)*(width+6),y+58+n/2*21,width,TravelBook.PATHS[n],a->{selected=idx;select(0);});
            }
            if(selected>=0)button(x+20+width,y+121,width,"Подтвердить",b->TravelBook.CHANNEL.sendToServer(new TravelBook.Request(selected)));
            String text=selected<0?"Выбери путь. Решение сохраняется за персонажем.":TravelBook.PATHS[selected]+" · "+TravelBook.BRANCH[selected]+
                (selected==6?".":selected==1?" · +1 опыта за применение, до 64 в сутки.":" · +1 опыта за каждые 5 полученных.");
            for(var line:f_96547_.m_92923_(Component.m_237113_(text),w-36))lines.add(new Line(line,0xffefdbb8));
            return;
        }
        String content=switch(tab){case 1->page.sites();case 2->page.trade();case 3->page.history();default->page.overview();};
        for(String s:content.split("\n")){
            boolean heading=s.startsWith("§");
            if(heading&&!lines.isEmpty())lines.add(new Line(FormattedCharSequence.f_13691_,0));
            for(var line:f_96547_.m_92923_(Component.m_237113_(heading?s.substring(1):s),w-44))
                lines.add(new Line(line,heading?0xfff0bb76:0xffe2d8cc));
        }
    }
    void button(int bx,int by,int width,String text,Button.OnPress action){
        m_142416_(Button.m_253074_(Component.m_237113_(text),action).m_252987_(bx,by,width,18).m_253136_());
    }
    @Override protected void m_7856_(){
        w=Math.min(452,f_96543_-16);h=Math.min(312,f_96544_-16);
        x=(f_96543_-w)/2;y=(f_96544_-h)/2;rows=Math.max(1,(h-90)/12);
        select(tab);
    }
    int confirm=-1;
    boolean council(){return tab==1&&page.mandates()!=0;}
    void controls(){
        for(int i=0;i<4;i++){
            int index=i;button(x+12+i*((w-24)/4),y+31,(w-24)/4-2,labels[i],b->select(index));
        }
        if(council()){
            int width=(w-30)/3;
            for(int i=0;i<3;i++)if((page.mandates()&(1<<i))!=0){
                int choice=i;
                button(x+12+i*(width+3),y+h-24,width,confirm==i?"Утвердить?":KingdomStory.CHARTERS[i],b->{
                    if(confirm!=choice){confirm=choice;select(1);return;}
                    m_7379_();TravelBook.CHANNEL.sendToServer(new TravelBook.Request(-11-choice));
                });
            }
        }else if(tab==1||tab==2||tab==3){
            String command=tab==1?"ftbquests open_book":tab==2?"chronicles guide":"chronicles settlement journal";
            button(x+w-111,y+h-24,98,tab==1?"FTB Quests":tab==2?"Путеводитель":"Летопись",b->{
                m_7379_();Minecraft.m_91087_().f_91074_.f_108617_.m_246175_(command);
            });
        }
        button(x+w-32,y+8,20,"×",b->m_7379_());
    }
    @Override public boolean m_7043_(){return false;}
    @Override public boolean m_6050_(double mx,double my,double steps){
        offset=Math.max(0,Math.min(lines.size()-rows,offset-(int)Math.signum(steps)*3));return true;
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float partial){
        g.m_280509_(0,0,f_96543_,f_96544_,0x99000000);
        g.m_280411_(STONE,x,y,w,h,0,0,288,288,288,288);
        g.m_280509_(x+4,y+4,x+w-4,y+h-4,0xe30e0a10);
        g.m_280488_(f_96547_,f_96547_.m_92834_("ЖУРНАЛ   /   "+page.title(),w-54),x+15,y+13,0xffefd2a0);
        super.m_88315_(g,mx,my,partial);
        int bx=x+12+tab*((w-24)/4);
        g.m_280509_(bx+3,y+49,bx+(w-24)/4-5,y+51,0xffcb4345);
        for(int i=0;i<rows&&offset+i<lines.size();i++){
            var row=lines.get(offset+i);g.m_280648_(f_96547_,row.text(),x+18,y+(tab==0&&page.choose()?147:61)+i*12,row.color());
        }
        if(lines.size()>rows){
            int length=rows*12;int size=Math.max(6,length*rows/lines.size());
            int start=y+61+(length-size)*offset/(lines.size()-rows);
            g.m_280509_(x+w-13,start,x+w-11,start+size,0xffd1996a);
        }
        if(!council())g.m_280488_(f_96547_,"Сведения на момент открытия",x+15,y+h-19,0xffbca99c);
    }
}
