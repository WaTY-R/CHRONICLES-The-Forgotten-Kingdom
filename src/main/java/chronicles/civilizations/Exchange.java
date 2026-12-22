// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;
import chronicles.civilizations.Realm.Town;
import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** A departure is only a route proposal. Goods move atomically on actual arrival. */
final class Exchange {
    final LinkedHashMap<UUID,Trip> trips=new LinkedHashMap<>();
    int cursor;
    static class Trip {
        UUID origin,target;
        long start,next,progress;
        long suspended=-1;
        // Charge the route only for simulated time, but release vanished traders after a week.
        boolean expired(long now){
            return now<start || (suspended>=0
                ? now<suspended || now-suspended>7*JOURNEY || suspended-start>JOURNEY
                : now-start>JOURNEY);
        }
        boolean suspend(long now){
            boolean changed=suspended<0;
            if(changed)suspended=now;
            next=now+60;
            return changed;
        }
        void resume(long now){
            if(suspended<0)return;
            start+=now-suspended;
            progress=now;
            suspended=-1;
            started=false;
        }
        int failures;
        boolean back,started;
        double best=Double.MAX_VALUE;
        Trip(UUID a,UUID b,long tick,boolean returning){
            origin=a;target=b;start=progress=tick;next=tick+8;back=returning;
        }
    }
    Town find(Realm r,UUID id){for(var t:r.towns)if(t.id.equals(id))return t;return null;}
    boolean busy(Town a,Town b){
        for(var route:trips.values())if(route.origin.equals(a.id)||route.target.equals(a.id)||route.origin.equals(b.id)||route.target.equals(b.id))return true;
        return false;
    }
    static final long JOURNEY=24000;
    static final int MAX_RETRY=200;
    static boolean connected(Town a,Town b){
        return a!=b&&!a.v.paused&&!b.v.paused&&a.v.people>0&&b.v.people>0&&a.distance(b.x,b.z)<=512*512;
    }
    static boolean eligible(Town a,Town b,long now){
        if(!connected(a,b)||!Markets.ready(a,b,now))return false;
        // The richer workshop exports materials. Both settlements retain emergency stocks.
        Town exporter=a.v.materials>=b.v.materials?a:b;
        Town importer=exporter==a?b:a;
        int price=exporter.guild.price(exporter.v,importer.v);
        if(exporter.v.materials<importer.v.materials+2||exporter.v.materials<=2||
           importer.v.food<importer.v.people+price||exporter.v.food>Village.CAP-price||importer.v.materials>=Village.CAP)return false;
        return true;
    }
    static boolean barter(Town a,Town b,long now){
        if(!eligible(a,b,now))return false;
        Town exporter=a.v.materials>=b.v.materials?a:b;
        Town importer=exporter==a?b:a;
        exporter.v.materials--;importer.v.materials++;
        int price=exporter.guild.price(exporter.v,importer.v);
        importer.v.food-=price;exporter.v.food+=price;
        int deals=Math.min(10000,Markets.count(a,b)+1);
        Markets.record(exporter,importer,deals,now,true,price);
        Markets.record(importer,exporter,deals,now,false,price);
        String freight=Guild.freight(exporter,importer);
        exporter.event(now,"Обмен с «"+importer.name+"»: −1 материал, +"+price+" пищи"+freight);
        importer.event(now,"Обмен с «"+exporter.name+"»: +1 материал, −"+price+" пищи"+freight);
        return true;
    }
    boolean depart(UUID id,Town a,Town b,long now,boolean accepted){
        if(!accepted||!eligible(a,b,now)||trips.size()>=12||trips.containsKey(id)||busy(a,b))return false;
        trips.put(id,new Trip(a.id,b.id,now,false));
        a.event(now,"Торговец отправился в «"+b.name+"»");
        return true;
    }
    boolean arrive(UUID id,Town a,Town b,long now){
        Trip trip=trips.get(id);
        if(trip==null||!trip.origin.equals(a.id)||!trip.target.equals(b.id)||now<trip.next||trip.suspended>=0||trip.expired(now))return false;
        if(trip.back){
            trips.remove(id);
            b.event(now,"Торговец вернулся из «"+a.name+"»");
        }else{
            if(!barter(a,b,now))b.event(now,"Торговец прибыл без обмена");
            Trip back=new Trip(b.id,a.id,now,true);
            back.next=now+100;
            trips.put(id,back);
        }
        return true;
    }
    static String relationship(Town a,Town b){
        if(a.closed||b.closed)return "торговля закрыта";
        if(Markets.blocked(a,b))return "эмбарго";
        int total=Markets.count(a,b);
        if(total==0)return "нет действующего договора";
        return (total>=3?"торговый союз":"торговые партнёры")+", обменов "+total;
    }
    void save(CompoundTag n){
        var root=new CompoundTag();
        for(var pair:trips.entrySet()){
            var t=pair.getValue();
            root.m_128359_(pair.getKey().toString(),t.origin+","+t.target+","+t.start+","+t.next+","+t.failures+","+t.back+","+t.suspended);
        }
        n.m_128365_("journeys",root);
    }
    void read(CompoundTag n){
        // Legacy visits contain no assigned destination and must never settle a transaction.
        var root=n.m_128469_("journeys");
        for(String key:root.m_128431_()){
            if(trips.size()>=12)break;
            try{
                String row=root.m_128461_(key);
                if(row.length()>160)continue;
                String[] p=row.split(",",-1);
                if((p.length!=6&&p.length!=7)||(!p[5].equals("true")&&!p[5].equals("false")))continue;
                Trip t=new Trip(UUID.fromString(p[0]),UUID.fromString(p[1]),Long.parseLong(p[2]),Boolean.parseBoolean(p[5]));
                t.next=Long.parseLong(p[3]);t.failures=Village.bound(Integer.parseInt(p[4]),8);
                if(p.length==7)t.suspended=Long.parseLong(p[6]);
                // A retry scheduled just before the deadline can land after it.
                // Only expired(now) decides whether another trade may occur.
                boolean valid=t.suspended==-1 ? t.next-t.start<=JOURNEY+MAX_RETRY :
                    t.suspended>=t.start && t.suspended-t.start<=JOURNEY &&
                    t.next>=t.suspended && t.next-t.suspended<=7*JOURNEY+60;
                if(!t.origin.equals(t.target)&&t.start>=0&&t.next>=t.start&&valid)
                    trips.put(UUID.fromString(key),t);
            }catch(IllegalArgumentException invalid){}
        }
    }
}
