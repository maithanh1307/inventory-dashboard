package com.vehicle.inventory.common.security;

import com.vehicle.inventory.common.exception.ForbiddenException;
import com.vehicle.inventory.common.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.regex.Pattern;

@Component
public class RoleAuthInterceptor implements HandlerInterceptor {

    public static final String USER_HEADER = "X-User-Name";
    public static final String ROLE_HEADER = "X-User-Role";
    public static final String USER_ATTRIBUTE = "authenticatedUserName";

    // Plain characters only: the name is stored in the database and written to logs.
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9 ._@-]{1,100}");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequiresRole required = handlerMethod.getMethodAnnotation(RequiresRole.class);
        if (required == null) {
            return true;
        }

        String userName = request.getHeader(USER_HEADER);
        String roleText = request.getHeader(ROLE_HEADER);
        if (userName == null || roleText == null || !SAFE_NAME.matcher(userName.trim()).matches()) {
            throw new UnauthorizedException("Missing or invalid " + USER_HEADER + " / " + ROLE_HEADER + " headers");
        }

        Role role = Role.parse(roleText).orElse(null);
        if (role != required.value()) {
            throw new ForbiddenException("This action requires the " + required.value() + " role");
        }

        request.setAttribute(USER_ATTRIBUTE, userName.trim());
        return true;
    }
}

