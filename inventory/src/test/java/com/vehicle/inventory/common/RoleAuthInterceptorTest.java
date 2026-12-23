package com.vehicle.inventory.common;

import com.vehicle.inventory.common.exception.ForbiddenException;
import com.vehicle.inventory.common.exception.UnauthorizedException;
import com.vehicle.inventory.common.security.RequiresRole;
import com.vehicle.inventory.common.security.Role;
import com.vehicle.inventory.common.security.RoleAuthInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
class RoleAuthInterceptorTest {

    public static class Dummy {
        @RequiresRole(Role.MANAGER)
        public void managerOnly() {
        }

        public void open() {
        }
    }

    private final RoleAuthInterceptor interceptor = new RoleAuthInterceptor();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private HandlerMethod handler(String method) throws Exception {
        return new HandlerMethod(new Dummy(), Dummy.class.getMethod(method));
    }

    private MockHttpServletRequest request(String user, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (user != null) {
            request.addHeader(RoleAuthInterceptor.USER_HEADER, user);
        }
        if (role != null) {
            request.addHeader(RoleAuthInterceptor.ROLE_HEADER, role);
        }
        return request;
    }

    @Test
    void managerIsAllowedAndTheNameIsAvailableToTheController() throws Exception {
        MockHttpServletRequest request = request("  alice  ", "MANAGER");

        assertThat(interceptor.preHandle(request, response, handler("managerOnly"))).isTrue();
        assertThat(request.getAttribute(RoleAuthInterceptor.USER_ATTRIBUTE)).isEqualTo("alice");
    }

    @Test
    void roleIsCaseInsensitive() throws Exception {
        assertThat(interceptor.preHandle(request("alice", "manager"), response, handler("managerOnly"))).isTrue();
    }

    @Test
    void missingHeadersMean401() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request(null, null), response, handler))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void missingRoleHeaderMeans401() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request("alice", null), response, handler))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void missingNameMeans401() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request(null, "MANAGER"), response, handler))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void blankOrUnsafeNamesMean401() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request("   ", "MANAGER"), response, handler))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> interceptor.preHandle(request("bob\r\nFAKE LOG LINE", "MANAGER"), response, handler))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> interceptor.preHandle(request("<script>", "MANAGER"), response, handler))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> interceptor.preHandle(request("x".repeat(101), "MANAGER"), response, handler))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void viewerRoleMeans403() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request("alice", "VIEWER"), response, handler))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void unknownRoleMeans403() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request("alice", "ADMIN"), response, handler))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void methodsWithoutTheAnnotationStayOpen() throws Exception {
        assertThat(interceptor.preHandle(request(null, null), response, handler("open"))).isTrue();
    }

    @Test
    void errorMessagesDoNotEchoHeaderValues() throws Exception {
        HandlerMethod handler = handler("managerOnly");

        assertThatThrownBy(() -> interceptor.preHandle(request("alice", "SECRET-ROLE-TEXT"), response, handler))
                .hasMessageNotContaining("SECRET-ROLE-TEXT");
    }
}
