package chronicles.expansion;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;

final class Compatibility {
    private Compatibility() {}
    static void packs(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        Path dir = Path.of("config", "chronicles-compat-099");
        if (!Files.isRegularFile(dir.resolve("pack.mcmeta"))) return;
        event.addRepositorySource(consumer -> {
            var pack = Pack.m_245429_("chronicles_compat_099", Component.m_237113_("Chronicles · совместимость"),
                true, id -> new PathPackResources(id, dir, true),
                PackType.SERVER_DATA, Pack.Position.TOP, PackSource.f_10528_);
            if (pack != null) consumer.accept(pack);
            else throw new IllegalStateException("Invalid Chronicles compatibility data");
        });
    }
}
