package chronicles.civilizations;
import java.nio.file.*;
public final class BudgetChecks {
    public static void main(String[] args) throws Exception {
        Path file=Files.createTempFile("budget",".properties");
        try{
            Files.writeString(file,"townChecks=100\nnpcRadius=-1\ndiscoveryTicks=0");
            var cap=SimulationBudget.read(file);
            assert cap.townChecks()==4 && cap.npcRadius()==16 && cap.discoveryTicks()==100;
            for(int count:new int[]{2,10,32,100})for(int checks=1;checks<=4;checks++){
                var a=new Realm();
                for(int i=0;i<count;i++){var t=a.register(i*100,64,0,0);t.v.census(10,4,3,1);t.period=6000;}
                for(int tick=1;tick<=600100;tick++){
                    var town=a.due(tick,checks);
                    if(town!=null)town.step(tick);
                    if(tick==300100)a=Realm.read(a.save(new net.minecraft.nbt.CompoundTag()));
                }
                for(var t:a.towns)assert t.v.cycles==100 : t.v.cycles;
            }
        }finally{Files.deleteIfExists(file);}
        System.out.println("PASS bounded budget, 2/10/32/100 synthetic towns, restart and 100 economic cycles across all budgets");
    }
}
