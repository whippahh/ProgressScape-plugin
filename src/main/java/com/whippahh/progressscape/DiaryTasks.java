package com.whippahh.progressscape;

import net.runelite.api.Client;

/**
 * Per-task Achievement Diary completion.
 *
 * Each task is one of:
 *   {V, varplayer, bit}   done when that bit of the VarPlayer is set
 *   {B, varbit, value}    done when the Varbit equals value
 * Tasks are listed in the same order as the task tables on the OSRS Wiki
 * diary pages (task 1 first), which is the order the website uses.
 *
 * Task positions taken from weirdgloop/wikisync-api
 * (src/runelite/data/achievementDiariesSpecs.json), MIT licence:
 *
 *   Permission is hereby granted, free of charge, to any person obtaining a copy
 *   of this software and associated documentation files (the "Software"), to deal
 *   in the Software without restriction, including without limitation the rights
 *   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *   copies of the Software, and to permit persons to whom the Software is
 *   furnished to do so, subject to the following conditions:
 *
 *   The above copyright notice and this permission notice shall be included in
 *   all copies or substantial portions of the Software.
 *
 *   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *   SOFTWARE.
 */
final class DiaryTasks
{
    private static final int V = 0;
    private static final int B = 1;

    static final String[] REGIONS = {
            "Ardougne", "Desert", "Falador", "Fremennik", "Kandarin",
            "Karamja", "Kourend & Kebos", "Lumbridge & Draynor",
            "Morytania", "Varrock", "Western Provinces", "Wilderness"
    };
    static final String[] TIERS = { "easy", "medium", "hard", "elite" };

