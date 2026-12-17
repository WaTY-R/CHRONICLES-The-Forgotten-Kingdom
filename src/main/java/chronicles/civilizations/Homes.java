// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import chronicles.civilizations.District.*;
import chronicles.civilizations.Realm.Town;

/** Extra two-bed cottages use their own coordinates, never district slot numbers. */
final class Homes {
    static final String[] POI={"composter","stonecutter","smithing_table","fletching_table","barrel","loom","brewing_stand","lectern"};
    static final int MAX=32;
    static final class Home {
        final int x,y,z,role;
        final Project job;
        boolean furnished;
        Home(int x,int y,int z,int style,int role){
            this.x=x;this.y=y;this.z=z;this.role=role;
            job=new Project(Kind.COTTAGE,4,style,POI[role]);
        }
        boolean clear(Blueprint.Inspector inspect){return District.test(job,x,y,z,inspect);}
        boolean paid(){return job.placed>0;}
        void advance(Village v){
            if(job.placed>=job.plan.size()||!paid()&&v.materials<job.kind.cost)throw new IllegalStateException();
            if(!paid())v.materials-=job.kind.cost;
            job.placed++;
        }
    }
    final List<Home> plots=new ArrayList<>();
    int cursor;
    long next;
    private net.minecraft.nbt.Tag rejected;
    boolean locked(){return rejected!=null;}
    Home active(){
        if(plots.isEmpty())return null;
        var last=plots.get(plots.size()-1);
        return last.furnished?null:last;
    }
    boolean open(int x,int z,int rx,int rz){
        for(var h:plots)if(Math.abs((long)x-h.x)<=rx+3&&Math.abs((long)z-h.z)<=rz+3)return false;
        return true;
    }
    boolean space(Town t,Home h){
        var d=t.district;
        if(!d.designated||Math.abs((long)h.x-t.x)>30||Math.abs((long)h.z-t.z)>30||
            Math.abs((long)h.y-t.y)>2||Math.abs((long)h.x-d.x)<=11&&Math.abs((long)h.z-d.z)<=11)return false;
        for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})if(!t.contains(h.x+x,h.y,h.z+z))return false;
        for(var s:t.annex.plots.values())if(Math.abs(h.x-s.x)<=s.kind.rx+3&&Math.abs(h.z-s.z)<=s.kind.rz+3)return false;
        return open(h.x,h.z,2,2);
    }
    boolean wanted(Town t,long now){
        return !locked()&&t.planner.expand&&t.district.furnished&&t.people.when>=0&&now>=next&&
            plots.size()<MAX&&plots.size()<=t.v.people/2&&t.people.free<2&&t.people.beds<t.v.people+2&&
            t.v.materials>=Kind.COTTAGE.cost&&t.v.food>=t.planner.target(t.v)&&
            t.annex.plots.values().stream().allMatch(Annex.Site::complete);
    }
    int role(Town t){
        int[] count=new int[8];
        for(var h:plots)count[h.role]++;
        for(String role:t.people.observed.values()){
            int i=Guild.sector(role);if(i>=0)count[i]++;
        }
        int best=0;
        for(int i=1;i<8;i++)if(t.guild.need(t.v,i)-16*count[i]>t.guild.need(t.v,best)-16*count[best])best=i;
        return best;
    }
    Home candidate(Town t,long seed,long now){
        int pos=Math.floorMod(seed+31L*t.x+17L*t.z+cursor*37L,121);
        int dy=new int[]{0,1,-1,2,-2}[cursor/121];
        cursor=(cursor+1)%605;
        if(cursor%8==0)next=now+1600;
        return new Home(t.x+(pos%11-5)*6,t.y+dy,t.z+(pos/11-5)*6,t.district.style,role(t));
    }
    void write(CompoundTag n){
        if(locked()){n.m_128365_("homes1",rejected.m_6426_());return;}
        if(plots.isEmpty()&&cursor==0&&next==0)return;
        var tag=new CompoundTag();
        tag.m_128405_("cursor",cursor);tag.m_128356_("next",next);
        int i=0;
        for(var h:plots)tag.m_128359_("h"+i++,h.x+","+h.y+","+h.z+","+h.role+","+h.job.placed+","+(h.furnished?1:0));
        tag.m_128405_("check",tag.hashCode());
        n.m_128365_("homes1",tag);
    }
    void read(CompoundTag n,Town t){
        if(!n.m_128441_("homes1"))return;
        var tag=n.m_128469_("homes1").m_6426_();
        try{
            int check=tag.m_128451_("check");
            if(!tag.m_128425_("check",3)||!tag.m_128425_("cursor",3)||!tag.m_128425_("next",4))throw new IllegalArgumentException();
            tag.m_128473_("check");
            cursor=tag.m_128451_("cursor");next=tag.m_128454_("next");
            int size=tag.m_128431_().size()-2;
            if(t.annex.locked()||t.district.quarantined()||tag.hashCode()!=check||cursor<0||cursor>=605||next<0||size>MAX)throw new IllegalArgumentException();
            for(int i=0;i<size;i++){
                String row=tag.m_128461_("h"+i);
                if(row.length()>96||active()!=null)throw new IllegalArgumentException();
                int[] a=Arrays.stream(row.split(",",-1)).mapToInt(Integer::parseInt).toArray();
                if(a.length!=6||a[3]<0||a[3]>=8||a[5]<0||a[5]>1)throw new IllegalArgumentException();
                var h=new Home(a[0],a[1],a[2],t.district.style,a[3]);
                if(!space(t,h)||a[4]<0||a[4]>h.job.plan.size()||a[5]==1&&a[4]!=h.job.plan.size())throw new IllegalArgumentException();
                h.job.placed=a[4];h.furnished=a[5]==1;plots.add(h);
            }
        }catch(IllegalArgumentException bad){plots.clear();rejected=n.m_128423_("homes1").m_6426_();}
    }
}
