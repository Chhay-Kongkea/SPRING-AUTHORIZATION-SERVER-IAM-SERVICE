package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.SystemSettingResult;

import java.util.List;
import java.util.Optional;

public interface SystemSettingRepository {
    List<SystemSettingResult> findAll();

    Optional<SystemSettingResult> findByKey(String key);

    SystemSettingResult update(String key, String value, String updatedBy);
}
