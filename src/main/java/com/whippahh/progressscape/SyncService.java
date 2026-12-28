package com.whippahh.progressscape;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.Varbits;
import net.runelite.api.gameval.VarPlayerID;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Singleton
public class SyncService
{
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final String SUPABASE_URL = "https://hbfnvijfjboxhamjmlhm.supabase.co";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImhiZm52aWpmamJveGhhbWptbGhtIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzM0NjcwNDYsImV4cCI6MjA4OTA0MzA0Nn0.wg9Ho_rZBXqH7ulFkT4p1pAamC5bpBDTRXI75_rCPAY";

    // Account type is VARBIT 1777 (RuneLite's Varbits.ACCOUNT_TYPE), not VarPlayer 1777.
    // Reading the VarPlayer always returned 0, so every account synced as NORMAL.
    private static final int ACCOUNT_TYPE_VARBIT = 1777;

    // ── Combat Achievements ─────────────────────────────────────────────
    // Completion is stored as one bit per task across 20 sequential
    // VarPlayers, 32 tasks per varp. The bit a task uses is NOT its position
    // in any list we maintain — it is an id Jagex stores on that task's
    // struct in the game cache (param 1306).
    //
    // The previous implementation assumed a hand-authored 637-entry enum's
    // declaration order matched those ids. It doesn't, so completions were
    // read from the wrong bits — which is why e.g. Barrows tasks came back
    // missing despite being done.
    //
    // Instead, walk the game's own per-tier enums (each lists that tier's
    // task struct ids) and read the real id and name straight off each
    // struct. No hand-maintained task list, no ordering assumption, and new
    // tasks Jagex adds are picked up without a plugin update. Approach
    // confirmed against the open-source cdfisher/ca-export plugin.
    //
    // Must run on the client thread — sync() is already called from there.
    private static final int[] CA_TIER_ENUMS = { 3981, 3982, 3983, 3984, 3985, 3986 };
    private static final int CA_PARAM_TASK_ID = 1306;
    private static final int CA_PARAM_TASK_NAME = 1308;
    private static final int[] CA_TASK_VARPS = {
            VarPlayerID.CA_TASK_COMPLETED_0,  VarPlayerID.CA_TASK_COMPLETED_1,
            VarPlayerID.CA_TASK_COMPLETED_2,  VarPlayerID.CA_TASK_COMPLETED_3,
            VarPlayerID.CA_TASK_COMPLETED_4,  VarPlayerID.CA_TASK_COMPLETED_5,
            VarPlayerID.CA_TASK_COMPLETED_6,  VarPlayerID.CA_TASK_COMPLETED_7,
            VarPlayerID.CA_TASK_COMPLETED_8,  VarPlayerID.CA_TASK_COMPLETED_9,
            VarPlayerID.CA_TASK_COMPLETED_10, VarPlayerID.CA_TASK_COMPLETED_11,
            VarPlayerID.CA_TASK_COMPLETED_12, VarPlayerID.CA_TASK_COMPLETED_13,
            VarPlayerID.CA_TASK_COMPLETED_14, VarPlayerID.CA_TASK_COMPLETED_15,
            VarPlayerID.CA_TASK_COMPLETED_16, VarPlayerID.CA_TASK_COMPLETED_17,
            VarPlayerID.CA_TASK_COMPLETED_18, VarPlayerID.CA_TASK_COMPLETED_19,
    };

    // Same public endpoint RuneLite's own Hiscore panel queries.
    private static final String HISCORE_URL = "https://secure.runescape.com/m=hiscore_oldschool/index_lite.json";

    @Inject
    private OkHttpClient httpClient;

    @Inject
    private Gson gson;

    // Populated by ProgressScapePlugin's clientscript-4100 listener as
    // collection log item slots get built (whether from natural browsing or
    // the search-all burst triggered by the Sync button). Never cleared, so
    // it only grows across the client session — repeated syncs accumulate.
    private final Set<String> collectionLogObtained = ConcurrentHashMap.newKeySet();
    // Item ids of the same captures. Several log slots share one in-game name (all the
    // chompy bird hats, ancient pages, decorative armour...), so the site needs the id.
    private final Set<Integer> collectionLogIds = ConcurrentHashMap.newKeySet();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // The exact JSON last accepted by the players table. Each upsert rewrites
    // every column — all quests, all diaries, every CA name, every boss KC —
    // so an unchanged re-send costs a full row rewrite, a dead tuple, TOAST
    // churn and the autovacuum to clean it up, for nothing. Most syncs send
    // byte-identical data, so comparing first skips the write entirely.
    private String lastPlayersPayload = null;

