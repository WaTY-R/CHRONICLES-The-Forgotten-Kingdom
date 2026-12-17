package chronicles.civilizations;
import java.nio.file.*;
public final class BudgetChecks {
    public static void main(String[] args) throws Exception {
        Path file=Files.createTempFile("budget",".properties");
        try{
            Files.writeString(file,"townChecks=100\nnpcRadius=-1\ndiscoveryTicks=0");
            var cap=SimulationBudget.read(file);
            assert cap.townChecks()==4 && cap.npcRadius()==16 && cap.discoveryTicks()==100;
            for(int checks=1;checks<=4;checks++){
                var a=new Realm();
                for(int i=0;i<100;i++){var t=new Realm.Town();t.v.registered=true;t.v.census(10,4,3,1);t.period=6000;a.towns.add(t);}
                for(int tick=1;tick<=60100;tick++){
                    var town=a.due(tick,checks);
                    if(town!=null)town.step(tick);
                }
                for(var t:a.towns)assert t.v.cycles==10 : t.v.cycles;
            }
        }finally{Files.deleteIfExists(file);}
        System.out.println("PASS bounded budget, 100 synthetic towns, 10 economic cycles across all budgets");
    }
}
