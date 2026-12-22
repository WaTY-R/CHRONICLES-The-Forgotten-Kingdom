package chronicles.kingdom.mixin;

import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** JER 1.4.0.247 dereferences findFirst even for professions with no job site.
 * Empty is the normal input for VillagerEntry.hasPois() when there is no slot.
 * Leave real workstations, trades and the PoiType overload entirely to JER.
 */
@Pseudo
@Mixin(targets = "jeresources.util.VillagersHelper", remap = false)
abstract class JerWorkstations {
    @Inject(method = "getPoiBlocks(Ljava/util/function/Predicate;)Ljava/util/Set;",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void chronicles$optionalStation(Predicate<Holder<PoiType>> test,
            CallbackInfoReturnable<Set<BlockState>> result) {
        if (BuiltInRegistries.f_256941_.m_203611_().noneMatch(test)) {
            result.setReturnValue(Set.of());
        }
    }
}
