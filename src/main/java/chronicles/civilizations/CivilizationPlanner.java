// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import chronicles.civilizations.Realm.Town;
import chronicles.civilizations.District.Kind;
import chronicles.civilizations.Annex.Design;

/** One mandate per town. No level access or block writes in the decision model. */
final class CivilizationPlanner {
    record Goal(Kind kind,Design design,String why){
        boolean home(){return kind==null&&design==null;}
        String label(){return home()?"Жилой дом":kind!=null?kind.label:design.label;}
        int cost(){return home()?Kind.COTTAGE.cost:kind!=null?kind.cost:design.cost;}
    }
    boolean build,expand;
    UUID owner,worker;
    String status="Ожидается оценка",assignment="";
    Goal goal;
    int extra;
    long next,furniture;
    final int[] cursor=new int[6]; // district, then the five revision-one designs
    final long[] retry=new long[6];
    int slot;
    private Tag rejected;
    boolean locked(){return rejected!=null;}
    static int skill(String role,int experience){
        int sector=Guild.sector(role);
        return sector==1||sector==2?100+Village.bound(experience,60):role.endsWith(":none")?80:0;
    }
    static boolean ready(Town t,boolean loaded){
        return loaded&&!t.v.paused&&t.v.people>=2&&t.children<t.v.people&&t.owner.isEmpty();
    }
    boolean allows(Town t,UUID actor,boolean outside){
        var d=t.district;
        return !locked()&&!t.homes.locked()&&build&&(!outside||expand)&&actor!=null&&actor.equals(owner)&&!t.v.paused
            &&t.owner.isEmpty()&&!d.quarantined()&&!t.annex.locked()
            &&(!d.designated||d.enabled&&actor.equals(d.owner));
    }
    void stop(){build=false;worker=null;assignment="";next=0;}
    static boolean routes(Town t){
        return !t.closed&&t.book.links.values().stream().anyMatch(b->b.deals()>0&&!b.embargo());
    }
    static boolean crossing(Town t,int x,int z){
        var d=t.district;
        if(between(t,x,z,d.x,d.z))return true;
        for(var s:t.annex.plots.values())if(s.complete()&&between(t,x,z,s.x,s.z))return true;
        return false;
    }
    static boolean corridor(Town t,int x,int z,int depth){
        return Math.abs((long)t.x-x)<=5&&Math.abs((long)t.z-z)>=10+depth;
    }
    private static boolean between(Town t,int x,int z,int bx,int bz){
        return Math.abs(x-t.x)<=2&&Math.abs(x-bx)<=3&&
            (t.z<=z-5&&bz>=z+5||t.z>=z+5&&bz<=z-5);
    }
    int target(Village v){return 3*v.people+6+extra;}
    Goal choose(Town t,long now){
        var v=t.v;var d=t.district;
        if(v.paused||v.people<=t.children||!t.owner.isEmpty()||locked()||t.homes.locked()||d.quarantined()||t.annex.locked())return null;
        var job=d.active();
        if(job!=null)return new Goal(job.kind,null,"Продолжение проекта");
        for(var s:t.annex.plots.values())if(!s.complete()&&(expand||t.annex.active==s&&t.annex.manual))return new Goal(null,s.kind,"Продолжение на прежнем участке");
        if(expand&&t.homes.active()!=null)return new Goal(null,null,"Продолжение жилого дома");
        int rank=v.rank();
        boolean hungry=v.food<target(v),housing=t.people.free<1||t.people.beds<v.people;
        boolean fish=t.people.observed.values().stream().anyMatch(r->Guild.sector(r)==4);
        boolean trade=routes(t);
        boolean unfinished=t.annex.plots.values().stream().anyMatch(s->!s.complete());
        var options=new ArrayList<Goal>(16);
        if(hungry||v.farmers==0)options.add(new Goal(Kind.FARM,null,"Запас пищи или нехватка фермеров"));
        if(hungry&&t.guild.units(0)>0&&t.guild.units(4)>0)
            options.add(new Goal(null,Design.TAVERN,"Есть зерно и улов для питания"));
        if(t.homes.wanted(t,now))options.add(new Goal(null,null,"Свободные кровати и рабочее место"));
        if(housing)options.add(new Goal(Kind.COTTAGE,null,"Не хватает свободных кроватей"));
        options.add(new Goal(Kind.FARM,null,"Урожай и место фермера"));
        options.add(new Goal(Kind.STORE,null,"Склад для производственных смен"));
        options.add(new Goal(Kind.COTTAGE,null,"Резерв жилья"));
        options.add(new Goal(Kind.SHOP,null,v.artisans==0||t.people.workplaces<v.people-t.children?"Рабочее место кузнеца":"Инструменты"));
        options.add(new Goal(Kind.MARKET,null,trade?"Действующие маршруты":"Новые торговые связи"));
        if(fish||trade)options.add(new Goal(null,Design.PORT,fish?"Промысел у берега":"Причал торгового центра"));
        if(corridor(t,d.x,d.z,8)||t.annex.plots.values().stream().anyMatch(s->s.complete()&&corridor(t,s.x,s.z,s.kind.rz)))
            options.add(new Goal(null,Design.BRIDGE,"Переправа между центром и объектом"));
        options.add(new Goal(Kind.WAY,null,"Доступ к кварталу"));
        options.add(new Goal(Kind.LIBRARY,null,"Обучение и чертежи"));
        options.add(new Goal(null,Design.TAVERN,"Общественное питание"));
        options.add(new Goal(Kind.HALL,null,"Управление городом"));
        options.add(new Goal(null,Design.CATHEDRAL,"Общественный центр"));
        options.add(new Goal(Kind.COURT,null,"Площадь столицы"));
        options.add(new Goal(null,Design.CASTLE,"Укрепление столицы"));
        Goal waiting=null;
        for(Goal g:options){
            if(g.home())return g;
            if(g.kind!=null){
                if(d.designated&&now<retry[0]||rank<g.kind.rank||d.projects.size()>=9||d.projects.stream().anyMatch(p->p.kind==g.kind))continue;
            }else if(!expand||!d.designated||unfinished||rank<g.design.rank||t.annex.plots.containsKey(g.design)
                    ||now<retry[1+g.design.ordinal()])continue;
            if(v.materials>=g.cost())return g;
            if(waiting==null)waiting=g;
        }
        return waiting;
    }
    // Coprime step visits every column once per layer. No random sampling or terrain edits.
    record Point(int x,int y,int z){}
    Point candidate(Town t,Design k,long seed,long now){
        int i=k==null?0:k.ordinal()+1;
        int side=k==null?21:55,n=side*side;
        int turn=cursor[i]++;
        int column=Math.floorMod(seed+31L*t.x+17L*t.z+turn*167L,n);
        if(k==Design.BRIDGE){
            int step=Math.floorMod(seed+turn*37L,275);
            column=(step/5)*55+25+step%5;
        }
        int dy=switch(k==Design.BRIDGE?(turn/275)%5:turn/n){case 1->1;case 2->-1;case 3->2;case 4->-2;default->0;};
        if(cursor[i]>=n*5)cursor[i]=0;
        if(cursor[i]%8==0)retry[i]=now+1600;
        return new Point(t.x+column%side-side/2,t.y+dy,t.z+column/side-side/2);
    }
    String summary(Town t){
        var a=t.annex.active;var j=t.district.active();
        var home=t.homes.active();
        String work=goal!=null&&goal.home()&&home!=null?"Жилой дом "+home.job.placed+"/"+home.job.plan.size():j!=null?j.status():a!=null?a.kind.label+" "+a.placed+"/"+a.plan.size():
            goal==null?"Нет задания":goal.label();
        int order=t.guild.demand(t.v);
        return "§Планы цивилизации\nРазвитие "+flag(!t.v.paused)+" · стройка "+flag(build)+
            " · торговля "+flag(!t.closed)+" · расширение "+flag(expand)+
            "\nПища "+t.v.food+"/"+target(t.v)+" · свободных кроватей "+t.people.free+" · рабочих мест "+t.people.workplaces+
            "\nДоп. домов "+t.homes.plots.size()+" · заказ склада · "+(order<0?"запасы достаточны":Guild.GOODS[order])+
            "\n"+work+(goal==null?"":" · "+goal.why+" · цена "+goal.cost()+" мат.")+
            "\n"+(locked()?"Запись изолирована":t.v.paused?"Пауза":status)+
            "\nРаботник · "+(worker==null?"нет":assignment+" "+worker.toString().substring(0,8))+"\n";
    }
    private static String flag(boolean value){return value?"вкл":"выкл";}
    // Bind consent to a town, its origin and the actual district. Invalid/future data round-trips unchanged.
    private static String bounds(Town t){
        var d=t.district;
        return t.id+":"+t.x+":"+t.y+":"+t.z+":"+(d.designated?d.x+":"+d.y+":"+d.z:"-");
    }
    void write(CompoundTag tag,Town t){
        if(locked()){tag.m_128365_("planner1",rejected);return;}
        var n=new CompoundTag();
        n.m_128359_("bounds",bounds(t));n.m_128359_("owner",owner==null?"":owner.toString());
        n.m_128405_("flags",(build?1:0)|(expand?2:0));n.m_128405_("slot",slot);
        n.m_128356_("next",next);
        for(int i=0;i<6;i++){n.m_128405_("c"+i,cursor[i]);n.m_128356_("r"+i,retry[i]);}
        // Accidental damage detection, never a substitute for live owner and protection checks.
        n.m_128405_("check",n.hashCode());
        tag.m_128365_("planner1",n);
    }
    void read(CompoundTag tag,Town t){
        if(!tag.m_128441_("planner1"))return;
        var n=tag.m_128469_("planner1").m_6426_();
        int check=n.m_128451_("check");
        n.m_128473_("check");
        try{
            if(!tag.m_128469_("planner1").m_128425_("check",3)||n.hashCode()!=check||n.m_128431_().size()!=17||
               !bounds(t).equals(n.m_128461_("bounds"))||!n.m_128425_("owner",8)||!n.m_128425_("flags",3)||
               !n.m_128425_("slot",3)||!n.m_128425_("next",4))throw new IllegalArgumentException();
            int bits=n.m_128451_("flags");
            String id=n.m_128461_("owner");
            owner=id.isEmpty()?null:UUID.fromString(id);
            slot=n.m_128451_("slot");next=n.m_128454_("next");
            if(bits<0||bits>3||slot<0||slot>=9||next<0||bits!=0&&(owner==null||
                t.district.designated&&!owner.equals(t.district.owner)))throw new IllegalArgumentException();
            for(int i=0;i<6;i++){
                cursor[i]=n.m_128451_("c"+i);retry[i]=n.m_128454_("r"+i);
                if(!n.m_128425_("c"+i,3)||!n.m_128425_("r"+i,4)||cursor[i]<0||
                   cursor[i]>=(i==0?2205:15125)||retry[i]<0)throw new IllegalArgumentException();
            }
            build=(bits&1)!=0;expand=(bits&2)!=0;
        }catch(IllegalArgumentException bad){rejected=tag.m_128423_("planner1").m_6426_();stop();expand=false;}
    }
}
