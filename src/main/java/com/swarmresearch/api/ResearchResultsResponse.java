package com.swarmresearch.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResearchResultsResponse {
    private String queryId;
    private List<String> verifiedFacts;
    private int totalFindings;
    private String status;
}
