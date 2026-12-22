// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Last observed residents, not a spawning queue. Absence never means death. */
final class People {
    final Map<UUID,String> observed=new LinkedHashMap<>();
    // Snapshot flags only. MCA owns the family tree, identities and relationship changes.
    final Map<UUID,Integer> ties=new HashMap<>();
    boolean familyKnown;
    void family(UUID id,boolean parent,boolean hasParents){
        int flags=(parent?1:0)|(hasParents?2:0);
        if(flags!=0&&observed.containsKey(id))ties.put(id,flags);
        else ties.remove(id);
        kin=ties.size();
    }
    int parents(){return (int)ties.values().stream().filter(f->(f&1)!=0).count();}
    int descendants(){return (int)ties.values().stream().filter(f->(f&2)!=0).count();}
    int beds,free,workplaces,kin,deaths,departed,adults,career;
    long when=-1;
    void update(Map<UUID,String> live,long now){
        if(when>=0){
            for(var entry:observed.entrySet()){
                String job=live.get(entry.getKey());
                if(job==null)departed++;
                else if(entry.getValue().equals("child")&&!job.equals("child"))adults++;
                else if(!job.equals(entry.getValue())&&!job.equals("child"))career++;
            }
        }
        observed.clear();observed.putAll(live);when=now;
    }
    static String job(String id){
        return switch(id){
            case "farmer"->"фермер";case "fisherman"->"рыбак";case "mason"->"каменщик";
            case "librarian"->"библиотекарь";case "cleric"->"священник";case "shepherd"->"пастух";
            case "butcher"->"мясник";case "toolsmith"->"инструментальщик";case "weaponsmith"->"кузнец";
            case "armorer"->"бронник";case "leatherworker"->"кожевник";case "fletcher"->"лучник";
            case "cartographer"->"картограф";case "guard"->"стражник";default->id;
        };
    }
    static void summarize(Realm.Town t,Map<UUID,String> live){
        var jobs=new TreeMap<String,Integer>();
        int farm=0,craft=0,children=0;
        for(String role:live.values()){
            if(role.equals("child")){children++;continue;}
            String id=role.substring(role.indexOf(':')+1);
            if(id.equals("none")||id.equals("nitwit"))continue;
            jobs.merge(job(id),1,Integer::sum);
            switch(id){
                case "farmer","fisherman"->farm++;
                case "mason","toolsmith","armorer","weaponsmith"->craft++;
            }
        }
        t.children=children;
        t.v.census(live.size(),jobs.size(),farm,craft);
        t.professions=jobs.isEmpty()?"нет":jobs.toString();
    }
    static void claim(Realm realm,Realm.Town town,UUID id,long now){
        if(!town.people.observed.containsKey(id))return;
        // A returning resident can still be listed in another town after a legacy import.
        for(var old:realm.towns)if(old!=town &&
                (old.people.remove(old,id,false)||old.members.remove(id))){
            town.event(now,"Переселение из «"+old.name+"»");
            old.event(now,"Переселение в «"+town.name+"»");
        }
        if(town.members.contains(id))return;
        if(town.members.size()>=96){
            var it=town.members.iterator();
            while(it.hasNext())if(!town.people.observed.containsKey(it.next())){it.remove();break;}
        }
        town.members.add(id);
    }
    // Only a resident still in the last snapshot can change production or counters.
    boolean remove(Realm.Town town,UUID id,boolean killed){
        if(observed.remove(id)==null)return false;
        town.members.remove(id);
        ties.remove(id);
        if(familyKnown)kin=ties.size();
        if(killed)deaths++;else departed++;
        summarize(town,observed);
        return true;
    }
    void write(CompoundTag n){
        var stats=new CompoundTag();
        stats.m_128356_("when",when);
        stats.m_128405_("beds",beds);stats.m_128405_("free",free);stats.m_128405_("jobs",workplaces);
        stats.m_128405_("family",kin);stats.m_128405_("deaths",deaths);stats.m_128405_("departed",departed);
        stats.m_128405_("grown",adults);stats.m_128405_("career",career);
        var ids=new CompoundTag();for(var e:observed.entrySet())ids.m_128359_(e.getKey().toString(),e.getValue());
        if(familyKnown){
            var flags=new CompoundTag();
            ties.forEach((id,value)->flags.m_128405_(id.toString(),value));
            stats.m_128365_("ties",flags);
        }
        stats.m_128365_("residents",ids);n.m_128365_("census1",stats);
    }
    void read(CompoundTag n){
        if(!n.m_128441_("census1"))return;
        var stats=n.m_128469_("census1");
        when=stats.m_128454_("when");
        beds=stats.m_128451_("beds");free=stats.m_128451_("free");workplaces=stats.m_128451_("jobs");
        kin=stats.m_128451_("family");deaths=stats.m_128451_("deaths");departed=stats.m_128451_("departed");
        adults=stats.m_128451_("grown");career=stats.m_128451_("career");
        var ids=stats.m_128469_("residents");
        observed.clear();
        int invalid=0;
        for(var s:ids.m_128431_()){
            if(observed.size()>=96)break;
            try{
                var id=UUID.fromString(s);
                if(!id.toString().equalsIgnoreCase(s)){invalid++;continue;}
                String role=ids.m_128461_(s);
                if(role.isBlank()||role.length()>256){invalid++;continue;}
                observed.put(id,role);
            }catch(IllegalArgumentException badId){invalid++;}
        }
        familyKnown=stats.m_128425_("ties",10);
        ties.clear();
        if(familyKnown){
            var flags=stats.m_128469_("ties");
            for(var id:observed.keySet()){
                int flag=flags.m_128451_(id.toString());
                if(flag>=1&&flag<=3)ties.put(id,flag);
            }
            kin=ties.size();
        }
        if(invalid>0)System.getLogger("Chronicles").log(System.Logger.Level.WARNING,
            "Skipped invalid census UUIDs: "+invalid);
    }
    String summary(){
        if(when<0)return "Подробная перепись ожидается.";
        return "Перепись, тик "+when+". Кровати: "+beds+", занято "+Math.max(0,beds-free)+", свободно "+free+". Рабочие места: "+workplaces+
            ". "+(familyKnown?"Родня MCA: "+kin+", родители: "+parents()+", известны родители у "+descendants():"Родня MCA: нет подробной переписи")+". Повзрослели: "+adults+". Смен профессии: "+career+
            ". Смертей: "+deaths+". Выбытий из переписи: "+departed+".";
    }
}
