package nro.models.task;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author By Mr Blue
 *
 */
public class TaskMain {

    public int id;

    public String code;

    public int index;

    public String name;

    public String detail;

    public List<SubTaskMain> subTasks;

    public List<TaskReward> rewards;

    public long lastTime;

    public TaskMain() {
        this.subTasks = new ArrayList<>();
        this.rewards = new ArrayList<>();
    }

    public TaskMain(TaskMain taskMain) {
        this.id = taskMain.id;
        this.code = taskMain.code;
        this.index = taskMain.index;
        this.name = taskMain.name;
        this.detail = taskMain.detail;
        this.subTasks = new ArrayList<>();
        for (SubTaskMain stm : taskMain.subTasks) {
            this.subTasks.add(new SubTaskMain(stm));
        }
        this.rewards = new ArrayList<>();
        if (taskMain.rewards != null) {
            for (TaskReward r : taskMain.rewards) {
                this.rewards.add(new TaskReward(r.rewardType, r.amount));
            }
        }
    }

    public static class TaskReward {
        public String rewardType;
        public long amount;

        public TaskReward(String rewardType, long amount) {
            this.rewardType = rewardType;
            this.amount = amount;
        }
    }
}
