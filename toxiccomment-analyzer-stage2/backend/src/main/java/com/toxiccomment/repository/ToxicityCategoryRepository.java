package com.toxiccomment.repository;

import com.toxiccomment.entity.ToxicityCategory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ToxicityCategoryRepository extends JpaRepository<ToxicityCategory, Long> {
    Optional<ToxicityCategory> findByCode(String code);
}
