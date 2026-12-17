package chronicles.kingdom.mixin;

import chronicles.kingdom.KingdomSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, remap = false)
abstract class ScreenSkin {
    @Inject(method = "m_280039_", at = @At("HEAD"), cancellable = true)
    private void chroniclesBackground(GuiGraphics graphics, CallbackInfo ci) {
        KingdomSkin.background(graphics, 0x55000000);
        ci.cancel();
    }
}

@Mixin(value = CreateWorldScreen.class, remap = false)
abstract class WorldSkin {
    @Inject(method = "m_280039_", at = @At("HEAD"), cancellable = true)
    private void chroniclesBackground(GuiGraphics graphics, CallbackInfo ci) {
        KingdomSkin.background(graphics, 0x44000000);
        ci.cancel();
    }
}

@Mixin(value = WorldSelectionList.class, remap = false)
abstract class SaveListSkin {
    @Inject(method = "m_88315_", at = @At("HEAD"))
    private void chroniclesSaveList(GuiGraphics graphics, int mouseX, int mouseY,
                                    float partialTick, CallbackInfo ci) {
        WorldSelectionList list = (WorldSelectionList)(Object)this;
        list.m_93488_(false);
        list.m_93496_(false);
        KingdomSkin.background(graphics, 0x99000000);
    }
}

@Mixin(value = TitleScreen.class, remap = false)
abstract class TitleSkin {
    @Redirect(method = "m_88315_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PanoramaRenderer;m_110003_(FF)V"))
    private void chroniclesPanorama(PanoramaRenderer old, float partial, float alpha,
                                     GuiGraphics graphics, int mx, int my, float tickDelta) {
        KingdomSkin.background(graphics, 0x26000000);
    }

    @Redirect(method = "m_88315_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;m_280037_(Lnet/minecraft/client/gui/GuiGraphics;IF)V"))
    private void chroniclesLogo(LogoRenderer original, GuiGraphics graphics, int width, float alpha) {
        KingdomSkin.title(graphics, width, alpha);
    }

    @Redirect(method = "m_88315_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/SplashRenderer;m_280672_(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;I)V"))
    private void chroniclesSuppressSplash(SplashRenderer splash, GuiGraphics graphics, int width, Font font, int alpha) {
        // The game's rotating splash otherwise overlaps the custom wordmark.
    }

    @Redirect(method = "m_88315_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280411_(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V"))
    private void chroniclesSuppressOverlay(GuiGraphics graphics, ResourceLocation texture,
                                          int x, int y, int w, int h, float u, float v,
                                          int regionW, int regionH, int textureW, int textureH) {
        // The legacy Dark Fight pack uses this overlay for its full-screen old background.
    }
}

