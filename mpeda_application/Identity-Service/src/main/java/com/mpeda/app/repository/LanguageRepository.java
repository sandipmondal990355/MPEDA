package com.mpeda.app.repository;

import com.mpeda.app.entity.Language;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LanguageRepository extends JpaRepository<Language, UUID> {

    Optional<Language> findByCode(String code);

    Optional<Language> findByCodeIgnoreCase(String code);

    List<Language> findByIsActiveTrue();

    boolean existsByCode(String code);
}
