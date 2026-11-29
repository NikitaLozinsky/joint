package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.server.auth.RestErrorHandler;

class RestErrorHandlerTest {

    @ParameterizedTest
    @CsvSource({
        "bad_request,400",
        "unauthorized,401",
        "forbidden,403",
        "not_found,404",
        "username_taken,409",
        "internal_error,500"
    })
    void mapsProtocolErrorCodesToHttpStatuses(String code, int status) {
        var response = new RestErrorHandler().handleJointException(new JointException(code, "Request failed"));

        assertThat(response.getStatusCode().value()).isEqualTo(status);
        assertThat(response.getBody()).isEqualTo(new ApiError(code, "Request failed"));
    }
}
