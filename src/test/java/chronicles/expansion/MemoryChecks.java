package chronicles.expansion;
import net.minecraft.nbt.CompoundTag;
public final class MemoryChecks {
 public static void main(String[] args) {
    var first = new CompoundTag(); var second = new CompoundTag();
    var m = new DialogueMemory();
    for(int i=0;i<32;i++)m.record("Запомни заметку "+i,24000L*i);
    assert m.notes.size()==6;
    m.record("Запомни мою цель — увидеть море",900000);
    var history=new com.google.gson.JsonArray();
    for(int i=0;i<6;i++){
        for(String text:new String[]{"goal "+i,"answer "+i}){
            var turn=new com.google.gson.JsonObject();turn.addProperty("content",text);history.add(turn);
        }
        m.compress(history);
    }
    assert history.isEmpty() && m.excerpts.size()==4;
    m.write(first,"one");
    var saved=DialogueMemory.read(first,"one");
    assert saved.excerpts.equals(m.excerpts) && !saved.excerpts.toString().contains("answer 0");
    assert DialogueMemory.read(first,"two").excerpts.isEmpty();
    assert DialogueMemory.read(second,"one").excerpts.isEmpty();
    assert DialogueMemory.read(first,"one").goalReply(false).contains("море");
    assert !DialogueMemory.read(second,"one").context().contains("море");
    assert !DialogueMemory.read(first,"two").context().contains("море");
    first.m_128359_("journal_one","{bad");
    assert DialogueMemory.read(first,"one").notes.size()==0;
    assert m.record("forget all",900001) && m.notes.size()==0 && m.excerpts.isEmpty();
    System.out.println("PASS bounded memory, isolated records, corruption, forget");
 }
}
