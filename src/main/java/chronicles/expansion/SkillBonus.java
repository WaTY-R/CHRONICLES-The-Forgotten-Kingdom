// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

final class SkillBonus {
    private SkillBonus() {}

    static boolean newPeak(net.minecraft.nbt.CompoundTag data,int level){
        if(level<0)return false;
        int old=data.m_128425_("peak",3)?data.m_128451_("peak"):-1;
        if(level<=old)return false;
        data.m_128405_("peak",level);
        return old>=0;
    }

    static int baseline(net.minecraft.nbt.CompoundTag data){
        return data.m_128425_("baseline",3)?data.m_128451_("baseline"):-1;
    }

    static int magic(int spent,boolean specialty,boolean path){
        if(spent<0||spent>=64)return 0;
        return Math.min(64-spent,(specialty?8:5)+(path?1:0));
    }

    // A corrupt counter must not mint XP. Rebase at the next valid observation.
    static int eligible(int current, int baseline, int remainder) {
        if (baseline < 0 || current <= baseline) return 0;
        int carry = remainder >= 0 && remainder < 5 ? remainder : 0;
        int points = Math.min(current - baseline, 500) + carry;
        return (long) current + points / 5 <= Integer.MAX_VALUE ? points : 0;
    }
}
