// SPDX-License-Identifier: MPL-2.0
package chronicles.expansion;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;

/** Optional 24px pointer. Only change the game window on our journal screens. */
final class JournalCursor {
    private static long cursor;
    private static boolean unavailable;
    private static long create(){
        try(var stack=MemoryStack.stackPush()){
            var pixels=stack.calloc(24*24*4);
            for(int y=0;y<22;y++)for(int x=0;x<19;x++){
                boolean blade=y<=17&&x<=y&&x*3>=Math.max(0,y-6)&&y+x<=28;
                boolean stem=y>=11&&Math.abs(x*2-y)<=3;
                if(!blade&&!stem)continue;
                int color=(x==y||x*3<=y-4||x==0||x+y==28)?0x191620:
                    (Math.abs(x*2-y)<=1?0xb02c40:x*2<y?0x988574:0xe8e2d4);
                pixels.position((y*24+x)*4);
                pixels.put((byte)(color>>16)).put((byte)(color>>8)).put((byte)color).put((byte)255);
            }
            pixels.rewind();
            var image=GLFWImage.malloc(stack).width(24).height(24).pixels(pixels);
            return GLFW.glfwCreateCursor(image,0,0);
        }
    }
    static void update(Minecraft mc,boolean enabled){
        var screen=mc.f_91080_;
        boolean show=enabled&&(screen instanceof TravelScreen||screen instanceof LevelScreen||
            screen instanceof EffectsScreen||screen!=null&&screen.getClass().getName().equals("chronicles.civilizations.LedgerScreen"));
        if(unavailable||show==(cursor!=0))return;
        long window=mc.m_91268_().m_85439_();
        if(window==0)return;
        if(show){
            cursor=create();
            if(cursor==0){unavailable=true;return;}
            GLFW.glfwSetCursor(window,cursor);
        }else{
            GLFW.glfwSetCursor(window,0);
            GLFW.glfwDestroyCursor(cursor);
            cursor=0;
        }
    }
}
