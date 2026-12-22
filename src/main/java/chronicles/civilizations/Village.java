// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.civilizations;

/** Abstract stores only. No access to player inventories, blocks or chunk loading. */
final class Village {
    static final long PERIOD = 6000;
    static final int CAP = 4096;
    long last, position;
    boolean registered, paused;
    int people, jobs, farmers, artisans, food, materials, reserve, cycles;
    static int bound(int v, int max) { return Math.max(0, Math.min(max,v)); }

    void census(int n, int kinds, int farm, int craft) {
        people=bound(n,96);
        jobs=bound(kinds,people);
        farmers=bound(farm,people);
        artisans=bound(craft,people-farmers);
    }

    void advance(long tick){advance(tick,PERIOD);}
    void advance(long tick,long period) {
        if (!registered || paused || tick < last || tick-last < period) return;
        // No real-time catch-up. Never monopolise a tick after a time jump.
        int steps=(int)Math.min(4,(tick-last)/period);
        last=tick-(tick-last)%period;
        for(int i=0;i<steps;i++) {
            if(people==0) continue;
            int harvest=farmers*6 + people/2;
            boolean fed=food+harvest>=people;
            food=bound(food+harvest-people,CAP);
            if(fed) {
                materials=bound(materials+artisans*2+people/4,CAP);
                if(food>people*3 && materials>people && jobs>=2) {
                    food-=2; materials--; reserve=bound(reserve+1,CAP);
                }
            }else reserve=bound(reserve-1,CAP);
            cycles=bound(cycles+1,1_000_000);
        }
    }

    private static final int[] pop={6,15,32,64}, skill={2,4,6,8}, wealth={2,12,40,100};
    private static final String[] ranks={"Малое поселение","Развитая деревня","Город","Столица","Королевство"};
    boolean canFeed(int children,int freeBeds){
        return freeBeds>0&&people-children>=2&&people<96&&food>=people*3+6;
    }
    int rank() {
        int i=0;
        while(i<4 && people>=pop[i] && jobs>=skill[i] && reserve>=wealth[i]
            && materials>=pop[i]*2 && food>=pop[i]*2 && cycles>=wealth[i]*2) i++;
        return i;
    }
    String stage() {
        return ranks[rank()];
    }
    String summary(){
        return stage()+" · жителей "+people+" · профессий "+jobs+" · пища "+food+
            " · материалы "+materials+" · казна "+reserve+" · периодов "+cycles+(paused?" · на паузе":"");
    }
}
