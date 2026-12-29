package nro.domain.task;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import nro.app.Manager;
import nro.consts.ConstPlayer;
import nro.domain.player.Player;
import org.junit.jupiter.api.Test;

class MainTaskPresenterTest {

    @Test
    void transformSubTaskTextReplacesMaxCountPowerDamageAndPlanetTerms() {
        Map<Byte, Map<String, String>> savedTerms = new HashMap<>(Manager.PLANET_TERMS);
        try {
            Manager.PLANET_TERMS.put(ConstPlayer.TRAI_DAT, Map.of("elder", "Ông Gôhan"));

            Player player = new Player();
            player.gender = ConstPlayer.TRAI_DAT;

            SubTaskMain stm = new SubTaskMain();
            stm.maxCount = 20;
            stm.rawMaxCount = 20L;
            stm.requiredPower = 25_000L;
            stm.requiredDamage = 1_500L;

            assertEquals("Thu thập đủ 20 đùi gà cho Ông Gôhan.",
                    MainTaskPresenter.gI().transformSubTaskText(player, stm, "Thu thập đủ {max_count} đùi gà cho {elder}."));
            assertEquals("Đạt 25.000 sức mạnh và 1.500 sức đánh",
                    MainTaskPresenter.gI().transformSubTaskText(player, stm, "Đạt {power} sức mạnh và {damage} sức đánh"));
        } finally {
            Manager.PLANET_TERMS.clear();
            Manager.PLANET_TERMS.putAll(savedTerms);
        }
    }

    @Test
    void buildTaskDetailWithRewardsAppendsFormattedRewardsBelowDetail() {
        TaskMain task = new TaskMain();
        task.detail = "Đánh ngã 5 mộc nhân.";
        task.rewards.add(new TaskMain.TaskReward("POWER", 12_000L));
        task.rewards.add(new TaskMain.TaskReward("POTENTIAL", 12_000L));
        task.rewards.add(new TaskMain.TaskReward("GOLD", 450_000L));
        task.rewards.add(new TaskMain.TaskReward("GEM", 45L));
        task.rewards.add(new TaskMain.TaskReward("RUBY", 4L));

        String result = MainTaskPresenter.gI().buildTaskDetailWithRewards(task);
        assertEquals(
                "Đánh ngã 5 mộc nhân.\n\nPhần thưởng:\n+12.000 sức mạnh\n+12.000 tiềm năng\n+450.000 vàng\n+45 ngọc xanh\n+4 hồng ngọc",
                result
        );

        // Không có phần thưởng -> giữ nguyên detail gốc
        TaskMain noRewardTask = new TaskMain();
        noRewardTask.detail = "Chỉ có mô tả";
        assertEquals("Chỉ có mô tả", MainTaskPresenter.gI().buildTaskDetailWithRewards(noRewardTask));
    }
}
