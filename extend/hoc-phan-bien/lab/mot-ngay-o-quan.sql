-- BẢN SAO DATABASE SAU "MỘT NGÀY Ở QUÁN" (bài N2, N3 của bộ học)
--
-- File này để làm gì: mở ra xem tận mắt từng bảng sau khi làm hết các việc kể trong bài N2. Dữ liệu là do chạy app thật
-- trên database trống rồi chép lại (28/12/2026), không gõ tay.
--
-- Nạp vào PostgreSQL trên máy bạn thế nào: mở PowerShell ở E:\thesis, app đang chạy bằng Docker, gõ lần lượt:
--   docker compose cp extend/hoc-phan-bien/lab/mot-ngay-o-quan.sql postgres:/tmp/mot-ngay.sql
--   docker compose exec postgres psql -U thesis -d postgres -c "CREATE DATABASE mot_ngay"
--   docker compose exec postgres psql -U thesis -d mot_ngay -q -f /tmp/mot-ngay.sql
--   docker compose exec postgres psql -U thesis mot_ngay        (mở ra để gõ SQL, thoát bằng \q)
-- Nó nằm ở database RIÊNG tên mot_ngay, không đụng tới database thesis của app.
-- Xong muốn bỏ đi: docker compose exec postgres psql -U thesis -d postgres -c "DROP DATABASE mot_ngay"
--
-- Mật khẩu trong này chỉ là mật khẩu thử: Mẹ 0912000002 / "gach men sang bong", Tí 0912000003 / "ong nuoc nhua trang".
--
-- PostgreSQL database dump
--


