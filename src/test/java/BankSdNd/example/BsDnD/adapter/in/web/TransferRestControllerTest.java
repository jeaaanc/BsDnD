package BankSdNd.example.BsDnD.adapter.in.web;

import BankSdNd.example.BsDnD.adapter.in.web.dto.TransferRequest;
import BankSdNd.example.BsDnD.adapter.in.web.handler.GlobalExceptionHandler;
import BankSdNd.example.BsDnD.core.domain.exception.AccountNotFoundException;
import BankSdNd.example.BsDnD.core.domain.exception.SameAccountTransferException;
import BankSdNd.example.BsDnD.core.domain.exception.UnauthorizedOperationException;
import BankSdNd.example.BsDnD.core.domain.model.BankUser;
import BankSdNd.example.BsDnD.core.port.in.TransferMoneyUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransferRestControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TransferMoneyUseCase transferMoneyUseCase;

    @InjectMocks
    private TransferRestController transferRestController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final String BASE_URL = "/api/transfers";
    private final String SOURCE_ACCOUNT = "12345-6";
    private final String TARGET_ACCOUNT = "65432-1";
    private final BigDecimal VALID_AMOUNT = new BigDecimal("100");
    private final String VALID_PASSWORD = "1234";

    @BeforeEach
    void setUp() {
        BankUser authenticatedUser = BankUser.builder().id(USER_ID).build();

        mockMvc = MockMvcBuilders.standaloneSetup(transferRestController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new HandlerMethodArgumentResolver() {
                    @Override
                    public boolean supportsParameter(MethodParameter parameter) {
                        return parameter.getParameterType().equals(BankUser.class);
                    }

                    @Override
                    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                        return authenticatedUser;
                    }
                })
                .build();
    }

    @Test
    @DisplayName("Should return 200 OK on successful transfer using the authenticated user id")
    void shouldTransferSuccessfully() throws Exception {

        TransferRequest request = new TransferRequest(SOURCE_ACCOUNT, TARGET_ACCOUNT, VALID_AMOUNT, VALID_PASSWORD);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer completed successfully!"));

        verify(transferMoneyUseCase).transfer(eq(USER_ID), eq(SOURCE_ACCOUNT), eq(TARGET_ACCOUNT),
                eq(VALID_AMOUNT), eq(VALID_PASSWORD));
    }

    @Test
    @DisplayName("Should read the transaction password from the 'transactionPassword' JSON field")
    void shouldReadTransactionPasswordField() throws Exception {

        String json = """
                {"sourceAccountNumber":"12345-6","destinationAccountNumber":"65432-1",
                 "amount":100,"transactionPassword":"1234"}
                """;

        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());

        verify(transferMoneyUseCase).transfer(eq(USER_ID), eq(SOURCE_ACCOUNT), eq(TARGET_ACCOUNT),
                eq(VALID_AMOUNT), eq("1234"));
    }

    @Test
    @DisplayName("Should return 400 when the legacy 'password' field is sent instead of 'transactionPassword'")
    void shouldRejectLegacyPasswordField() throws Exception {

        String json = """
                {"sourceAccountNumber":"12345-6","destinationAccountNumber":"65432-1",
                 "amount":100,"password":"1234"}
                """;

        mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.transactionPassword").exists());
    }

    @Test
    @DisplayName("Should return 400 Bad Request on validation failure")
    void shouldReturnBadRequestOnValidationFailure() throws Exception {

        TransferRequest request = new TransferRequest("", TARGET_ACCOUNT, new BigDecimal("-10"), "");

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("$$-Validation Error"))
                .andExpect(jsonPath("$.sourceAccountNumber").exists())
                .andExpect(jsonPath("$.amount").exists())
                .andExpect(jsonPath("$.transactionPassword").exists());
    }

    @Test
    @DisplayName("Should return 404 Not Found when account does not exist")
    void shouldReturnNotFoundWhenAccountDoesNotExist() throws Exception {

        TransferRequest request = new TransferRequest(SOURCE_ACCOUNT, TARGET_ACCOUNT, VALID_AMOUNT, VALID_PASSWORD);
        String errorMessage = "error.account_not_found";

        doThrow(new AccountNotFoundException(errorMessage))
                .when(transferMoneyUseCase).transfer(any(), any(), any(), any(), any(String.class));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"))
                .andExpect(jsonPath("$.detail").value(errorMessage));
    }

    @Test
    @DisplayName("Should return 403 Forbidden when the origin account belongs to another user")
    void shouldReturnForbiddenWhenNotOwner() throws Exception {

        TransferRequest request = new TransferRequest(SOURCE_ACCOUNT, TARGET_ACCOUNT, VALID_AMOUNT, VALID_PASSWORD);

        doThrow(new UnauthorizedOperationException("error.unauthorized_operation"))
                .when(transferMoneyUseCase).transfer(any(), any(), any(), any(), any(String.class));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("error.unauthorized_operation"));
    }

    @Test
    @DisplayName("Should return 422 when origin and destination are the same account")
    void shouldReturnUnprocessableWhenSameAccount() throws Exception {

        TransferRequest request = new TransferRequest(SOURCE_ACCOUNT, SOURCE_ACCOUNT, VALID_AMOUNT, VALID_PASSWORD);

        doThrow(new SameAccountTransferException("error.same_account_transfer"))
                .when(transferMoneyUseCase).transfer(any(), any(), any(), any(), any(String.class));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("error.same_account_transfer"));
    }

    @Test
    @DisplayName("TransferRequest should expose transactionPassword as record component")
    void requestShouldHaveTransactionPasswordComponent() {

        TransferRequest request = new TransferRequest(SOURCE_ACCOUNT, TARGET_ACCOUNT, VALID_AMOUNT, VALID_PASSWORD);

        assertEquals(VALID_PASSWORD, request.transactionPassword());
    }
}
