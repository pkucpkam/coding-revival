# e-BAF Fashion Practice (`FS`) — `src base`

Khung mã nguồn nền cho dự án luyện code tay theo [plan.md](../docs/plan.md), [roadmap.md](../docs/roadmap.md) và [setup-src-base.md](../docs/setup-src-base.md).

## Chạy kiểm thử nền (`BaseSmokeTest`)
```powershell
cd f:\Learning\coding-revival\fashion-project\source
& "E:\App\Maven\apache-maven-3.9.9\bin\mvn.cmd" test
```

## Chạy Server Tomcat 9 (Port 8080, context `/fs`)

### Cách 1: Chạy bằng PowerShell script (build WAR + khởi chạy Tomcat 9 độc lập)
```powershell
cd f:\Learning\coding-revival\fashion-project\source
.\scripts\run-server.ps1
```
Mở trình duyệt:
- `http://localhost:8080/fs/`
- `http://localhost:8080/fs/health`
- `http://localhost:8080/fs/uc/SYS_0000`
- `http://localhost:8080/fs/preview/preview.html`

Dừng server khi mở ở chế độ nền (`-Background`):
```powershell
.\scripts\stop-server.ps1
```

### Cách 2: Chạy trong IntelliJ IDEA
1. Mở thư mục `f:\Learning\coding-revival\fashion-project\source` thành Maven project.
2. Tạo Run Configuration **Tomcat Server → Local** trỏ tới `F:\App\Dev\Tomcat\apache-tomcat-9.0.120`.
3. Ở tab **Deployment**, thêm artifact `fs:war exploded` với Application context `/fs`.
4. Nhấn Run để chạy server.
