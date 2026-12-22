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
    final String[] labels={"Путь","Кампания","Задания","Земли","Память","Реликвии"};
    record Line(FormattedCharSequence text,int color){}
    final List<Line> lines=new ArrayList<>();
    int x,y,w,h,tab,offset,rows,start,cols,chapter;
    private static final ResourceLocation[] pictures=new ResourceLocation[14];
    static {
        for(int i=0;i<7;i++){
            pictures[i]=new ResourceLocation("chronicles_ui","textures/item/seal_"+i+".png");
            pictures[7+i]=new ResourceLocation("chronicles_ui","textures/gui/emblems/"+(i==6?"free":TravelBook.IDS[i])+".png");
        }
    }
    static int completed(String text){
        var m=java.util.regex.Pattern.compile("^§Семь печатей · ([0-7])/7(?:\\n|$)").matcher(text);
        return m.find()?Integer.parseInt(m.group(1)):0;
    }
    static String section(String text,String divider,boolean after){
        int at=text.indexOf(divider);
        if(at<0)return after?"":text;
        return after?text.substring(at+1):text.substring(0,at);
    }
    int tabWidth(){return (w-24)/cols;}
    int tabY(int n){return y+31+21*(n/cols);}
    void band(GuiGraphics g){
        int first=y+(cols==6?55:76);
        if(tab==0&&page.choose()){
            int width=(w-36)/2;
            for(int i=0;i<7;i++){
                int px=x+16+i%2*(width+6),py=first+i/2*21;
                if(i==selected)g.m_280509_(px,py+18,px+width-4,py+19,0xffffbc64);
                g.m_280411_(pictures[7+i],px+4,py+2,14,14,0,0,96,96,96,96);
            }
            return;
        }
        if(tab!=0&&tab!=1&&tab!=5)return;
        boolean skills=tab==0;
        int n=skills?6:7,step=(w-38)/n;
        for(int i=0;i<n;i++){
            int cx=x+w/2+(2*i+1-n)*step/2,cy=first+16;
            boolean known=skills||i<chapter;
            if(i<n-1)g.m_280509_(cx+14,cy,cx+step-14,cy+1,skills||i+1<chapter?0xffb89560:0xff514344);
            if(known)g.m_280411_(pictures[skills?7+i:i],cx-13,cy-13,26,26,0,0,128,128,128,128);
            else{
                g.m_280509_(cx-11,cy-11,cx+11,cy+11,i==chapter?0xffc57944:0xff514044);
                g.m_280509_(cx-10,cy-10,cx+10,cy+10,0xff120f14);
                g.m_280137_(f_96547_,""+(i+1),cx,cy-4,i==chapter?0xffffd293:0xffbaa99d);
            }
        }
    }
    static void open(TravelBook.Page snapshot){
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_!=null&&mc.f_91073_!=null)mc.m_91152_(new TravelScreen(snapshot));
    }
    TravelScreen(TravelBook.Page p){super(Component.m_237113_("Личный журнал"));page=p;}
    void select(int i){
        if(i!=tab)confirm=-1;tab=i;offset=0;lines.clear();
        m_169413_();
        chapter=completed(page.sites());
        cols=w<430?3:6;
        int first=cols==6?55:76;
        start=first+(tab==0&&page.choose()?89:tab==0||tab==1||tab==5?37:5);
        rows=Math.max(1,(h-start-37)/12);
        controls();
        if(tab==0&&page.choose()){
            int width=(w-36)/2;
            for(int n=0;n<7;n++){
                int idx=n;button(x+14+(n%2)*(width+6),y+first+n/2*21,width,TravelBook.PATHS[n],a->{selected=idx;select(0);});
            }
            if(selected>=0)button(x+20+width,y+first+63,width,"Подтвердить",b->TravelBook.CHANNEL.sendToServer(new TravelBook.Request(selected)));
            String text=selected<0?"Выбери путь. Решение сохраняется за персонажем.":TravelBook.PATHS[selected]+" · "+TravelBook.BRANCH[selected]+
                (selected==6?".":selected==1?" · +1 опыта за применение, до 64 в сутки.":" · +1 опыта за каждые 5 полученных.");
            for(var line:f_96547_.m_92923_(Component.m_237113_(text),w-36))lines.add(new Line(line,0xffefdbb8));
            return;
        }
        String content=switch(tab){
            case 1->section(page.sites(),"\n§Поручения",false)+(chapter>0?"\n§Последняя награда\n"+Relics.NAME[chapter-1]:"");
            case 2->section(page.sites(),"\n§Поручения",true);
            case 3->page.trade();
            case 4->section(page.history(),"\n§Мой путь",true);
            case 5->section(page.history(),"\n§Мой путь",false);
            default->page.overview()+(net.minecraftforge.fml.ModList.get().isLoaded("chronicles_kingdom")&&chronicles.kingdom.KingdomSkin.guide?
                "\n§Первые шаги\nЖ — журнал. F4 — навыки. Изучи узел инструмента до его применения."+
                "\nПоговори с жителем, узнай о работе и торговле. Знакомые записываются в «Память»."+
                "\n«Земли» хранят открытия. Для отметок возьми атлас. При перегреве ищи прохладу, на морозе — тепло."+
                "\nПроверяй усталость и страх с Shift. Скрыть подсказки можно в настройках эффектов.":"");
        };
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
        for(int i=0;i<labels.length;i++){
            int index=i;button(x+12+(i%cols)*tabWidth(),tabY(i),tabWidth()-2,labels[i],b->select(index));
        }
        if(tab==0&&!page.choose()){
            button(x+w-120,y+h-33,98,"Уровень",b->{
                String report=section(page.overview(),"\n§Навыки F4",false).replace("§Достижения пути\n","");
                Minecraft.m_91087_().m_91152_(new LevelScreen(this,report));
            });
        }
        if(council()){
            int width=(w-30)/3;
            for(int i=0;i<3;i++)if((page.mandates()&(1<<i))!=0){
                int choice=i;
                button(x+12+i*(width+3),y+h-33,width,confirm==i?"Утвердить?":KingdomStory.CHARTERS[i],b->{
                    if(confirm!=choice){confirm=choice;select(1);return;}
                    m_7379_();TravelBook.CHANNEL.sendToServer(new TravelBook.Request(-11-choice));
                });
            }
        }else if(tab==2||tab==3||tab==4){
            String command=tab==2?"ftbquests open_book":tab==3?"chronicles guide":"chronicles settlement journal";
            button(x+w-120,y+h-33,98,tab==2?"FTB Quests":tab==3?"Путеводитель":"Летопись",b->{
                m_7379_();Minecraft.m_91087_().f_91074_.f_108617_.m_246623_(command);
            });
        }
        button(x+w-32,y+8,20,"×",b->m_7379_());
    }
    @Override public boolean m_7043_(){return false;}
    @Override public boolean m_6375_(double mx,double my,int button){
        int top=y+start,length=rows*12;
        if(button==0&&lines.size()>rows&&mx>=x+w-18&&mx<x+w-6&&my>=top&&my<top+length){
            int end=lines.size()-rows;
            int thumb=Math.max(6,length*rows/lines.size());
            offset=Math.max(0,Math.min(end,(int)Math.round((my-top-thumb/2.0)*end/Math.max(1,length-thumb))));
            return true;
        }
        return super.m_6375_(mx,my,button);
    }
    @Override public boolean m_7933_(int key,int scan,int mods){
        int end=Math.max(0,lines.size()-rows);
        switch(key){
            case 266->offset=Math.max(0,offset-rows);
            case 267->offset=Math.min(end,offset+rows);
            case 268->offset=0;
            case 269->offset=end;
            default->{return super.m_7933_(key,scan,mods);}
        }
        return true;
    }
    @Override public boolean m_6050_(double mx,double my,double steps){
        offset=Math.max(0,Math.min(lines.size()-rows,offset-(int)Math.signum(steps)*3));return true;
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float partial){
        g.m_280509_(0,0,f_96543_,f_96544_,0x99000000);
        g.m_280411_(STONE,x,y,w,h,0,0,288,288,288,288);
        g.m_280509_(x+10,y+25,x+w-10,y+h-12,0x4c0e0a10);
        g.m_280488_(f_96547_,f_96547_.m_92834_("ЖУРНАЛ   /   "+page.title(),w-72),x+28,y+13,0xffefd2a0);
        super.m_88315_(g,mx,my,partial);
        band(g);int bx=x+12+(tab%cols)*tabWidth(),by=tabY(tab);
        g.m_280509_(bx+4,by+18,bx+tabWidth()-6,by+19,0xffcb4345);
        for(int i=0;i<rows&&offset+i<lines.size();i++){
            var row=lines.get(offset+i);g.m_280648_(f_96547_,row.text(),x+18,y+start+i*12,row.color());
        }
        if(lines.size()>rows){
            int length=rows*12;
            g.m_280509_(x+w-14,y+this.start,x+w-10,y+this.start+length,0x99312a2a);
            int size=Math.max(6,length*rows/lines.size());
            int start=y+this.start+(length-size)*offset/(lines.size()-rows);
            g.m_280509_(x+w-13,start,x+w-11,start+size,0xffd1996a);
        }
        if(!council()&&!(tab==0&&page.choose()))g.m_280488_(f_96547_,"Снимок при открытии",x+26,y+h-27,0xffbca99c);
    }
}
