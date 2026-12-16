package chronicles.civilizations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

final class LedgerScreen extends Screen{
    static final ResourceLocation STONE=new ResourceLocation("chronicles_ui","textures/gui/obsidian.png");
    final Ledger.Page page;
    final String[] labels={"Поселение","Здания","Торговля","История"};
    record Line(FormattedCharSequence text,int color){}
    final List<Line> lines=new ArrayList<>();
    int x,y,w,h,tab,offset,rows;
    static final ResourceLocation CREST=new ResourceLocation("chronicles_ui","textures/gui/crest.png");
    final int[] quantities=new int[3];
    boolean stocks;
    void treasury(GuiGraphics g){
        int width=(w-36)/3;
        int peak=Math.max(1,Arrays.stream(quantities).max().orElse(0));
        for(int n=0;n<3;n++){
            int left=x+17+n*width,top=y+57;
            int ink=new int[]{0xffdab377,0xffb4c7d4,0xffefc46c}[n];
            g.m_280509_(left,top,left+width-4,top+23,0xb4251e21);
            String label=new String[]{"Пища","Материалы","Казна"}[n]+"  "+quantities[n];
            g.m_280137_(f_96547_,label,left+width/2-2,top+5,ink);
            g.m_280509_(left+4,top+17,left+width-8,top+19,0xff493a38);
            g.m_280509_(left+4,top+17,left+4+(int)((long)(width-12)*quantities[n]/peak),top+19,ink);
        }
    }
    static void open(Ledger.Page snapshot){
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_!=null&&mc.f_91073_!=null)mc.m_91152_(new LedgerScreen(snapshot));
    }
    LedgerScreen(Ledger.Page p){super(Component.m_237113_("Летопись поселения"));page=p;}
    void select(int i){
        tab=i;offset=0;lines.clear();
        String content=switch(tab){case 1->page.sites();case 2->page.trade();case 3->page.history();default->page.overview();};
        var matcher=java.util.regex.Pattern.compile("Пища +([0-9]{1,9}) +Материалы +([0-9]{1,9}) +Казна +([0-9]{1,9})").matcher(content);
        stocks=tab==0&&matcher.find();
        if(stocks){
            for(int n=0;n<3;n++)quantities[n]=Integer.parseInt(matcher.group(n+1));
            content=content.replace("§Запасы\n"+matcher.group()+"\n","");
        }
        rows=Math.max(1,(h-(stocks?118:90))/12);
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
        for(int i=0;i<4;i++){
            int index=i;button(x+12+i*((w-24)/4),y+31,(w-24)/4-2,labels[i],b->select(index));
        }
        button(x+w-32,y+8,20,"×",b->m_7379_());select(tab);
    }
    @Override public boolean m_7043_(){return false;}
    @Override public boolean m_6050_(double mx,double my,double steps){
        offset=Math.max(0,Math.min(lines.size()-rows,offset-(int)Math.signum(steps)*3));return true;
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float partial){
        g.m_280509_(0,0,f_96543_,f_96544_,0x99000000);
        g.m_280411_(STONE,x,y,w,h,0,0,288,288,288,288);
        g.m_280411_(CREST,x+12,y+6,22,22,0,0,128,128,128,128);
        if(stocks)treasury(g);
        int start=stocks?87:61;
        g.m_280488_(f_96547_,f_96547_.m_92834_("ЛЕТОПИСЬ   /   "+page.title(),w-80),x+38,y+13,0xffefd2a0);
        super.m_88315_(g,mx,my,partial);
        int bx=x+12+tab*((w-24)/4);
        g.m_280509_(bx+3,y+49,bx+(w-24)/4-5,y+51,0xffcb4345);
        for(int i=0;i<rows&&offset+i<lines.size();i++){
            var row=lines.get(offset+i);
            int ry=y+start+i*12;
            if(tab==1&&row.color()!=0&&row.color()!=0xfff0bb76){
                g.m_280509_(x+15,ry-1,x+w-18,ry+10,0xa6262021);
                g.m_280509_(x+15,ry-1,x+16,ry+10,0xffb47751);
            }
            g.m_280648_(f_96547_,row.text(),x+19,ry,row.color());
        }
        if(lines.size()>rows){
            int length=rows*12;int size=Math.max(6,length*rows/lines.size());
            int thumb=y+start+(length-size)*offset/(lines.size()-rows);
            g.m_280509_(x+w-13,thumb,x+w-11,thumb+size,0xffd1996a);
        }
        g.m_280488_(f_96547_,stocks?"Полосы относительно наибольшего запаса":"Снимок при открытии",x+15,y+h-19,0xffbca99c);
    }
}
