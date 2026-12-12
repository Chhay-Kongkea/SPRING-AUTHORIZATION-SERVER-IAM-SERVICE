package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.command.ConnectedApplicationsQuery;
import kh.edu.istad.iam.domain.command.RevokeConnectedApplicationCommand;
import kh.edu.istad.iam.domain.usecase.GetUserUseCase;
import kh.edu.istad.iam.domain.usecase.ListConnectedApplicationsUseCase;
import kh.edu.istad.iam.domain.usecase.RevokeConnectedApplicationUseCase;
import kh.edu.istad.iam.rest.support.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("isAuthenticated()")
@RequestMapping("/api/me/apps")
public class ConnectedApplicationController {
    private final GetUserUseCase getUser;
    private final ListConnectedApplicationsUseCase list;
    private final RevokeConnectedApplicationUseCase revoke;

    public ConnectedApplicationController(GetUserUseCase getUser,
                                          ListConnectedApplicationsUseCase list,
                                          RevokeConnectedApplicationUseCase revoke) {
        this.getUser = getUser;
        this.list = list;
        this.revoke = revoke;
    }

    @GetMapping
    public List<?> list(@AuthenticationPrincipal Jwt jwt) {
        var userId = CurrentUser.id(jwt);
        var user = getUser.execute(userId);
        return list.execute(new ConnectedApplicationsQuery(user.username(), userId.toString()));
    }

    @DeleteMapping("/{clientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal Jwt jwt, @PathVariable String clientId) {
        var userId = CurrentUser.id(jwt);
        var user = getUser.execute(userId);
        revoke.execute(new RevokeConnectedApplicationCommand(clientId, user.username(), userId.toString()));
    }
}
