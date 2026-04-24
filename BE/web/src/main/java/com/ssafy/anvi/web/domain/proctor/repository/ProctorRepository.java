package com.ssafy.anvi.web.domain.proctor.repository;

import com.ssafy.anvi.web.domain.proctor.entity.Proctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProctorRepository extends JpaRepository<Proctor, Integer> {

    Optional<Proctor> findByEmailAndDeletedFalse(String email);

    Optional<Proctor> findByIdAndDeletedFalse(Integer id);

    boolean existsByEmailAndDeletedFalse(String email);
}
