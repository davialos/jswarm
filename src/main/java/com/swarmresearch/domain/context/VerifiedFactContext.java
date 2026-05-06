package com.swarmresearch.domain.context;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifiedFactContext {
    private String id;
    private String content;
    private List<String> evidenceIds;
    private double confidence;
    private String reviewerNotes;
    private LocalDateTime verifiedAt;
}
