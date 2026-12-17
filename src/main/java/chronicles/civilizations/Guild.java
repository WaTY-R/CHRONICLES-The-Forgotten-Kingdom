// SPDX-License-Identifier: MPL-2.0
package chronicles.civilizations;

import java.util.*;
import net.minecraft.nbt.CompoundTag;

/** Warehouse accounting only. A villager carries its own experience across towns. */
final class Guild {
    static final int LIMIT=32;
    static final String[] GOODS={"зерно","камень","инструменты","тюки","улов","полотно","снадобья","чертежи"};
    private final int[] stock=new int[8];
    private net.minecraft.nbt.Tag rejected;
    private CompoundTag source=new CompoundTag();
    boolean locked(){return rejected!=null;}
    int cursor,shifts;
    String last="";
    static int sector(String role){
        return switch(role.substring(role.indexOf(':')+1)){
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
    }
    int units(int i){return stock[i];}
    static int practice(CompoundTag npc,int i){
        return Village.bound(npc.m_128469_("chroniclesCraft1").m_128451_("xp"+i),60);
    }
    static int tier(int xp){return xp>=30?2:xp>=10?1:0;}
    static boolean available(CompoundTag npc,long now){
        if(npc.m_128441_("chroniclesCraft1")&&!npc.m_128425_("chroniclesCraft1",10))return false;
        var data=npc.m_128469_("chroniclesCraft1");
        return !data.m_128441_("next")||data.m_128425_("next",4)&&now>=data.m_128454_("next");
    }
    int need(Village v,int i){
        int target=2+v.rank();
        if((i==0||i==4)&&v.food<3*v.people+6)target+=4;
        if(i==1&&stock[2]<2||i==5&&stock[3]<2||i==6&&stock[7]<2)target+=2;
        return target-stock[i];
    }
    int demand(Village v){
        int best=0;
        for(int i=1;i<8;i++)if(need(v,i)>need(v,best))best=i;
        return need(v,best)>0?best:-1;
    }
    // Optional one-for-one freight on an already settled route, never a second debit of food.
    static String freight(Realm.Town a,Realm.Town b){
        Guild left=a.guild,right=b.guild;
        if(left.locked()||right.locked())return "";
        int send=-1,receive=-1;
        for(int i=0;i<8;i++){
            int x=left.need(a.v,i),y=right.need(b.v,i);
            if(x<0&&y>0&&(send<0||y>right.need(b.v,send)))send=i;
            if(y<0&&x>0&&(receive<0||x>left.need(a.v,receive)))receive=i;
        }
        if(send<0||receive<0)return "";
        left.stock[send]--;right.stock[send]++;
        right.stock[receive]--;left.stock[receive]++;
        return " · "+GOODS[send]+" ↔ "+GOODS[receive];
    }
    boolean work(Village v,CompoundTag npc,int i,long now,boolean shop,boolean river){
        if(locked()||i<0||i>=8||v.paused||v.people==0||now<0||now>Long.MAX_VALUE-6000)return false;
        var key="chroniclesCraft1";
        if(!available(npc,now))return false;
        var craft=npc.m_128469_(key);
        int xp=practice(npc,i),rank=tier(xp);
        int input=switch(i){
            case 2->1;
            case 3->stock[5]>0?5:2;
            case 6->stock[4]>0?4:0;
            case 7->6;
            default->-1;
        };
        if((i==2&&!shop)||(i==4&&!river)||(input>=0&&stock[input]==0))return false;
        int food=input<0?1:0;
        int materials=i==5?1:0;
        if(v.food<3*v.people+6+food||v.materials<2*v.people+materials)return false;
        if(stock[i]>=LIMIT)return false;
        int progress=rank==0?0:Village.bound(craft.m_128451_("bonus"+i),4)+1;
        int amount=progress>=(rank==1?5:3)&&stock[i]+2<=LIMIT?2:1;
        if(input>=0)stock[input]--;
        v.food-=food;v.materials-=materials;stock[i]+=amount;
        int learned=Math.min(60,xp+1);
        craft.m_128405_("bonus"+i,amount==2?0:Math.min(4,progress));
        craft.m_128405_("xp"+i,learned);craft.m_128356_("next",now+6000);npc.m_128365_(key,craft);
        shifts=Math.min(1000000,shifts+1);
        last=GOODS[i]+" +"+amount+" · "+new String[]{"ученик","подмастерье","мастер"}[tier(learned)]+" · "+learned+"/60";
        return true;
    }
    // One order per shift. Never consume inputs if the destination would overflow.
    boolean order(Village v){
        if(locked()||v.paused||v.people==0||v.reserve>=Village.CAP)return false;
        if(stock[7]>0&&stock[3]>0){stock[7]--;stock[3]--;v.reserve++;return true;}
        return false;
    }
    boolean relief(Village v,boolean tavern){
        if(!tavern||v.paused||v.people<1||v.food>=v.people*2||stock[0]==0||stock[4]==0)return false;
        stock[0]--;stock[4]--;v.food+=2;
        return true;
    }
    int price(Village seller,Village buyer){
        if(shifts==0)return 2;
        if(seller.materials>=seller.people*6+32&&buyer.food<buyer.people*3)return 1;
        if(buyer.materials<buyer.people&&buyer.food>=buyer.people*4&&seller.materials<seller.people*3)return 3;
        return 2;
    }
    String summary(){
        if(locked())return "Данные склада изолированы";
        var out=new StringBuilder("§Ремесленные смены · ").append(shifts);
        for(int i=0;i<8;i++)out.append("\n").append(GOODS[i]).append("   ").append(stock[i]).append(" / ").append(LIMIT);
        if(!last.isEmpty())out.append("\nПоследняя смена · ").append(last);
        return out.toString();
    }
    void write(CompoundTag n){
        if(locked()){n.m_128365_("guild1",rejected.m_6426_());return;}
        var data=source.m_6426_();
        for(int i=0;i<8;i++)data.m_128405_("g"+i,stock[i]);
        data.m_128405_("cursor",cursor);data.m_128405_("shifts",shifts);
        data.m_128359_("last",last);n.m_128365_("guild1",data);
    }
    void read(CompoundTag n){
        if(!n.m_128441_("guild1"))return;
        var data=n.m_128469_("guild1");
        for(int i=0;i<8;i++)if(!data.m_128425_("g"+i,3)||data.m_128451_("g"+i)<0||data.m_128451_("g"+i)>LIMIT){
            rejected=n.m_128423_("guild1").m_6426_();return;
        }
        source=data.m_6426_();
        for(int i=0;i<8;i++)stock[i]=Village.bound(data.m_128451_("g"+i),LIMIT);
        cursor=Village.bound(data.m_128451_("cursor"),95);
        shifts=Village.bound(data.m_128451_("shifts"),1000000);
        last=data.m_128461_("last");
        if(last.length()>96||last.contains("\n")||last.contains("§"))last="";
    }
}
