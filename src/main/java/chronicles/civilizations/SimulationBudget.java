// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

import java.nio.file.*;
import java.util.Properties;
import java.io.IOException;

public record SimulationBudget(int discoveryTicks,int townChecks,int npcRadius) {
    static final SimulationBudget LIVE=read(Path.of("config/chronicles-performance.properties"));
    public static int radius(){return LIVE.npcRadius;}
    static SimulationBudget read(Path p){
        var fallback=new SimulationBudget(100,1,0);
        if(!Files.isRegularFile(p))return fallback;
        try(var in=Files.newInputStream(p)){
            Properties values=new Properties();
            values.load(in);
            return new SimulationBudget(
                Math.max(100,Math.min(300,Integer.parseInt(values.getProperty("discoveryTicks","100")))),
                Math.max(1,Math.min(4,Integer.parseInt(values.getProperty("townChecks","1")))),
                Math.max(16,Math.min(96,Integer.parseInt(values.getProperty("npcRadius","64")))));
        }catch(IllegalArgumentException|IOException error){
            System.getLogger("Chronicles").log(System.Logger.Level.WARNING,"Invalid performance profile");
            return fallback;
        }
    }
}
