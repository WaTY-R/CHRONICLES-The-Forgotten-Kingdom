// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

final class DialogueScreen extends Screen {
    private static final int SILVER = 0xFFEDE3D7;
    private static final int GOLD = 0xFFF1C77D;
    private static final int PAPER = 0xFFFFF9F1;
    private final UUID session;
    private final String name,settlement;
    private static final net.minecraft.resources.ResourceLocation PORTRAIT=new net.minecraft.resources.ResourceLocation("chronicles_ui","textures/gui/obsidian.png");
    private final Component profession;
    private final String trait;
    private final String relationship;
    private final int entity;
    private final int limit;
    private final List<Line> history = new ArrayList<>();
    private MultiLineEditBox field;
    private Button send;
    private Button cancel;
    private int left, top, panelWidth, panelHeight, scroll;
    private String partial = "";
    private final List<Bubble> cachedBubbles=new ArrayList<>();
    private boolean dirty=true;
    private String cachedPartial="";
    private String status = "";
    private boolean waiting;

    private record Line(String value, boolean human) {}
    private record Bubble(boolean human, List<FormattedCharSequence> rows, int width, int height) {}

    private DialogueScreen(UUID session, JsonObject data) {
        super(Component.m_237113_("Разговор"));
        this.session = session;
        settlement=data.has("settlement")?data.get("settlement").getAsString():"";
        name = data.get("name").getAsString();
        String job = data.get("profession").getAsString();
        profession = switch (job) {
            case "chronicles:piglin" -> Component.m_237113_("Пиглин");
            case "chronicles:guard" -> Component.m_237113_("Стражник");
            case "chronicles:trader" -> Component.m_237113_("Странствующий торговец");
            case "goblintraders:goblin_trader" -> Component.m_237113_("Гоблин-торговец");
            case "goblintraders:vein_goblin_trader" -> Component.m_237113_("Гоблин-рудознатец");
            case "minecraft:none" -> Component.m_237113_("Житель");
            default -> Component.m_237115_("entity.minecraft.villager." + job.substring(job.indexOf(':') + 1));
        };
        trait = data.get("trait").getAsString();
        relationship = data.has("relationship") ? data.get("relationship").getAsString() : "";
        entity = data.get("entity").getAsInt();
        limit = data.get("limit").getAsInt();
        for (var old : data.getAsJsonArray("history")) {
            var entry = old.getAsJsonObject();
            history.add(new Line(entry.get("content").getAsString(), entry.get("role").getAsString().equals("user")));
        }
    }

    static void receive(DialogueWire.FromServer packet) {
        Minecraft mc = Minecraft.m_91087_();
        if (packet.stage() == DialogueWire.Stage.OPEN) {
            if (mc.f_91073_ != null && mc.f_91074_ != null) mc.m_91152_(new DialogueScreen(packet.session(), JsonParser.parseString(packet.data()).getAsJsonObject()));
        } else if (mc.f_91080_ instanceof DialogueScreen screen && screen.session.equals(packet.session())) {
            screen.update(packet);
        }
    }

    @Override
    protected void m_7856_() {
        dirty=true;
        String draft = field == null ? "" : field.m_239249_();
        panelWidth = Math.min(610, f_96543_ - 16);
        panelHeight = Math.min(394, f_96544_ - 16);
        left = (f_96543_ - panelWidth) / 2;
        top = (f_96544_ - panelHeight) / 2;
        field = new Composer(left + 12, top + panelHeight - 67, panelWidth - 63, 36);
        field.m_239313_(limit);
        field.m_240159_(draft);
        field.m_239273_(text -> updateButtons());
        m_142416_(field);
        send = m_142416_(new SendButton(left + panelWidth - 42, top + panelHeight - 67));
        cancel = m_142416_(button("Стоп", left + panelWidth - 81, 42,
            b -> DialogueWire.send(DialogueWire.Action.CANCEL, session, "")));
        m_142416_(button("×", left + panelWidth - 31, 19, b -> m_7379_()));
        m_264313_(field);
        updateButtons();
    }

    private Button button(String label, int x, int width, Button.OnPress action) {
        return Button.m_253074_(Component.m_237113_(label), action)
            .m_252987_(x, top + 11, width, 16).m_253136_();
    }

    private void submit() {
        String text = field.m_239249_().strip();
        if (waiting || text.isEmpty()) return;
        dirty=true;
        history.add(new Line(text, true));
        if (history.size() > 48) history.remove(0);
        waiting = true;
        status = "Ожидает ответа…";
        field.m_240159_("");
        scroll = 0;
        updateButtons();
        DialogueWire.send(DialogueWire.Action.SEND, session, text);
    }

