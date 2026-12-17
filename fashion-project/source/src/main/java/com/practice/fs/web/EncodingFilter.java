package com.practice.fs.web;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.db.TxAuditGuard;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Chuẩn hóa encoding UTF-8 và gán UserObject mặc định trong session phục vụ môi trường luyện tập.
 */
@WebFilter("/*")
public class EncodingFilter implements Filter {

    private static final String DEFAULT_DEV_EMP = "EMP_SEL1";

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        try {
            if (request instanceof HttpServletRequest) {
                HttpServletRequest httpReq = (HttpServletRequest) request;
                HttpSession session = httpReq.getSession(true);
                if (session.getAttribute(AppContext.SESSION_USER_KEY) == null) {
                    UserObject defaultUser = AppContext.loadUserFromDb(DEFAULT_DEV_EMP);
                    if (defaultUser != null) {
                        session.setAttribute(AppContext.SESSION_USER_KEY, defaultUser);
                    }
                }
            }
            chain.doFilter(request, response);
        } finally {
            TxAuditGuard.clearThread();
        }
    }

    @Override
    public void destroy() {
    }
}
