package travelagency.service.impl;

import travelagency.dao.ContractDao;
import travelagency.dto.ContractView;
import travelagency.security.AccessGuard;
import travelagency.security.UserSession;
import travelagency.service.ContractService;

import java.util.List;

public final class ContractServiceImpl implements ContractService {

    private final ContractDao contracts;

    public ContractServiceImpl(ContractDao contracts) {
        this.contracts = contracts;
    }

    @Override
    public List<ContractView> search(UserSession actor, String text) {
        AccessGuard.requireAuthenticated(actor);
        return contracts.search(text);
    }
}
