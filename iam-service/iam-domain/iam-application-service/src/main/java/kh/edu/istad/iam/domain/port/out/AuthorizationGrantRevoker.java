package kh.edu.istad.iam.domain.port.out;

public interface AuthorizationGrantRevoker {
    void revoke(String authorizationId);
}
