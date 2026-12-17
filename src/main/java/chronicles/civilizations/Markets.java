// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import chronicles.civilizations.Realm.Town;
import net.minecraft.nbt.CompoundTag;

/** Local side of bilateral relations. Only Exchange commits inventory changes. */
final class Markets {
    record Link(int deals,long ready,boolean embargo,String history){}
    private static final Link NONE=new Link(0,0,false,"");
    final Map<UUID,Link> links=new HashMap<>();
    Link with(Town other){return links.getOrDefault(other.id,NONE);}
    static boolean blocked(Town a,Town b){
        return a.closed||b.closed||a.book.with(b).embargo||b.book.with(a).embargo;
    }
    static boolean ready(Town a,Town b,long now){
        return !blocked(a,b)&&now>=a.book.with(b).ready&&now>=b.book.with(a).ready;
    }
    static int count(Town a,Town b){return Math.min(a.book.with(b).deals,b.book.with(a).deals);}
    static void embargo(Town here,Town neighbor,boolean on,long now){
        Link old=here.book.with(neighbor);
        here.book.links.put(neighbor.id,new Link(old.deals,old.ready,on,old.history));
        here.event(now,(on?"Введено эмбарго":"Снято эмбарго")+" · "+neighbor.name);
    }
    static void record(Town town,Town other,int deals,long now,boolean sold){
        Link last=town.book.with(other);
        var entries=new ArrayDeque<String>();
        if(!last.history.isBlank())entries.addAll(Arrays.asList(last.history.split(" / ")));
        while(entries.size()>=4)entries.removeFirst();
        entries.addLast("Тик "+now+(sold?"  −1 мат., +2 пищи":"  +1 мат., −2 пищи"));
        town.book.links.put(other.id,new Link(deals,now+6000,last.embargo,String.join(" / ",entries)));
        // Mirror the last counters for previous read-only tools. Not used for decisions.
        town.deals=deals;town.nextTrade=now+6000;town.partner=other.id.toString();
    }
    static final String[] SECTORS={"сельское хозяйство","камнеобработка","кузнечное ремесло","торговые ремёсла","рыболовство","ткачество","алхимия","исследования"};
    static String specialization(Town t){
        if(t.v.people==0)return "нет населения";
        if(!t.people.observed.isEmpty()){
            int[] jobs=new int[8];
            for(String role:t.people.observed.values()){
                int k=switch(role.substring(role.indexOf(':')+1)){
                    case "farmer","butcher"->0;
                    case "mason"->1;
                    case "armorer","toolsmith","weaponsmith"->2;
                    case "fletcher","leatherworker"->3;
                    case "fisherman"->4;
                    case "shepherd"->5;
                    case "cleric"->6;
                    case "cartographer","librarian"->7;
                    default->-1;
                };
                if(k>=0)jobs[k]++;
            }
            int best=0;boolean tie=false;
            for(int i=1;i<jobs.length;i++){
                if(jobs[i]>jobs[best]){best=i;tie=false;}
                else if(jobs[i]==jobs[best])tie=true;
            }
            if(!tie)return SECTORS[best];
        }
        if(t.v.farmers>t.v.artisans)return "сельское хозяйство";
        if(t.v.artisans>t.v.farmers)return "ремесло";
        return "смешанное хозяйство";
    }
    void write(CompoundTag n){
        var data=new CompoundTag();
        for(var pair:links.entrySet()){
            var v=pair.getValue();var item=new CompoundTag();
            item.m_128405_("deals",v.deals);item.m_128356_("ready",v.ready);
            item.m_128379_("embargo",v.embargo);item.m_128359_("history",v.history);
            data.m_128365_(pair.getKey().toString(),item);
        }
        n.m_128365_("markets1",data);
    }
    private void isolate(Town t){
        t.closed=true;
        System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"Malformed partner ID, trade closed");
    }
    void read(CompoundTag n,Town here){
        if(!n.m_128441_("markets1")){
            if(!here.partner.isBlank()&&here.deals>0)try{
                links.put(UUID.fromString(here.partner),new Link(here.deals,here.nextTrade,false,""));
            }catch(IllegalArgumentException bad){isolate(here);}
            return;
        }
        var data=n.m_128469_("markets1");
        for(var key:data.m_128431_()){
            if(links.size()>=Realm.MAX-1)break;
            var item=data.m_128469_(key);
            String hist=item.m_128461_("history");
            UUID partner;
            try{partner=UUID.fromString(key);}catch(IllegalArgumentException bad){isolate(here);continue;}
            if(partner.equals(here.id)||!partner.toString().equalsIgnoreCase(key)){isolate(here);continue;}
            links.put(partner,new Link(Village.bound(item.m_128451_("deals"),10000),
                Math.max(0,item.m_128454_("ready")),item.m_128471_("embargo"),hist.length()>280?"":hist));
        }
    }
}
