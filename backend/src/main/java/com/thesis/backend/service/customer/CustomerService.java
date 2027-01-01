package com.thesis.backend.service.customer;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.customer.request.CustomerIdsRequest;
import com.thesis.backend.dto.customer.request.CustomerRequest;
import com.thesis.backend.dto.customer.response.CustomerDetailResponse;
import com.thesis.backend.dto.customer.response.CustomerResponse;
import com.thesis.backend.entity.customer.Customer;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.customer.CustomerMapper;
import com.thesis.backend.repository.customer.CustomerRepository;
import com.thesis.backend.repository.money.MoneyRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private static final String CODE_PREFIX = "KH";

    private final CustomerRepository _customerRepository;
    private final MoneyRepository _moneyRepository;
    private final ShopRepository _shopRepository;
    private final CustomerMapper _customerMapper;
    private final CodeService _codeService;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<CustomerResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getShopByRoles(_shopRepository, user, shopId, ERole.MANAGE, ERole.SALE);

        Specification<Customer> filter = SpecificationBuilder.build(request, CustomerFilterConfig.CONFIG);
        Specification<Customer> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, CustomerFilterConfig.CONFIG);
        Page<Customer> page = _customerRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _customerMapper::toResponses);
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse get(UserHeader user, UUID shopId, UUID customerId) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Customer customer = CustomerServiceExtension.getCustomer(_customerRepository, shopId, customerId);
        CustomerRepository.OrderTotal total = _customerRepository.getOrderTotal(customerId);
        return CustomerDetailResponse.builder()
                .customer(_customerMapper.toResponse(customer))
                .revenue(total.getRevenue())
                .debt(_moneyRepository.getDebt(customerId))
                .orderCount(total.getOrderCount())
                .build();
    }

    @Transactional
    public CustomerResponse create(UserHeader user, UUID shopId, CustomerRequest request) {
        Shop shop = ShopServiceExtension.getShopByRoles(_shopRepository, user, shopId, ERole.MANAGE, ERole.SALE);

        String code = CustomerServiceExtension.normalize(request.getCode());
        if (code == null) {
            code = _codeService.generate(Customer.class, shopId, CODE_PREFIX, 1).getFirst();
        } else {
            CustomerServiceExtension.checkCode(_customerRepository, shopId, code);
        }

        Customer customer = CustomerServiceExtension.save(_customerRepository, Customer.builder()
                .shop(shop)
                .code(code)
                .name(request.getName().trim())
                .phone(CustomerServiceExtension.normalize(request.getPhone()))
                .build());
        _actionHistoryService.create(user, shop, ETypeReference.CUSTOMER, ActionMessage.CREATE,
                CustomerServiceExtension.toHistoryInfo(customer));

        return _customerMapper.toResponse(customer);
    }

    @Transactional
    public CustomerResponse update(UserHeader user, UUID shopId, UUID customerId, CustomerRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Customer customer = CustomerServiceExtension.getCustomer(_customerRepository, shopId, customerId);
        String oldInfo = CustomerServiceExtension.toHistoryInfo(customer);

        String code = CustomerServiceExtension.normalize(request.getCode());
        if (code != null && !code.equals(customer.getCode())) {
            CustomerServiceExtension.checkCode(_customerRepository, shopId, code);
            customer.setCode(code);
        }
        customer.setName(request.getName().trim());
        customer.setPhone(CustomerServiceExtension.normalize(request.getPhone()));

        String newInfo = CustomerServiceExtension.toHistoryInfo(customer);
        if (oldInfo.equals(newInfo)) {
            return _customerMapper.toResponse(customer);
        }

        customer = CustomerServiceExtension.save(_customerRepository, customer);
        _actionHistoryService.create(user, shop, ETypeReference.CUSTOMER, ActionMessage.UPDATE,
                ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));

        return _customerMapper.toResponse(customer);
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID customerId) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        CustomerServiceExtension.deleteAll(_customerRepository, _actionHistoryService, user, shop,
                Set.of(customerId));

        return true;
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, CustomerIdsRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        CustomerServiceExtension.deleteAll(_customerRepository, _actionHistoryService, user, shop,
                request.getIds());

        return true;
    }

    public static class CustomerServiceExtension {
        private CustomerServiceExtension() {
        }

        public static Customer getCustomer(CustomerRepository customerRepository, UUID shopId, UUID customerId) {
            return customerRepository.findByIdAndShopId(customerId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.CUSTOMER_NOT_FOUND));
        }

        public static void checkCode(CustomerRepository customerRepository, UUID shopId, String code) {
            if (customerRepository.existsByShopIdAndCode(shopId, code)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.CUSTOMER_CODE_EXISTS);
            }
        }

        public static Customer save(CustomerRepository customerRepository, Customer customer) {
            try {
                return customerRepository.saveAndFlush(customer);
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.CUSTOMER_CODE_EXISTS);
            }
        }

        public static void deleteAll(CustomerRepository customerRepository,
                ActionHistoryService actionHistoryService, UserHeader user, Shop shop, Set<UUID> ids) {
            List<Customer> customers = customerRepository.findByIdInAndShopId(ids, shop.getId());
            if (customers.size() != ids.size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.CUSTOMER_NOT_FOUND);
            }
            for (Customer customer : customers) {
                actionHistoryService.create(user, shop, ETypeReference.CUSTOMER, ActionMessage.DELETE,
                        toHistoryInfo(customer));
            }
            customerRepository.deleteAllDirectly(ids);
        }

        public static String normalize(String value) {
            return value == null || value.isBlank() ? null : value.trim();
        }

        public static String toHistoryInfo(Customer customer) {
            return String.join("\n",
                    "Mã khách hàng: " + customer.getCode(),
                    "Tên khách hàng: " + customer.getName(),
                    "Số điện thoại: " + (customer.getPhone() == null ? "" : customer.getPhone()));
        }
    }
}
