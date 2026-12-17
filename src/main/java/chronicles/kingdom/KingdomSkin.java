package chronicles.kingdom;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class KingdomSkin {
    private static final ResourceLocation PANORAMA = texture("panorama");
    private static final ResourceLocation EMBER = texture("panorama_ember");
    public static final ResourceLocation RELIC=texture("relic"),STEEL=texture("steel"),RIM=texture("bezel"),STONE=texture("obsidian"),BELT=texture("belt"),ACTIVE=texture("active");
    private static final ResourceLocation LOGO = texture("logo");
    public static final ResourceLocation[] BUTTON = {
        texture("button_disabled"), texture("button_normal"), texture("button_hover"),
        texture("button_pressed"), texture("button_focus"), texture("button_selected")
    };
    public static final ResourceLocation[] RANK=java.util.stream.IntStream.range(0,7).mapToObj(i->texture("rank_"+i)).toArray(ResourceLocation[]::new);
    // The expansion owns both the seal and affix rules. No hard dependency for the client skin.
    private static java.lang.reflect.Method ranks;
    private static boolean lookup;
    public static int rank(net.minecraft.world.item.ItemStack s){
        if(!s.m_41782_())return -1;
        try{
            if(!lookup){
                lookup=true;
                ranks=Class.forName("chronicles.expansion.Relics").getMethod("rank",net.minecraft.world.item.ItemStack.class);
            }
            if(ranks!=null)return (int)ranks.invoke(null,s);
        }catch(ReflectiveOperationException ex){ranks=null;}
        return -1;
    }
    public static final ResourceLocation FIELD = texture("field");
    public static final ResourceLocation FIELD_FOCUS = texture("field_focus");
    private static final ResourceLocation ATLAS = texture("frame_hd");

    public static boolean available(ResourceLocation texture) {
        return net.minecraft.client.Minecraft.m_91087_().m_91098_().m_213713_(texture).isPresent();
    }

    // Preserve the two tips and one central ornament. Only the stone spans scale.
    public static void frame(GuiGraphics g, int x, int y, int w, int h, int state) {
        if (w <= 0 || h <= 0) return;
        boolean hd = available(ATLAS);
        if (!hd && !available(BUTTON[state])) {
            int edge = switch(state) {
                case 0 -> 0xff504953;
                case 2,3 -> 0xffbb3935;
                case 4 -> 0xffbeecff;
                case 5 -> 0xffe1b374;
                default -> 0xff9caebe;
            };
            g.m_280509_(x,y,x+w,y+h,edge);
            if(w>2 && h>2)g.m_280509_(x+1,y+1,x+w-1,y+h-1,state==3?0xff521b20:0xff201b20);
            return;
        }
        if (state==0) g.m_280246_(.52f,.53f,.56f,.9f);
        if (state==4) g.m_280246_(.8f,.94f,1,1);
        if (state==5) g.m_280246_(1,.82f,.55f,1);
        int v = state == 2 || state == 5 ? 315 : state == 3 ? 610 : 25;
        int edge = Math.min(w / 4, Math.max(3, h * 4 / 5));
        int mid = Math.min(w / 6, Math.max(1, h * 2 / 5));
        int[] dx = {0, edge, w/2-mid, w/2+mid, w-edge, w};
        int[] uv = hd ? new int[]{52, 251, 787, 987, 1523, 1723} : new int[]{0,23,88,112,177,200};
        for (int i = 0; i < 5; i++) {
            if (dx[i+1] <= dx[i]) continue;
            g.m_280411_(hd ? ATLAS : BUTTON[state], x+dx[i], y, dx[i+1]-dx[i], h,
                uv[i], hd ? v : 0, uv[i+1]-uv[i], hd ? 249 : 20, hd ? 1774 : 256, hd ? 887 : 256);
        }
        g.m_280246_(1,1,1,1);
        if (state==4||state==5) {
            int ink=state==4?0xffbeecff:0xffffc67b;
            for(int a:new int[]{x+3,x+w-4}){
                int b=a==x+3?1:-1;
                for(int j=0;j<3;j++) g.m_280509_(a+b*j,y+h/2-3+j,a+b*j+1,y+h/2+3-j,ink);
            }
            if(state==5)g.m_280509_(x+w/3,y+h-3,x+w-w/3,y+h-2,ink);
        }
        if(state==3)g.m_280509_(x+edge,y+3,x+w-edge,y+h-3,0x44c12f1a);
    }
    static final ResourceLocation MIST=texture("mist"), CREST=texture("crest");
    public static boolean FOG=!Boolean.getBoolean("chronicles.noFog"),
        ASH=!Boolean.getBoolean("chronicles.noParticles"), MOTION=!Boolean.getBoolean("chronicles.noMotion");
    public static int captionPercent=60,captionScale=100;
    public static boolean captionFrame=true,guide=true,journalCursor=false;
    private static final java.nio.file.Path FX = java.nio.file.Path.of("config","chronicles-effects.properties");
    static {
        if(java.nio.file.Files.isRegularFile(FX)){
            var cfg=new java.util.Properties();
            try(var in=java.nio.file.Files.newInputStream(FX)){
                cfg.load(in);
                FOG &= !"false".equals(cfg.getProperty("fog"));
                ASH &= !"false".equals(cfg.getProperty("particles"));
                MOTION &= !"false".equals(cfg.getProperty("motion"));
                journalCursor=Boolean.parseBoolean(cfg.getProperty("journalCursor","false"));
                captionFrame=!"false".equals(cfg.getProperty("captionFrame"));
                guide=!"false".equals(cfg.getProperty("guide"));
                int size=Integer.parseInt(cfg.getProperty("captionScale","100"));
                if(size==85||size==115)captionScale=size;
                int opacity=Integer.parseInt(cfg.getProperty("captionPercent","60"));
                if(opacity>=0&&opacity<=100&&opacity%20==0)captionPercent=opacity;
            }catch(java.io.IOException|IllegalArgumentException ex){
                System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"Cannot read effects preferences");
            }
        }
    }
    public static boolean toggle(int option){
        boolean pointer=option==7?!journalCursor:journalCursor;
        boolean frame=option==4?!captionFrame:captionFrame;
        int size=option==5?(captionScale==115?85:captionScale+15):captionScale;
        boolean hints=option==6?!guide:guide;
        int opacity=option==3?(captionPercent+20)%120:captionPercent;
        boolean fog=option==0?!FOG:FOG, ash=option==1?!ASH:ASH, motion=option==2?!MOTION:MOTION;
        try{
            java.nio.file.Files.createDirectories(FX.getParent());
            var tmp=java.nio.file.Files.createTempFile(FX.getParent(),"effects",".tmp");
            try{
                java.nio.file.Files.writeString(tmp,"fog="+fog+"\nparticles="+ash+"\nmotion="+motion+"\ncaptionPercent="+opacity+
                    "\ncaptionFrame="+frame+"\ncaptionScale="+size+"\nguide="+hints+"\njournalCursor="+pointer+"\n");
                java.nio.file.Files.move(tmp,FX,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }finally{java.nio.file.Files.deleteIfExists(tmp);}
            FOG=fog;ASH=ash;MOTION=motion;captionPercent=opacity;
            captionFrame=frame;captionScale=size;guide=hints;journalCursor=pointer;
            return true;
        }catch(java.io.IOException e){return false;}
    }
    static void weather(GuiGraphics g,int w,int h) {
        double t=MOTION?System.nanoTime()*1e-9:0;
        if(FOG) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            for(int i=0;i<2;i++) {
                int dx=(int)(Math.sin(t*(i==0?.075:.046)+i*3)*w*.20);
                g.m_280411_(MIST,dx-w/4,(int)(h*(.43+i*.18)),w+w/2,h*2/5,0,0,768,192,768,192);
            }
        }
        if(ASH&&MOTION)for(int i=0;i<24;i++) {
            int a=(int)((i*139+t*(2+i%5))%w),b=h-(int)((i*71+t*(4+i%9))%h);
            int alpha=(int)(75+60*Math.sin(t*1.7+i));
            g.m_280509_(a,b,a+1,b+1,(alpha<<24)|0xff9459);
        }
    }

    static ResourceLocation texture(String name) {
        return new ResourceLocation("chronicles_ui", "textures/gui/" + name + ".png");
    }

    public static void background(GuiGraphics graphics, int darkness) {
        int w = graphics.m_280182_(), h = graphics.m_280206_();
        int iw = 1672, ih = 941;
        if (w <= 0 || h <= 0) return;
        ResourceLocation backdrop=darkness==0x55040409 ? PANORAMA : EMBER;
        if(!available(backdrop)){
            backdrop=STONE;
            iw=1536;ih=1024;
        }
        double scale = Math.max((double)w / iw, (double)h / ih);
        int drawW = (int)Math.ceil(iw * scale), drawH = (int)Math.ceil(ih * scale);
        graphics.m_280411_(backdrop, (w - drawW) / 2, (h - drawH) / 2,
            drawW, drawH, 0, 0, iw, ih, iw, ih);
        if(darkness==0x26000000||darkness==0x55040409) weather(graphics,w,h);
        if (darkness != 0) graphics.m_280509_(0, 0, w, h, darkness);
    }

    public static void title(GuiGraphics graphics, int width, float alpha) {
        int w = Math.min(Math.min(340, width - 12),graphics.m_280206_()-18);
        if (w <= 0) return;
        int h = Math.max(1, w * 116 / 768);
        graphics.m_280246_(1, 1, 1, alpha);
        int top=Math.min(38,graphics.m_280206_()/10);
        graphics.m_280411_(CREST,width/2-top/2,2,top,top,0,0,128,128,128,128);
        if(!available(LOGO)){
            graphics.m_280137_(net.minecraft.client.Minecraft.m_91087_().f_91062_,"CHRONICLES",width/2,top+5,0xffe1b374);
            return;
        }
        graphics.m_280411_(LOGO, (width - w) / 2, top+2, w, h, 0, 0, 768, 116, 768, 116);
        graphics.m_280246_(1, 1, 1, 1);
    }
}
