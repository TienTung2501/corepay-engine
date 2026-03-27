package com.corepay.modules.payment.infrastructure.mapper;

import com.corepay.modules.payment.domain.entity.PaymentOrder;
import com.corepay.modules.payment.infrastructure.persistence.entity.PaymentOrderJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface PaymentOrderMapper {
    PaymentOrderMapper INSTANCE = Mappers.getMapper(PaymentOrderMapper.class);

    PaymentOrder toDomain(PaymentOrderJpaEntity entity);
    PaymentOrderJpaEntity toEntity(PaymentOrder domain);
}