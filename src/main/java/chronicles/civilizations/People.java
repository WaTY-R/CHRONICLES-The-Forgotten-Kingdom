// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Last observed residents, not a spawning queue. Absence never means death. */
final class People {
    final Map<UUID,String> observed=new LinkedHashMap<>();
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
    boolean died(UUID id){
        if(observed.remove(id)==null)return false;
        deaths++;return true;
    }
    void write(CompoundTag n){
        var stats=new CompoundTag();
        stats.m_128356_("when",when);
        stats.m_128405_("beds",beds);stats.m_128405_("free",free);stats.m_128405_("jobs",workplaces);
        stats.m_128405_("family",kin);stats.m_128405_("deaths",deaths);stats.m_128405_("departed",departed);
        stats.m_128405_("grown",adults);stats.m_128405_("career",career);
        var ids=new CompoundTag();for(var e:observed.entrySet())ids.m_128359_(e.getKey().toString(),e.getValue());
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
        for(var s:ids.m_128431_())if(observed.size()<96)observed.put(UUID.fromString(s),ids.m_128461_(s));
    }
    String summary(){
        if(when<0)return "Подробная перепись ожидается.";
        return "Перепись, тик "+when+". Кровати: "+beds+", занято "+Math.max(0,beds-free)+", свободно "+free+". Рабочие места: "+workplaces+
            ". С роднёй в MCA: "+kin+". Повзрослели: "+adults+". Смен профессии: "+career+
            ". Смертей: "+deaths+". Выбытий из переписи: "+departed+".";
    }
}
