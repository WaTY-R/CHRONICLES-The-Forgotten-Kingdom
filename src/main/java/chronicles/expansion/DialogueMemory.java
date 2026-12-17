// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;
import com.google.gson.*;
import net.minecraft.nbt.CompoundTag;
import java.util.Locale;

// Stored under Forge PlayerPersisted, one bounded record per pair of UUIDs.
final class DialogueMemory {
    final JsonArray notes=new JsonArray(), excerpts=new JsonArray();
    int visits;
    long last;
    private static String clip(String s,int max){
        if(s.length()<=max)return s;
        return s.substring(0,Character.isHighSurrogate(s.charAt(max-1))?max-1:max);
    }
    private static void add(JsonArray a,String kind,String value,long day,int cap){
        value=clip(value.strip(),220);
        if(value.isEmpty())return;
        JsonObject item=new JsonObject();
        item.addProperty("kind",kind);item.addProperty("text",value);item.addProperty("day",day);
        a.add(item);
        while(a.size()>cap)a.remove(0);
    }
    private static void load(JsonObject root,String field,JsonArray out,int cap){
        for(var row:root.getAsJsonArray(field)){
            var r=row.getAsJsonObject();
            add(out,clip(r.get("kind").getAsString(),20),r.get("text").getAsString(),r.get("day").getAsLong(),cap);
        }
    }
    static DialogueMemory read(CompoundTag data,String id){
        DialogueMemory m=new DialogueMemory();
        String raw=data.m_128461_("journal_"+id);
        if(!raw.isEmpty() && raw.length()<14000){
            try{
                JsonObject root=JsonParser.parseString(raw).getAsJsonObject();
                m.visits=root.get("turns").getAsInt();m.last=root.get("lastTick").getAsLong();
                load(root,"notes",m.notes,6);load(root,"excerpts",m.excerpts,4);
                return m;
            }catch(RuntimeException damaged){m=new DialogueMemory();}
        }
        add(m.notes,"legacy",data.m_128461_("memo_"+id),-1,6);
        return m;
    }
    void compress(JsonArray history){
        String q=history.remove(0).getAsJsonObject().get("content").getAsString();
        String a=history.remove(0).getAsJsonObject().get("content").getAsString();
        String topic="разговор";
        String focus=q;
        for(String part:q.split("[.!?]")){
            String sentence=part.toLowerCase(Locale.ROOT);
            if(sentence.matches(".*(ищу|найти|цель|хочу|goal|looking for).*")){topic="цель";focus=part;break;}
            if(sentence.matches(".*(маршрут|путь|дорог|перевал|road).*")){topic="путь";focus=part;}
            else if(sentence.matches(".*(ремесл|ковать|кузнец|craft).*")){topic="ремесло";focus=part;}
        }
        String detail=clip(focus.strip(),90)+" → "+clip(a.split("[.!?]",2)[0],85);
        add(excerpts,topic,detail,last/24000,4);
    }
    boolean record(String input,long tick){
        visits++;last=tick;
        String lower=input.strip().toLowerCase(Locale.ROOT);
        if(lower.matches("забудь (заметку|всё|все)|forget (note|all)")){
            while(notes.size()>0)notes.remove(0);
            while(excerpts.size()>0)excerpts.remove(0);
            return true;
        }
        if(lower.matches("(?s)^(запомни|remember)[ ,:].*")){
            String value=input.replaceFirst("(?iu)^(запомни|remember)[ ,:]+","").split("[.!?\\n]",2)[0];
            String kind=lower.matches("(?s).*(герб|эмблем|crest|emblem).*")?"heraldry":
                lower.matches("(?s).*(цель|goal|ищу|looking for).*")?"goal":
                lower.matches("(?s).*(зовут|my name).*")?"name":"note";
            if(!value.isBlank()){
                for(int i=notes.size()-1;i>=0;i--){
                    JsonObject n=notes.get(i).getAsJsonObject();
                    if((!kind.equals("note")&&kind.equals(n.get("kind").getAsString()))||value.equals(n.get("text").getAsString()))notes.remove(i);
                }
                add(notes,kind,value,tick/24000,6);
            }
        }
        return false;
    }
    String goalReply(boolean english){
        for(int i=notes.size()-1;i>=0;i--){
            var entry=notes.get(i).getAsJsonObject();
            if(!"goal".equals(entry.get("kind").getAsString()))continue;
            String quote=entry.get("text").getAsString();
            return english?"Your words were: “"+quote+"”.":"Помню твои слова: «"+quote+"».";
        }
        return english?"You haven't asked me to remember a goal yet.":"Мне пока не доводилось хранить в памяти твою цель.";
    }
    String context(){
        StringBuilder b=new StringBuilder();
        for(var group:new JsonArray[]{notes,excerpts}) for(int i=group.size()-1;i>=0;i--){
            var item=group.get(i).getAsJsonObject();
            String text=item.get("text").getAsString();
            if(group==excerpts)text="["+item.get("kind").getAsString()+"] "+text;
            if(b.length()+text.length()<650)b.append(text).append(" | ");
        }
        return b.toString();
    }
    void write(CompoundTag data,String id){
        JsonObject root=new JsonObject();
        root.addProperty("schema",1);root.addProperty("turns",visits);root.addProperty("lastTick",last);
        root.add("notes",notes);root.add("excerpts",excerpts);
        data.m_128359_("journal_"+id,root.toString());data.m_128473_("memo_"+id);
    }
}
