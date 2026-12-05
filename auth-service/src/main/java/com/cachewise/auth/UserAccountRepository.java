package com.cachewise.auth;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UserAccountRepository extends JpaRepository<UserAccount,Long>{
 Optional<UserAccount> findByUsernameIgnoreCaseOrEmailIgnoreCase(String username,String email);
 boolean existsByUsernameIgnoreCase(String username); boolean existsByEmailIgnoreCase(String email);
}