    /** Called on logout — captured items belong to the account that was logged in. */
    public void clearCollectionLog()
    {
        collectionLogObtained.clear();
        collectionLogIds.clear();
    }

    public void recordCollectionLogItem(int itemId, String rawName)
    {
        if (rawName == null || rawName.isEmpty()) return;
        // On free-to-play worlds the client adds " (Members)" to members item names
        String clean = rawName.replaceAll("<[^>]+>", "").replaceAll(" \\(Members\\)$", "").trim();
        if (clean.isEmpty()) return;
        collectionLogIds.add(itemId);
        if (collectionLogObtained.add(clean))
        {
            log.debug("Collection log item captured: {}", clean);
        }
    }

    public void sync(String username, boolean includeCollectionLog,
                     Client client, ProgressScapePanel panel)
    {
        JsonObject quests = new JsonObject();
        for (Quest quest : Quest.values())
        {
            QuestState state = quest.getState(client);
            quests.addProperty(quest.getName(), state.name());
        }

        JsonObject diaries = buildDiaries(client);

        JsonArray caCompleted = buildCombatAchievements(client);

        // The hiscores are added on the background thread in sendToSupabase()
        Map<String, Integer> gameKills = BossKills.read(client);

        JsonObject collectionLog = null;
        if (includeCollectionLog)
        {
            if (collectionLogObtained.isEmpty())
            {
                panel.setStatus("No collection log items captured — try again");
                return;
            }
            JsonArray obtained = new JsonArray();
            for (String name : collectionLogObtained)
            {
                obtained.add(name);
            }
            collectionLog = new JsonObject();
            collectionLog.add("All", obtained);
            JsonArray ids = new JsonArray();
            for (Integer id : collectionLogIds)
            {
                ids.add(id);
            }
            collectionLog.add("ids", ids);
        }

        int accountTypeId = client.getVarbitValue(ACCOUNT_TYPE_VARBIT);
        String accountType = accountTypeFromId(accountTypeId);

        JsonObject payload = new JsonObject();
        payload.addProperty("username", username);
        payload.addProperty("account_type", accountType);
        payload.add("quests", quests);
        payload.add("diaries", diaries);
        payload.add("ca_completed", caCompleted);
        // Exact XP per skill. The database keeps one snapshot of this per player per day
        // (player_daily) for the XP-over-time graphs on My Stats.
        JsonObject xp = new JsonObject();
        for (Skill skill : Skill.values())
        {
            if ("Overall".equals(skill.getName())) continue;
            xp.addProperty(skill.getName(), client.getSkillExperience(skill));
        }
        // Every account has at least level 10 Hitpoints (1,154 xp). Less means the client hasn't
        // received its stats yet, and zeros must not be saved as this player's XP.
        if (client.getSkillExperience(Skill.HITPOINTS) >= 1154)
        {
            payload.add("xp", xp);
        }
        // NOTE: "bosses" is intentionally not added here — sendToSupabase
        // adds it after merging a hiscores lookup (a network call, so it
        // belongs on the background thread) with gameKills.

        final JsonObject finalCL = collectionLog;
        executor.submit(() -> sendToSupabase(payload, finalCL, gameKills, panel));
    }

