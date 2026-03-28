package com.corepay.modules.wallet.presentation.controller;

import com.corepay.modules.wallet.application.dto.request.TransferRequest;
import com.corepay.modules.wallet.application.service.DepositMoneyService;
import com.corepay.modules.wallet.application.service.TransferMoneyService;
import com.corepay.modules.wallet.domain.entity.Wallet;
import com.corepay.modules.wallet.domain.port.WalletRepository;
import com.corepay.shared.security.JwtTokenProvider;
import com.corepay.shared.security.TokenBlacklistService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WalletController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@TestPropertySource(properties = "logging.config=classpath:logback-test.xml")
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DepositMoneyService depositMoneyService;

    @MockBean
    private TransferMoneyService transferMoneyService;

    @MockBean
    private WalletRepository walletRepository;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

	@MockBean
	private TokenBlacklistService tokenBlacklistService;

	@MockBean
	private StringRedisTemplate stringRedisTemplate;

	@MockBean
	private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void shouldReturn200Ok_whenTransferRequestIsValid() throws Exception {
	// Arrange
	TransferRequest request = new TransferRequest();
	request.setFromId("wallet-1");
	request.setToId("wallet-2");
	request.setAmount(new BigDecimal("100000"));
	request.setPinCode("123456");

	doNothing().when(transferMoneyService)
		.transfer("user-1", "wallet-1", "wallet-2", new BigDecimal("100000"), "123456");

	// Act + Assert
	mockMvc.perform(post("/api/v1/wallets/transfer")
			.contentType(MediaType.APPLICATION_JSON)
			.content(objectMapper.writeValueAsString(request)))
		.andExpect(status().isOk());

	verify(transferMoneyService)
		.transfer(eq("user-1"), eq("wallet-1"), eq("wallet-2"), eq(new BigDecimal("100000")), eq("123456"));
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void shouldReturn400BadRequest_whenTransferAmountIsZero() throws Exception {
	// Arrange
	TransferRequest request = new TransferRequest();
	request.setFromId("wallet-1");
	request.setToId("wallet-2");
	request.setAmount(BigDecimal.ZERO);
	request.setPinCode("123456");

	// Act + Assert
	mockMvc.perform(post("/api/v1/wallets/transfer")
			.contentType(MediaType.APPLICATION_JSON)
			.content(objectMapper.writeValueAsString(request)))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.amount").value("Transfer amount must be at least 1"));
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void shouldReturn400BadRequest_whenPinCodeIsTooShort() throws Exception {
	// Arrange
	TransferRequest request = new TransferRequest();
	request.setFromId("wallet-1");
	request.setToId("wallet-2");
	request.setAmount(new BigDecimal("100000"));
	request.setPinCode("123");

	// Act + Assert
	mockMvc.perform(post("/api/v1/wallets/transfer")
			.contentType(MediaType.APPLICATION_JSON)
			.content(objectMapper.writeValueAsString(request)))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.pinCode").value("PIN must be exactly 6 digits"));
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void shouldReturn200Ok_whenGetWalletAndUserIsOwner() throws Exception {
	// Arrange
	Wallet wallet = new Wallet("wallet-1", "user-1", new BigDecimal("100000"), "VND", 0L);
	when(walletRepository.findById("wallet-1")).thenReturn(Optional.of(wallet));

	// Act + Assert
	mockMvc.perform(get("/api/v1/wallets/wallet-1"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value("wallet-1"))
		.andExpect(jsonPath("$.balance").value(100000));
    }

    @Test
    @WithMockUser(username = "user-1", roles = "USER")
    void shouldReturn403Forbidden_whenGetWalletOfAnotherUser() throws Exception {
	// Arrange
	Wallet wallet = new Wallet("wallet-1", "user-2", new BigDecimal("100000"), "VND", 0L);
	when(walletRepository.findById("wallet-1")).thenReturn(Optional.of(wallet));

	// Act + Assert
	mockMvc.perform(get("/api/v1/wallets/wallet-1"))
		.andExpect(status().isForbidden());
    }
}

