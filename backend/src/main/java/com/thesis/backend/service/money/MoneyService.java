package com.thesis.backend.service.money;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.money.request.MoneyAdjustRequest;
import com.thesis.backend.dto.money.request.MoneyIdsRequest;
import com.thesis.backend.dto.money.request.MoneyUpdateRequest;
import com.thesis.backend.dto.money.response.MoneyResponse;
import com.thesis.backend.entity.customer.Customer;
import com.thesis.backend.entity.money.Money;
import com.thesis.backend.entity.sale.SaleOrder;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.money.MoneyMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.customer.CustomerRepository;
import com.thesis.backend.repository.money.MoneyRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MoneyService {
    private final MoneyRepository _moneyRepository;
    private final CustomerRepository _customerRepository;
    private final AccountRepository _accountRepository;
    private final ShopRepository _shopRepository;
    private final MoneyMapper _moneyMapper;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<MoneyResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Specification<Money> filter = SpecificationBuilder.build(request, MoneyFilterConfig.CONFIG);
        Specification<Money> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, MoneyFilterConfig.CONFIG);
        Page<Money> page = _moneyRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _moneyMapper::toResponses);
    }

    @Transactional
    public MoneyResponse adjust(UserHeader user, UUID shopId, MoneyAdjustRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Customer customer = _customerRepository.findForUpdate(request.getCustomerId(), shopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        ErrorMessage.CUSTOMER_NOT_FOUND));
        long currentDebt = _moneyRepository.getDebt(customer.getId());
        if (request.getDebt() == currentDebt) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.MONEY_DEBT_UNCHANGED);
        }

        Money money = _moneyRepository.save(Money.builder()
                .shop(shop)
                .customer(customer)
                .account(_accountRepository.getReferenceById(UUID.fromString(user.getId())))
                .amount(request.getDebt() - currentDebt)
                .build());
        _actionHistoryService.create(user, shop, ETypeReference.MONEY, ActionMessage.MONEY_ADJUST,
                MoneyServiceExtension.toHistoryInfo(money)
                        + "\nNợ trước: " + currentDebt
                        + "\nNợ sau: " + request.getDebt());

        return _moneyMapper.toResponse(money);
    }

    @Transactional
    public MoneyResponse update(UserHeader user, UUID shopId, UUID moneyId, MoneyUpdateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        if (request.getAmount() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.MONEY_INVALID_AMOUNT);
        }
        MoneyServiceExtension.checkCreatedAt(request.getCreatedAt());

        Money money = MoneyServiceExtension.getMoneysForUpdate(_moneyRepository, shopId, Set.of(moneyId)).getFirst();
        String oldInfo = MoneyServiceExtension.toHistoryInfo(money);
        money.setAmount(request.getAmount());
        if (request.getCreatedAt() != null) {
            money.setCreatedAt(request.getCreatedAt());
        }

        String newInfo = MoneyServiceExtension.toHistoryInfo(money);
        if (!oldInfo.equals(newInfo)) {
            _actionHistoryService.create(user, shop, ETypeReference.MONEY, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }

        return _moneyMapper.toResponse(money);
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID moneyId) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        MoneyServiceExtension.deleteAll(_moneyRepository, _actionHistoryService, user, shop, Set.of(moneyId));

        return true;
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, MoneyIdsRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        MoneyServiceExtension.deleteAll(_moneyRepository, _actionHistoryService, user, shop, request.getIds());

        return true;
    }

    public static class MoneyServiceExtension {
        private static final int MIN_CREATED_YEAR = 1;
        private static final int MAX_CREATED_YEAR = 9999;
        private static final DateTimeFormatter CREATED_AT_FORMAT = DateTimeFormatter
                .ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(SpecificationBuilder.VN_ZONE);

        private MoneyServiceExtension() {
        }

        public static void checkCreatedAt(OffsetDateTime createdAt) {
            if (createdAt == null) {
                return;
            }
            int year = createdAt.atZoneSameInstant(SpecificationBuilder.VN_ZONE).getYear();
            if (year < MIN_CREATED_YEAR || year > MAX_CREATED_YEAR) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.MONEY_INVALID_CREATED_AT);
            }
        }

        public static List<Money> getMoneysForUpdate(MoneyRepository moneyRepository, UUID shopId, Set<UUID> ids) {
            List<Money> moneys = moneyRepository.findAllForUpdate(ids, shopId);
            if (moneys.size() != ids.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.MONEY_NOT_FOUND);
            }
            if (moneys.stream().anyMatch(money -> money.getSaleOrder() != null)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.MONEY_BELONGS_TO_SALE_ORDER);
            }
            return moneys;
        }

        public static void deleteAll(MoneyRepository moneyRepository, ActionHistoryService actionHistoryService,
                UserHeader user, Shop shop, Set<UUID> ids) {
            List<Money> moneys = getMoneysForUpdate(moneyRepository, shop.getId(), ids);
            for (Money money : moneys) {
                actionHistoryService.create(user, shop, ETypeReference.MONEY, ActionMessage.DELETE,
                        toHistoryInfo(money));
            }
            moneyRepository.deleteAllInBatch(moneys);
        }

        public static void replaceSaleOrderMoneys(MoneyRepository moneyRepository,
                AccountRepository accountRepository, UserHeader user, Shop shop, List<SaleOrder> orders) {
            Map<UUID, Money> moneys = moneyRepository
                    .findBySaleOrderIdIn(orders.stream().map(SaleOrder::getId).toList()).stream()
                    .collect(Collectors.toMap(money -> money.getSaleOrder().getId(), Function.identity()));
            for (SaleOrder order : orders) {
                Money money = moneys.get(order.getId());
                if (order.getStatus() != ESaleOrderStatus.PAID || order.getCustomer() == null
                        || order.getDebtAmount() == 0) {
                    if (money != null) {
                        moneyRepository.delete(money);
                    }
                    continue;
                }
                if (money == null) {
                    money = Money.builder()
                            .shop(shop)
                            .account(accountRepository.getReferenceById(UUID.fromString(user.getId())))
                            .saleOrder(order)
                            .build();
                }
                money.setCustomer(order.getCustomer());
                money.setAmount(order.getDebtAmount());
                money.setCreatedAt(order.getCreatedAt());
                moneyRepository.save(money);
            }
        }

        public static String toHistoryInfo(Money money) {
            return String.join("\n",
                    "Khách hàng: " + money.getCustomer().getCode() + " " + money.getCustomer().getName(),
                    "Số tiền: " + money.getAmount(),
                    "Thời gian: " + CREATED_AT_FORMAT.format(money.getCreatedAt()));
        }
    }
}