    private void sendToSupabase(JsonObject payload, JsonObject collectionLog,
                                Map<String, Integer> gameKills, ProgressScapePanel panel)
    {
        try
        {
            String username = payload.get("username").getAsString();

            // The hiscores add what the game doesn't give us (clues, Doom of
            // Mokhaiotl), but lag behind and leave out unranked players. Kill
            // counts only go up, so the highest number for each boss is right.
            // If the lookup fails, "bosses" is left out so the database keeps
            // what it already has instead of losing those extras.
            JsonObject bosses = fetchHiscoreBosses(username);
            if (bosses != null)
            {
                for (Map.Entry<String, Integer> entry : gameKills.entrySet())
                {
                    JsonElement ranked = bosses.get(entry.getKey());
                    if (ranked == null || ranked.getAsInt() < entry.getValue())
                    {
                        log.debug("KC {}: game {}, hiscores {}", entry.getKey(), entry.getValue(), ranked);
                        bosses.addProperty(entry.getKey(), entry.getValue());
                    }
                }
                if (bosses.size() > 0)
                {
                    payload.add("bosses", bosses);
                }
            }

            String payloadJson = gson.toJson(payload);
            boolean playersUnchanged = payloadJson.equals(lastPlayersPayload);

            if (playersUnchanged && collectionLog == null)
            {
                // Nothing to say and nothing else to send — don't touch the DB.
                log.debug("ProgressScape: player data unchanged, skipping write");
                panel.setStatus("Already up to date");
                return;
            }

            if (!playersUnchanged)
            {
                Request playerRequest = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/players?on_conflict=username")
                        .header("apikey", SUPABASE_KEY)
                        .header("Authorization", "Bearer " + SUPABASE_KEY)
                        .header("Content-Type", "application/json")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(RequestBody.create(JSON, payloadJson))
                        .build();

                try (Response response = httpClient.newCall(playerRequest).execute())
                {
                    if (!response.isSuccessful())
                    {
                        log.warn("ProgressScape player sync failed: {}", response.code());
                        panel.setStatus("Sync failed (" + response.code() + ")");
                        return;
                    }
                }
                // Only remember it once the server has actually accepted it.
                lastPlayersPayload = payloadJson;
            }

            if (collectionLog != null)
            {
                JsonObject clPayload = new JsonObject();
                clPayload.addProperty("username", username);
                clPayload.add("log_data", collectionLog);

                Request clRequest = new Request.Builder()
                        .url(SUPABASE_URL + "/rest/v1/collection_log?on_conflict=username")
                        .header("apikey", SUPABASE_KEY)
                        .header("Authorization", "Bearer " + SUPABASE_KEY)
                        .header("Content-Type", "application/json")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(RequestBody.create(JSON, gson.toJson(clPayload)))
                        .build();

                try (Response response = httpClient.newCall(clRequest).execute())
                {
                    if (!response.isSuccessful())
                    {
                        log.warn("Collection log sync failed: {}", response.code());
                        panel.setStatus("Collection log failed (" + response.code() + ")");
                        return;
                    }
                }
                panel.setStatus("Collection log synced! (" + collectionLogObtained.size() + " items)");
            }
            else
            {
                panel.setStatus("Synced!");
            }

            log.debug("ProgressScape sync OK for {}", username);
        }
        catch (IOException e)
        {
            log.warn("ProgressScape sync error", e);
            panel.setStatus("Sync error — check connection");
        }
    }

