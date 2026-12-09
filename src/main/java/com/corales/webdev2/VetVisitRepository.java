package com.corales.webdev2;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VetVisitRepository extends JpaRepository<VetVisit, Long> {

    Page<VetVisit> findAllByOrderByVisitAtDesc(Pageable pageable);
}
