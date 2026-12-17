package chronicles.expansion;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import net.minecraft.nbt.TagParser;

public final class QuestDataChecks {
    public static void main(String[] args) throws Exception {
        int files = 0;
        var ids = new HashSet<String>();
        try (var paths = Files.walk(Path.of("config/ftbquests"))) {
            for (var p : paths.filter(x -> x.toString().endsWith(".snbt")).toList()) {
                var nbt = TagParser.m_129359_(Files.readString(p));
                var quests = nbt.m_128437_("quests", 10);
                for (int i=0; i<quests.size(); i++) {
                    String id = quests.m_128728_(i).m_128461_("id");
                    if (id.isBlank() || !ids.add(id)) throw new AssertionError("Quest id in " + p);
                }
                files++;
            }
        }
        if (files==0 || ids.size()<16) throw new AssertionError("Missing campaign");
        System.out.println("SNBT OK: "+files+" files, "+ids.size()+" quest ids");
    }
}
