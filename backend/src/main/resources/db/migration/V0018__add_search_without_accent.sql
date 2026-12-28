-- V0018 - Tìm không dấu: gõ "voi sen" ra "Vòi sen", gõ "den" ra "Đèn"

-- unaccent là phần mở rộng có sẵn của PostgreSQL, bỏ dấu chữ và đổi "đ" thành "d"
CREATE EXTENSION IF NOT EXISTS unaccent;

-- Hàm chung cho mọi ô tìm kiếm: chữ thường + bỏ dấu.
-- IMMUTABLE = cùng chữ vào thì luôn cùng chữ ra. PostgreSQL chỉ cho đánh chỉ mục trên hàm loại này.
-- Bản thân unaccent() chỉ được đánh dấu STABLE vì bảng quy tắc có thể đổi; ở đây ghi rõ tên bảng quy tắc và không ai sửa nó.
CREATE FUNCTION f_search_text(value TEXT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE STRICT PARALLEL SAFE
    AS $$ SELECT LOWER(public.unaccent('public.unaccent'::regdictionary, value)) $$;

-- Chỉ mục trigram (cắt chữ thành cụm 3 ký tự) giúp câu LIKE '%sen%' không phải đọc cả bảng
CREATE INDEX idx_product_name_search ON product USING GIN (f_search_text(name) gin_trgm_ops);
CREATE INDEX idx_product_code_search ON product USING GIN (f_search_text(code) gin_trgm_ops);

-- Ô tìm nhật ký cũng dùng hàm mới nên thay hai chỉ mục cũ
DROP INDEX idx_action_history_action_trgm;
DROP INDEX idx_action_history_detail_trgm;
CREATE INDEX idx_action_history_detail_search ON action_history USING GIN (f_search_text(detail) gin_trgm_ops);
