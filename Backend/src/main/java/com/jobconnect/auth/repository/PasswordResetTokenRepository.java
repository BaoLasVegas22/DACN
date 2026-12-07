package com.jobconnect.auth.repository;
import com.jobconnect.auth.entity.PasswordResetToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, String> { Optional<PasswordResetToken> findByTokenHash(String tokenHash); }
