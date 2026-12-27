package nro.domain.player;

import java.time.LocalDate;
import java.util.List;
import nro.app.Manager;
import nro.db.repository.common.TaskRepository;

/**
 * Player monthly KOL quest progress backed by {@code Manager.KOL_TASKS_TEMPLATE}
 * and {@code Manager.KOL_MONTHLY_BOXES}.
 *
 * @author By Mr Blue
 */
public class KOLProgressData {

    public int kolQuestStage;
    public int kolVIPQuestStage;
    public int destronGas70CompletionCount;
    public int martialArtsTournamentWins;
    public int dailySuperHardQuestCompletionCount;
    public int bossBabyDefeatParticipationCount;
    public long monsterKillCountAutoTrain;

    public KOLProgressData() {
        this.kolQuestStage = 1;
        this.kolVIPQuestStage = 1;
        this.destronGas70CompletionCount = 0;
        this.martialArtsTournamentWins = 0;
        this.dailySuperHardQuestCompletionCount = 0;
        this.bossBabyDefeatParticipationCount = 0;
        this.monsterKillCountAutoTrain = 0;
    }

    public List<TaskRepository.KolTaskTemplate> getTemplates() {
        return Manager.KOL_TASKS_TEMPLATE;
    }

    public TaskRepository.KolTaskTemplate getCurrentTemplate(boolean vip) {
        int stage = vip ? kolVIPQuestStage : kolQuestStage;
        for (TaskRepository.KolTaskTemplate tpl : Manager.KOL_TASKS_TEMPLATE) {
            if (tpl.id() == stage || tpl.sortOrder() == stage) {
                return tpl;
            }
        }
        return null;
    }

    public int getMonthlyBoxItemId(int month, boolean vip) {
        TaskRepository.KolMonthlyBox box = Manager.KOL_MONTHLY_BOXES.get(month);
        if (box == null) {
            return -1;
        }
        return vip ? box.vipBoxItemId() : box.normalBoxItemId();
    }

    public int getCurrentMonthBoxItemId(boolean vip) {
        return getMonthlyBoxItemId(LocalDate.now().getMonthValue(), vip);
    }
}
