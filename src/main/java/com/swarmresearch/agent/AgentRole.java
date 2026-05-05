package com.swarmresearch.agent;

public enum AgentRole {
    PROSPECTOR_ACADEMIC("prospector-academic.txt", "Prospector: Academic Research"),
    PROSPECTOR_SOCIAL("prospector-social.txt", "Prospector: Social & News"),
    PROSPECTOR_TECHNICAL("prospector-technical.txt", "Prospector: Technical Deep-Dive"),
    SKEPTIC_LOGICAL("skeptic-logical.txt", "Skeptic: Logical Verification");

    private final String promptFileName;
    private final String displayName;

    AgentRole(String promptFileName, String displayName) {
        this.promptFileName = promptFileName;
        this.displayName = displayName;
    }

    public String getPromptFileName() {
        return promptFileName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
