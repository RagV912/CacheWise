package com.cachewise.analytics;
import javax.crypto.SecretKey; import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import io.jsonwebtoken.Jwts; import io.jsonwebtoken.io.Decoders; import io.jsonwebtoken.security.Keys;
@Service public class JwtService {
 private final SecretKey key;
 public JwtService(@Value("${cachewise.auth.jwt-secret}") String secret){byte[] b=Decoders.BASE64.decode(secret);if(b.length<32)throw new IllegalArgumentException("JWT secret must decode to at least 32 bytes.");key=Keys.hmacShaKeyFor(b);}
 public String username(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
}