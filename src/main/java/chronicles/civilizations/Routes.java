// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.util.*;
import chronicles.civilizations.Realm.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.phys.AABB;

/** One native path calculation per scheduler slot. No chunk tickets, teleports or motion writes. */
final class Routes {
    static boolean free(WanderingTrader e){
        return e.m_6084_()&&!e.m_8077_()&&e.m_7962_()==null&&!e.m_21525_()&&!e.m_21523_()&&!e.m_20159_();
    }
    static boolean loaded(ServerLevel l,BlockPos a,BlockPos b){
        return l.m_46832_(new BlockPos(Math.min(a.m_123341_(),b.m_123341_())-32,a.m_123342_(),Math.min(a.m_123343_(),b.m_123343_())-32),
               new BlockPos(Math.max(a.m_123341_(),b.m_123341_())+32,b.m_123342_(),Math.max(a.m_123343_(),b.m_123343_())+32));
    }
    static boolean near(BlockPos p,Town t){
        return t.distance(p.m_123341_(),p.m_123343_())<=36 && Math.abs(p.m_123342_()-t.y)<=3;
    }
    static boolean walk(WanderingTrader e,Town b,int attempts){
        double x=e.m_20185_(),y=e.m_20186_(),z=e.m_20189_();
        double dx=b.x+.5-x,dz=b.z+.5-z,d=Math.max(1,Math.hypot(dx,dz));
        double range=Math.min(1,10/d),side=switch(attempts%4){case 1->2;case 2->-2;default->0;};
        var end=new BlockPos((int)Math.floor(x+dx*range-dz*side/d),(int)Math.floor(y+(b.y-y)*range+.5),(int)Math.floor(z+dz*range+dx*side/d));
        var nav=e.m_21573_();
        var path=nav.m_7864_(end,1);
        return path!=null&&path.m_77403_()&&nav.m_26536_(path,.65);
    }
    static boolean offer(Realm r,Town t,ServerLevel l,long now){
        Exchange ex=r.exchange;
        if(t.closed||t.v.paused||ex.trips.size()>=12||!Civilizations.loaded(l,Civilizations.center(t)))return false;
        int checked=0;
        for(var e:l.m_6443_(WanderingTrader.class,new AABB(Civilizations.center(t)).m_82400_(32),Routes::free)){
            if(++checked>8)break;
            UUID id=e.m_20148_();
            if(ex.trips.containsKey(id)||Civilizations.at(r,e.m_20183_())!=t)continue;
            Town dest=null;double best=129*129;
            for(Town b:r.towns){
                double dist=t.distance(b.x,b.z);
                if(dist>=best||Math.abs(t.y-b.y)>12||!Exchange.eligible(t,b,now)||ex.busy(t,b))continue;
                if(!loaded(l,e.m_20183_(),Civilizations.center(b)))continue;
                dest=b;best=dist;
            }
            if(dest==null)continue;
            if(!walk(e,dest,(int)(now/40)))return false;
            return ex.depart(id,t,dest,now,true);
        }
        return false;
    }
    static boolean advance(Realm r,ServerLevel l,long now){
        var ex=r.exchange;
        if(ex.trips.isEmpty())return false;
        var entries=ex.trips.entrySet().iterator();
        for(int i=Math.floorMod(ex.cursor++,ex.trips.size());i>0;i--)entries.next();
        var item=entries.next();
        UUID id=item.getKey();var leg=item.getValue();
        if(leg.expired(now)){ex.trips.remove(id);return true;}
        if(now<leg.next)return false;
        Town from=ex.find(r,leg.origin),to=ex.find(r,leg.target);
        if(from==null||to==null){
            ex.trips.remove(id);return true;
        }
        var entity=l.m_8791_(id);
        if(entity==null)return leg.suspend(now);
        if(!(entity instanceof WanderingTrader e)||!e.m_6084_()){
            ex.trips.remove(id);return true;
        }
        if(!loaded(l,e.m_20183_(),Civilizations.center(to)))return leg.suspend(now);
        leg.resume(now);
        if(!free(e)||!Exchange.connected(from,to)||from.closed||to.closed){
            leg.next=now+60;return true;
        }
        var pos=e.m_20183_();
        if(near(pos,to)){
            e.m_21573_().m_26573_();
            return ex.arrive(id,from,to,now);
        }
        double d=to.distance(pos.m_123341_(),pos.m_123343_());
        if(d>192*192){ex.trips.remove(id);return true;}
        if(leg.best-d>=1){leg.best=d;leg.progress=now;leg.failures=0;}
        if(now-leg.progress>100||e.m_21573_().m_26571_()||!leg.started){
            if(now-leg.progress>100){leg.progress=now;leg.failures++;}
            if(!walk(e,to,leg.failures)){
                leg.next=now+Math.min(Exchange.MAX_RETRY,20*(++leg.failures));
                if(leg.failures>=8)ex.trips.remove(id);
                return true;
            }
            leg.started=true;
        }
        leg.next=now+8;
        return true;
    }
}
