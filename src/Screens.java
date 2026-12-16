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
        g.m_280411_(skin, x, y, endX-x, endY-y, 0, 0, 200, 20, 256, 256);
    }

    @ModifyArg(method = "m_87963_", index = 4,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;m_280430_(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"))
    private int chroniclesHintColor(int color) {
        return 0xC2B3AC;
    }
}

@Mixin(value = InventoryScreen.class, remap = false)
abstract class InventorySkin {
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
        int state = !tab.f_93623_ ? 0 : tab.m_93696_() ? 4 : tab.m_274319_() ? 5 : tab.m_198029_() ? 2 : 1;
        if (tab.f_93623_ && tab.m_198029_() && GLFW.glfwGetMouseButton(
            Minecraft.m_91087_().m_91268_().m_85439_(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS) state = 3;
        KingdomSkin.frame(g,x+1,y+1,w-2,h-2,state);
        if (tab.m_274319_()) g.m_280509_(x+8,y+h-3,x+w-8,y+h-2,0xFFD96249);
    }
}
