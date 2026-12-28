package com.thesis.backend.mapper.supplier;

import java.util.List;

import org.mapstruct.Mapper;

import com.thesis.backend.dto.supplier.response.SupplierResponse;
import com.thesis.backend.entity.supplier.Supplier;

/** Đổi nhà phân phối trong database thành dạng trả về cho giao diện. */
@Mapper(componentModel = "spring")
public interface SupplierMapper {
    SupplierResponse toResponse(Supplier supplier);

    List<SupplierResponse> toResponses(List<Supplier> suppliers);
}
