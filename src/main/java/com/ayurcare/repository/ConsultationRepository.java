package com.ayurcare.repository;

import com.ayurcare.entity.Consultation;
import com.ayurcare.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
	List<Consultation> findByUserOrderBySubmittedAtDesc(User user);


	@Query("SELECT c FROM Consultation c LEFT JOIN FETCH c.user ORDER BY c.submittedAt DESC")
	List<Consultation> findAllWithUserOrderBySubmittedAtDesc();

	long countByUser(User user);
}
