package com.teach.teach.dto.VO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiConversationVO {
    private Long id;
    private String title;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}