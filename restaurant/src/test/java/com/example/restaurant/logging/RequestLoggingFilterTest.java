package com.example.restaurant.logging;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(OutputCaptureExtension.class)
class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();

    @Test
    void logsMethodUriStatusAndTimeWithoutQueryString(CapturedOutput output) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/restaurants");
        request.setQueryString("search=Иванов");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                ((MockHttpServletResponse) res).setStatus(404);
            }
        };

        filter.doFilter(request, response, chain);

        assertThat(output).containsPattern("HTTP GET /restaurants -> 404 \\(\\d+ мс\\)")
                .doesNotContain("search=");
    }

    @Test
    void skipsStaticResources(CapturedOutput output) throws Exception {
        for (String uri : new String[]{"/css/style.css", "/js/main.js", "/images/a.jpg", "/favicon.ico"}) {
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(new MockHttpServletRequest("GET", uri), new MockHttpServletResponse(), chain);
            assertThat(chain.getRequest()).isNotNull();
        }
        assertThat(output).doesNotContain("HTTP GET");
    }

    @Test
    void logsEvenWhenChainThrows(CapturedOutput output) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
                    throws ServletException {
                throw new ServletException("boom");
            }
        };

        assertThatThrownBy(() -> filter.doFilter(request, new MockHttpServletResponse(), chain))
                .isInstanceOf(ServletException.class);
        assertThat(output).contains("HTTP POST /bookings -> 200");
    }
}
