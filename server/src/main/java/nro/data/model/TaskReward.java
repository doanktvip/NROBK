package nro.data.model;

/**
 * Phần thưởng hoàn thành nhiệm vụ chính (`nrobakhi_common.task_reward`).
 */
public record TaskReward(
        int id,
        int taskMainId,
        String rewardType,
        long amount
) {
}
