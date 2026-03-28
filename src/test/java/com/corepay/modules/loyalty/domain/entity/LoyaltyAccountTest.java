package com.corepay.modules.loyalty.domain.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoyaltyAccountTest {

    @Test
    void shouldInitializeWithDefaultState_whenCreateIsCalled() {
        // Arrange + Act
        LoyaltyAccount account = LoyaltyAccount.create("loyalty-1", "user-1");

        // Assert
        assertThat(account.getId()).isEqualTo("loyalty-1");
        assertThat(account.getUserId()).isEqualTo("user-1");
        assertThat(account.getPoints()).isEqualTo(0);
        assertThat(account.getCreatedAt()).isNotNull();
        assertThat(account.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldIncreasePoints_whenAddPositivePoints() {
        // Arrange
        LoyaltyAccount account = LoyaltyAccount.create("loyalty-1", "user-1");
        var beforeUpdate = account.getUpdatedAt();

        // Act
        account.addPoints(25);

        // Assert
        assertThat(account.getPoints()).isEqualTo(25);
        assertThat(account.getUpdatedAt()).isAfterOrEqualTo(beforeUpdate);
    }

    @Test
    void shouldThrowException_whenAddNegativePoints() {
        // Arrange
        LoyaltyAccount account = LoyaltyAccount.create("loyalty-1", "user-1");

        // Act + Assert
        assertThatThrownBy(() -> account.addPoints(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Earned points cannot be negative");
    }
}