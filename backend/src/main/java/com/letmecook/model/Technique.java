package com.letmecook.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class Technique {
    private String id;
    private String name;
    private String definition;

    @JsonProperty("how_to")
    private List<String> howTo = new ArrayList<>();

    @JsonProperty("why_its_done")
    private String whyItsDone;

    @JsonProperty("common_mistakes")
    private List<String> commonMistakes = new ArrayList<>();

    @JsonProperty("used_in")
    private List<String> usedIn = new ArrayList<>();

    @JsonProperty("related_techniques")
    private List<String> relatedTechniques = new ArrayList<>();

    public Technique() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDefinition() { return definition; }
    public void setDefinition(String definition) { this.definition = definition; }

    public List<String> getHowTo() { return howTo; }
    public void setHowTo(List<String> howTo) { this.howTo = howTo != null ? howTo : new ArrayList<>(); }

    public String getWhyItsDone() { return whyItsDone; }
    public void setWhyItsDone(String whyItsDone) { this.whyItsDone = whyItsDone; }

    public List<String> getCommonMistakes() { return commonMistakes; }
    public void setCommonMistakes(List<String> commonMistakes) { this.commonMistakes = commonMistakes != null ? commonMistakes : new ArrayList<>(); }

    public List<String> getUsedIn() { return usedIn; }
    public void setUsedIn(List<String> usedIn) { this.usedIn = usedIn != null ? usedIn : new ArrayList<>(); }

    public List<String> getRelatedTechniques() { return relatedTechniques; }
    public void setRelatedTechniques(List<String> relatedTechniques) { this.relatedTechniques = relatedTechniques != null ? relatedTechniques : new ArrayList<>(); }
}
