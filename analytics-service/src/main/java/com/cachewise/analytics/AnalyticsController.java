package com.cachewise.analytics;
import java.util.*; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import io.jsonwebtoken.JwtException;
@RestController @RequestMapping("/api/v1") public class AnalyticsController {
 private final QueryLogRepository logs; private final JwtService jwt;
 public AnalyticsController(QueryLogRepository logs,JwtService jwt){this.logs=logs;this.jwt=jwt;}
 private String owner(String h){try{if(h==null||!h.startsWith("Bearer "))throw new IllegalArgumentException();return jwt.username(h.substring(7));}catch(JwtException|IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid or expired token.");}}
 private String namespace(String n){if(n==null||n.isBlank()||n.length()>128)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid namespace.");return n.trim();}
 @GetMapping("/history") public List<QueryLog> history(@RequestHeader(value="Authorization",required=false) String auth,@RequestParam(defaultValue="default") String namespace){return logs.findTop50ByOwnerUsernameAndNamespaceOrderByCreatedAtDesc(owner(auth),namespace(namespace));}
 @GetMapping("/analytics") public Map<String,Object> analytics(@RequestHeader(value="Authorization",required=false) String auth,@RequestParam(defaultValue="default") String namespace){
  List<QueryLog> rows=logs.findByOwnerUsernameAndNamespace(owner(auth),namespace(namespace));long total=rows.size(),hits=rows.stream().filter(q->"HIT".equals(q.getCacheStatus())).count(),misses=rows.stream().filter(q->"MISS".equals(q.getCacheStatus())).count(),calls=rows.stream().filter(QueryLog::isModelCalled).count();
  return Map.of("namespace",namespace(namespace),"totalQueries",total,"cacheHits",hits,"cacheMisses",misses,"modelCalls",calls,"hitRatePercentage",round(total==0?0:hits*100.0/total),"averageHitLatencyMs",average(rows,"HIT"),"averageMissLatencyMs",average(rows,"MISS"),"overallAverageLatencyMs",average(rows,null));
 }
 private double average(List<QueryLog> rows,String status){return round(rows.stream().filter(q->status==null||status.equals(q.getCacheStatus())).map(QueryLog::getLatencyMs).filter(Objects::nonNull).mapToLong(Long::longValue).average().orElse(0));}
 private double round(double n){return Math.round(n*100.0)/100.0;}
 @GetMapping("/health") public Map<String,String> health(){return Map.of("status","UP","service","analytics");}
}