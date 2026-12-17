// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

import chronicles.civilizations.Province;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

// Optional Antique Atlas 9.2.1item API. No distribution of its jar.
final class AtlasBridge {
    private static boolean unavailable;
    static void mark(ServerPlayer player, CompoundTag marks, Province area) {
        if (unavailable) return;
        try {
            Class<?> atlas=Class.forName("hunternif.mc.api.AtlasAPI");
            Object api=atlas.getMethod("getMarkerAPI").invoke(null);
            var put=Class.forName("hunternif.mc.api.MarkerAPI").getMethod("putMarker",
                    Level.class,boolean.class,int.class,ResourceLocation.class,Component.class,int.class,int.class);
            Object ids=atlas.getMethod("getPlayerAtlases",Player.class).invoke(null,player);
            if (!(ids instanceof Iterable<?> list)) return;
            for (Object value:list) {
                if (!(value instanceof Integer id) || id<0) continue;
                String key=id+"_"+area.key();
                if (marks.m_128471_(key)) continue;
                Object result=put.invoke(api,player.m_284548_(),false,id,new ResourceLocation("antiqueatlas","scroll"),
                        Component.m_237113_(area.name()),area.west()+256,area.north()+256);
                if (result!=null) marks.m_128379_(key,true);
            }
        } catch (ReflectiveOperationException | LinkageError fault) {
            unavailable=true;
            System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"Atlas marker API unavailable",fault);
        }
    }
}