@Mixin(value = AbstractButton.class, remap = false)
abstract class ButtonSkin {
    @Redirect(method = "m_87963_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280027_(Lnet/minecraft/resources/ResourceLocation;IIIIIIIIII)V"))
    private void chroniclesButton(GuiGraphics g, ResourceLocation vanilla,
                                  int x, int y, int w, int h, int borderW, int borderH,
                                  int srcW, int srcH, int u, int v) {
        AbstractWidget widget = (AbstractWidget)(Object)this;
        int state = widget.f_93623_ ? (v == 86 ? 2 : 1) : 0;
        if (state == 2 && GLFW.glfwGetMouseButton(Minecraft.m_91087_().m_91268_().m_85439_(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS) state = 3;
        else if (widget.f_93623_ && widget.m_93696_()) state = 4;
        KingdomSkin.frame(g, x, y, w, h, state);
    }
}

@Mixin(value = EditBox.class, remap = false)
abstract class FieldSkin {
    @Redirect(method = "m_87963_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280509_(IIIII)V", ordinal = 0))
    private void chroniclesFieldBacking(GuiGraphics g, int x, int y, int endX, int endY, int color) {
        g.m_280509_(x, y, endX, endY, 0xB60A080C);
    }

    @Redirect(method = "m_87963_",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280509_(IIIII)V", ordinal = 1))
    private void chroniclesField(GuiGraphics g, int x, int y, int endX, int endY, int color) {
        ResourceLocation skin = ((EditBox)(Object)this).m_93696_()
            ? KingdomSkin.FIELD_FOCUS : KingdomSkin.FIELD;
        KingdomSkin.frame(g,x,y,endX-x,endY-y,skin==KingdomSkin.FIELD_FOCUS?4:1);
    }

    @ModifyArg(method = "m_87963_", index = 4,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280430_(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"))
    private int chroniclesHintColor(int color) {
        return 0xC2B3AC;
    }
}

@Mixin(value = InventoryScreen.class, remap = false)
abstract class InventorySkin {
    @Redirect(method="m_7286_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;m_280218_(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void chroniclesPortrait(GuiGraphics g,ResourceLocation tex,int x,int y,int u,int v,int w,int h){
        g.m_280411_(KingdomSkin.STONE,x,y,w,h,0,0,288,288,288,288);
        g.m_280509_(x+25,y+7,x+77,y+77,0xb5030206);
        g.m_280488_(Minecraft.m_91087_().f_91062_,">",x+137,y+32,0xffe7bc82);
    }
    @ModifyConstant(method = "m_280003_", constant = @Constant(intValue = 4210752))
    private int chroniclesLabel(int original) {
        return 0xEEE0D2;
    }
}


@Mixin(value = net.minecraft.client.gui.components.TabButton.class, remap = false)
abstract class TabSkin {
    @Redirect(method = "m_87963_", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;m_280195_(Lnet/minecraft/resources/ResourceLocation;IIIIIIIIIIII)V"))
    private void chroniclesTab(GuiGraphics g, ResourceLocation original, int x, int y, int w, int h,
                               int l, int t, int r, int b, int sw, int sh, int u, int v) {
        var tab = (net.minecraft.client.gui.components.TabButton)(Object)this;
        int state = !tab.f_93623_ ? 0 : tab.m_93696_() ? 4 : tab.m_198029_() ? 2 : tab.m_274319_() ? 5 : 1;
        if (tab.f_93623_ && tab.m_198029_() && GLFW.glfwGetMouseButton(
            Minecraft.m_91087_().m_91268_().m_85439_(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS) state = 3;
        KingdomSkin.frame(g,x+1,y+1,w-2,h-2,state);
        if (tab.m_274319_()) g.m_280509_(x+8,y+h-3,x+w-8,y+h-2,0xFFFFBD60);
    }
}

@Mixin(value=net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class,remap=false)
abstract class ContainerSkin {
    @org.spongepowered.asm.mixin.Shadow protected int f_97735_,f_97736_,f_97726_,f_97727_;
    @Inject(method="m_88315_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;m_7286_(Lnet/minecraft/client/gui/GuiGraphics;FII)V",shift=At.Shift.AFTER))
    private void chroniclesPanel(GuiGraphics g,int mx,int my,float t,CallbackInfo ci){
        int x=f_97735_,y=f_97736_,w=f_97726_,h=f_97727_;
        Object screen=this;
        if(screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen || screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen){
            g.m_280411_(KingdomSkin.STONE,x,y,w,h,0,0,288,288,288,288);
            if(screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen)
                g.m_280488_(Minecraft.m_91087_().f_91062_,">",104+x,34+y,0xE5BE86);
        }else if(screen instanceof net.minecraft.client.gui.screens.inventory.MerchantScreen){
            g.m_280411_(KingdomSkin.STONE,x,y,w,h,0,0,288,288,288,288);
            g.m_280509_(x+99,y+10,x+100,y+h-10,0xff795344);
            g.m_280488_(Minecraft.m_91087_().f_91062_,">",x+154,y+39,0xffe7bc82);
        }else if(!(screen instanceof InventoryScreen))return;
        g.m_280509_(x+5,y+2,x+w-5,y+3,0xFFC6AA96);
        g.m_280509_(x+5,y+h-3,x+w-5,y+h-2,0xFF994348);
    }
    @ModifyConstant(method="m_280003_",constant=@Constant(intValue=4210752),require=0)
    private int chroniclesLabels(int old){
        Object s=this;
        return s instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen || s instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen?0xEFDBC0:old;
    }
    @Inject(method="m_280092_",at=@At("HEAD"))
    private void chroniclesSlot(GuiGraphics g,net.minecraft.world.inventory.Slot slot,CallbackInfo ci){
        int x=slot.f_40220_,y=slot.f_40221_;
        g.m_280509_(x,y,x+16,y+16,0x7E100913);
        var rim=slot instanceof net.minecraft.world.inventory.ResultSlot || slot instanceof net.minecraft.world.inventory.MerchantResultSlot ? KingdomSkin.RELIC :
            slot.f_40218_ instanceof net.minecraft.world.entity.player.Inventory ? KingdomSkin.STEEL : KingdomSkin.RIM;
        int grade=KingdomSkin.rank(slot.m_7993_());
        if(grade>=0&&grade<7)rim=KingdomSkin.RANK[grade];
        g.m_280411_(rim,x-1,y-1,18,18,0,0,72,72,72,72);
    }
    @Redirect(method="m_88315_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;m_280359_(Lnet/minecraft/client/gui/GuiGraphics;III)V"),require=0)
    private void chroniclesHover(GuiGraphics g,int x,int y,int z){
        g.m_280509_(x,y,x+16,y+16,0x51E83328);
        if(KingdomSkin.available(KingdomSkin.ACTIVE))g.m_280411_(KingdomSkin.ACTIVE,x-1,y-1,18,18,0,0,66,66,66,66);
    }
}
@Mixin(value=net.minecraft.client.gui.screens.inventory.MerchantScreen.class,remap=false)
abstract class MerchantSkin {
    @ModifyConstant(method="m_280003_",constant=@Constant(intValue=4210752),require=0)
    private int chroniclesMerchant(int old){return 0xFFE5C8;}
}
@Mixin(value=net.minecraft.client.gui.components.SubtitleOverlay.class,remap=false)
abstract class CaptionSkin {
    @Inject(method="m_280227_",at=@At("HEAD"))
    private void chroniclesScale(GuiGraphics g,CallbackInfo ci){
        var pose=g.m_280168_();
        pose.m_85836_();
        float scale=KingdomSkin.captionScale/100f;
        if(scale!=1f){
            pose.m_85837_(g.m_280182_()*(1.0-scale),g.m_280206_()*(1.0-scale),0);
            pose.m_85841_(scale,scale,1f);
        }
    }
    @Inject(method="m_280227_",at=@At("RETURN"))
    private void chroniclesRestore(GuiGraphics g,CallbackInfo ci){
        g.m_280168_().m_85849_();
    }
    @Redirect(method="m_280227_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;m_280509_(IIIII)V"))
    private void chroniclesCaptions(GuiGraphics g,int x,int y,int r,int b,int color){
        int alpha=KingdomSkin.captionPercent*255/100;
        if(alpha==0)return;
        g.m_280509_(x,y,r,b,(color&0xffffff)|(alpha<<24));
        if(!KingdomSkin.captionFrame)return;
        g.m_280509_(x,y,r,y+1,(alpha<<24)|0x948170);
        g.m_280509_(x,b-1,r,b,(alpha<<24)|0x948170);
        g.m_280509_(r-1,y,r,b,(alpha<<24)|0x948170);
        g.m_280509_(x,y,x+1,b,(alpha<<24)|0xB45543);
    }
}
@Mixin(value=net.minecraft.client.gui.screens.LevelLoadingScreen.class,remap=false)
abstract class LoadingSkin {
    // Keep the narrator update. The bar below already labels this percentage.
    @Redirect(method="m_88315_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;m_280137_(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"),require=0)
    private void chroniclesProgressOnlyOnce(GuiGraphics g,Font font,String text,int x,int y,int color) {}

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.server.level.progress.StoringChunkProgressListener f_96138_;
    @Inject(method="m_88315_",at=@At("TAIL"))
    private void chroniclesJourney(GuiGraphics g,int mx,int my,float delta,CallbackInfo ci){
        int w=g.m_280182_(),h=g.m_280206_(),cx=w/2,y=h/2;
        int progress=Math.max(0,Math.min(100,f_96138_.m_9674_()));
        KingdomSkin.background(g,0x55040409);
        KingdomSkin.title(g,w,1);
        long t=System.nanoTime()/1000000L;
        if(KingdomSkin.ASH && KingdomSkin.MOTION)for(int i=0;i<12;i++){
            int a=(int)((i*137+t/97)%w),b=h-(int)((i*67+t/(22+i))%h);
            g.m_280509_(a,b,a+1,b+1,0x99F39165);
        }
        g.m_280509_(cx-108,y-2,cx+108,y+5,0xFF9A846F);
        g.m_280509_(cx-107,y-1,cx+107,y+4,0xFF130E16);
        g.m_280509_(cx-106,y,cx-106+progress*212/100,y+3,0xFFD54332);
        var f=Minecraft.m_91087_().f_91062_;
        g.m_280137_(f,"Загрузка мира  "+progress+"%",cx,y-18,0xFFD8B5);
        String tip=switch((int)((t/7000)%3)){
            case 0 -> "F4 открывает древо навыков.";
            case 1 -> "Клавиша Ж открывает личный журнал.";
            default -> "Печати Велены хранят память о пройденном пути.";
        };
        g.m_280137_(f,tip,cx,y+20,0xF0DAC3);
    }
}
@Mixin(value=net.minecraft.client.gui.Gui.class,remap=false)
abstract class BeltSkin {
    @Inject(method="m_280518_",at=@At("TAIL"),require=0)
    private void chroniclesBelt(float tick,GuiGraphics g,CallbackInfo ci){
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null)return;
        int x=g.m_280182_()/2-91,y=g.m_280206_()-22;
        if((p.m_6144_()||Boolean.getBoolean("chronicles.extendedHUD"))&&Minecraft.m_91087_().f_91080_==null){
            var f=Minecraft.m_91087_().f_91062_;
            String stats="Здоровье "+(int)Math.ceil(p.m_21223_())+"/"+(int)p.m_21233_()+"   Броня "+p.m_21230_()+"   Еда "+p.m_36324_().m_38702_();
            if(f.m_92895_(stats)>g.m_280182_()-12)
                stats="HP "+(int)Math.ceil(p.m_21223_())+"/"+(int)p.m_21233_()+"  Броня "+p.m_21230_()+"  Еда "+p.m_36324_().m_38702_();
            int half=f.m_92895_(stats)/2+5;
            g.m_280509_(x+91-half,5,x+91+half,19,0xc5110b11);
            g.m_280137_(f,stats,x+91,8,0xffeed6b4);
        }
        if(!KingdomSkin.available(KingdomSkin.BELT)||!KingdomSkin.available(KingdomSkin.ACTIVE))return;
        g.m_280411_(KingdomSkin.BELT,x,y,182,22,0,0,546,66,546,66);
        g.m_280411_(KingdomSkin.ACTIVE,x+p.m_150109_().f_35977_*20,y,22,22,0,0,66,66,66,66);
    }
}


@Mixin(value=net.minecraft.client.gui.components.AbstractSliderButton.class,remap=false)
abstract class SliderSkin {
    @Redirect(method="m_87963_",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;m_280027_(Lnet/minecraft/resources/ResourceLocation;IIIIIIIIII)V"))
    private void chroniclesSlider(GuiGraphics g,ResourceLocation tex,int x,int y,int w,int h,int a,int b,int c,int d,int u,int v) {
        var widget=(AbstractWidget)(Object)this;
        KingdomSkin.frame(g,x,y,w,h,!widget.f_93623_?0:w<=10?5:widget.m_93696_()?4:1);
        if(w<=10)g.m_280509_(x+w/2-1,y+4,x+w/2+1,y+h-4,0xffe9ce96);
    }
}