    /**
     * Queries the public OSRS hiscores (the same endpoint RuneLite's own
     * Hiscore panel uses) for every ranked activity's score. This includes
     * bosses and raids, but also clue scrolls, minigames, league points etc.
     * — we don't filter those out here; the website only acts on names it
     * recognizes as bosses, so any extra non-boss entries are harmless.
     * Returns null when the lookup didn't work. A 404 is a real answer: the
     * player isn't on the hiscores, so the list is empty.
     */
    private JsonObject fetchHiscoreBosses(String username)
    {
        JsonObject bosses = new JsonObject();
        try
        {
            String url = HISCORE_URL + "?player=" + URLEncoder.encode(username, "UTF-8");
            Request request = new Request.Builder().url(url).build();
            try (Response response = httpClient.newCall(request).execute())
            {
                if (response.code() == 404)
                {
                    return bosses;
                }
                if (!response.isSuccessful() || response.body() == null)
                {
                    log.debug("Hiscore lookup failed for {}: {}", username, response.code());
                    return null;
                }
                JsonObject root = gson.fromJson(response.body().string(), JsonObject.class);
                JsonArray activities = (root != null) ? root.getAsJsonArray("activities") : null;
                if (activities == null) return null;

                for (JsonElement el : activities)
                {
                    JsonObject activity = el.getAsJsonObject();
                    String name = activity.get("name").getAsString();
                    int score = activity.get("score").getAsInt();
                    // score is -1 when unranked (never done, or below the
                    // hiscore cutoff) — only forward entries actually ranked.
                    if (score >= 0)
                    {
                        bosses.addProperty(name, score);
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.warn("Hiscore boss lookup failed for {}", username, e);
            return null;
        }
        return bosses;
    }

    private JsonArray buildCombatAchievements(Client client)
    {
        JsonArray completed = new JsonArray();
        for (int enumId : CA_TIER_ENUMS)
        {
            var tierEnum = client.getEnum(enumId);
            if (tierEnum == null) continue;

            for (int structId : tierEnum.getIntVals())
            {
                var struct = client.getStructComposition(structId);
                if (struct == null) continue;

                String name = struct.getStringValue(CA_PARAM_TASK_NAME);
                if (name == null || name.isEmpty()) continue;

                // The task's real bit index, straight from the cache.
                int id = struct.getIntValue(CA_PARAM_TASK_ID);
                if (id < 0) continue;

                int varpIndex = id / 32;
                if (varpIndex >= CA_TASK_VARPS.length) continue;

                if ((client.getVarpValue(CA_TASK_VARPS[varpIndex]) & (1 << (id % 32))) != 0)
                {
                    completed.add(name);
                }
            }
        }
        return completed;
    }

    private JsonObject buildDiaries(Client client)
    {
        JsonObject diaries = new JsonObject();

        int[][] diaryVarbits = {
                { Varbits.DIARY_ARDOUGNE_EASY,   Varbits.DIARY_ARDOUGNE_MEDIUM,   Varbits.DIARY_ARDOUGNE_HARD,   Varbits.DIARY_ARDOUGNE_ELITE },
                { Varbits.DIARY_DESERT_EASY,     Varbits.DIARY_DESERT_MEDIUM,     Varbits.DIARY_DESERT_HARD,     Varbits.DIARY_DESERT_ELITE },
                { Varbits.DIARY_FALADOR_EASY,    Varbits.DIARY_FALADOR_MEDIUM,    Varbits.DIARY_FALADOR_HARD,    Varbits.DIARY_FALADOR_ELITE },
                { Varbits.DIARY_FREMENNIK_EASY,  Varbits.DIARY_FREMENNIK_MEDIUM,  Varbits.DIARY_FREMENNIK_HARD,  Varbits.DIARY_FREMENNIK_ELITE },
                { Varbits.DIARY_KANDARIN_EASY,   Varbits.DIARY_KANDARIN_MEDIUM,   Varbits.DIARY_KANDARIN_HARD,   Varbits.DIARY_KANDARIN_ELITE },
                // Karamja Easy/Medium/Hard predate the other diaries: Varbits.DIARY_KARAMJA_* is not 1 when
                // they are done (every player with Karamja Elite synced as false for all three).
                // These are the ids WikiSync uses, which are.
                { 3577, 3598, 3610, Varbits.DIARY_KARAMJA_ELITE },
                { Varbits.DIARY_KOUREND_EASY,    Varbits.DIARY_KOUREND_MEDIUM,    Varbits.DIARY_KOUREND_HARD,    Varbits.DIARY_KOUREND_ELITE },
                { Varbits.DIARY_LUMBRIDGE_EASY,  Varbits.DIARY_LUMBRIDGE_MEDIUM,  Varbits.DIARY_LUMBRIDGE_HARD,  Varbits.DIARY_LUMBRIDGE_ELITE },
                { Varbits.DIARY_MORYTANIA_EASY,  Varbits.DIARY_MORYTANIA_MEDIUM,  Varbits.DIARY_MORYTANIA_HARD,  Varbits.DIARY_MORYTANIA_ELITE },
                { Varbits.DIARY_VARROCK_EASY,    Varbits.DIARY_VARROCK_MEDIUM,    Varbits.DIARY_VARROCK_HARD,    Varbits.DIARY_VARROCK_ELITE },
                { Varbits.DIARY_WESTERN_EASY,    Varbits.DIARY_WESTERN_MEDIUM,    Varbits.DIARY_WESTERN_HARD,    Varbits.DIARY_WESTERN_ELITE },
                { Varbits.DIARY_WILDERNESS_EASY, Varbits.DIARY_WILDERNESS_MEDIUM, Varbits.DIARY_WILDERNESS_HARD, Varbits.DIARY_WILDERNESS_ELITE },
        };

        String[] diaryNames = {
                "Ardougne", "Desert", "Falador", "Fremennik", "Kandarin",
                "Karamja", "Kourend & Kebos", "Lumbridge & Draynor",
                "Morytania", "Varrock", "Western Provinces", "Wilderness"
        };

        for (int i = 0; i < diaryNames.length; i++)
        {
            JsonObject tiers = new JsonObject();
            // Per-task progress: one '1'/'0' per task, in OSRS Wiki task order.
            // Older site code only reads easy/medium/hard/elite, so this extra key is safe.
            JsonObject tasks = new JsonObject();
            for (int t = 0; t < DiaryTasks.TIERS.length; t++)
            {
                String bits = DiaryTasks.tierBits(client, i, t);
                tasks.addProperty(DiaryTasks.TIERS[t], bits);
                // Done when the game says so, or when every task in the tier is done
                tiers.addProperty(DiaryTasks.TIERS[t],
                        client.getVarbitValue(diaryVarbits[i][t]) == 1 || bits.indexOf('0') < 0);
            }
            tiers.add("tasks", tasks);
            diaries.add(diaryNames[i], tiers);
        }

        return diaries;
    }

    private String accountTypeFromId(int id)
    {
        switch (id)
        {
            // Values per RuneLite's Varbits.ACCOUNT_TYPE docs (note 2 = ultimate, 3 = hardcore)
            case 1:  return "IRONMAN";
            case 2:  return "ULTIMATE_IRONMAN";
            case 3:  return "HARDCORE_IRONMAN";
            case 4:  return "GROUP_IRONMAN";
            case 5:  return "HARDCORE_GROUP_IRONMAN";
            case 6:  return "UNRANKED_GROUP_IRONMAN";
            default: return "NORMAL";
        }
    }
}
