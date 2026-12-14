package travelagency.service;

import travelagency.dto.ContractView;
import travelagency.security.UserSession;

import java.util.List;

/** Журнал договоров с клиентами. */
public interface ContractService {

    List<ContractView> search(UserSession actor, String text);
}