    private void update(DialogueWire.FromServer packet) {
        switch (packet.stage()) {
            case QUEUED -> status = packet.data();
            case STREAMING -> {
                partial = packet.data();
                status = "Собеседник отвечает…";
            }
            case DONE -> {
                dirty=true;
                history.add(new Line(packet.data(), false));
                if (history.size() > 48) history.remove(0);
                partial = "";
                waiting = false;
                status = "";
            }
            case CANCELLED, FAILED -> {
                dirty=true;
                if (!partial.isEmpty()) history.add(new Line(partial, false));
                if(history.size()>48)history.remove(0);
                partial = "";
                waiting = false;
                status = packet.data();
            }
            default -> {}
        }
        updateButtons();
    }

    private void updateButtons() {
        if (send != null && field != null) send.f_93623_ = !waiting && !field.m_239249_().isBlank();
        if (cancel != null) {
            cancel.f_93623_ = waiting;
            cancel.f_93624_ = waiting;
        }
    }

    @Override
    public boolean m_7933_(int key, int scan, int mods) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)
            && field.m_93696_() && !m_96638_()) {
            submit();
            return true;
        }
        return super.m_7933_(key, scan, mods);
    }

    @Override
    public boolean m_6050_(double x, double y, double steps) {
        if (x >= left + 10 && x < left + panelWidth - 10
            && y >= top + 69 && y < top + panelHeight - 73) {
            scroll = Math.max(0, scroll + (int)Math.signum(steps) * 25);
            return true;
        }
        return super.m_6050_(x, y, steps);
    }

    @Override
    public boolean m_7043_() { return false; }

    @Override
    public void m_7861_() {
        if (Minecraft.m_91087_().m_91403_() != null) DialogueWire.send(DialogueWire.Action.CLOSE, session, "");
    }

    @Override
    public void m_88315_(GuiGraphics g, int x, int y, float delta) {
        g.m_280509_(0, 0, f_96543_, f_96544_, 0xA4080709);
        g.m_280411_(PORTRAIT,
            left-3,top-3,panelWidth+6,panelHeight+6,0,0,288,288,288,288);
        round(g,left+8,top+8,panelWidth-16,panelHeight-16,0x470c0a10);
        g.m_280411_(PORTRAIT,left+10,top+6,56,56,0,0,288,288,288,288);
        var level = Minecraft.m_91087_().f_91073_;
        if (level != null && level.m_6815_(entity) instanceof LivingEntity target) {
            g.m_280588_(left+13,top+9,left+63,top+59);
            int zoom=(int)Math.min(79,91/Math.max(0.5,target.m_20206_()));
            InventoryScreen.m_274545_(g,left+38,top+14+(int)(target.m_20206_()*zoom),zoom,0,0,target);
            g.m_280618_();
        }
        draw(g, name, left + 72, top + 13, GOLD, panelWidth - 158);
        String title = profession.getString();
        draw(g, (title.startsWith("entity.") ? "Житель" : title)+(settlement.isBlank()?"":"  ·  "+settlement), left + 72, top + 27, PAPER, panelWidth - 94);
        draw(g, relationship.isBlank() ? "Характер: " + trait : "Отношение: " + relationship + " · " + trait,
            left + 72, top + 40, SILVER, panelWidth - 94);
        g.m_280509_(left + 12, top + 63, left + panelWidth - 12, top + 64, 0xFF946456);
        renderHistory(g);
        draw(g, waiting?"Собеседник отвечает"+".".repeat(1+(int)(System.currentTimeMillis()/420%3)):status.isBlank() ? "Enter — отправить · Shift+Enter — перенос" : status,
            left + 22, top + panelHeight - 26, GOLD, panelWidth - 133);
        super.m_88315_(g, x, y, delta);
    }

    private void renderHistory(GuiGraphics g) {
        int x = left + 12, y = top + 70, end = top + panelHeight - 73;
        if(dirty){
            cachedBubbles.clear();
            for(Line line:history)cachedBubbles.add(wrap(line));
            cachedPartial="";
            dirty=false;
        }
        if(!partial.equals(cachedPartial)){
            if(!cachedPartial.isEmpty())cachedBubbles.remove(cachedBubbles.size()-1);
            if(!partial.isEmpty())cachedBubbles.add(wrap(new Line(partial,false)));
            cachedPartial=partial;
        }
        var bubbles=cachedBubbles;
        if (bubbles.isEmpty()) {
            draw(g, "Начни разговор с вопроса.", x + 3, y + 7, SILVER, panelWidth - 26);
            return;
        }
        int total=-6;
        for(Bubble bubble:bubbles)total+=bubble.height+6;
        int overflow = Math.max(0, total - (end - y));
        scroll = Math.min(scroll, overflow);
        int offset = y - overflow + scroll;
        g.m_280588_(x, y, left + panelWidth - 11, end);
        for (Bubble bubble : bubbles) {
            int bx = bubble.human ? left + panelWidth - 12 - bubble.width : x;
            if (offset + bubble.height > y && offset < end) {
                round(g, bx, offset, bubble.width, bubble.height, bubble.human ? 0xFF50372A : 0xFF2B252F);
                int marker=bubble.human?bx+bubble.width-2:bx;
                g.m_280509_(marker,offset+3,marker+2,offset+bubble.height-3,bubble.human?0xffc69c68:0xffa5433b);
                int rowY = offset + 6;
                if (!bubble.human) {
                    draw(g, name, bx + 6, rowY, GOLD, bubble.width - 12);
                    rowY += 11;
                }
                for (FormattedCharSequence row : bubble.rows) {
                    g.m_280648_(f_96547_, row, bx + 6, rowY, PAPER);
                    rowY += 10;
                }
            }
            offset += bubble.height + 6;
        }
        g.m_280618_();
        if (overflow > 0) {
            int height = end - y, thumb = Math.max(8, height * height / total);
            int sy = y + (height - thumb) * (overflow - scroll) / overflow;
            g.m_280509_(left + panelWidth - 8, sy, left + panelWidth - 6, sy + thumb, 0xFFAE9062);
        }
    }

    private Bubble wrap(Line line) {
        int max = (panelWidth - 25) * (line.human ? 76 : 96) / 100;
        var rows = f_96547_.m_92923_(Component.m_237113_(line.value), max - 12);
        int textWidth = rows.stream().mapToInt(f_96547_::m_92724_).max().orElse(0);
        if (!line.human) textWidth = Math.max(textWidth, f_96547_.m_92895_(name));
        int width = Math.max(25, Math.min(max, textWidth + 13));
        return new Bubble(line.human, rows, width, 12 + rows.size() * 10 + (line.human ? 0 : 11));
    }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.m_280509_(x + 3, y, x + w - 3, y + h, color);
        g.m_280509_(x + 1, y + 1, x + 3, y + h - 1, color);
        g.m_280509_(x + w - 3, y + 1, x + w - 1, y + h - 1, color);
        g.m_280509_(x, y + 3, x + 1, y + h - 3, color);
        g.m_280509_(x + w - 1, y + 3, x + w, y + h - 3, color);
    }

    private final class Composer extends MultiLineEditBox {
        Composer(int x, int y, int width, int height) {
            super(DialogueScreen.this.f_96547_, x, y, width, height,
                Component.m_237113_("Напишите своё сообщение…"), Component.m_237113_("Текст реплики"));
        }

        @Override
        protected void m_240048_(GuiGraphics g) {
            int x = m_252754_(), y = m_252907_(), width = m_5711_(), height = m_93694_();
            round(g, x, y, width, height, m_93696_() ? 0xFFC59C6F : 0xFF655438);
            round(g, x + 1, y + 1, width - 2, height - 2, 0xFF1B181D);
        }
    }

    private final class SendButton extends Button {
        SendButton(int x, int y) {
            super(x, y, 30, 36, Component.m_237113_("Отправить"), b -> submit(), Button.f_252438_);
            m_257544_(net.minecraft.client.gui.components.Tooltip.m_257550_(Component.m_237113_("Отправить")));
        }

        @Override
        public void m_87963_(GuiGraphics g, int x, int y, float delta) {
            int left = m_252754_(), top = m_252907_();
            round(g, left, top, 30, 36, f_93623_ ? m_198029_() ? 0xFFAA372D : 0xFF78352D : 0xFF47392C);
            int color = f_93623_ ? GOLD : SILVER;
            int mid = top + 17;
            for (int i = 0; i < 5; i++)
                g.m_280509_(left + 15 + i, mid - 4 + i, left + 16 + i, mid + 5 - i, color);
            g.m_280509_(left + 9, mid, left + 16, mid + 1, color);
        }
    }

    private void draw(GuiGraphics g, String text, int x, int y, int color, int availableWidth) {
        g.m_280488_(f_96547_, f_96547_.m_92834_(text, Math.max(0, availableWidth)), x, y, color);
    }
}
