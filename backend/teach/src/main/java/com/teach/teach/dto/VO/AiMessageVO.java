package com.teach.teach.dto.VO;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiMessageVO {
    private Long id;
    private String role;
    private String content;
    private LocalDateTime createdAt;
}
