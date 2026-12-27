package nro.data.model;

import java.util.List;

/**
 * Nhiệm vụ chính (`nrobakhi_common.task_main_template`) kèm danh sách bước con đã sắp theo `step ASC`.
 */
public record TaskMainTemplate(
        int id,
        String code,
        String name,
        String detail,
        boolean active,
        List<TaskSubTemplate> subTasks
) {
    public TaskMainTemplate {
        subTasks = subTasks != null ? List.copyOf(subTasks) : List.of();
    }
}
