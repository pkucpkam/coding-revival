package com.practice.fs.web;

import com.practice.ebaf.auth.UserObject;
import com.practice.ebaf.bean.UCBean;
import com.practice.ebaf.bean.UCRequest;
import com.practice.ebaf.bean.UCResponse;
import com.practice.ebaf.db.TxAuditGuard;
import com.practice.fs.common.FSUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Servlet điều phối trung tâm:
 * - /health: kiểm tra trạng thái server & số bảng FS_*
 * - /dev/switch-user?empNo=...: đổi UserObject trong session (đọc từ DB, phục vụ luyện các vai trò)
 * - /uc/<UC_CODE>: gọi UCBean tương ứng (ví dụ /uc/SYS_0000, /uc/FSK0_0100, ...)
 */
@WebServlet(urlPatterns = {"/uc/*", "/health", "/dev/switch-user"})
public class FrontControllerServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handleRequest(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handleRequest(req, resp);
    }

    private void handleRequest(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String servletPath = req.getServletPath();
        try {
            if ("/health".equals(servletPath)) {
                handleHealth(resp);
                return;
            }
            if ("/dev/switch-user".equals(servletPath)) {
                handleSwitchUser(req, resp);
                return;
            }
            if ("/uc".equals(servletPath)) {
                handleUseCase(req, resp);
                return;
            }
            writeJson(resp, 404, UCResponse.errorJson(404, "Unsupported route: " + servletPath).getJsonBody());
        } catch (Exception e) {
            getServletContext().log("[e-BAF FS] Request error on " + req.getRequestURI(), e);
            writeJson(resp, 500, UCResponse.errorJson(500, e.getMessage()).getJsonBody());
        } finally {
            TxAuditGuard.clearThread();
        }
    }

    private void handleHealth(HttpServletResponse resp) throws IOException {
        Map<String, Object> health = new LinkedHashMap<String, Object>();
        health.put("ok", Boolean.TRUE);
        health.put("status", "UP");
        health.put("engine", "H2 (MODE=DB2)");
        health.put("fsTableCount", Integer.valueOf(AppContext.countFsTables()));
        writeJson(resp, 200, health);
    }

    private void handleSwitchUser(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String empNo = req.getParameter("empNo");
        if (FSUtil.isBlank(empNo)) {
            writeJson(resp, 400, UCResponse.errorJson(400, "Missing empNo parameter").getJsonBody());
            return;
        }
        UserObject loaded = AppContext.loadUserFromDb(empNo.trim());
        if (loaded == null) {
            writeJson(resp, 404, UCResponse.errorJson(404, "Employee not found: " + empNo).getJsonBody());
            return;
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(AppContext.SESSION_USER_KEY, loaded);

        String redirect = req.getParameter("redirect");
        if (!FSUtil.isBlank(redirect) && redirect.startsWith("/") && !redirect.startsWith("//")) {
            resp.sendRedirect(req.getContextPath() + redirect);
            return;
        }
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("ok", Boolean.TRUE);
        out.put("empNo", loaded.getEmpNo());
        out.put("empName", loaded.getEmpName());
        out.put("roles", loaded.getRoles());
        out.put("shopIds", loaded.getShopIds());
        writeJson(resp, 200, out);
    }

    private void handleUseCase(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        String ucCode = extractUcCode(pathInfo);
        UCBean bean = AppContext.resolveBean(ucCode);
        if (bean == null) {
            writeJson(resp, 404, UCResponse.errorJson(404, "UCBean not found: " + ucCode).getJsonBody());
            return;
        }

        HttpSession session = req.getSession(false);
        UserObject user = session == null
                ? null
                : (UserObject) session.getAttribute(AppContext.SESSION_USER_KEY);

        Map<String, String> params = extractParams(req);
        String action = params.get("action");
        String body = "POST".equalsIgnoreCase(req.getMethod()) ? readBodyIfJson(req) : null;

        UCRequest ucReq = new UCRequest(action, user, params, body);
        UCResponse ucResp = bean.execute(ucReq, AppContext.getSqlEngine());
        if (ucResp == null) {
            writeJson(resp, 500, UCResponse.errorJson(500, "UCBean returned null response").getJsonBody());
            return;
        }

        if (ucResp.isJspForward()) {
            for (Map.Entry<String, Object> entry : ucResp.getViewAttributes().entrySet()) {
                req.setAttribute(entry.getKey(), entry.getValue());
            }
            req.getRequestDispatcher(ucResp.getForwardJsp()).forward(req, resp);
            return;
        }
        writeJson(resp, ucResp.getStatus(), ucResp.getJsonBody());
    }

    private String extractUcCode(String pathInfo) {
        if (pathInfo == null || "/".equals(pathInfo)) {
            return null;
        }
        String clean = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        int slash = clean.indexOf('/');
        return slash > 0 ? clean.substring(0, slash) : clean;
    }

    private Map<String, String> extractParams(HttpServletRequest req) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        Enumeration<String> names = req.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            map.put(name, req.getParameter(name));
        }
        return map;
    }

    private String readBodyIfJson(HttpServletRequest req) throws IOException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = req.getReader();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json; charset=UTF-8");
        resp.getWriter().write(FSUtil.toJson(body));
    }
}
