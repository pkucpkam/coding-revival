<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.practice.ebaf.auth.UserObject" %>
<%@ page import="com.practice.fs.web.AppContext" %>
<%
    UserObject currentUser = (UserObject) session.getAttribute(AppContext.SESSION_USER_KEY);
    int tableCount = AppContext.countFsTables();
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <title>e-BAF Fashion Practice (FS) — Base Server</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/app.css">
</head>
<body>
<div class="container">
    <div class="card">
        <h1>e-BAF Fashion Practice Server (<code>FS</code>)</h1>
        <p>
            <span class="badge badge-ok">Server: RUNNING</span>
            <span class="badge">Engine: H2 MODE=DB2</span>
            <span class="badge">Bảng FS_*: <%= tableCount %></span>
        </p>
        <p>
            Khung nền đã khởi tạo sẵn <code>UCBean</code>, <code>DBModule</code>, <code>SqlLoader</code> (<code>WITH UR</code> guard),
            <code>TxAuditGuard</code>, <code>SerialNumber</code>, <code>BatchBean</code> và dữ liệu mẫu.
        </p>
    </div>

    <div class="card">
        <h2>UserObject hiện tại trong Session (Server-side)</h2>
        <% if (currentUser != null) { %>
        <p>
            <strong>EmpNo:</strong> <code><%= currentUser.getEmpNo() %></code> ·
            <strong>Họ tên:</strong> <%= currentUser.getEmpName() %> ·
            <strong>Roles:</strong> <code><%= currentUser.getRoles() %></code> ·
            <strong>Shops:</strong> <code><%= currentUser.getShopIds() %></code>
        </p>
        <% } else { %>
        <p>Chưa có UserObject trong session.</p>
        <% } %>
        <p>Đổi nhanh tài khoản test (nạp lại từ DB):</p>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_BUY1&redirect=/index.jsp">EMP_BUY1 (BUY_1)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_SEL1&redirect=/index.jsp">EMP_SEL1 (SEL_1 S0001 + BUY_1 S0002)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_SEL2&redirect=/index.jsp">EMP_SEL2 (SEL_2)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_CS1&redirect=/index.jsp">EMP_CS1 (CS_1)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_CS2&redirect=/index.jsp">EMP_CS2 (CS_2)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_WH1&redirect=/index.jsp">EMP_WH1 (WH_1)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_ADM1&redirect=/index.jsp">EMP_ADM1 (ADM_1)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/dev/switch-user?empNo=EMP_M099&redirect=/index.jsp">EMP_M099 (Shop S0099)</a>
    </div>

    <div class="card">
        <h2>Kiểm tra API nền &amp; Trang tĩnh</h2>
        <a class="btn" href="${pageContext.request.contextPath}/health">GET /health (JSON)</a>
        <a class="btn" href="${pageContext.request.contextPath}/uc/SYS_0000">GET /uc/SYS_0000 (UCBean mẫu)</a>
        <a class="btn btn-outline" href="${pageContext.request.contextPath}/preview/preview.html">Mở preview.html</a>
    </div>

    <div class="card">
        <h2>Route quy ước cho các chặng sắp code</h2>
        <table>
            <thead>
            <tr>
                <th>Chặng</th>
                <th>Controller cần tạo</th>
                <th>URL tự động nhận</th>
            </tr>
            </thead>
            <tbody>
            <tr><td>Chặng 1 (Catalog)</td><td><code>com.practice.fs.fsk0.FSK0_0100</code></td><td><code>/uc/FSK0_0100</code></td></tr>
            <tr><td>Chặng 2 (Đặt hàng)</td><td><code>com.practice.fs.fso1.FSO1_0100</code></td><td><code>/uc/FSO1_0100</code></td></tr>
            <tr><td>Chặng 4 (Shop/File)</td><td><code>com.practice.fs.fss3.FSS3_0100</code>, <code>FSS3_0200</code></td><td><code>/uc/FSS3_0100</code></td></tr>
            <tr><td>Chặng 5 (Đổi trả)</td><td><code>com.practice.fs.fsr4.FSR4_0900</code>, <code>FSR4_0400</code></td><td><code>/uc/FSR4_0900</code></td></tr>
            <tr><td>Chặng 6 (Dashboard)</td><td><code>com.practice.fs.fsd5.FSD5_0200</code></td><td><code>/uc/FSD5_0200</code></td></tr>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
