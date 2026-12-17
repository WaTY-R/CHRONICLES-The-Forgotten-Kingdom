// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import chronicles.kingdom.KingdomSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;

@Mod.EventBusSubscriber(modid="chronicles_expansion", value=Dist.CLIENT)
public final class EffectsScreen extends Screen {
    private final Screen previous;
    private static final String[] LABELS={"Туман меню","Частицы","Движение фона"};
    EffectsScreen(Screen parent){super(Component.m_237113_("Эффекты Chronicles"));previous=parent;}
    @SubscribeEvent public static void distantNpc(net.minecraftforge.client.event.RenderLivingEvent.Pre<?,?> event){
        int radius=chronicles.civilizations.SimulationBudget.radius();
        if(radius==0 || !(event.getEntity() instanceof net.minecraft.world.entity.npc.Villager v))return;
        var mc=Minecraft.m_91087_();
        if(mc.f_91080_==null && mc.f_91074_!=null && mc.f_91074_.m_20280_(v)>radius*radius)event.setCanceled(true);
    }
    @SubscribeEvent public static void menu(ScreenEvent.Init.Post event){
        if(event.getScreen() instanceof OptionsScreen options && net.minecraftforge.fml.ModList.get().isLoaded("chronicles_kingdom")){
            event.addListener(Button.m_253074_(Component.m_237113_("Эффекты"),b->
                Minecraft.m_91087_().m_91152_(new EffectsScreen(options))).m_252987_(6,5,65,16).m_253136_());
        }
    }
    @SubscribeEvent public static void skillGuide(ScreenEvent.Render.Post event){
        var screen=event.getScreen();
        if(!screen.getClass().getName().equals("net.puffish.skillsmod.client.gui.SkillsScreen"))return;
        int w=screen.f_96543_;
        if(w<320 || screen.f_96544_<220)return;
        var g=event.getGuiGraphics();
        var font=Minecraft.m_91087_().f_91062_;
        // Keep the built-in experience and available point counters visible.
        int bottom=screen.f_96544_-8;
        g.m_280509_(8,37,w-8,53,0x4b936532);
        g.m_280509_(8,53,w-8,54,0xffb39065);
        g.m_280509_(8,bottom-7,w-8,bottom,0xff282127);
        for(int x:new int[]{8,w-15}){
            g.m_280509_(x,53,x+7,bottom,0xff282127);
            g.m_280509_(x+3,53,x+4,bottom-3,0xffa2845c);
        }
        g.m_280509_(11,bottom-4,w-11,bottom-3,0xffa2845c);
        if(w<455){
            String hint="Цена узлов · 1 / 2 / 3";
            if(font.m_92895_(hint)<=w-220)g.m_280488_(font,hint,w-font.m_92895_(hint)-12,15,0xffffd49a);
            return;
        }
        int left=w-235;
        g.m_280509_(left,8,w-10,32,0xe4151218);
        g.m_280509_(left,31,w-10,32,0xff98664e);
        g.m_280488_(font,"ПУТИ МАСТЕРСТВА",left+8,11,0xffffd49a);
        g.m_280488_(font,font.m_92834_("Цена узлов · 1 / 2 / 3 очка",209),left+8,21,0xffe5dcd4);
    }
    @SubscribeEvent public static void pointer(net.minecraftforge.event.TickEvent.ClientTickEvent e){
        if(e.phase==net.minecraftforge.event.TickEvent.Phase.END&&net.minecraftforge.fml.ModList.get().isLoaded("chronicles_kingdom"))
            JournalCursor.update(Minecraft.m_91087_(),KingdomSkin.journalCursor);
    }
    private Component label(int n){
        if(n==7)return Component.m_237113_((KingdomSkin.journalCursor?"[✓] ":"[ ] ")+"Курсор журнала");
        if(n==6)return Component.m_237113_((KingdomSkin.guide?"[✓] ":"[ ] ")+"Обучение в журнале");
        if(n==5)return Component.m_237113_("Размер субтитров · "+KingdomSkin.captionScale+"%");
        if(n==4)return Component.m_237113_((KingdomSkin.captionFrame?"[✓] ":"[ ] ")+"Рамка субтитров");
        if(n==3)return Component.m_237113_("Фон субтитров · "+KingdomSkin.captionPercent+"%");
        boolean enabled=switch(n){case 0->KingdomSkin.FOG;case 1->KingdomSkin.ASH;default->KingdomSkin.MOTION;};
        return Component.m_237113_((enabled?"[✓] ":"[ ] ")+LABELS[n]);
    }
    @Override protected void m_7856_(){
        for(int i=0;i<8;i++){
            int n=i;
            var button=Button.m_253074_(label(n),b->b.m_93666_(KingdomSkin.toggle(n)?label(n):Component.m_237113_("Ошибка сохранения")))
                .m_252987_(f_96543_/2-105,f_96544_/2-84+i*19,210,18).m_253136_();
            if(n<3)button.f_93623_=!Boolean.getBoolean("chronicles."+new String[]{"noFog","noParticles","noMotion"}[n]);
            m_142416_(button);
        }
        m_142416_(Button.m_253074_(Component.m_237113_("Готово"),b->m_7379_())
            .m_252987_(f_96543_/2-105,f_96544_/2+85,210,20).m_253136_());
    }
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(previous);}
    @Override public void m_88315_(GuiGraphics g,int x,int y,float partial){
        m_280039_(g);
        g.m_280137_(f_96547_,"Эффекты Chronicles",f_96543_/2,f_96544_/2-99,0xffedc28b);
        g.m_280137_(f_96547_,"Для частиц нужно движение фона",f_96543_/2,f_96544_/2+71,0xffded7c8);
        super.m_88315_(g,x,y,partial);
    }
}
