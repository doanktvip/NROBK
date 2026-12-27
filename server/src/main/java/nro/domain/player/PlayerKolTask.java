package nro.domain.player;

/**
 * Persisted state mapped 1-1 to {@code nrobakhi_sv1.player.kol_task_data}.
 */
public class PlayerKolTask {

    public int kolQuestStage;
    public int kolVIPQuestStage;
    public long martialArtsTournamentWins;
    public long destronGas70CompletionCount;
    public long dailySuperHardQuestCompletionCount;
    public long bossBabyDefeatParticipationCount;
    public long monsterKillCountAutoTrain;
    public int vipPurchaseCount;

    public PlayerKolTask() {
    }

    public void resetDefaults() {
        this.kolQuestStage = 1;
        this.kolVIPQuestStage = 1;
        this.destronGas70CompletionCount = 0;
        this.martialArtsTournamentWins = 0;
        this.dailySuperHardQuestCompletionCount = 0;
        this.bossBabyDefeatParticipationCount = 0;
        this.monsterKillCountAutoTrain = 0;
    }
}
