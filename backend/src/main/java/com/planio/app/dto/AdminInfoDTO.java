package com.planio.app.dto;

import lombok.*;

@Data
@AllArgsConstructor
public class AdminInfoDTO {

    private long totalUsers;
    private long totalBoards;
    private long totalTasks;
    private long overdueTasks;
}