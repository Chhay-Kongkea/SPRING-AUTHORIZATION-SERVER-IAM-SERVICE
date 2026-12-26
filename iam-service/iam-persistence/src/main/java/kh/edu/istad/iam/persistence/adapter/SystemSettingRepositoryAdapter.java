package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.SystemSettingRepository;
import kh.edu.istad.iam.domain.result.SystemSettingResult;
import kh.edu.istad.iam.persistence.entity.SystemSettingJpaEntity;
import kh.edu.istad.iam.persistence.repository.SystemSettingJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class SystemSettingRepositoryAdapter implements SystemSettingRepository {
    private final SystemSettingJpaRepository repository;

    public SystemSettingRepositoryAdapter(SystemSettingJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemSettingResult> findAll() {
        return repository.findAllByOrderByCategoryAscKeyAsc().stream()
                .map(this::toResult)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SystemSettingResult> findByKey(String key) {
        return repository.findById(key).map(this::toResult);
    }

    @Override
    public SystemSettingResult update(String key, String value, String updatedBy) {
        SystemSettingJpaEntity entity = repository.findById(key)
                .orElseThrow(() -> new NotFoundDomainException("Setting not found: " + key));
        entity.setValue(value);
        entity.setUpdatedAt(Instant.now());
        entity.setUpdatedBy(updatedBy);
        return toResult(repository.save(entity));
    }

    private SystemSettingResult toResult(SystemSettingJpaEntity entity) {
        return new SystemSettingResult(
                entity.getKey(),
                entity.getCategory(),
                entity.getLabel(),
                entity.getDescription(),
                entity.getValueType(),
                entity.getValue(),
                entity.getDefaultValue(),
                entity.getUpdatedAt(),
                entity.getUpdatedBy()
        );
    }
}
