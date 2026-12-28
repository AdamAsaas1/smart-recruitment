package com.smartrecruitment.candidate.dto;

import com.smartrecruitment.candidate.entity.CvDocument;
import java.time.Instant;

public record CvDto(Long id, String fileName, Instant uploadedAt, boolean submitted) {

    public static CvDto from(CvDocument cv) {
        return new CvDto(cv.getId(), cv.getFileName(), cv.getUploadedAt(), cv.isSubmitted());
    }
}
