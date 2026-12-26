package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.SystemSettingJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SystemSettingJpaRepository extends JpaRepository<SystemSettingJpaEntity, String> {
    List<SystemSettingJpaEntity> findAllByOrderByCategoryAscKeyAsc();
}
