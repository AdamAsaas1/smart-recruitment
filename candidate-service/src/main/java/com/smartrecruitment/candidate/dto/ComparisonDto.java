package com.smartrecruitment.candidate.dto;

import java.util.List;

/** comparable = false si l'offre ou la méthode a changé : il faut relancer les deux analyses. */
public record ComparisonDto(AnalysisDto before, AnalysisDto after, boolean comparable,
                            List<Change> documented, List<Change> remaining, List<Change> lost) {

    public record Change(String label, String before, String after) {}
}
