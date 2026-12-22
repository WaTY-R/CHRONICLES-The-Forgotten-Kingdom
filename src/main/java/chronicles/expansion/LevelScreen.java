// SPDX-License-Identifier: MPL-2.0
package chronicles.expansion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Player-initiated review. Never grab focus during combat or grant XP here. */
final class LevelScreen extends Screen {
    private final TravelScreen back;
    private final String summary;
    private long since;
    LevelScreen(TravelScreen back,String summary){
        super(Component.m_237113_("Ступени пути"));
        this.back=back;
        this.summary=summary;
    }
    @Override protected void m_7856_(){
        since=System.nanoTime();
        m_142416_(Button.m_253074_(Component.m_237113_("К журналу"),b->m_7379_())
            .m_252987_(f_96543_/2-60,f_96544_/2+55,120,18).m_253136_());
    }
    @Override public boolean m_7043_(){return false;}
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(back);}
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float delta){
        int cx=f_96543_/2,cy=f_96544_/2,r=Math.min(158,cx-8);
        g.m_280509_(0,0,f_96543_,f_96544_,0xaa09070c);
        g.m_280509_(cx-r,cy-83,cx+r,cy+83,0xffab957b);
        g.m_280411_(TravelScreen.STONE,cx-r+2,cy-81,2*r-4,162,0,0,288,288,288,288);
        boolean motion=net.minecraftforge.fml.ModList.get().isLoaded("chronicles_kingdom")&&chronicles.kingdom.KingdomSkin.MOTION;
        int span=motion?(int)(Math.min(1.0,(System.nanoTime()-since)/450000000.0)*(r-16)):r-16;
        g.m_280509_(cx-span,cy-49,cx+span,cy-47,0xffb04343);
        g.m_280137_(f_96547_,"СТУПЕНИ ПУТИ",cx,cy-68,0xffeed0a1);
        int y=cy-38;
        for(String line:summary.split("\\n")){
            if(y>cy+40)break;
            g.m_280137_(f_96547_,f_96547_.m_92834_(line,2*r-18),cx,y,0xfff4eadd);
            y+=15;
        }
        super.m_88315_(g,mx,my,delta);
    }
}
