package com.swarmresearch.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HumanReviewResponse {
    private String queryId;
    private List<Map<String, Object>> challenges;
    private Double adversarialScore;
}
