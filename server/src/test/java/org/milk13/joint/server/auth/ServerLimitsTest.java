package org.milk13.joint.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ServerLimitsTest {
    private final AuthService auth = mock(AuthService.class);

    private MockMvc mvc() {
        when(auth.login(any())).thenThrow(new AuthException(ErrorCodes.UNAUTHORIZED, "Wrong credentials"));
        return MockMvcBuilders.standaloneSetup(new AuthController(auth, null, null, null))
                .setControllerAdvice(new RestErrorHandler(), new RequestBodyLimit()).build();
    }

    @Test
    void addressLimitSpansNamesAndExpires() {
        AtomicLong time = new AtomicLong();
        LoginLimits limits = new LoginLimits(time::get);
        for (int i = 0; i < 60; i++) {
            limits.check("a", "name" + i);
        }
        limits.check("b", "other");
        time.set(59_000_000_001L);
        var failure = assertThrows(LoginLimits.Limited.class, () -> limits.check("a", "other"));
        assertThat(failure.retryAfter).isEqualTo(1);
        time.set(60_000_000_000L);
        limits.check("a", "other");
    }

    @Test
    void concurrentAttemptsShareNameAcrossAddressesAndRecover() {
        AtomicLong time = new AtomicLong();
        LoginLimits limits = new LoginLimits(time::get);
        long accepted = IntStream.range(0, 100).parallel().filter(i -> {
            try {
                limits.check("address" + i, i % 2 == 0 ? "Alice" : "ALICE");
                return true;
            } catch (LoginLimits.Limited e) {
                return false;
            }
        }).count();
        assertThat(accepted).isEqualTo(10);
        time.set(60_000_000_000L);
        limits.check("another", "alice");
    }

    @Test
    void rejectsBeforePasswordCheck() throws Exception {
        MockMvc mvc = mvc();
        for (int i = 0; i < 11; i++) {
            var result = mvc.perform(post(ProtocolConstants.LOGIN_PATH).contentType("application/json")
                    .content("{\"username\":\"bob\",\"password\":\"wrong\"}"));
            if (i < 10) {
                result.andExpect(status().isUnauthorized());
            } else {
                result.andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"))
                        .andExpect(jsonPath("$.code").value("rate_limited"));
            }
        }
        verify(auth, times(10)).login(any());
    }

    @Test
    void rejectsUnannouncedBytes() {
        var input = new MockHttpInputMessage(new byte[65537]);
        assertThat(input.getHeaders().getContentLength()).isEqualTo(-1);
        var failure = assertThrows(org.milk13.joint.server.JointException.class,
                () -> new RequestBodyLimit().beforeBodyRead(input, null, null, null));
        assertThat(failure.code()).isEqualTo("too_large");
    }

    @Test
    void checksActualBytesBeforeDeserialization() throws Exception {
        MockMvc mvc = mvc();
        String body = "{}" + " ".repeat(65534);
        mvc.perform(post(ProtocolConstants.LOGIN_PATH).contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
        for (long length : new long[]{-1, 2, 65537}) {
            mvc.perform(post(ProtocolConstants.LOGIN_PATH).contentType("application/json").content(body + " ")
                    .with(request -> {
                        request.removeHeader("Content-Length");
                        if (length >= 0) {
                            request.addHeader("Content-Length", length);
                        }
                        return request;
                    }))
                    .andExpect(status().is(413)).andExpect(jsonPath("$.code").value("too_large"));
        }
        verify(auth, times(1)).login(any());
    }
}
