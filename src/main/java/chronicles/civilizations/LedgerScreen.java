// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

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
    final String[] labels={"Поселение","Здания","Торговля","История","Ремёсла"};
    record Line(FormattedCharSequence text,int color){}
    final List<Line> lines=new ArrayList<>();
    int x,y,w,h,tab,offset,rows;
    static final ResourceLocation CREST=new ResourceLocation("chronicles_ui","textures/gui/crest.png");
    private static final int[] HERALDRY={0xff9e4347,0xff556e89,0xff91744f,0xff61755b,0xff866582};
    private static final ResourceLocation[] SIGNS=java.util.stream.Stream.of("combat","smithing","magic","farming","mining","survival","free")
        .map(id->new ResourceLocation("chronicles_ui","textures/gui/emblems/"+id+".png")).toArray(ResourceLocation[]::new);
    void heraldry(GuiGraphics g){
        int seed=page.title().hashCode(),left=x+11,top=y+5;
        int color=HERALDRY[Math.floorMod(seed,HERALDRY.length)];
        g.m_280509_(left+3,top+2,left+21,top+19,0xff171219);
        g.m_280509_(left+4,top+3,left+20,top+18,color);
        for(int n=0;n<5;n++)g.m_280509_(left+4+n,top+18+n,left+20-n,top+19+n,color);
        g.m_280411_(CREST,left,top,24,24,0,0,128,128,128,128);
        g.m_280411_(SIGNS[Math.floorMod(seed>>>4,SIGNS.length)],left+5,top+4,14,14,0,0,96,96,96,96);
    }
    final int[] quantities=new int[3];
    boolean stocks;
    void treasury(GuiGraphics g){
        int width=(w-36)/3;
        int peak=Math.max(1,Arrays.stream(quantities).max().orElse(0));
        for(int n=0;n<3;n++){
            int left=x+17+n*width,top=y+57;
            int ink=new int[]{0xffdab377,0xffb4c7d4,0xffefc46c}[n];
            g.m_280509_(left,top,left+width-4,top+23,0xce251e21);
            g.m_280509_(left,top,left+width-4,top+1,ink);
            String label=new String[]{"Пища","Материалы","Казна"}[n]+"  "+quantities[n];
            g.m_280137_(f_96547_,f_96547_.m_92834_(label,width-8),left+width/2-2,top+5,ink);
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
        int guild=page.overview().lastIndexOf("\n§Ремесленные смены");
        if(tab==0&&guild>=0)content=page.overview().substring(0,guild);
        if(tab==4)content=guild<0?"Нет сведений о складе.":page.overview().substring(guild+1)+
            "\n§Заказ общины\nТюк и чертёж дают единицу казны."+
            "\nКамень → инструменты (кузница). Полотно или инструменты → тюки."+
            "\nУлов или зерно → снадобья → чертежи (читальня или собор)."+
            "\n§Условия\nНужны склад, взрослый работник и запас ресурсов. При нехватке еды таверна готовит из зерна и улова. Одна попытка смены за 6000 тиков или реже."+
            "\nПодмастерье · 10 смен. Мастер · 30 смен. Навык сохраняется за жителем.";
        var matcher=java.util.regex.Pattern.compile("Пища +([0-9]{1,9}) +Материалы +([0-9]{1,9}) +Казна +([0-9]{1,9})").matcher(content);
        stocks=tab==0&&matcher.find();
        if(stocks){
            for(int n=0;n<3;n++)quantities[n]=Integer.parseInt(matcher.group(n+1));
            content=content.replace("§Запасы\n"+matcher.group()+"\n","");
        }
        rows=Math.max(1,(h-(stocks?125:99))/12);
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
        for(int i=0;i<labels.length;i++){
            int index=i;button(x+12+i*((w-24)/labels.length),y+31,(w-24)/labels.length-2,f_96547_.m_92834_(labels[i],(w-24)/labels.length-10),b->select(index));
        }
        button(x+w-32,y+8,20,"×",b->m_7379_());select(tab);
    }
    @Override public boolean m_7043_(){return false;}
    @Override public boolean m_6375_(double mx,double my,int button){
        int top=y+(stocks?87:61),length=rows*12;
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
        heraldry(g);
        if(stocks)treasury(g);
        int start=stocks?87:61;
        g.m_280488_(f_96547_,f_96547_.m_92834_("ЛЕТОПИСЬ   /   "+page.title(),w-80),x+38,y+13,0xffefd2a0);
        super.m_88315_(g,mx,my,partial);
        int bx=x+12+tab*((w-24)/labels.length);
        g.m_280509_(bx+3,y+49,bx+(w-24)/labels.length-5,y+51,0xffcb4345);
        for(int i=0;i<rows&&offset+i<lines.size();i++){
            var row=lines.get(offset+i);
            int ry=y+start+i*12;
            if(tab==1&&row.color()!=0&&row.color()!=0xfff0bb76){
                g.m_280509_(x+15,ry-1,x+w-18,ry+10,((offset+i)&1)==0?0xa6262021:0xc0362e2b);
                g.m_280509_(x+15,ry-1,x+16,ry+10,0xffb47751);
            }
            g.m_280648_(f_96547_,row.text(),x+19,ry,row.color());
        }
        if(lines.size()>rows){
            int length=rows*12;
            g.m_280509_(x+w-14,y+start,x+w-10,y+start+length,0x99312a2a);
            int size=Math.max(6,length*rows/lines.size());
            int thumb=y+start+(length-size)*offset/(lines.size()-rows);
            g.m_280509_(x+w-13,thumb,x+w-11,thumb+size,0xffd1996a);
        }
        g.m_280488_(f_96547_,stocks?"Шкала по наибольшему запасу":"Снимок при открытии",x+26,y+h-27,0xffbca99c);
    }
}
