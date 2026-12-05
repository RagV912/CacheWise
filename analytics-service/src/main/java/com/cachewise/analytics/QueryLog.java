package com.cachewise.analytics;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity @Table(name="query_logs") public class QueryLog {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=128) private String namespace;
 @JsonIgnore @Column(name="owner_username",length=50) private String ownerUsername;
 @Column(nullable=false,length=2000) private String prompt;
 @Column(columnDefinition="TEXT") private String answer;
 @Column(nullable=false,length=20) private String cacheStatus;
 private Double similarityScore; private Long latencyMs; private boolean modelCalled;
 @Column(length=50) private String provider;
 private Long inputTokens; private Long outputTokens; private Long totalTokens; private LocalDateTime createdAt;
 @PrePersist void onCreate(){createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public String getNamespace(){return namespace;} public String getPrompt(){return prompt;}
 public String getAnswer(){return answer;} public String getCacheStatus(){return cacheStatus;} public Double getSimilarityScore(){return similarityScore;}
 public Long getLatencyMs(){return latencyMs;} public boolean isModelCalled(){return modelCalled;} public String getProvider(){return provider;}
 public Long getInputTokens(){return inputTokens;} public Long getOutputTokens(){return outputTokens;} public Long getTotalTokens(){return totalTokens;}
 public LocalDateTime getCreatedAt(){return createdAt;} public String getOwnerUsername(){return ownerUsername;}
 public void setNamespace(String v){namespace=v;} public void setOwnerUsername(String v){ownerUsername=v;} public void setPrompt(String v){prompt=v;}
 public void setAnswer(String v){answer=v;} public void setCacheStatus(String v){cacheStatus=v;} public void setSimilarityScore(Double v){similarityScore=v;}
 public void setLatencyMs(Long v){latencyMs=v;} public void setModelCalled(boolean v){modelCalled=v;} public void setProvider(String v){provider=v;}
 public void setInputTokens(Long v){inputTokens=v;} public void setOutputTokens(Long v){outputTokens=v;} public void setTotalTokens(Long v){totalTokens=v;}
}