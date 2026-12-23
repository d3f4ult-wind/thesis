package com.thesis.backend.service.history;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.history.request.ActionHistoryDeleteRequest;
import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.entity.history.ActionHistory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.history.ActionHistoryMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.history.ActionHistoryRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActionHistoryService {
    private final ActionHistoryRepository _actionHistoryRepository;
    private final AccountRepository _accountRepository;
    private final ShopRepository _shopRepository;
    private final ActionHistoryMapper _actionHistoryMapper;

    @Transactional(readOnly = true)
    public PagedResponse<ActionHistoryResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Specification<ActionHistory> filter = SpecificationBuilder.build(request, ActionHistoryFilterConfig.CONFIG);
        Specification<ActionHistory> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, ActionHistoryFilterConfig.CONFIG);
        Page<ActionHistory> page = _actionHistoryRepository.findAll(specification, pageable);
        return PagedResponse.of(page, _actionHistoryMapper::toResponses);
    }

    @Transactional
    public void create(UserHeader user, Shop shop, ETypeReference type, String action, String detail) {
        _actionHistoryRepository.save(ActionHistory.builder()
                .shop(shop)
                .account(_accountRepository.getReferenceById(UUID.fromString(user.getId())))
                .type(type)
                .action(action)
                .detail(detail)
                .build());
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, ActionHistoryDeleteRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        if (_actionHistoryRepository.deleteAllDirectly(shopId, request.getIds()) != request.getIds().size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.HISTORY_NOT_FOUND);
        }

        return true;
    }

    public static class ActionHistoryServiceExtension {
        private ActionHistoryServiceExtension() {
        }

        public static String toUpdateDetail(String oldInfo, String newInfo) {
            return "Thông tin cũ:\n" + oldInfo + "\n\nThông tin mới:\n" + newInfo;
        }
    }
}
