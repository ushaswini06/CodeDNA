package com.codedna.backend.mistake;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MistakeTypeRepository extends JpaRepository<MistakeType, Long> {

    Optional<MistakeType> findByCode(String code);
}

