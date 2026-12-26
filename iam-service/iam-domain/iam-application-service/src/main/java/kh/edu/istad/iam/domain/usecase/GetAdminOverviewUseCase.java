package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AdminOverviewRepository;
import kh.edu.istad.iam.domain.result.AdminOverviewResult;

public class GetAdminOverviewUseCase {
    private final AdminOverviewRepository repository;
    public GetAdminOverviewUseCase(AdminOverviewRepository repository) { this.repository = repository; }
    public AdminOverviewResult execute() { return repository.load(); }
}
