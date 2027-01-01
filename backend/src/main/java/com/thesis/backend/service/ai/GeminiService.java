package com.thesis.backend.service.ai;

import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.shop.request.ShopAiRequest;
import com.thesis.backend.dto.shop.response.ShopAiModelResponse;
import com.thesis.backend.dto.shop.response.ShopAiResponse;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.cache.CacheService;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.storage.ImageService.ImageServiceExtension;
import com.thesis.backend.shared.constant.CacheKey;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EAiModel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class GeminiService {
    private final ObjectMapper _objectMapper;
    private final CacheService _cacheService;
    private final ShopRepository _shopRepository;
    private final RestClient _restClient = GeminiServiceExtension.createClient();

    @Value("${gemini.url}")
    private String _url;

    @Value("${gemini.model}")
    private EAiModel _defaultModel;

    public ShopAiResponse get(UserHeader user, UUID shopId) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        return ShopAiResponse.builder()
                .model(GeminiServiceExtension.getModel(_cacheService, shopId, _defaultModel))
                .models(GeminiServiceExtension.toModels())
                .build();
    }

    public boolean update(UserHeader user, UUID shopId, ShopAiRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        String apiKey = request.getApiKey() == null ? "" : request.getApiKey().trim();
        if (!apiKey.isEmpty()) {
            GeminiServiceExtension.checkApiKey(apiKey);
            _cacheService.setPersistent(GeminiServiceExtension.toCacheKey(shopId), apiKey);
        } else if (GeminiServiceExtension.getApiKey(_cacheService, shopId) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AI_EMPTY_KEY);
        }
        _cacheService.setPersistent(GeminiServiceExtension.toModelCacheKey(shopId), request.getModel());
        return true;
    }

    public JsonNode generate(UUID shopId, String prompt, List<MultipartFile> images, Map<String, Object> schema) {
        String apiKey = GeminiServiceExtension.getApiKey(_cacheService, shopId);
        if (apiKey == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AI_NOT_CONFIGURED);
        }
        String model = GeminiServiceExtension.getModel(_cacheService, shopId, _defaultModel).getCode();

        try {
            byte[] response = _restClient.post()
                    .uri(_url + "/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(_objectMapper.writeValueAsBytes(GeminiServiceExtension.toRequest(prompt, images, schema)))
                    .retrieve()
                    .body(byte[].class);
            return GeminiServiceExtension.readResult(_objectMapper, response);
        } catch (RestClientResponseException e) {
            log.error("Gemini request failed | Status: {} | Body: {}", e.getStatusCode().value(),
                    e.getResponseBodyAsString());
            throw GeminiServiceExtension.toException(e.getStatusCode().value());
        } catch (RestClientException e) {
            log.error("Failed to call Gemini", e);
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, ErrorMessage.AI_BUSY);
        }
    }

    public static class GeminiServiceExtension {
        private static final String API_KEY_PATTERN = "^[\\x21-\\x7E]{1,255}$";
        private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
        private static final Duration READ_TIMEOUT = Duration.ofSeconds(180);

        private GeminiServiceExtension() {
        }

        public static String toCacheKey(UUID shopId) {
            return CacheKey.GEMINI_API_KEY + ":" + shopId;
        }

        public static String toModelCacheKey(UUID shopId) {
            return CacheKey.GEMINI_MODEL + ":" + shopId;
        }

        public static String getApiKey(CacheService cacheService, UUID shopId) {
            String apiKey = cacheService.get(toCacheKey(shopId), String.class);
            return apiKey == null || apiKey.isBlank() ? null : apiKey;
        }

        public static EAiModel getModel(CacheService cacheService, UUID shopId, EAiModel defaultModel) {
            EAiModel model = cacheService.get(toModelCacheKey(shopId), EAiModel.class);
            return model == null ? defaultModel : model;
        }

        public static List<ShopAiModelResponse> toModels() {
            return Arrays.stream(EAiModel.values())
                    .map(model -> ShopAiModelResponse.builder()
                            .value(model)
                            .name(model.getName())
                            .build())
                    .toList();
        }

        public static void checkApiKey(String apiKey) {
            if (!apiKey.matches(API_KEY_PATTERN)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.AI_INVALID_KEY);
            }
        }

        public static RestClient createClient() {
            JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                    HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
            factory.setReadTimeout(READ_TIMEOUT);
            return RestClient.builder().requestFactory(factory).build();
        }

        public static Map<String, Object> toRequest(String prompt, List<MultipartFile> images,
                Map<String, Object> schema) {
            List<Map<String, Object>> parts = new ArrayList<>();
            images.forEach(image -> parts.add(Map.of("inlineData", toInlineData(image))));
            parts.add(Map.of("text", prompt));
            return Map.of(
                    "contents", List.of(Map.of("role", "user", "parts", parts)),
                    "generationConfig", Map.of(
                            "responseMimeType", MediaType.APPLICATION_JSON_VALUE,
                            "responseJsonSchema", schema));
        }

        public static Map<String, Object> toInlineData(MultipartFile image) {
            String contentType = ImageServiceExtension.detectType(ImageServiceExtension.readHeader(image)).contentType();
            try {
                return Map.of("mimeType", contentType, "data", Base64.getEncoder().encodeToString(image.getBytes()));
            } catch (IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.IMAGE_INVALID_TYPE);
            }
        }

        public static JsonNode readResult(ObjectMapper objectMapper, byte[] response) {
            try {
                JsonNode candidate = objectMapper.readTree(response == null ? new byte[0] : response)
                        .path("candidates")
                        .path(0);
                String finishReason = candidate.path("finishReason").asString("");
                if (finishReason.equals("MAX_TOKENS")) {
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorMessage.AI_TOO_LONG);
                }
                StringBuilder text = new StringBuilder();
                for (JsonNode part : candidate.path("content").path("parts")) {
                    if (!part.path("thought").asBoolean(false)) {
                        text.append(part.path("text").asString(""));
                    }
                }
                if (text.isEmpty()) {
                    log.error("Gemini returned no content | FinishReason: {}", finishReason);
                    throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                            ErrorMessage.AI_INVALID_RESPONSE);
                }
                return objectMapper.readTree(text.toString());
            } catch (JacksonException e) {
                log.error("Failed to decode Gemini response");
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorMessage.AI_INVALID_RESPONSE);
            }
        }

        public static ResponseStatusException toException(int status) {
            if (status == HttpStatus.TOO_MANY_REQUESTS.value()) {
                return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, ErrorMessage.AI_QUOTA_EXCEEDED);
            }
            return new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY,
                    status >= 500 ? ErrorMessage.AI_BUSY : ErrorMessage.AI_ERROR);
        }
    }
}
