package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import kh.edu.istad.iam.domain.valueobject.UserId;
import java.util.UUID;

public class RequestAccountDeactivationUseCase {
    private final AccountDeactivationRepository deactivations;
    private final AccountActivityRepository activity;
    private final UserRepository users;
    private final CurrentActorProvider actor;
    public RequestAccountDeactivationUseCase(AccountDeactivationRepository deactivations,
                                             AccountActivityRepository activity,
                                             UserRepository users,
                                             CurrentActorProvider actor) {
        this.deactivations = deactivations; this.activity = activity; this.users = users; this.actor = actor;
    }
    public AccountDeactivationResult execute(UUID userId, String reason) {
        var user = users.findById(new UserId(userId)).orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.disable(actor.getCurrentActor());
        users.save(user);
        var result = deactivations.save(userId, reason == null ? "" : reason.trim());
        activity.save(userId, "DEACTIVATION_REQUESTED", "Account deactivation requested");
        return result;
    }
}
