package com.thesis.backend.service.history;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.thesis.backend.entity.history.ActionHistory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.history.ActionHistoryRepository;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActionHistoryService {
    private final ActionHistoryRepository _actionHistoryRepository;
    private final AccountRepository _accountRepository;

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

    public static class ActionHistoryServiceExtension {
        private ActionHistoryServiceExtension() {
        }

        public static String toUpdateDetail(String oldInfo, String newInfo) {
            return "Thông tin cũ:\n" + oldInfo + "\n\nThông tin mới:\n" + newInfo;
        }
    }
}
