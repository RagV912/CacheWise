package com.cachewise.analytics;
import java.util.*; import java.nio.charset.StandardCharsets; import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import io.jsonwebtoken.JwtException;
@RestController @RequestMapping("/api/v1") public class AnalyticsController {
 private final QueryLogRepository logs; private final JwtService jwt; private final String internalKey;
 public AnalyticsController(QueryLogRepository logs,JwtService jwt,@Value("${cachewise.internal-service-key}") String internalKey){this.logs=logs;this.jwt=jwt;this.internalKey=internalKey;}
 private String owner(String h){try{if(h==null||!h.startsWith("Bearer "))throw new IllegalArgumentException();return jwt.username(h.substring(7));}catch(JwtException|IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid or expired token.");}}
 private String namespace(String n){if(n==null||n.isBlank()||n.length()>128)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid namespace.");return n.trim();}
 @PostMapping("/internal/query-logs") public ResponseEntity<Void> ingest(@RequestHeader(value="X-Internal-Service-Key",required=false) String supplied,@RequestBody QueryLogEvent event){
  if(supplied==null||!MessageDigest.isEqual(internalKey.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8)))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Forbidden");
  if(event==null||event.ownerUsername()==null||event.ownerUsername().isBlank()||event.ownerUsername().length()>50||event.prompt()==null||event.prompt().isBlank()||event.prompt().length()>2000||event.namespace()==null||event.namespace().isBlank()||event.namespace().length()>128||event.cacheStatus()==null||!Set.of("HIT","MISS").contains(event.cacheStatus()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid query log event");
  QueryLog row=new QueryLog();row.setOwnerUsername(event.ownerUsername());row.setNamespace(event.namespace());row.setPrompt(event.prompt());row.setAnswer(event.answer());row.setCacheStatus(event.cacheStatus());row.setSimilarityScore(event.similarityScore());row.setLatencyMs(event.latencyMs());row.setModelCalled(event.modelCalled());row.setProvider(event.provider());row.setInputTokens(event.inputTokens());row.setOutputTokens(event.outputTokens());row.setTotalTokens(event.totalTokens());logs.save(row);
  return ResponseEntity.accepted().build();
 }
 @GetMapping("/history") public List<QueryLog> history(@RequestHeader(value="Authorization",required=false) String auth,@RequestParam(defaultValue="default") String namespace){return logs.findTop50ByOwnerUsernameAndNamespaceOrderByCreatedAtDesc(owner(auth),namespace(namespace));}
 @GetMapping("/analytics") public Map<String,Object> analytics(@RequestHeader(value="Authorization",required=false) String auth,@RequestParam(defaultValue="default") String namespace){
  List<QueryLog> rows=logs.findByOwnerUsernameAndNamespace(owner(auth),namespace(namespace));long total=rows.size(),hits=rows.stream().filter(q->"HIT".equals(q.getCacheStatus())).count(),misses=rows.stream().filter(q->"MISS".equals(q.getCacheStatus())).count(),calls=rows.stream().filter(QueryLog::isModelCalled).count();
  return Map.of("namespace",namespace(namespace),"totalQueries",total,"cacheHits",hits,"cacheMisses",misses,"modelCalls",calls,"hitRatePercentage",round(total==0?0:hits*100.0/total),"averageHitLatencyMs",average(rows,"HIT"),"averageMissLatencyMs",average(rows,"MISS"),"overallAverageLatencyMs",average(rows,null));
 }
 private double average(List<QueryLog> rows,String status){return round(rows.stream().filter(q->status==null||status.equals(q.getCacheStatus())).map(QueryLog::getLatencyMs).filter(Objects::nonNull).mapToLong(Long::longValue).average().orElse(0));}
 private double round(double n){return Math.round(n*100.0)/100.0;}
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP","service","analytics");}
 public record QueryLogEvent(String ownerUsername,String namespace,String prompt,String answer,String cacheStatus,Double similarityScore,Long latencyMs,boolean modelCalled,String provider,Long inputTokens,Long outputTokens,Long totalTokens){}
}