-- Dumped from database version 16.16 (Ubuntu 16.16-0ubuntu0.24.04.1)
-- Dumped by pg_dump version 16.16 (Ubuntu 16.16-0ubuntu0.24.04.1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: pg_trgm; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;


--
-- Name: EXTENSION pg_trgm; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION pg_trgm IS 'text similarity measurement and index searching based on trigrams';


--
-- Name: unaccent; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS unaccent WITH SCHEMA public;


--
-- Name: EXTENSION unaccent; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION unaccent IS 'text search dictionary that removes accents';


--
-- Name: f_action_history_append_only(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.f_action_history_append_only() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND OLD.shop_id IS NOT NULL AND NEW.shop_id IS NULL
        AND (NEW.id, NEW.account_id, NEW.account_name, NEW.type, NEW.action, NEW.detail, NEW.created_at)
          = (OLD.id, OLD.account_id, OLD.account_name, OLD.type, OLD.action, OLD.detail, OLD.created_at) THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Nhật ký thao tác chỉ được thêm dòng, không được sửa hay xoá';
END;
$$;


--
-- Name: f_append_only(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.f_append_only() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    RAISE EXCEPTION 'Bảng % chỉ được thêm dòng, không được sửa hay xoá', TG_TABLE_NAME;
END;
$$;


--
-- Name: f_search_text(text); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.f_search_text(value text) RETURNS text
    LANGUAGE sql IMMUTABLE STRICT PARALLEL SAFE
    AS $$ SELECT LOWER(public.unaccent('public.unaccent'::regdictionary, value)) $$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: account; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.account (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    phone character varying(20) NOT NULL,
    pw_hashed character varying(255) NOT NULL,
    is_admin boolean DEFAULT false NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    name character varying(100) NOT NULL,
    pin_hashed character varying(255),
    CONSTRAINT chk_account_admin_no_pin CHECK (((NOT is_admin) OR (pin_hashed IS NULL))),
    CONSTRAINT chk_account_name CHECK ((btrim((name)::text) <> ''::text))
);


--
-- Name: action_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.action_history (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid,
    account_id uuid NOT NULL,
    type integer NOT NULL,
    action text NOT NULL,
    detail text NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    account_name character varying(100) NOT NULL,
    reference_id uuid
);


--
-- Name: error_log; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.error_log (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    code character varying(16) NOT NULL,
    account_id uuid,
    method character varying(10) NOT NULL,
    path character varying(255) NOT NULL,
    error_type character varying(255) NOT NULL,
    message text,
    stack_trace text,
    resolved_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: product; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    product_category_id uuid,
    parent_id uuid,
    code character varying(64) NOT NULL,
    name character varying(255) NOT NULL,
    description text,
    sale_price bigint NOT NULL,
    cost_price bigint NOT NULL,
    image_url text,
    has_stock boolean DEFAULT true NOT NULL,
    min_stock numeric(12,2) DEFAULT 0 NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    supplier_id uuid,
    unit_name character varying(50) NOT NULL,
    CONSTRAINT chk_product_min_stock CHECK ((min_stock >= (0)::numeric)),
    CONSTRAINT chk_product_parent_not_self CHECK ((parent_id <> id)),
    CONSTRAINT chk_product_price CHECK (((sale_price >= 0) AND (cost_price >= 0))),
    CONSTRAINT chk_product_unit_name CHECK ((btrim((unit_name)::text) <> ''::text))
);


--
-- Name: product_attribute; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_attribute (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    product_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: product_attribute_link; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_attribute_link (
    product_id uuid NOT NULL,
    attribute_id uuid NOT NULL,
    value_id uuid NOT NULL
);


--
-- Name: product_attribute_value; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_attribute_value (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    attribute_id uuid NOT NULL,
    value character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: product_category; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_category (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);


--
-- Name: sale_order; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sale_order (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    account_id uuid NOT NULL,
    code character varying(64) NOT NULL,
    status integer DEFAULT 1 NOT NULL,
    discount bigint DEFAULT 0 NOT NULL,
    note character varying(255),
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    customer_name character varying(100),
    customer_phone character varying(20),
    payment_method integer DEFAULT 0 NOT NULL,
    goods_total bigint NOT NULL,
    total_amount bigint NOT NULL,
    paid_amount bigint NOT NULL,
    client_request_id uuid,
    cancelled_at timestamp with time zone,
    cancel_reason character varying(255),
    CONSTRAINT chk_sale_order_cancelled CHECK (((status = 2) = (cancelled_at IS NOT NULL))),
    CONSTRAINT chk_sale_order_discount CHECK (((discount >= 0) AND (discount <= goods_total))),
    CONSTRAINT chk_sale_order_paid CHECK (((paid_amount >= 0) AND (paid_amount <= total_amount))),
    CONSTRAINT chk_sale_order_payment_method CHECK ((payment_method = ANY (ARRAY[0, 1]))),
    CONSTRAINT chk_sale_order_status CHECK ((status = ANY (ARRAY[1, 2]))),
    CONSTRAINT chk_sale_order_total CHECK ((total_amount = (goods_total - discount)))
);


--
-- Name: sale_order_product; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sale_order_product (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    sale_order_id uuid NOT NULL,
    product_id uuid,
    product_code character varying(64) NOT NULL,
    product_name character varying(255) NOT NULL,
    product_sale_price bigint NOT NULL,
    product_cost_price bigint NOT NULL,
    product_quantity numeric(12,2) NOT NULL,
    sort_order integer NOT NULL,
    product_unit_name character varying(50) NOT NULL,
    product_unit_price bigint NOT NULL,
    line_total bigint NOT NULL,
    CONSTRAINT chk_sale_order_product_line_total CHECK (((line_total)::numeric = round(((product_unit_price)::numeric * product_quantity)))),
    CONSTRAINT chk_sale_order_product_price CHECK (((product_sale_price >= 0) AND (product_cost_price >= 0))),
    CONSTRAINT chk_sale_order_product_quantity CHECK ((product_quantity > (0)::numeric)),
    CONSTRAINT chk_sale_order_product_unit_price CHECK ((product_unit_price >= 0))
);


--
-- Name: shop; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.shop (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    description character varying(500),
    address character varying(255),
    phone character varying(100),
    tax_code character varying(20)
);


--
-- Name: shop_account; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.shop_account (
    shop_id uuid NOT NULL,
    account_id uuid NOT NULL,
    role_code character varying(32) NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_shop_account_role_code CHECK (((role_code)::text ~ '^[01]+$'::text))
);


--
-- Name: stock; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.stock (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    product_id uuid NOT NULL,
    account_id uuid NOT NULL,
    sale_order_id uuid,
    amount numeric(12,2) NOT NULL,
    note character varying(255),
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    seq bigint NOT NULL,
    type integer NOT NULL,
    balance numeric(14,2) NOT NULL,
    stock_receipt_id uuid,
    CONSTRAINT chk_stock_amount CHECK ((amount <> (0)::numeric)),
    CONSTRAINT chk_stock_type CHECK (((type = 0) OR ((type = 1) AND (amount < (0)::numeric) AND (sale_order_id IS NOT NULL)) OR ((type = 2) AND (amount > (0)::numeric) AND (sale_order_id IS NOT NULL)) OR ((type = 3) AND (amount > (0)::numeric)) OR (type = 4)))
);


--
-- Name: stock_receipt; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.stock_receipt (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    account_id uuid NOT NULL,
    supplier_id uuid,
    code character varying(64) NOT NULL,
    total_amount bigint NOT NULL,
    note character varying(255),
    client_request_id uuid,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_stock_receipt_total CHECK ((total_amount >= 0))
);


--
-- Name: stock_receipt_product; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.stock_receipt_product (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    stock_receipt_id uuid NOT NULL,
    product_id uuid NOT NULL,
    product_code character varying(64) NOT NULL,
    product_name character varying(255) NOT NULL,
    product_unit_name character varying(50) NOT NULL,
    quantity numeric(12,2) NOT NULL,
    cost_price bigint NOT NULL,
    line_total bigint NOT NULL,
    sort_order integer NOT NULL,
    CONSTRAINT chk_stock_receipt_product_cost CHECK ((cost_price >= 0)),
    CONSTRAINT chk_stock_receipt_product_line_total CHECK (((line_total)::numeric = round(((cost_price)::numeric * quantity)))),
    CONSTRAINT chk_stock_receipt_product_quantity CHECK ((quantity > (0)::numeric))
);


--
-- Name: stock_seq_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.stock ALTER COLUMN seq ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.stock_seq_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: supplier; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.supplier (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    shop_id uuid NOT NULL,
    name character varying(255) NOT NULL,
    phone character varying(20),
    address character varying(255),
    note character varying(255),
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at timestamp with time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT chk_supplier_name CHECK ((btrim((name)::text) <> ''::text))
);


--
-- Data for Name: account; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.account (id, phone, pw_hashed, is_admin, is_active, created_at, updated_at, name, pin_hashed) FROM stdin;
565121be-9a61-4949-b4d2-645ad6ee1c16	0900000001	$2a$12$HNEk1KyWM0yZXmuy0u/ns.K5B7vULn.ugz/wgUxt5O0DetWqyXf.O	t	t	2026-12-28 08:56:49.484035+07	2026-12-28 08:56:49.484058+07	Quản trị viên	\N
0c670c59-c759-407d-8b37-d84f42139886	0912000002	$2a$12$0n1pN5/MkTppNmZoPj9FCejM5xccN/kvjeBRt.OZ.yYBjXENn2SWu	f	t	2026-12-28 08:56:51.227216+07	2026-12-28 08:56:51.227228+07	Mẹ	$2a$12$nQ8LNdpQWToKcPlToJYMw.iBkz2/V1jxnHMPPw9gEaq9WxBQpJFje
d27119c9-931e-4805-99bf-9aae2d5abcf6	0912000003	$2a$12$Mo8IgRsa6HnrfFFCTUNYzu13DYf26muxztej4.8kAVTsVp02VoU7K	f	t	2026-12-28 08:56:52.154503+07	2026-12-28 08:56:52.154509+07	Tí	$2a$12$Z1ADj3eUH1SAB05TTnO2KudUUV9L9ad/FdZNZeYDHI7EKBmV0.5MG
\.


--
-- Data for Name: action_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.action_history (id, shop_id, account_id, type, action, detail, created_at, account_name, reference_id) FROM stdin;
c2b50d98-fa8b-4d97-9ea2-7058742ee32a	\N	565121be-9a61-4949-b4d2-645ad6ee1c16	5	Tạo tài khoản	Tên: Mẹ\nSố điện thoại: 0912000002\nLoại: Người bán\nTrạng thái: đang hoạt động	2026-12-28 08:56:51.238015+07	Quản trị viên	0c670c59-c759-407d-8b37-d84f42139886
ea2c2ec9-ef0a-497e-a7cd-f1505024c13a	\N	565121be-9a61-4949-b4d2-645ad6ee1c16	5	Tạo tài khoản	Tên: Tí\nSố điện thoại: 0912000003\nLoại: Người bán\nTrạng thái: đang hoạt động	2026-12-28 08:56:52.15777+07	Quản trị viên	d27119c9-931e-4805-99bf-9aae2d5abcf6
f0d8eef9-f07a-4de7-a935-8cf32d9fafbe	460d1109-a15c-4bcc-8c42-15bcdb170292	565121be-9a61-4949-b4d2-645ad6ee1c16	1	Tạo cửa hàng	Tên cửa hàng: Cửa hàng Điện nước Gia Đình\nNgành hàng: \nĐịa chỉ: \nĐiện thoại: \nMã số thuế: 	2026-12-28 08:56:52.549999+07	Quản trị viên	460d1109-a15c-4bcc-8c42-15bcdb170292
b12e93da-d8bd-4944-b317-583f29ff9f49	460d1109-a15c-4bcc-8c42-15bcdb170292	565121be-9a61-4949-b4d2-645ad6ee1c16	1	Thêm người vào cửa hàng	Tài khoản: Mẹ (0912000002)\nVai trò: Chủ cửa hàng	2026-12-28 08:56:52.595599+07	Quản trị viên	460d1109-a15c-4bcc-8c42-15bcdb170292
b6fa5d10-6511-4df1-94f6-14dfc9996855	460d1109-a15c-4bcc-8c42-15bcdb170292	565121be-9a61-4949-b4d2-645ad6ee1c16	1	Thêm người vào cửa hàng	Tài khoản: Tí (0912000003)\nVai trò: Nhân viên	2026-12-28 08:56:52.597038+07	Quản trị viên	460d1109-a15c-4bcc-8c42-15bcdb170292
f9dc2d48-63bf-45e4-a0af-75d55377a8f9	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	4	Tạo mới	Nhà phân phối: Điện máy Hoà Bình\nSĐT: 0243 888 999\nĐịa chỉ: Hà Nội\nGhi chú: \nTrạng thái: đang hợp tác	2026-12-28 08:56:54.309047+07	Mẹ	4e8c02b8-8a24-4feb-9652-a9c97f5bf856
717ef9b9-6c61-47d0-9ab4-bff26d8a7a89	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	0	Tạo mới	Mã sản phẩm: SP000001\nTên sản phẩm: Ấm siêu tốc 1.7L\nSản phẩm gốc: \nMô tả: \nGiá bán: 320.000 đ\nGiá nhập: 272.000 đ\nDanh mục: Điện gia dụng\nNhà phân phối: Điện máy Hoà Bình\nĐơn vị: cái\nTheo dõi tồn: có\nNgưỡng sắp hết: 3\nThuộc tính: 	2026-12-28 08:56:54.756296+07	Mẹ	665aa837-5197-47bd-84db-93fcc64d0917
4bdc131a-e7d0-4135-b7b4-48bc88078f26	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	0	Tạo mới	Mã sản phẩm: SP000002\nTên sản phẩm: Gạch thẻ ốp trang trí\nSản phẩm gốc: \nMô tả: \nGiá bán: 280.000 đ\nGiá nhập: 205.000 đ\nDanh mục: Gạch ốp lát\nNhà phân phối: \nĐơn vị: m²\nTheo dõi tồn: có\nNgưỡng sắp hết: 5\nThuộc tính: 	2026-12-28 08:56:55.143019+07	Mẹ	e0b4ef4a-cf3c-47bb-9513-e900bde235f2
e19abe81-eb11-461f-9379-cf00d466f40d	460d1109-a15c-4bcc-8c42-15bcdb170292	d27119c9-931e-4805-99bf-9aae2d5abcf6	2	Nhập hàng	Mã phiếu: PN000001\nNhà phân phối: Điện máy Hoà Bình\nTổng tiền: 1.400.000 đ\n- Ấm siêu tốc 1.7L: 5 cái, giá nhập 280.000 đ	2026-12-28 08:56:55.554855+07	Tí	0a7b3e0c-39ea-46f2-82b4-161dfb7b389b
5d1a2514-5d2d-41f6-87a3-94b1ba76a9ff	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	3	Thu nợ	Mã đơn: DH000001\nTổng đơn: 1.560.000 đ\nĐã trả: 1.000.000 đ → 1.560.000 đ\nCòn nợ: 0 đ	2026-12-28 08:56:57.159324+07	Mẹ	36d44578-1bdd-4e2b-bff3-5d1857fb22f5
ef431a6f-2827-42bb-b9b3-adbca9d4f40d	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	3	Hủy đơn	Mã đơn: DH000002\nTổng đơn: 320.000 đ\nKhách đã trả: 320.000 đ\nLý do: Khách trả lại\nTrả về kho:\n- Ấm siêu tốc 1.7L: 1 cái	2026-12-28 08:56:57.95855+07	Mẹ	39009b26-f90c-48ef-9b2e-522e053927e3
7c9119e1-6390-4a17-b595-7736bca4690f	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	2	Kiểm kê	Sản phẩm: Ấm siêu tốc 1.7L (SP000001)\nTồn: 13 → 12 cái\nGhi chú: 1 cái vỡ vòi	2026-12-28 08:56:58.380382+07	Mẹ	665aa837-5197-47bd-84db-93fcc64d0917
8d1b74d7-573e-4b40-bffc-95e6692402b2	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	0	Đổi giá	Thông tin cũ:\nMã sản phẩm: SP000001\nTên sản phẩm: Ấm siêu tốc 1.7L\nSản phẩm gốc: \nMô tả: \nGiá bán: 320.000 đ\nGiá nhập: 280.000 đ\nDanh mục: Điện gia dụng\nNhà phân phối: Điện máy Hoà Bình\nĐơn vị: cái\nTheo dõi tồn: có\nNgưỡng sắp hết: 3\nThuộc tính: \n\nThông tin mới:\nMã sản phẩm: SP000001\nTên sản phẩm: Ấm siêu tốc 1.7L\nSản phẩm gốc: \nMô tả: \nGiá bán: 350.000 đ\nGiá nhập: 280.000 đ\nDanh mục: Điện gia dụng\nNhà phân phối: Điện máy Hoà Bình\nĐơn vị: cái\nTheo dõi tồn: có\nNgưỡng sắp hết: 3\nThuộc tính: 	2026-12-28 08:56:58.793046+07	Mẹ	665aa837-5197-47bd-84db-93fcc64d0917
2ab2a4a8-5189-43a8-b747-adef714b6fe7	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	4	Ngừng	Nhà phân phối: Điện máy Hoà Bình\nSĐT: 0243 888 999\nĐịa chỉ: Hà Nội\nGhi chú: \nTrạng thái: đã ngừng	2026-12-28 08:56:59.692382+07	Mẹ	4e8c02b8-8a24-4feb-9652-a9c97f5bf856
\.


--
-- Data for Name: error_log; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.error_log (id, code, account_id, method, path, error_type, message, stack_trace, resolved_at, created_at) FROM stdin;
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	0001	create account table	SQL	V0001__create_account_table.sql	-970511794	thesis	2026-12-28 08:56:45.029647	6	t
2	0002	create shop table	SQL	V0002__create_shop_table.sql	2087279341	thesis	2026-12-28 08:56:45.054034	5	t
3	0003	create action history table	SQL	V0003__create_action_history_table.sql	-1261294936	thesis	2026-12-28 08:56:45.069593	8	t
4	0004	create product category table	SQL	V0004__create_product_category_table.sql	-1623260835	thesis	2026-12-28 08:56:45.084586	4	t
5	0005	create product table	SQL	V0005__create_product_table.sql	-659168557	thesis	2026-12-28 08:56:45.094202	5	t
6	0006	create product attribute table	SQL	V0006__create_product_attribute_table.sql	-1992954299	thesis	2026-12-28 08:56:45.105466	11	t
7	0007	create product unit table	SQL	V0007__create_product_unit_table.sql	-326814813	thesis	2026-12-28 08:56:45.12327	7	t
8	0008	create sale order table	SQL	V0008__create_sale_order_table.sql	-1075181190	thesis	2026-12-28 08:56:45.135768	7	t
9	0009	create stock table	SQL	V0009__create_stock_table.sql	1810112708	thesis	2026-12-28 08:56:45.146831	10	t
10	0010	add account name and pin	SQL	V0010__add_account_name_and_pin.sql	62002581	thesis	2026-12-28 08:56:45.161497	5	t
11	0011	add shop profile	SQL	V0011__add_shop_profile.sql	-2008801911	thesis	2026-12-28 08:56:45.175069	5	t
12	0012	create supplier table	SQL	V0012__create_supplier_table.sql	120512317	thesis	2026-12-28 08:56:45.183587	5	t
13	0013	change product rules	SQL	V0013__change_product_rules.sql	114484987	thesis	2026-12-28 08:56:45.192475	14	t
14	0014	change sale order payment	SQL	V0014__change_sale_order_payment.sql	-1577852955	thesis	2026-12-28 08:56:45.217067	12	t
15	0015	change stock to ledger	SQL	V0015__change_stock_to_ledger.sql	-1319870706	thesis	2026-12-28 08:56:45.239771	23	t
16	0016	change action history append only	SQL	V0016__change_action_history_append_only.sql	1019690834	thesis	2026-12-28 08:56:45.272164	4	t
17	0017	create error log table	SQL	V0017__create_error_log_table.sql	-24789553	thesis	2026-12-28 08:56:45.280731	3	t
18	0018	add search without accent	SQL	V0018__add_search_without_accent.sql	19723121	thesis	2026-12-28 08:56:45.286694	3	t
\.


--
-- Data for Name: product; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product (id, shop_id, product_category_id, parent_id, code, name, description, sale_price, cost_price, image_url, has_stock, min_stock, created_at, updated_at, is_active, supplier_id, unit_name) FROM stdin;
e0b4ef4a-cf3c-47bb-9513-e900bde235f2	460d1109-a15c-4bcc-8c42-15bcdb170292	d08976cf-3c50-4d1c-8a81-a59c7a1d4881	\N	SP000002	Gạch thẻ ốp trang trí	\N	280000	205000	\N	t	5.00	2026-12-28 08:56:55.138869+07	2026-12-28 08:56:55.138874+07	t	\N	m²
665aa837-5197-47bd-84db-93fcc64d0917	460d1109-a15c-4bcc-8c42-15bcdb170292	28f77189-11d3-4d7c-9006-7ec2398ee5e1	\N	SP000001	Ấm siêu tốc 1.7L	\N	350000	280000	\N	t	3.00	2026-12-28 08:56:54.741513+07	2026-12-28 08:56:58.788627+07	t	4e8c02b8-8a24-4feb-9652-a9c97f5bf856	cái
\.


--
-- Data for Name: product_attribute; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_attribute (id, shop_id, product_id, name, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: product_attribute_link; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_attribute_link (product_id, attribute_id, value_id) FROM stdin;
\.


--
-- Data for Name: product_attribute_value; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_attribute_value (id, shop_id, attribute_id, value, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: product_category; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.product_category (id, shop_id, name, created_at, updated_at) FROM stdin;
28f77189-11d3-4d7c-9006-7ec2398ee5e1	460d1109-a15c-4bcc-8c42-15bcdb170292	Điện gia dụng	2026-12-28 08:56:53.911424+07	2026-12-28 08:56:53.911434+07
d08976cf-3c50-4d1c-8a81-a59c7a1d4881	460d1109-a15c-4bcc-8c42-15bcdb170292	Gạch ốp lát	2026-12-28 08:56:53.927559+07	2026-12-28 08:56:53.927564+07
\.


--
-- Data for Name: sale_order; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.sale_order (id, shop_id, account_id, code, status, discount, note, created_at, updated_at, customer_name, customer_phone, payment_method, goods_total, total_amount, paid_amount, client_request_id, cancelled_at, cancel_reason) FROM stdin;
36d44578-1bdd-4e2b-bff3-5d1857fb22f5	460d1109-a15c-4bcc-8c42-15bcdb170292	d27119c9-931e-4805-99bf-9aae2d5abcf6	DH000001	1	20000	\N	2026-12-28 08:56:55.97154+07	2026-12-28 08:56:57.1571+07	Anh Tuấn	0988777666	0	1580000	1560000	1560000	15218e3b-cd5b-413c-9a51-f26689009efe	\N	\N
39009b26-f90c-48ef-9b2e-522e053927e3	460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	DH000002	2	0	\N	2026-12-28 08:56:57.551947+07	2026-12-28 08:56:57.955672+07	\N	\N	1	320000	320000	320000	e01307fa-abf9-402e-bed8-01a99901e1f4	2026-12-28 08:56:57.955466+07	Khách trả lại
\.


--
-- Data for Name: sale_order_product; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.sale_order_product (id, sale_order_id, product_id, product_code, product_name, product_sale_price, product_cost_price, product_quantity, sort_order, product_unit_name, product_unit_price, line_total) FROM stdin;
6c6710a8-6489-4431-b45e-5da7b3c1f3d4	36d44578-1bdd-4e2b-bff3-5d1857fb22f5	665aa837-5197-47bd-84db-93fcc64d0917	SP000001	Ấm siêu tốc 1.7L	320000	280000	2.00	0	cái	300000	600000
9e3f3ff8-e464-4a4b-8d5e-3ffbf1f974b4	36d44578-1bdd-4e2b-bff3-5d1857fb22f5	e0b4ef4a-cf3c-47bb-9513-e900bde235f2	SP000002	Gạch thẻ ốp trang trí	280000	205000	3.50	1	m²	280000	980000
08e5e03a-b7ad-41c8-96fb-09ed282a8ffd	39009b26-f90c-48ef-9b2e-522e053927e3	665aa837-5197-47bd-84db-93fcc64d0917	SP000001	Ấm siêu tốc 1.7L	320000	280000	1.00	0	cái	320000	320000
\.


--
-- Data for Name: shop; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.shop (id, name, created_at, updated_at, description, address, phone, tax_code) FROM stdin;
460d1109-a15c-4bcc-8c42-15bcdb170292	Cửa hàng Điện nước Gia Đình	2026-12-28 08:56:52.543985+07	2026-12-28 08:56:52.543998+07	\N	\N	\N	\N
\.


--
-- Data for Name: shop_account; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.shop_account (shop_id, account_id, role_code, created_at, updated_at) FROM stdin;
460d1109-a15c-4bcc-8c42-15bcdb170292	0c670c59-c759-407d-8b37-d84f42139886	11	2026-12-28 08:56:52.592926+07	2026-12-28 08:56:52.592935+07
460d1109-a15c-4bcc-8c42-15bcdb170292	d27119c9-931e-4805-99bf-9aae2d5abcf6	01	2026-12-28 08:56:52.59657+07	2026-12-28 08:56:52.596574+07
\.


--
-- Data for Name: stock; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.stock (id, shop_id, product_id, account_id, sale_order_id, amount, note, created_at, seq, type, balance, stock_receipt_id) FROM stdin;
9d4ee3f1-4f5e-4359-a40d-dde120e9d001	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	0c670c59-c759-407d-8b37-d84f42139886	\N	10.00	Tồn ban đầu	2026-12-28 08:56:54.758509+07	1	0	10.00	\N
690a1c5f-7bd1-45df-9003-6e04c61b2c11	460d1109-a15c-4bcc-8c42-15bcdb170292	e0b4ef4a-cf3c-47bb-9513-e900bde235f2	0c670c59-c759-407d-8b37-d84f42139886	\N	20.00	Tồn ban đầu	2026-12-28 08:56:55.143312+07	2	0	20.00	\N
b050d94d-d22c-4969-bfed-f44d2c34facb	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	d27119c9-931e-4805-99bf-9aae2d5abcf6	\N	5.00	Nhập hàng PN000001	2026-12-28 08:56:55.553062+07	3	3	15.00	0a7b3e0c-39ea-46f2-82b4-161dfb7b389b
d040b404-b5e1-4d3a-b4dc-b5e05590450d	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	d27119c9-931e-4805-99bf-9aae2d5abcf6	36d44578-1bdd-4e2b-bff3-5d1857fb22f5	-2.00	Đơn hàng DH000001	2026-12-28 08:56:55.972913+07	4	1	13.00	\N
fdea8fff-f777-48b2-a981-312070496e12	460d1109-a15c-4bcc-8c42-15bcdb170292	e0b4ef4a-cf3c-47bb-9513-e900bde235f2	d27119c9-931e-4805-99bf-9aae2d5abcf6	36d44578-1bdd-4e2b-bff3-5d1857fb22f5	-3.50	Đơn hàng DH000001	2026-12-28 08:56:55.973115+07	5	1	16.50	\N
e3ca6a49-9990-486c-b461-9eeef58c9f91	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	0c670c59-c759-407d-8b37-d84f42139886	39009b26-f90c-48ef-9b2e-522e053927e3	-1.00	Đơn hàng DH000002	2026-12-28 08:56:57.552424+07	6	1	12.00	\N
e68f7427-ffa7-4569-8485-105a6e22413a	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	0c670c59-c759-407d-8b37-d84f42139886	39009b26-f90c-48ef-9b2e-522e053927e3	1.00	Hủy đơn DH000002	2026-12-28 08:56:57.955362+07	7	2	13.00	\N
d31118bc-0e5a-48e3-9a1d-1b31292d93c0	460d1109-a15c-4bcc-8c42-15bcdb170292	665aa837-5197-47bd-84db-93fcc64d0917	0c670c59-c759-407d-8b37-d84f42139886	\N	-1.00	1 cái vỡ vòi	2026-12-28 08:56:58.379239+07	8	4	12.00	\N
\.


--
-- Data for Name: stock_receipt; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.stock_receipt (id, shop_id, account_id, supplier_id, code, total_amount, note, client_request_id, created_at) FROM stdin;
0a7b3e0c-39ea-46f2-82b4-161dfb7b389b	460d1109-a15c-4bcc-8c42-15bcdb170292	d27119c9-931e-4805-99bf-9aae2d5abcf6	4e8c02b8-8a24-4feb-9652-a9c97f5bf856	PN000001	1400000	\N	2b319ee9-4d87-49c2-b199-20a151781fd4	2026-12-28 08:56:55.551954+07
\.


--
-- Data for Name: stock_receipt_product; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.stock_receipt_product (id, stock_receipt_id, product_id, product_code, product_name, product_unit_name, quantity, cost_price, line_total, sort_order) FROM stdin;
822508c7-6641-4cad-98f2-3fc914cd4d88	0a7b3e0c-39ea-46f2-82b4-161dfb7b389b	665aa837-5197-47bd-84db-93fcc64d0917	SP000001	Ấm siêu tốc 1.7L	cái	5.00	280000	1400000	0
\.


--
-- Data for Name: supplier; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.supplier (id, shop_id, name, phone, address, note, is_active, created_at, updated_at) FROM stdin;
4e8c02b8-8a24-4feb-9652-a9c97f5bf856	460d1109-a15c-4bcc-8c42-15bcdb170292	Điện máy Hoà Bình	0243 888 999	Hà Nội	\N	f	2026-12-28 08:56:54.300657+07	2026-12-28 08:56:59.69041+07
\.


--
-- Name: stock_seq_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.stock_seq_seq', 8, true);


--
-- Name: account account_phone_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account
    ADD CONSTRAINT account_phone_key UNIQUE (phone);


--
-- Name: account account_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.account
    ADD CONSTRAINT account_pkey PRIMARY KEY (id);


--
-- Name: action_history action_history_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.action_history
    ADD CONSTRAINT action_history_pkey PRIMARY KEY (id);


--
-- Name: error_log error_log_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.error_log
    ADD CONSTRAINT error_log_code_key UNIQUE (code);


--
-- Name: error_log error_log_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.error_log
    ADD CONSTRAINT error_log_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: product_attribute_link pk_product_attribute_link; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_link
    ADD CONSTRAINT pk_product_attribute_link PRIMARY KEY (product_id, attribute_id);


--
-- Name: product_attribute product_attribute_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute
    ADD CONSTRAINT product_attribute_pkey PRIMARY KEY (id);


--
-- Name: product_attribute_value product_attribute_value_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_value
    ADD CONSTRAINT product_attribute_value_pkey PRIMARY KEY (id);


--
-- Name: product_category product_category_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_category
    ADD CONSTRAINT product_category_pkey PRIMARY KEY (id);


--
-- Name: product product_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT product_pkey PRIMARY KEY (id);


--
-- Name: sale_order sale_order_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order
    ADD CONSTRAINT sale_order_pkey PRIMARY KEY (id);


--
-- Name: sale_order_product sale_order_product_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order_product
    ADD CONSTRAINT sale_order_product_pkey PRIMARY KEY (id);


--
-- Name: shop_account shop_account_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.shop_account
    ADD CONSTRAINT shop_account_pkey PRIMARY KEY (shop_id, account_id);


--
-- Name: shop shop_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.shop
    ADD CONSTRAINT shop_pkey PRIMARY KEY (id);


--
-- Name: stock stock_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT stock_pkey PRIMARY KEY (id);


--
-- Name: stock_receipt stock_receipt_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT stock_receipt_pkey PRIMARY KEY (id);


--
-- Name: stock_receipt_product stock_receipt_product_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt_product
    ADD CONSTRAINT stock_receipt_product_pkey PRIMARY KEY (id);


--
-- Name: supplier supplier_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.supplier
    ADD CONSTRAINT supplier_pkey PRIMARY KEY (id);


--
-- Name: product_attribute uq_product_attribute_id_shop; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute
    ADD CONSTRAINT uq_product_attribute_id_shop UNIQUE (id, shop_id);


--
-- Name: product_attribute_value uq_product_attribute_value_id_attribute; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_value
    ADD CONSTRAINT uq_product_attribute_value_id_attribute UNIQUE (id, attribute_id);


--
-- Name: product_category uq_product_category_id_shop; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_category
    ADD CONSTRAINT uq_product_category_id_shop UNIQUE (id, shop_id);


--
-- Name: product uq_product_id_shop; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT uq_product_id_shop UNIQUE (id, shop_id);


--
-- Name: product uq_product_shop_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT uq_product_shop_code UNIQUE (shop_id, code);


--
-- Name: sale_order uq_sale_order_client_request; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order
    ADD CONSTRAINT uq_sale_order_client_request UNIQUE (shop_id, client_request_id);


--
-- Name: sale_order_product uq_sale_order_product; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order_product
    ADD CONSTRAINT uq_sale_order_product UNIQUE (sale_order_id, product_id);


--
-- Name: sale_order uq_sale_order_shop_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order
    ADD CONSTRAINT uq_sale_order_shop_code UNIQUE (shop_id, code);


--
-- Name: stock_receipt uq_stock_receipt_client_request; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT uq_stock_receipt_client_request UNIQUE (shop_id, client_request_id);


--
-- Name: stock_receipt_product uq_stock_receipt_product; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt_product
    ADD CONSTRAINT uq_stock_receipt_product UNIQUE (stock_receipt_id, product_id);


--
-- Name: stock_receipt uq_stock_receipt_shop_code; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT uq_stock_receipt_shop_code UNIQUE (shop_id, code);


--
-- Name: supplier uq_supplier_id_shop; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.supplier
    ADD CONSTRAINT uq_supplier_id_shop UNIQUE (id, shop_id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_action_history_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_action_history_account_id ON public.action_history USING btree (account_id);


--
-- Name: idx_action_history_detail_search; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_action_history_detail_search ON public.action_history USING gin (public.f_search_text(detail) public.gin_trgm_ops);


--
-- Name: idx_action_history_reference_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_action_history_reference_id ON public.action_history USING btree (reference_id, created_at DESC);


--
-- Name: idx_action_history_shop_id_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_action_history_shop_id_created_at ON public.action_history USING btree (shop_id, created_at DESC);


--
-- Name: idx_error_log_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_error_log_account_id ON public.error_log USING btree (account_id);


--
-- Name: idx_error_log_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_error_log_created_at ON public.error_log USING btree (created_at DESC);


--
-- Name: idx_product_attribute_link_attribute_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_link_attribute_id ON public.product_attribute_link USING btree (attribute_id);


--
-- Name: idx_product_attribute_link_value_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_link_value_id ON public.product_attribute_link USING btree (value_id);


--
-- Name: idx_product_attribute_product_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_product_id ON public.product_attribute USING btree (product_id);


--
-- Name: idx_product_attribute_shop_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_shop_id ON public.product_attribute USING btree (shop_id);


--
-- Name: idx_product_attribute_value_attribute_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_value_attribute_id ON public.product_attribute_value USING btree (attribute_id);


--
-- Name: idx_product_attribute_value_shop_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_attribute_value_shop_id ON public.product_attribute_value USING btree (shop_id);


--
-- Name: idx_product_category_shop_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_category_shop_id ON public.product_category USING btree (shop_id);


--
-- Name: idx_product_code_search; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_code_search ON public.product USING gin (public.f_search_text((code)::text) public.gin_trgm_ops);


--
-- Name: idx_product_name_search; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_name_search ON public.product USING gin (public.f_search_text((name)::text) public.gin_trgm_ops);


--
-- Name: idx_product_parent_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_parent_id ON public.product USING btree (parent_id);


--
-- Name: idx_product_product_category_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_product_category_id ON public.product USING btree (product_category_id);


--
-- Name: idx_product_supplier_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_product_supplier_id ON public.product USING btree (supplier_id);


--
-- Name: idx_sale_order_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sale_order_account_id ON public.sale_order USING btree (account_id);


--
-- Name: idx_sale_order_product_product_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sale_order_product_product_id ON public.sale_order_product USING btree (product_id);


--
-- Name: idx_sale_order_shop_id_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sale_order_shop_id_created_at ON public.sale_order USING btree (shop_id, created_at DESC);


--
-- Name: idx_sale_order_unpaid; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sale_order_unpaid ON public.sale_order USING btree (shop_id, created_at DESC) WHERE ((status = 1) AND (paid_amount < total_amount));


--
-- Name: idx_shop_account_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_shop_account_account_id ON public.shop_account USING btree (account_id);


--
-- Name: idx_stock_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_account_id ON public.stock USING btree (account_id);


--
-- Name: idx_stock_product_id_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_product_id_created_at ON public.stock USING btree (product_id, created_at DESC);


--
-- Name: idx_stock_receipt_account_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_receipt_account_id ON public.stock_receipt USING btree (account_id);


--
-- Name: idx_stock_receipt_product_product_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_receipt_product_product_id ON public.stock_receipt_product USING btree (product_id);


--
-- Name: idx_stock_receipt_shop_id_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_receipt_shop_id_created_at ON public.stock_receipt USING btree (shop_id, created_at DESC);


--
-- Name: idx_stock_receipt_supplier_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_receipt_supplier_id ON public.stock_receipt USING btree (supplier_id);


--
-- Name: idx_stock_sale_order_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_sale_order_id ON public.stock USING btree (sale_order_id);


--
-- Name: idx_stock_shop_id_created_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_shop_id_created_at ON public.stock USING btree (shop_id, created_at DESC);


--
-- Name: idx_stock_stock_receipt_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_stock_stock_receipt_id ON public.stock USING btree (stock_receipt_id);


--
-- Name: uq_product_category_shop_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_product_category_shop_name ON public.product_category USING btree (shop_id, lower(btrim((name)::text)));


--
-- Name: uq_stock_sale_order_product_type; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_stock_sale_order_product_type ON public.stock USING btree (sale_order_id, product_id, type) WHERE (sale_order_id IS NOT NULL);


--
-- Name: uq_stock_seq; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_stock_seq ON public.stock USING btree (seq);


--
-- Name: uq_supplier_shop_name; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_supplier_shop_name ON public.supplier USING btree (shop_id, lower((name)::text)) WHERE is_active;


--
-- Name: action_history trg_action_history_append_only; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_action_history_append_only BEFORE DELETE OR UPDATE ON public.action_history FOR EACH ROW EXECUTE FUNCTION public.f_action_history_append_only();


--
-- Name: action_history trg_action_history_no_truncate; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_action_history_no_truncate BEFORE TRUNCATE ON public.action_history FOR EACH STATEMENT EXECUTE FUNCTION public.f_append_only();


--
-- Name: stock trg_stock_append_only; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_stock_append_only BEFORE DELETE OR UPDATE ON public.stock FOR EACH ROW EXECUTE FUNCTION public.f_append_only();


--
-- Name: stock trg_stock_no_truncate; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER trg_stock_no_truncate BEFORE TRUNCATE ON public.stock FOR EACH STATEMENT EXECUTE FUNCTION public.f_append_only();


--
-- Name: action_history fk_action_history_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.action_history
    ADD CONSTRAINT fk_action_history_account FOREIGN KEY (account_id) REFERENCES public.account(id);


--
-- Name: action_history fk_action_history_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.action_history
    ADD CONSTRAINT fk_action_history_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE SET NULL;


--
-- Name: error_log fk_error_log_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.error_log
    ADD CONSTRAINT fk_error_log_account FOREIGN KEY (account_id) REFERENCES public.account(id) ON DELETE SET NULL;


--
-- Name: product_attribute_link fk_product_attribute_link_attribute; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_link
    ADD CONSTRAINT fk_product_attribute_link_attribute FOREIGN KEY (attribute_id) REFERENCES public.product_attribute(id) ON DELETE CASCADE;


--
-- Name: product_attribute_link fk_product_attribute_link_product; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_link
    ADD CONSTRAINT fk_product_attribute_link_product FOREIGN KEY (product_id) REFERENCES public.product(id) ON DELETE CASCADE;


--
-- Name: product_attribute_link fk_product_attribute_link_value; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_link
    ADD CONSTRAINT fk_product_attribute_link_value FOREIGN KEY (value_id, attribute_id) REFERENCES public.product_attribute_value(id, attribute_id) ON DELETE CASCADE;


--
-- Name: product_attribute fk_product_attribute_product; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute
    ADD CONSTRAINT fk_product_attribute_product FOREIGN KEY (product_id, shop_id) REFERENCES public.product(id, shop_id) ON DELETE CASCADE;


--
-- Name: product_attribute fk_product_attribute_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute
    ADD CONSTRAINT fk_product_attribute_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- Name: product_attribute_value fk_product_attribute_value_attribute; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_value
    ADD CONSTRAINT fk_product_attribute_value_attribute FOREIGN KEY (attribute_id, shop_id) REFERENCES public.product_attribute(id, shop_id) ON DELETE CASCADE;


--
-- Name: product_attribute_value fk_product_attribute_value_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_attribute_value
    ADD CONSTRAINT fk_product_attribute_value_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- Name: product_category fk_product_category_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_category
    ADD CONSTRAINT fk_product_category_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- Name: product fk_product_parent; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT fk_product_parent FOREIGN KEY (parent_id, shop_id) REFERENCES public.product(id, shop_id);


--
-- Name: product fk_product_product_category; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT fk_product_product_category FOREIGN KEY (product_category_id, shop_id) REFERENCES public.product_category(id, shop_id);


--
-- Name: product fk_product_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT fk_product_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- Name: product fk_product_supplier; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT fk_product_supplier FOREIGN KEY (supplier_id, shop_id) REFERENCES public.supplier(id, shop_id);


--
-- Name: sale_order fk_sale_order_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order
    ADD CONSTRAINT fk_sale_order_account FOREIGN KEY (account_id) REFERENCES public.account(id);


--
-- Name: sale_order_product fk_sale_order_product_product; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order_product
    ADD CONSTRAINT fk_sale_order_product_product FOREIGN KEY (product_id) REFERENCES public.product(id) ON DELETE SET NULL;


--
-- Name: sale_order_product fk_sale_order_product_sale_order; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order_product
    ADD CONSTRAINT fk_sale_order_product_sale_order FOREIGN KEY (sale_order_id) REFERENCES public.sale_order(id) ON DELETE CASCADE;


--
-- Name: sale_order fk_sale_order_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sale_order
    ADD CONSTRAINT fk_sale_order_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id);


--
-- Name: shop_account fk_shop_account_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.shop_account
    ADD CONSTRAINT fk_shop_account_account FOREIGN KEY (account_id) REFERENCES public.account(id);


--
-- Name: shop_account fk_shop_account_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.shop_account
    ADD CONSTRAINT fk_shop_account_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- Name: stock fk_stock_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT fk_stock_account FOREIGN KEY (account_id) REFERENCES public.account(id);


--
-- Name: stock fk_stock_product; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT fk_stock_product FOREIGN KEY (product_id, shop_id) REFERENCES public.product(id, shop_id);


--
-- Name: stock_receipt fk_stock_receipt_account; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT fk_stock_receipt_account FOREIGN KEY (account_id) REFERENCES public.account(id);


--
-- Name: stock_receipt_product fk_stock_receipt_product_product; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt_product
    ADD CONSTRAINT fk_stock_receipt_product_product FOREIGN KEY (product_id) REFERENCES public.product(id);


--
-- Name: stock_receipt_product fk_stock_receipt_product_receipt; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt_product
    ADD CONSTRAINT fk_stock_receipt_product_receipt FOREIGN KEY (stock_receipt_id) REFERENCES public.stock_receipt(id);


--
-- Name: stock_receipt fk_stock_receipt_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT fk_stock_receipt_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id);


--
-- Name: stock_receipt fk_stock_receipt_supplier; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_receipt
    ADD CONSTRAINT fk_stock_receipt_supplier FOREIGN KEY (supplier_id, shop_id) REFERENCES public.supplier(id, shop_id);


--
-- Name: stock fk_stock_sale_order; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT fk_stock_sale_order FOREIGN KEY (sale_order_id) REFERENCES public.sale_order(id);


--
-- Name: stock fk_stock_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT fk_stock_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id);


--
-- Name: stock fk_stock_stock_receipt; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock
    ADD CONSTRAINT fk_stock_stock_receipt FOREIGN KEY (stock_receipt_id) REFERENCES public.stock_receipt(id);


--
-- Name: supplier fk_supplier_shop; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.supplier
    ADD CONSTRAINT fk_supplier_shop FOREIGN KEY (shop_id) REFERENCES public.shop(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--


