package com.cachewise.analytics;
import java.util.List; import org.springframework.data.jpa.repository.JpaRepository;
public interface QueryLogRepository extends JpaRepository<QueryLog,Long>{
 List<QueryLog> findTop50ByOwnerUsernameAndNamespaceOrderByCreatedAtDesc(String owner,String namespace);
 List<QueryLog> findByOwnerUsernameAndNamespace(String owner,String namespace);
}