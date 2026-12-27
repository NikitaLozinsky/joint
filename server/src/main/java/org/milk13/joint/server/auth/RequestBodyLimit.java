package org.milk13.joint.server.auth;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Type;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.server.JointException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/** Check the entire REST body before decoding, including bytes after the first JSON value. */
@ControllerAdvice
public class RequestBodyLimit extends RequestBodyAdviceAdapter {
    static final int MAX_BYTES = 64 * 1024;

    @Override
    public boolean supports(MethodParameter parameter, Type type, Class<? extends HttpMessageConverter<?>> converter) {
        return true;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage input, MethodParameter parameter, Type type,
                                           Class<? extends HttpMessageConverter<?>> converter) throws IOException {
        if (input.getHeaders().getContentLength() > MAX_BYTES) {
            throw tooLarge();
        }
        byte[] bytes = input.getBody().readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) {
            throw tooLarge();
        }
        return new HttpInputMessage() {
            private final ByteArrayInputStream body = new ByteArrayInputStream(bytes);

            @Override
            public ByteArrayInputStream getBody() {
                return body;
            }

            @Override
            public HttpHeaders getHeaders() {
                return input.getHeaders();
            }
        };
    }

    private static JointException tooLarge() {
        return new JointException(ErrorCodes.TOO_LARGE, "Request body exceeds 64 KiB");
    }
}
