package com.teach.teach.dto.SubjectDTO;

import java.io.Serializable;

public record SubjectDTO(
        Long id,
        String subjectName,
        String subjectCode,
        String description
) implements Serializable {
}