    // [region][tier][task] = {kind, id, bit-or-value}
    private static final int[][][][] TASKS = {
        // Ardougne
        {
            /* Easy   */ {{V,1196,0}, {V,1196,1}, {V,1196,2}, {V,1196,4}, {V,1196,5}, {V,1196,6}, {V,1196,7}, {V,1196,9}, {V,1196,11}, {V,1196,12}},
            /* Medium */ {{V,1196,13}, {V,1196,14}, {V,1196,15}, {V,1196,16}, {V,1196,17}, {V,1196,18}, {V,1196,19}, {V,1196,20}, {V,1196,21}, {V,1196,23}, {V,1196,24}, {V,1196,25}},
            /* Hard   */ {{V,1196,26}, {V,1196,27}, {V,1196,28}, {V,1196,29}, {V,1196,30}, {V,1196,31}, {V,1197,0}, {V,1197,1}, {V,1197,2}, {V,1197,3}, {V,1197,4}, {V,1197,5}},
            /* Elite  */ {{V,1197,6}, {V,1197,7}, {V,1197,9}, {V,1197,8}, {V,1197,10}, {V,1197,11}, {V,1197,12}, {V,1197,13}}
        },
        // Desert
        {
            /* Easy   */ {{V,1198,1}, {V,1198,2}, {V,1198,3}, {V,1198,4}, {V,1198,5}, {V,1198,6}, {V,1198,7}, {V,1198,8}, {V,1198,9}, {V,1198,10}, {V,1198,11}},
            /* Medium */ {{V,1198,12}, {V,1198,13}, {V,1198,14}, {V,1198,15}, {V,1198,16}, {V,1198,17}, {V,1198,18}, {V,1198,19}, {V,1198,20}, {V,1198,21}, {V,1198,22}, {V,1198,23}},
            /* Hard   */ {{V,1198,24}, {V,1198,25}, {V,1198,26}, {V,1198,27}, {V,1198,28}, {V,1198,29}, {V,1198,30}, {V,1198,31}, {V,1199,0}, {V,1199,1}},
            /* Elite  */ {{V,1199,2}, {V,1199,4}, {V,1199,5}, {V,1199,6}, {V,1199,7}, {V,1199,8}}
        },
        // Falador
        {
            /* Easy   */ {{V,1186,0}, {V,1186,1}, {V,1186,2}, {V,1186,3}, {V,1186,4}, {V,1186,5}, {V,1186,6}, {V,1186,7}, {V,1186,8}, {V,1186,9}, {V,1186,10}},
            /* Medium */ {{V,1186,11}, {V,1186,12}, {V,1186,13}, {V,1186,14}, {V,1186,15}, {V,1186,16}, {V,1186,17}, {V,1186,18}, {V,1186,20}, {V,1186,21}, {V,1186,22}, {V,1186,23}, {V,1186,24}, {V,1186,25}},
            /* Hard   */ {{V,1186,26}, {V,1186,27}, {V,1186,28}, {V,1186,29}, {V,1186,30}, {V,1186,31}, {V,1187,0}, {V,1187,1}, {V,1187,2}, {V,1187,3}, {V,1187,4}},
            /* Elite  */ {{V,1187,5}, {V,1187,6}, {V,1187,7}, {V,1187,8}, {V,1187,9}, {V,1187,10}}
        },
        // Fremennik
        {
            /* Easy   */ {{V,1184,1}, {V,1184,2}, {V,1184,3}, {V,1184,4}, {V,1184,5}, {V,1184,6}, {V,1184,7}, {V,1184,8}, {V,1184,9}, {V,1184,10}},
            /* Medium */ {{V,1184,11}, {V,1184,12}, {V,1184,13}, {V,1184,14}, {V,1184,15}, {V,1184,17}, {V,1184,18}, {V,1184,19}, {V,1184,20}},
            /* Hard   */ {{V,1184,21}, {V,1184,23}, {V,1184,24}, {V,1184,25}, {V,1184,26}, {V,1184,27}, {V,1184,28}, {V,1184,29}, {V,1184,30}},
            /* Elite  */ {{V,1184,31}, {V,1185,0}, {V,1185,1}, {V,1185,2}, {V,1185,3}, {V,1185,4}}
        },
        // Kandarin
        {
            /* Easy   */ {{V,1178,1}, {V,1178,2}, {V,1178,3}, {V,1178,4}, {V,1178,5}, {V,1178,6}, {V,1178,7}, {V,1178,8}, {V,1178,9}, {V,1178,10}, {V,1178,11}},
            /* Medium */ {{V,1178,12}, {V,1178,13}, {V,1178,14}, {V,1178,15}, {V,1178,16}, {V,1178,17}, {V,1178,18}, {V,1178,19}, {V,1178,20}, {V,1178,21}, {V,1178,22}, {V,1178,23}, {V,1178,24}, {V,1178,25}},
            /* Hard   */ {{V,1178,26}, {V,1178,27}, {V,1178,28}, {V,1178,29}, {V,1178,30}, {V,1178,31}, {V,1179,0}, {V,1179,1}, {V,1179,2}, {V,1179,3}, {V,1179,4}},
            /* Elite  */ {{V,1179,5}, {V,1179,6}, {V,1179,7}, {V,1179,8}, {V,1179,9}, {V,1179,10}, {V,1179,11}}
        },
        // Karamja
        {
            /* Easy   */ {{B,3566,5}, {B,3567,1}, {B,3568,1}, {B,3569,1}, {B,3570,1}, {B,3571,1}, {B,3572,1}, {B,3573,5}, {B,3574,1}, {B,3575,1}},
            /* Medium */ {{B,3579,1}, {B,3580,1}, {B,3581,1}, {B,3582,1}, {B,3583,1}, {B,3584,1}, {B,3596,1}, {B,3586,1}, {B,3587,1}, {B,3588,1}, {B,3589,1}, {B,3590,1}, {B,3591,1}, {B,3592,1}, {B,3593,1}, {B,3594,1}, {B,3595,1}, {B,3597,1}, {B,3585,1}},
            /* Hard   */ {{B,3600,1}, {B,3601,1}, {B,3602,1}, {B,3603,1}, {B,3604,1}, {B,3605,1}, {B,3606,1}, {B,3607,5}, {B,3608,1}, {B,3609,1}},
            /* Elite  */ {{V,1200,1}, {V,1200,2}, {V,1200,3}, {V,1200,4}, {V,1200,5}}
        },
        // Kourend & Kebos
        {
            /* Easy   */ {{V,2085,1}, {V,2085,2}, {V,2085,3}, {V,2085,4}, {V,2085,5}, {V,2085,6}, {V,2085,7}, {V,2085,8}, {V,2085,9}, {V,2085,10}, {V,2085,11}, {V,2085,12}},
            /* Medium */ {{V,2085,25}, {V,2085,13}, {V,2085,14}, {V,2085,15}, {V,2085,21}, {V,2085,16}, {V,2085,17}, {V,2085,18}, {V,2085,19}, {V,2085,22}, {V,2085,20}, {V,2085,23}, {V,2085,24}},
            /* Hard   */ {{V,2085,26}, {V,2085,27}, {V,2085,28}, {V,2085,29}, {V,2085,31}, {V,2085,30}, {V,2086,0}, {V,2086,1}, {V,2086,2}, {V,2086,3}},
            /* Elite  */ {{V,2086,4}, {V,2086,5}, {V,2086,6}, {V,2086,7}, {V,2086,8}, {V,2086,9}, {V,2086,10}, {V,2086,11}}
        },
        // Lumbridge & Draynor
        {
            /* Easy   */ {{V,1194,1}, {V,1194,2}, {V,1194,3}, {V,1194,4}, {V,1194,5}, {V,1194,6}, {V,1194,7}, {V,1194,8}, {V,1194,9}, {V,1194,10}, {V,1194,11}, {V,1194,12}},
            /* Medium */ {{V,1194,13}, {V,1194,14}, {V,1194,15}, {V,1194,16}, {V,1194,17}, {V,1194,18}, {V,1194,19}, {V,1194,20}, {V,1194,21}, {V,1194,22}, {V,1194,23}, {V,1194,24}},
            /* Hard   */ {{V,1194,25}, {V,1194,26}, {V,1194,27}, {V,1194,28}, {V,1194,29}, {V,1194,30}, {V,1194,31}, {V,1195,0}, {V,1195,1}, {V,1195,2}, {V,1195,3}},
            /* Elite  */ {{V,1195,4}, {V,1195,5}, {V,1195,6}, {V,1195,7}, {V,1195,8}, {V,1195,9}}
        },
        // Morytania
        {
            /* Easy   */ {{V,1180,1}, {V,1180,2}, {V,1180,3}, {V,1180,4}, {V,1180,5}, {V,1180,6}, {V,1180,7}, {V,1180,8}, {V,1180,9}, {V,1180,10}, {V,1180,11}},
            /* Medium */ {{V,1180,12}, {V,1180,13}, {V,1180,14}, {V,1180,15}, {V,1180,16}, {V,1180,17}, {V,1180,18}, {V,1180,19}, {V,1180,20}, {V,1180,21}, {V,1180,22}},
            /* Hard   */ {{V,1180,23}, {V,1180,24}, {V,1180,25}, {V,1180,26}, {V,1180,27}, {V,1180,28}, {V,1180,29}, {V,1180,30}, {V,1181,1}, {V,1181,2}},
            /* Elite  */ {{V,1181,3}, {V,1181,4}, {V,1181,5}, {V,1181,6}, {V,1181,7}, {V,1181,8}}
        },
        // Varrock
        {
            /* Easy   */ {{V,1176,1}, {V,1176,2}, {V,1176,3}, {V,1176,4}, {V,1176,5}, {V,1176,6}, {V,1176,7}, {V,1176,8}, {V,1176,9}, {V,1176,10}, {V,1176,11}, {V,1176,12}, {V,1176,13}, {V,1176,14}},
            /* Medium */ {{V,1176,15}, {V,1176,16}, {V,1176,18}, {V,1176,19}, {V,1176,20}, {V,1176,21}, {V,1176,22}, {V,1176,23}, {V,1176,24}, {V,1176,25}, {V,1176,26}, {V,1176,27}, {V,1176,28}},
            /* Hard   */ {{V,1176,29}, {V,1176,30}, {V,1176,31}, {V,1177,0}, {V,1177,1}, {V,1177,2}, {V,1177,3}, {V,1177,4}, {V,1177,5}, {V,1177,6}},
            /* Elite  */ {{V,1177,7}, {V,1177,8}, {V,1177,9}, {V,1177,10}, {V,1177,11}}
        },
        // Western Provinces
        {
            /* Easy   */ {{V,1182,1}, {V,1182,2}, {V,1182,3}, {V,1182,4}, {V,1182,5}, {V,1182,6}, {V,1182,7}, {V,1182,8}, {V,1182,9}, {V,1182,10}, {V,1182,11}},
            /* Medium */ {{V,1182,12}, {V,1182,13}, {V,1182,14}, {V,1182,15}, {V,1182,16}, {V,1182,17}, {V,1182,18}, {V,1182,19}, {V,1182,20}, {V,1182,21}, {V,1182,22}, {V,1182,23}, {V,1182,24}},
            /* Hard   */ {{V,1182,25}, {V,1182,26}, {V,1182,27}, {V,1182,28}, {V,1182,29}, {V,1182,30}, {V,1182,31}, {V,1183,0}, {V,1183,1}, {V,1183,2}, {V,1183,3}, {V,1183,4}, {V,1183,5}},
            /* Elite  */ {{V,1183,6}, {V,1183,7}, {V,1183,8}, {V,1183,9}, {V,1183,12}, {V,1183,13}, {V,1183,14}}
        },
        // Wilderness
        {
            /* Easy   */ {{V,1192,1}, {V,1192,2}, {V,1192,3}, {V,1192,4}, {V,1192,5}, {V,1192,6}, {V,1192,7}, {V,1192,8}, {V,1192,9}, {V,1192,10}, {V,1192,11}, {V,1192,12}},
            /* Medium */ {{V,1192,13}, {V,1192,14}, {V,1192,15}, {V,1192,16}, {V,1192,18}, {V,1192,19}, {V,1192,20}, {V,1192,21}, {V,1192,22}, {V,1192,23}, {V,1192,24}},
            /* Hard   */ {{V,1192,25}, {V,1192,26}, {V,1192,27}, {V,1192,28}, {V,1192,29}, {V,1192,30}, {V,1192,31}, {V,1193,0}, {V,1193,1}, {V,1193,2}},
            /* Elite  */ {{V,1193,3}, {V,1193,5}, {V,1193,7}, {V,1193,8}, {V,1193,9}, {V,1193,10}, {V,1193,11}}
        }
    };

    private DiaryTasks() {}

    /** One character per task in wiki order: '1' done, '0' not done. */
    static String tierBits(Client client, int region, int tier)
    {
        int[][] tasks = TASKS[region][tier];
        StringBuilder sb = new StringBuilder(tasks.length);
        for (int i = 0; i < tasks.length; i++)
        {
            boolean done;
            if (region == 1 && tier == 1 && i == 10)
            {
                // Desert Medium task 11 is stored in two places (Ironman and
                // non-Ironman versions of the task) - WikiSync checks both.
                done = bitSet(client, 1199, 9) || bitSet(client, 1198, 22);
            }
            else if (tasks[i][0] == V)
            {
                done = bitSet(client, tasks[i][1], tasks[i][2]);
            }
            else
            {
                done = client.getVarbitValue(tasks[i][1]) == tasks[i][2];
            }
            sb.append(done ? '1' : '0');
        }
        return sb.toString();
    }

    private static boolean bitSet(Client client, int varp, int bit)
    {
        return (client.getVarpValue(varp) & (1 << bit)) != 0;
    }
}
