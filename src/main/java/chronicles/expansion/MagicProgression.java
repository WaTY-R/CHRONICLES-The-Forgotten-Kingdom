package chronicles.expansion;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.extensions.IForgeEntity;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.api.SkillsAPI;

final class MagicProgression {
    private static final ResourceLocation CATEGORY = new ResourceLocation("veil_chronicles", "magic");
    private static final int DAILY_XP = 64;

    private enum Tier {
        NOVICE("", "Свободное применение"),
        APPRENTICE("apprentice", "Тайные письмена"),
        JOURNEYMAN("journeyman", "Сила заклинателя"),
        MASTER("master", "Хранитель рун");

        final String id;
        final String label;

        Tier(String id, String label) { this.id = id; this.label = label; }
    }

    private static Tier requirement(int level) {
        if (level >= 7) return Tier.MASTER;
        if (level >= 4) return Tier.JOURNEYMAN;
        if (level >= 2) return Tier.APPRENTICE;
        return Tier.NOVICE;
    }

    private static boolean skill(ServerPlayer player, Tier tier) {
        return tier == Tier.NOVICE || SkillsAPI.getCategory(CATEGORY).flatMap(category -> category.getSkill(tier.id))
            .map(node -> node.getState(player) == Skill.State.UNLOCKED).orElse(false);
    }

    private static boolean fromItem(CastSource source) {
        return source == CastSource.SPELLBOOK || source == CastSource.SCROLL || source == CastSource.SWORD;
    }

    void beforeCast(SpellPreCastEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !fromItem(event.getCastSource())) return;
        Tier tier = requirement(event.getSpellLevel());
        if (skill(player, tier)) return;
        event.setCanceled(true);
        player.m_5661_(Component.m_237113_("Требуется навык «" + tier.label + "» в ветке магии (F4)."), true);
    }

    void cast(SpellOnCastEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
            || !Fieldwork.survival(player) || (event.getCastSource() != CastSource.SPELLBOOK && event.getCastSource() != CastSource.SCROLL)
            || !skill(player, requirement(event.getOriginalSpellLevel()))) return;
        SkillsAPI.getCategory(CATEGORY).flatMap(Category::getExperience).ifPresent(xp -> {
            CompoundTag data = profile(player);
            long tick = player.m_9236_().m_46467_();
            if (tick < data.m_128454_("ChroniclesNextMagicXp")) return;
            long day = tick / 24000;
            int spent = data.m_128454_("ChroniclesMagicDay") == day ? data.m_128451_("ChroniclesMagicUsed") : 0;
            boolean specialty = event.getSchoolType().getId().toString().equals(data.m_128461_("ChroniclesMagicSchool"));
            int granted = Math.min(DAILY_XP - spent, (specialty ? 8 : 5) + ("magic".equals(TravelBook.data(player).m_128461_("path"))?1:0));
            if (granted <= 0) return;
            xp.addTotal(player, granted);
            data.m_128356_("ChroniclesMagicDay", day);
            data.m_128356_("ChroniclesNextMagicXp", tick + 200);
            data.m_128405_("ChroniclesMagicUsed", spent + granted);
            setProfile(player, data);
        });
    }

    void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!ISpellContainer.isSpellContainer(stack)) return;
        var spells = ISpellContainer.get(stack);
        if (spells == null) return;
        for (var slot : spells.getActiveSpells()) {
            Tier tier = requirement(slot.getLevel());
            if (tier != Tier.NOVICE)
                event.getToolTip().add(slot.spellData().getDisplayName().m_6881_()
                    .m_130946_(" — «" + tier.label + "» (F4)"));
        }
    }

    CompletableFuture<Suggestions> suggest(SuggestionsBuilder writer) {
        for (var id : SchoolRegistry.REGISTRY.get().getKeys())
            if (id.toString().startsWith(writer.getRemaining())) writer.suggest(id.toString());
        return writer.buildFuture();
    }

    int specialize(ServerPlayer player, String school) {
        if (!skill(player, Tier.APPRENTICE)) {
            player.m_213846_(Component.m_237113_("Сначала изучи «Тайные письмена» в ветке магии (F4)."));
            return 0;
        }
        ResourceLocation id = ResourceLocation.m_135820_(school);
        var found = id == null ? null : SchoolRegistry.REGISTRY.get().getValue(id);
        if (found == null) {
            player.m_213846_(Component.m_237113_("Неизвестная школа. Используй Tab, чтобы увидеть список."));
            return 0;
        }
        CompoundTag profile = profile(player);
        profile.m_128359_("ChroniclesMagicSchool", id.toString());
        setProfile(player, profile);
        player.m_213846_(Component.m_237113_("Школа магии: " + found.getDisplayName().getString()));
        return 1;
    }

    private static CompoundTag profile(ServerPlayer player) {
        return ((IForgeEntity)(Object)player).getPersistentData().m_128469_("PlayerPersisted");
    }

    private static void setProfile(ServerPlayer player, CompoundTag profile) {
        ((IForgeEntity)(Object)player).getPersistentData().m_128365_("PlayerPersisted", profile);
    }
}
