package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
    
    boolean existsByEmail(String email);
}