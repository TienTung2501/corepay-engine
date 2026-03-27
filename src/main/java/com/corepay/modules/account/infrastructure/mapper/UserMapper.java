package com.corepay.modules.account.infrastructure.mapper;

import com.corepay.modules.account.domain.entity.User;
import com.corepay.modules.account.infrastructure.persistence.entity.UserJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserMapper INSTANCE = Mappers.getMapper(UserMapper.class);

    User toDomain(UserJpaEntity entity);
    UserJpaEntity toEntity(User domain);
}