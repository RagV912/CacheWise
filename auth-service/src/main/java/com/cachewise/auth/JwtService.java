package com.cachewise.auth;
import java.time.Instant; import java.util.Date; import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import io.jsonwebtoken.Jwts; import io.jsonwebtoken.io.Decoders; import io.jsonwebtoken.security.Keys;
@Service public class JwtService {
 private final SecretKey key; private final long expiration;
 public JwtService(@Value("${cachewise.auth.jwt-secret}") String secret,@Value("${cachewise.auth.expiration-ms:3600000}") long expiration){
  byte[] bytes=Decoders.BASE64.decode(secret); if(bytes.length<32)throw new IllegalArgumentException("JWT secret must decode to at least 32 bytes.");
  if(expiration<60000)throw new IllegalArgumentException("JWT expiration must be at least 60000 ms.");
  key=Keys.hmacShaKeyFor(bytes);this.expiration=expiration;
 }
 public String issue(String username){Instant now=Instant.now();return Jwts.builder().subject(username).issuedAt(Date.from(now)).expiration(Date.from(now.plusMillis(expiration))).signWith(key).compact();}
 public String username(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
 public long expiration(){return expiration;}
}