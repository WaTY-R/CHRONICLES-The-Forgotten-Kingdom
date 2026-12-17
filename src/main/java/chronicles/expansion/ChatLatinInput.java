// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Opt-in physical US layout for the vanilla chat and command entry. */
@Mod.EventBusSubscriber(modid = "chronicles_expansion", value = Dist.CLIENT)
public final class ChatLatinInput {
    private static boolean active;
    private static boolean suppressNativeCharacter;

    @SubscribeEvent
    public static void key(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof ChatScreen chat)) return;
        suppressNativeCharacter = false;
        int key = event.getKeyCode();
        int modifiers = event.getModifiers();
        if (key == GLFW.GLFW_KEY_F8 && modifiers == 0) {
            active = !active;
            event.setCanceled(true);
            return;
        }
        if (!active || (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0) return;
        char character = physicalKey(event.getScanCode(), (modifiers & GLFW.GLFW_MOD_SHIFT) != 0);
        if (character == 0) return;
        suppressNativeCharacter = chat.m_5534_(character, modifiers);
        if (suppressNativeCharacter) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void character(ScreenEvent.CharacterTyped.Pre event) {
        if (event.getScreen() instanceof ChatScreen && active && suppressNativeCharacter) {
            suppressNativeCharacter = false;
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof ChatScreen)) return;
        var g = event.getGuiGraphics();
        String label = active ? "EN · F8" : "F8 · английский ввод";
        var font = Minecraft.m_91087_().f_91062_;
        int x = g.m_280182_() - font.m_92895_(label) - 6;
        int y = g.m_280206_() - 29;
        g.m_280509_(x - 3, y, g.m_280182_() - 3, y + 12, 0xCF19151B);
        g.m_280488_(font, label, x, y + 2, active ? 0xFFF1C77D : 0xFFCBBFB4);
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof ChatScreen) {
            active = false;
            suppressNativeCharacter = false;
        }
    }

    static char physicalKey(int scan, boolean shift) {
        String row;
        int offset;
        if (scan >= 2 && scan <= 13) { row = shift ? "!@#$%^&*()_+" : "1234567890-="; offset = 2; }
        else if (scan >= 16 && scan <= 27) { row = shift ? "QWERTYUIOP{}" : "qwertyuiop[]"; offset = 16; }
        else if (scan >= 30 && scan <= 41) { row = shift ? "ASDFGHJKL:\"~" : "asdfghjkl;'`"; offset = 30; }
        else if (scan >= 43 && scan <= 53) { row = shift ? "|ZXCVBNM<>?" : "\\zxcvbnm,./"; offset = 43; }
        else return scan == 57 ? ' ' : 0;
        return row.charAt(scan - offset);
    }
}
