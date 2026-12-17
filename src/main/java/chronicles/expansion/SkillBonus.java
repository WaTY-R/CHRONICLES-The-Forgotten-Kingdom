// This Source Code Form is subject to the terms of the Mozilla Public
// License, v. 2.0. If a copy of the MPL was not distributed with this
// file, You can obtain one at https://mozilla.org/MPL/2.0/.

package chronicles.expansion;

final class SkillBonus {
    private SkillBonus() {}

    // A corrupt counter must not mint XP. Rebase at the next valid observation.
    static int eligible(int current, int baseline, int remainder) {
        if (baseline < 0 || current <= baseline) return 0;
        int carry = remainder >= 0 && remainder < 5 ? remainder : 0;
        int points = Math.min(current - baseline, 500) + carry;
        return (long) current + points / 5 <= Integer.MAX_VALUE ? points : 0;
    }
}
