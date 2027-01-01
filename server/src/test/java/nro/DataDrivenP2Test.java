package nro;

import com.google.gson.Gson;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.db.repository.common.ItemRepository.CaptionTemplate;
import nro.db.repository.common.TaskRepository.KolTaskTemplate;
import nro.domain.common.Service;
import nro.domain.player.KOLProgressData;
import nro.domain.player.NPoint;
import nro.domain.player.Player;
import nro.network.presenter.PlayerPresenter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataDrivenP2Test {

    @AfterEach
    void cleanup() {
        Manager.CAPTIONS.clear();
    }

    @Test
    void kolProgressDataTracksDynamicTemplatesAndResetsOnNewMonth() {
        List<KolTaskTemplate> templates = List.of(
                new KolTaskTemplate(1, 1, "Side >= Hard", "COMPLETE_TASK", "{\"task_kind\":\"SIDE\",\"min_level\":3}", 30, "[]", "[]", true),
                new KolTaskTemplate(2, 2, "Kill mob", "KILL_MOB", "{}", 50000, "[]", "[]", true),
                new KolTaskTemplate(5, 5, "CDRD >= 50", "CLEAR_DUNGEON", "{\"dungeon\":\"CON_DUONG_RAN_DOC\",\"min_level\":50,\"require_win\":true}", 9, "[]", "[]", true),
                new KolTaskTemplate(6, 6, "World Boss", "KILL_BOSS", "{\"boss_group\":\"WORLD\"}", 15, "[]", "[]", true),
                new KolTaskTemplate(8, 8, "DHVT", "PVP_WIN", "{\"mode\":\"DHVT\"}", 20, "[]", "[]", true),
                new KolTaskTemplate(10, 10, "Side >= Very Hard", "COMPLETE_TASK", "{\"task_kind\":\"SIDE\",\"min_level\":4}", 30, "[]", "[]", true)
        );

        YearMonth dec = YearMonth.of(2026, 12);
        KOLProgressData data = new KOLProgressData();
        data.month = "2026-12";

        data.onObjectiveProgress(templates, "COMPLETE_TASK", Map.of("task_kind", "SIDE", "level", 3), 1, dec);
        assertEquals(1L, data.progressByTaskId.getOrDefault(1, 0L));
        assertEquals(0L, data.progressByTaskId.getOrDefault(10, 0L));

        data.onObjectiveProgress(templates, "COMPLETE_TASK", Map.of("task_kind", "SIDE", "level", 4), 2, dec);
        assertEquals(3L, data.progressByTaskId.getOrDefault(1, 0L));
        assertEquals(2L, data.progressByTaskId.getOrDefault(10, 0L));
        assertEquals(2L, data.dailySuperHardQuestCompletionCount);

        data.onObjectiveProgress(templates, "CLEAR_DUNGEON", Map.of("dungeon", "CON_DUONG_RAN_DOC", "level", 40, "win", true), 1, dec);
        assertEquals(0L, data.progressByTaskId.getOrDefault(5, 0L));

        data.onObjectiveProgress(templates, "CLEAR_DUNGEON", Map.of("dungeon", "CON_DUONG_RAN_DOC", "level", 60, "win", true), 1, dec);
        assertEquals(1L, data.progressByTaskId.getOrDefault(5, 0L));

        data.onObjectiveProgress(templates, "KILL_BOSS", Map.of("boss_group", "WORLD", "boss_id", -65, "boss_code", "BABY"), 1, dec);
        assertEquals(1L, data.progressByTaskId.getOrDefault(6, 0L));
        assertEquals(1L, data.bossBabyDefeatParticipationCount);

        data.onObjectiveProgress(templates, "PVP_WIN", Map.of("mode", "DHVT", "win", true), 3, dec);
        assertEquals(3L, data.progressByTaskId.getOrDefault(8, 0L));

        data.unlockVip();
        data.markClaimed(1, false);
        assertTrue(data.vipUnlocked);
        assertTrue(data.isClaimed(1, false));

        // Rollover to next month resets monthly progress and VIP flag
        YearMonth nextMonth = YearMonth.now().plusMonths(1);
        data.ensureCurrentMonth(nextMonth);
        assertEquals(nextMonth.toString(), data.month);
        assertTrue(data.progressByTaskId.isEmpty());
        assertFalse(data.vipUnlocked);
        assertFalse(data.isClaimed(1, false));
    }

    @Test
    void kolProgressDataDeserializesLegacyJsonSafely() {
        String legacyJson = "{\"kolQuestStage\":3,\"kolVIPQuestStage\":2,\"destronGas70CompletionCount\":4,\"martialArtsTournamentWins\":7,\"dailySuperHardQuestCompletionCount\":5,\"bossBabyDefeatParticipationCount\":2,\"monsterKillCountAutoTrain\":1234}";
        KOLProgressData parsed = new Gson().fromJson(legacyJson, KOLProgressData.class);
        parsed.ensureCurrentMonth(YearMonth.of(2026, 12));

        assertEquals("2026-12", parsed.month);
        assertEquals(3, parsed.kolQuestStage);
        assertEquals(2, parsed.kolVIPQuestStage);
        assertEquals(4L, parsed.destronGas70CompletionCount);
        assertEquals(1234L, parsed.monsterKillCountAutoTrain);
        assertTrue(parsed.claimedNormalIds.contains(1));
        assertTrue(parsed.claimedNormalIds.contains(2));
        assertTrue(parsed.claimedVipIds.contains(1));
    }

    @Test
    void captionsAndLevelReadFromManagerCaptions() {
        Manager.CAPTIONS.clear();
        Manager.CAPTIONS.add(new CaptionTemplate(1, 1000L, "Tân thủ", "Tân thủ", "Tân thủ"));
        Manager.CAPTIONS.add(new CaptionTemplate(2, 3000L, "Tập sự", "Tập sự", "Tập sự"));
        Manager.CAPTIONS.add(new CaptionTemplate(3, 15_000_000L, "Siêu nhân 1", "Siêu Xayda 1", "Siêu Namếc 1"));

        List<String> earth = Service.gI().ListCaption(ConstPlayer.TRAI_DAT);
        List<String> namek = Service.gI().ListCaption(ConstPlayer.NAMEC);
        List<String> saiya = Service.gI().ListCaption(ConstPlayer.XAYDA);

        assertEquals(List.of("Tân thủ", "Tập sự", "Siêu nhân 1"), earth);
        assertEquals(List.of("Tân thủ", "Tập sự", "Siêu Namếc 1"), namek);
        assertEquals(List.of("Tân thủ", "Tập sự", "Siêu Xayda 1"), saiya);

        Player pl = new Player();
        pl.nPoint = new NPoint(pl);
        pl.nPoint.power = 1200L;
        assertEquals(0, PlayerPresenter.gI().getCurrLevel(pl));

        pl.nPoint.power = 3000L;
        assertEquals(1, PlayerPresenter.gI().getCurrLevel(pl));

        pl.nPoint.power = 20_000_000L;
        assertEquals(2, PlayerPresenter.gI().getCurrLevel(pl));
    }
}
