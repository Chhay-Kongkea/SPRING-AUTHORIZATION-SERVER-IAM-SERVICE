package kh.edu.istad.iam.domain.port.out;

public interface CurrentActorProvider {

    String getCurrentActor();

    default String getCurrentActorUsername() {
        return getCurrentActor();
    }

    default boolean hasAuthority(String authority) {
        return "system".equals(getCurrentActor());
    }

    default boolean isSystemActor() {
        return "system".equals(getCurrentActor());
    }
}