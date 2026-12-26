package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.command.SaveOAuthClientCommand;
import kh.edu.istad.iam.domain.result.OAuthClientResult;
import kh.edu.istad.iam.domain.result.RotatedClientSecretResult;

import java.util.List;
import java.util.Optional;

public interface OAuthClientRepository {
    List<OAuthClientResult> findAll(String search, Boolean enabled);

    Optional<OAuthClientResult> findByClientId(String clientId);

    OAuthClientResult create(SaveOAuthClientCommand command, String actor);

    OAuthClientResult update(String clientId, SaveOAuthClientCommand command, String actor);

    RotatedClientSecretResult rotateSecret(String clientId, String actor);

    OAuthClientResult setEnabled(String clientId, boolean enabled, String actor);

    void deleteByClientId(String clientId);
}
