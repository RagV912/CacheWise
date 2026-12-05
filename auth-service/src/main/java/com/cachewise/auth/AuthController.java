package com.cachewise.auth;
import java.util.Locale; import java.util.Map;
import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api/v1/auth") public class AuthController {
 private final UserAccountRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 public AuthController(UserAccountRepository users,PasswordEncoder encoder,JwtService jwt){this.users=users;this.encoder=encoder;this.jwt=jwt;}
 @PostMapping("/register") public TokenResponse register(@Valid @RequestBody RegisterRequest r){
  String username=r.username().trim(),email=r.email().trim().toLowerCase(Locale.ROOT);
  if(!r.password().equals(r.confirmPassword()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Passwords do not match.");
  if(users.existsByUsernameIgnoreCase(username))throw new ResponseStatusException(HttpStatus.CONFLICT,"Username already exists.");
  if(users.existsByEmailIgnoreCase(email))throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already exists.");
  UserAccount u=new UserAccount();u.setFullName(r.fullName().trim());u.setUsername(username);u.setEmail(email);u.setPasswordHash(encoder.encode(r.password()));u.setRole("USER");u.setEnabled(true);users.save(u);
  return token(u.getUsername());
 }
 @PostMapping("/login") public TokenResponse login(@Valid @RequestBody LoginRequest r){
  String identity=r.username().trim();
  UserAccount u=users.findByUsernameIgnoreCaseOrEmailIgnoreCase(identity,identity).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username/email or password."));
  if(!u.isEnabled()||!encoder.matches(r.password(),u.getPasswordHash()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid username/email or password.");
  return token(u.getUsername());
 }
 @GetMapping("/me") public Map<String,Object> me(@RequestHeader("Authorization") String header){
  String username;try{if(!header.startsWith("Bearer "))throw new IllegalArgumentException();username=jwt.username(header.substring(7));}catch(Exception e){throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid token.");}
  UserAccount u=users.findByUsernameIgnoreCaseOrEmailIgnoreCase(username,username).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  return Map.of("id",u.getId(),"fullName",u.getFullName(),"username",u.getUsername(),"email",u.getEmail(),"role",u.getRole(),"createdAt",u.getCreatedAt());
 }
 private TokenResponse token(String username){return new TokenResponse(jwt.issue(username),"Bearer",jwt.expiration());}
 public record TokenResponse(String token,String tokenType,long expiresInMs){}
 public record LoginRequest(@NotBlank @Size(max=150) String username,@NotBlank @Size(max=200) String password){}
 public record RegisterRequest(@NotBlank @Size(min=2,max=100) String fullName,@NotBlank @Size(min=3,max=50) @Pattern(regexp="^[A-Za-z0-9._-]+$") String username,@NotBlank @Email @Size(max=150) String email,@NotBlank @Size(min=8,max=72) @Pattern(regexp="^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$") String password,@NotBlank String confirmPassword){}
}