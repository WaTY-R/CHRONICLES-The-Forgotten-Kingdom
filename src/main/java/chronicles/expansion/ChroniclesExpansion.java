// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import vazkii.patchouli.api.PatchouliAPI;

@Mod("chronicles_expansion")
public final class ChroniclesExpansion {
    private static final ResourceLocation BOOK = new ResourceLocation("chronicles_expansion", "guide");
    private static final String BOOK_ISSUED = "ChroniclesGuideIssued";
    private final NpcDialogue dialogue = new NpcDialogue();
    private final MagicProgression magic = new MagicProgression();

    public ChroniclesExpansion() {
        net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus().addListener(Compatibility::packs);
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener(this::onLogin);
        bus.addListener(this::onLogout);
        bus.addListener(this::register);
        bus.addListener(dialogue::interact);
        bus.addListener(dialogue::started);
        bus.addListener(dialogue::clonePlayer);
        bus.addListener(dialogue::stopping);
        bus.addListener(dialogue::stopped);
        bus.addListener(dialogue::tick);
        bus.addListener(magic::beforeCast);
        bus.addListener(magic::cast);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, Fieldwork::harvest);
        bus.addListener(Fieldwork::furnace);
        bus.addListener(magic::tooltip);
        DialogueWire.register(dialogue);
        var strain=new Hardship();
        bus.addListener(strain::start);
        bus.addListener(strain::tick);
        bus.addListener(KingdomStory::tick);
        bus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,KingdomStory::death);
        bus.addListener(Relics::tooltip);
        Relics.register(bus);
        TravelBook.register();
        bus.addListener(TravelBook::pulse);
    }

    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag persistent = ((IForgeEntity)(Object)player).getPersistentData();
        CompoundTag profile = persistent.m_128469_("PlayerPersisted");
        if (profile.m_128471_(BOOK_ISSUED)) return;
        ItemStack book = PatchouliAPI.get().getBookStack(BOOK);
        if (book.m_41619_()) return;
        if (!player.m_150109_().m_36054_(book)) return;
        profile.m_128379_(BOOK_ISSUED, true);
        player.m_213846_(Component.m_237113_("Личный журнал и выбор пути — клавиша ; (Ж). Древо навыков — F4."));
        persistent.m_128365_("PlayerPersisted", profile);
    }

    private void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) dialogue.close(player);
    }

    private void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.m_82127_("chronicles")
            .then(Commands.m_82127_("journal").executes(c->TravelBook.show(c.getSource().m_81375_(),-1)))
            .then(Commands.m_82127_("guide").executes(context -> {
                PatchouliAPI.get().openBookGUI(context.getSource().m_81375_(), BOOK);
                return 1;
            }))
            .then(Commands.m_82127_("magic").then(Commands.m_82127_("specialize")
                .then(Commands.m_82129_("school", StringArgumentType.word())
                    .suggests((context, suggestions) -> magic.suggest(suggestions))
                    .executes(context -> magic.specialize(context.getSource().m_81375_(),
                        StringArgumentType.getString(context, "school"))))))
            .then(Commands.m_82127_("npc")
                .then(Commands.m_82127_("open").executes(context -> dialogue.diagnosticOpen(context.getSource().m_81375_())))
                .then(Commands.m_82127_("say").then(Commands.m_82129_("text", StringArgumentType.greedyString())
                    .executes(context -> dialogue.say(context.getSource().m_81375_(),
                        StringArgumentType.getString(context, "text")))))
                .then(Commands.m_82127_("cancel").executes(context -> {
                    ServerPlayer player = context.getSource().m_81375_();
                    if (!dialogue.cancel(player, true)) player.m_213846_(Component.m_237113_("Ты сейчас не ждёшь ответа."));
                    return 1;
                }))));
    }

}
