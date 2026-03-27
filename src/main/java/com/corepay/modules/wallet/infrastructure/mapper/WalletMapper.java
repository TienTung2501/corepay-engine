package com.corepay.modules.wallet.infrastructure.mapper;

import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.infrastructure.persistence.entity.WalletJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface WalletMapper {
    WalletMapper INSTANCE = Mappers.getMapper(WalletMapper.class);

    Wallet toDomain(WalletJpaEntity entity);
    
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    WalletJpaEntity toEntity(Wallet domain);
}