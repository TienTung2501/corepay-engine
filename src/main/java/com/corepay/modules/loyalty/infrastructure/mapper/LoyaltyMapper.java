package com.corepay.modules.loyalty.infrastructure.mapper;

import com.corepay.modules.loyalty.domain.entity.LoyaltyAccount;
import com.corepay.modules.loyalty.infrastructure.persistence.entity.LoyaltyAccountJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface LoyaltyMapper {
    LoyaltyMapper INSTANCE = Mappers.getMapper(LoyaltyMapper.class);

    LoyaltyAccount toDomain(LoyaltyAccountJpaEntity entity);
    LoyaltyAccountJpaEntity toEntity(LoyaltyAccount domain);
}