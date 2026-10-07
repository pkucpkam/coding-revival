# Lesson 01: Why Java and Why This Course? What is JDK, JRE and JVM?

> **Mục tiêu bài học:**
> - Hiểu rõ lý do Java vẫn là ngôn ngữ thống trị hạ tầng doanh nghiệp toàn cầu sau gần 3 thập kỷ.
> - Định hình tư duy học lập trình theo chiều sâu ("Under the hood") thay vì học vẹt cú pháp.
> - Nắm vững bản chất, vai trò và mối quan hệ giữa ba thành phần cốt lõi: **JVM**, **JRE** và **JDK**.
> - Nắm rõ chu trình thực thi mã nguồn từ file `.java` qua Bytecode `.class` đến Native Machine Code trên CPU.
> - Tự tay biên dịch, dịch ngược (disassemble) và phân tích bytecode bằng công cụ dòng lệnh tiêu chuẩn (`javac`, `javap`, `java`).

---

## 1. Tại sao lại là Java? (Why Java?)

### 1.1. Lịch sử và triết lý cốt lõi: WORA
Vào đầu những năm 1990, James Gosling cùng nhóm kỹ sư Sun Microsystems (sau này được Oracle mua lại vào năm 2010) đặt ra một bài toán: **Làm sao để một chương trình có thể viết một lần nhưng chạy được trên mọi thiết bị mà không cần biên dịch lại mã nguồn cho từng phần cứng cụ thể?**

Từ trăn trở đó, triết lý kinh điển của Java ra đời:
> **"Write Once, Run Anywhere" (WORA) — Viết một lần, chạy mọi nơi.**

Trước Java, các ngôn ngữ như C/C++ biên dịch trực tiếp mã nguồn thành mã máy (Native Machine Code) đặc thù của từng hệ điều hành và kiến trúc vi xử lý (x86, ARM, SPARC...). Nếu bạn compile trên Windows (x86), file `.exe` đó hoàn toàn không thể chạy được trên Linux hay macOS nếu không chỉnh sửa mã nguồn và biên dịch lại.

Java giải quyết triệt để vấn đề này bằng việc đưa vào một lớp trừu tượng: **Java Virtual Machine (JVM)** và một định dạng trung gian gọi là **Bytecode**.

```
[ C / C++ ] : Mã nguồn (.c) ──(Compile)──> Mã máy trực tiếp (Phụ thuộc OS/CPU)
[  Java   ] : Mã nguồn (.java) ──(Compile)──> Bytecode (.class) ──(JVM trên từng OS)──> Mã máy
```

---

### 1.2. Vị thế vững chắc của Java trong nền công nghiệp phần mềm
Dù đã trải qua gần 30 năm phát triển, Java vẫn luôn nằm trong **Top 3 ngôn ngữ lập trình phổ biến nhất thế giới** (theo TIOBE Index, Stack Overflow Developer Survey, GitHub Octoverse).

1. **Thống trị hệ thống doanh nghiệp (Enterprise Systems):** Hơn 90% các công ty trong danh sách Fortune 500 sử dụng Java làm xương sống cho hệ thống backend của họ (Ngân hàng, Bảo hiểm, Thương mại điện tử, Logistics, Viễn thông).
2. **Hệ thống giao dịch tài chính & Ngân hàng:** Nhờ tính an toàn kiểu nghiêm ngặt (Strictly Typed), cơ chế quản lý bộ nhớ ổn định và khả năng xử lý concurrency (đa luồng) cực mạnh, các ngân hàng lớn (JPMorgan, Goldman Sachs, Vietcombank, Techcombank...) đều tin dùng Java.
3. **Hệ sinh thái Big Data & Phân tán:** Các nền tảng xử lý dữ liệu lớn hàng đầu như Apache Kafka, Apache Spark, Apache Hadoop, Apache Cassandra, Elasticsearch đều được viết bằng Java hoặc Scala (chạy trên JVM).
4. **Hệ sinh thái Framework hùng mạnh:** Spring Framework và Spring Boot hiện là tiêu chuẩn vàng của kiến trúc Backend Web / Microservices trên toàn cầu.
5. **Tính tương thích ngược tuyệt vời (Backward Compatibility):** Một đoạn mã Java viết từ năm 2000 vẫn có thể chạy mượt mà trên JVM 21 ngày nay. Đây là yếu tố sống còn mà các doanh nghiệp lớn đánh giá cao nhất ở Java: sự ổn định và chi phí bảo trì thấp.

---

### 1.3. Sự tiến hóa mạnh mẽ của Java hiện đại
Java ngày nay không còn là "ông già chậm chạp và dài dòng" của thời Java 6, Java 7. Kể từ khi chuyển sang chu kỳ phát hành 6 tháng một phiên bản:

- **Java 8 (2014):** Cuộc cách mạng với **Lambda Expressions**, **Stream API**, **Functional Interfaces**, **Optional**.
- **Java 11 LTS (2018):** Hỗ trợ `var` (Local Variable Type Inference), HTTP Client API chuẩn hóa, loại bỏ JRE độc lập.
- **Java 17 LTS (2021):** Giới thiệu **Records** (bất biến dữ liệu ngắn gọn), **Pattern Matching for switch**, **Sealed Classes**, tối ưu hóa bộ gom rác ZGC.
- **Java 21 LTS (2023):** Cú hích khổng lồ với **Virtual Threads (Project Loom)** giúp Java xử lý hàng triệu concurrent request với cú pháp đồng bộ đơn giản mà không tốn tài nguyên hệ điều hành, cạnh tranh trực tiếp với Goroutines của Golang.

---

## 2. Tại sao lại là khóa học này? (Why This Course?)

### 2.1. Phá bỏ "Cái bẫy hướng dẫn" (Tutorial Hell)
Rất nhiều lập trình viên học Java theo kiểu:
- Gõ theo video cú pháp `class`, `public static void main`, `System.out.println`.
- Nhảy ngay vào Spring Boot, gõ các annotation `@RestController`, `@Autowired`, `@Service` mà không hiểu Servlet Container bên dưới hoạt động ra sao.
- Khi gặp lỗi: `ClassNotFoundException`, `NoClassDefFoundError`, `OutOfMemoryError: Java heap space`, hoặc nghẽn thread pool thì hoàn toàn bế tắc.

### 2.2. Phương pháp tiếp cận: Đi từ bản chất (Under the Hood)
Khóa học này được thiết kế để bạn trở thành một kỹ sư phần mềm thực thụ thông qua 3 trụ cột:
1. **Mental Model chuẩn xác:** Hiểu rõ dữ liệu đi về đâu, nằm ở vùng nhớ nào (Stack hay Heap), tiến trình được hệ điều hành cấp phát ra sao.
2. **Từ gốc rễ Web:** Hiểu rõ từ HTTP thô (Raw HTTP), Socket, cách Web Container tiếp nhận request, vòng đời của Servlet/JSP rồi mới tiến lên Spring Boot.
3. **Thực hành thực chiến & Tư duy phản biện:** Mỗi bài học luôn kèm theo code thực nghiệm, câu lệnh terminal và phân tích góc nhìn phỏng vấn tuyển dụng.

---

## 3. Bộ ba trụ cột: JDK, JRE và JVM

Một trong những câu hỏi căn bản nhưng hay gây lúng túng nhất cho người mới bắt đầu (và cả khi đi phỏng vấn) là: **Sự khác biệt giữa JDK, JRE và JVM là gì?**

### 3.1. Mô hình búp bê Nga (Matryoshka Architecture)

Hình dung trực quan nhất là kiến trúc lồng nhau dạng hộp:

```
┌────────────────────────────────────────────────────────────────────────┐
│ JDK (Java Development Kit)                                             │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ JRE (Java Runtime Environment)                                   │  │
│  │  ┌────────────────────────────────────────────────────────────┐  │  │
│  │  │ JVM (Java Virtual Machine)                                 │  │  │
│  │  │  - ClassLoader Subsystem                                   │  │  │
│  │  │  - Runtime Data Areas (Heap, Stack, Metaspace...)         │  │  │
│  │  │  - Execution Engine (Interpreter + JIT + Garbage Collector)│  │  │
│  │  └────────────────────────────────────────────────────────────┘  │  │
│  │  + Core Libraries & Runtime Packages (java.base, rt.jar...)       │  │
│  └──────────────────────────────────────────────────────────────────┘  │
│  + Development Tools (javac, javap, jar, jdb, jlink, javadoc...)       │
└────────────────────────────────────────────────────────────────────────┘
```

Công thức toán học ghi nhớ nhanh:
$$\text{JDK} = \text{JRE} + \text{Development Tools}$$
$$\text{JRE} = \text{JVM} + \text{Core Class Libraries}$$

---

### 3.2. JVM (Java Virtual Machine) — Trái tim thực thi

#### Định nghĩa:
**JVM** là một máy tính trừu tượng (abstract computing machine). Nó cung cấp môi trường thực thi (Runtime Environment) trong đó mã **Java Bytecode** (file `.class`) được chuyển đổi thành mã máy thực (Native Machine Code) và thực thi trên phần cứng.

#### Đặc tính quan trọng nhất:
> **Mã nguồn Java và Bytecode là "Platform Independent" (Độc lập nền tảng), nhưng JVM lại là "Platform Dependent" (Phụ thuộc nền tảng).**

- Oracle/OpenJDK phải viết riêng một bản JVM cho Windows x64, một bản JVM cho Linux x64, một bản cho macOS ARM (Apple Silicon Apple M series), v.v.
- Nhưng tất cả các JVM đó đều tuân thủ chung một đặc tả: **Java Virtual Machine Specification**. Chỉ cần đưa cho chúng cùng 1 file `.class`, kết quả chạy sẽ hoàn toàn giống nhau.

```mermaid
flowchart TD
    A["Mã nguồn: HelloWorld.java"] -->|Biên dịch bằng javac| B["Bytecode: HelloWorld.class<br/>(Độc lập nền tảng - Chạy ở đâu cũng như nhau)"]
    
    B -->|Nạp vào| C["JVM cho Windows<br/>(jvm.dll)"]
    B -->|Nạp vào| D["JVM cho Linux<br/>(libjvm.so)"]
    B -->|Nạp vào| E["JVM cho macOS<br/>(libjvm.dylib)"]
    
    C --> F["Mã máy Windows (PE/x86_64)"]
    D --> G["Mã máy Linux (ELF/x86_64)"]
    E --> H["Mã máy macOS (Mach-O/ARM64)"]
```

#### Các thành phần chính bên trong JVM:
1. **Class Loader Subsystem:** Chịu trách nhiệm nạp các file `.class` vào bộ nhớ, kiểm tra tính hợp lệ và toàn vẹn của bytecode (Bytecode Verifier), sau đó liên kết (Linking) và khởi tạo (Initialization).
2. **Runtime Data Areas (Bộ nhớ JVM):**
   - **Method Area / Metaspace:** Lưu trữ cấu trúc class, metadata, hằng số, static variables.
   - **Heap Area:** Nơi lưu trữ tất cả các đối tượng (Objects) và mảng được tạo ra từ từ khóa `new`. Được quản lý tự động bởi Garbage Collector.
   - **JVM Stack:** Mỗi thread khi chạy sẽ có riêng một stack. Stack chứa các Stack Frame, mỗi frame lưu trữ biến cục bộ (Local Variables), kết quả trung gian và thông tin gọi method.
   - **PC Registers:** Lưu địa chỉ chỉ lệnh JVM hiện tại đang được thực thi của từng thread.
   - **Native Method Stack:** Phục vụ cho các hàm viết bằng C/C++ (thông qua JNI).
3. **Execution Engine (Động cơ thực thi):**
   - **Interpreter (Trình thông dịch):** Đọc từng chỉ lệnh bytecode và dịch sang mã máy để chạy ngay lập tức. Nhanh lúc khởi động nhưng chậm nếu chạy lặp lại.
   - **JIT (Just-In-Time) Compiler:** Phát hiện các đoạn mã chạy thường xuyên ("Hot spots"), biên dịch thẳng cụm bytecode đó thành mã máy cục bộ tối ưu và lưu vào bộ nhớ đệm (Code Cache). Những lần sau chỉ việc chạy trực tiếp mã máy cực nhanh.
   - **Garbage Collector (GC):** Tự động thu hồi bộ nhớ Heap của các đối tượng không còn được tham chiếu, giải phóng lập trình viên khỏi gánh nặng `malloc`/`free` hay `memory leak` dễ gặp trong C/C++.
4. **JNI (Java Native Interface):** Cầu nối giao tiếp giữa Java và các thư viện mã gốc C/C++.

---

### 3.3. JRE (Java Runtime Environment) — Môi trường chạy ứng dụng

#### Định nghĩa:
**JRE** là gói cài đặt phần mềm cung cấp mọi thứ cần thiết để **CHẠY** một ứng dụng Java đã biên dịch sẵn, nhưng **KHÔNG** chứa công cụ để phát triển/biên dịch mã nguồn mới.

#### JRE bao gồm:
1. Bản cài đặt **JVM**.
2. **Core Libraries (Thư viện chuẩn của Java):** Các lớp nền tảng thiết yếu mà mọi chương trình Java sử dụng: `java.lang`, `java.util`, `java.io`, `java.net`, `java.math`... (Trong Java 8 trở về trước thường nằm trong file `rt.jar`).
3. Các file cấu hình runtime, chứng chỉ bảo mật, font chữ hỗ trợ.

#### Đối tượng sử dụng:
- Người dùng cuối (End-users) chỉ muốn mở phần mềm viết bằng Java (ví dụ chạy file `.jar`).
- Các máy chủ production chỉ cần deploy và chạy ứng dụng mà không cần compile mã nguồn trên server.

> [!NOTE]
> **Lưu ý quan trọng về Java hiện đại (Java 9+ và Java 11+):**
> Kể từ Java 11, Oracle và cộng đồng OpenJDK **không còn phát hành gói cài đặt JRE độc lập** nữa!
> Thay vào đó:
> - Lập trình viên tải bộ **JDK** hoàn chỉnh.
> - Nếu muốn tạo môi trường runtime tối giản cho production/Docker container, Java cung cấp công cụ `jlink` (Java Linker) cho phép chỉ đóng gói những module nào mà ứng dụng thực sự cần, giúp dung lượng image giảm từ hàng trăm MB xuống chỉ còn vài chục MB.

---

### 3.4. JDK (Java Development Kit) — Bộ đồ nghề lập trình viên

#### Định nghĩa:
**JDK** là bộ công cụ phát triển phần mềm toàn diện dành cho lập trình viên để **VIẾT, BIÊN DỊCH, GỠ LỖI và ĐÓNG GÓI** ứng dụng Java.

#### JDK bao gồm:
1. Toàn bộ **JRE** (bao gồm cả JVM và thư viện chuẩn).
2. **Bộ công cụ dòng lệnh (CLI Tools) trong thư mục `bin`:**
   - `javac`: Trình biên dịch Java (Java Compiler) — chuyển file `.java` thành `.class`.
   - `java`: Bộ khởi chạy ứng dụng Java (kích hoạt JVM).
   - `javap`: Trình phân tích / dịch ngược bytecode (Java Class File Disassembler).
   - `jar`: Công cụ đóng gói nhiều file class và tài nguyên thành 1 file lưu trữ `.jar`.
   - `jdb`: Trình gỡ lỗi dòng lệnh (Java Debugger).
   - `javadoc`: Tự động tạo tài liệu HTML từ comment code.
   - `jlink`: Công cụ lắp ghép custom runtime image siêu nhẹ.
   - `jconsole`, `jvisualvm` / `jhsdb`: Các công cụ giám sát hiệu năng, theo dõi bộ nhớ và profiling.

#### Đối tượng sử dụng:
- Bất kỳ ai muốn lập trình, build và bảo trì phần mềm bằng ngôn ngữ Java.

---

### 3.5. Bảng so sánh tổng hợp: JVM vs JRE vs JDK

| Tiêu chí | JVM (Java Virtual Machine) | JRE (Java Runtime Environment) | JDK (Java Development Kit) |
| :--- | :--- | :--- | :--- |
| **Bản chất** | Một đặc tả kỹ thuật / Cỗ máy ảo trừu tượng | Môi trường thực thi phần mềm (Software Package) | Bộ công cụ phát triển phần mềm (SDK) |
| **Thành phần** | ClassLoader + Memory Areas + Execution Engine | JVM + Core Libraries + Runtime config | JRE + Công cụ phát triển (`javac`, `jar`, `javap`...) |
| **Mục đích** | Thực thi trực tiếp từng chỉ lệnh Bytecode | Chạy các ứng dụng Java đã đóng gói sẵn | Viết mã, biên dịch, debug và build ứng dụng Java |
| **Đối tượng dùng** | Dành cho hệ điều hành / runtime nội bộ | Người dùng cuối, Server chỉ chạy app | Kỹ sư phát triển phần mềm (Software Developers) |
| **Độc lập nền tảng** | **Không** (Mỗi OS cần bản JVM native riêng) | **Không** (Phụ thuộc vào hệ điều hành cài đặt) | **Không** (Phụ thuộc vào hệ điều hành cài đặt) |
| **Có chứa compiler?** | Không | Không | **Có (`javac`)** |

---

## 4. Chu trình thực thi: Từ Source Code đến CPU

Để hiểu sâu sắc cơ chế hoạt động, chúng ta hãy theo dõi từng bước một đoạn mã Java đi từ file text cho tới khi vi xử lý (CPU) tính toán kết quả.

```mermaid
sequenceDiagram
    autonumber
    actor Dev as Lập trình viên
    participant File as HelloWorld.java
    participant Compiler as javac (Java Compiler)
    participant Bytecode as HelloWorld.class (Bytecode)
    participant CL as JVM: ClassLoader
    participant Verifier as JVM: Bytecode Verifier
    participant Engine as JVM: Execution Engine (JIT / Interpreter)
    participant CPU as OS & Hardware CPU

    Dev->>File: Soạn thảo mã nguồn
    Dev->>Compiler: javac HelloWorld.java
    Compiler->>Bytecode: Sinh file mã nhị phân Bytecode
    Dev->>CL: java HelloWorld
    CL->>Verifier: Nạp class & chuẩn bị liên kết
    Verifier->>Verifier: Kiểm tra an toàn bộ nhớ & type safety
    Verifier->>Engine: Đưa chỉ lệnh bytecode vào Execution Engine
    Engine->>CPU: Dịch sang Native Machine Code và thực thi
    CPU-->>Dev: In kết quả ra màn hình Console
```

### Chi tiết 2 giai đoạn:
1. **Compile Time (Thời gian biên dịch):**
   - Bạn viết file `HelloWorld.java`.
   - Lệnh `javac HelloWorld.java` kiểm tra cú pháp, kiểm tra kiểu tĩnh (Static Type Checking).
   - Nếu hợp lệ, nó sinh ra file `HelloWorld.class`. File này chứa **Bytecode** — tập hợp các mã chỉ lệnh máy ảo (opcode) độc lập với hệ điều hành.
2. **Runtime (Thời gian chạy):**
   - Bạn gõ lệnh `java HelloWorld`.
   - Hệ điều hành khởi động tiến trình JVM tương ứng.
   - **ClassLoader** tìm và nạp file `.class` vào Metaspace/Method Area.
   - **Bytecode Verifier** soi từng dòng bytecode để đảm bảo: không truy cập trái phép con trỏ vùng nhớ, không gây tràn stack, kiểu dữ liệu hợp lệ. Đây là lớp khiên bảo mật then chốt của Java.
   - **Execution Engine** dùng **Interpreter** đọc bytecode chạy ngay, đồng thời theo dõi các khối mã lặp đi lặp lại.
   - Khi một đoạn code đạt ngưỡng "Hot Code" (được gọi hàng ngàn lần), **JIT Compiler** biên dịch khối mã đó sang thẳng mã máy của CPU x86/ARM và lưu vào bộ nhớ đệm. Tốc độ thực thi lúc này tiệm cận C/C++.

---

## 5. Thực hành Hands-on: Soạn thảo, Biên dịch & Phẫu thuật Bytecode

Hãy mở Terminal/PowerShell lên và tự tay kiểm chứng toàn bộ lý thuyết trên.

### Bước 1: Tạo file mã nguồn đơn giản
Tạo một file có tên `Calculator.java`:

```java
public class Calculator {
    public static void main(String[] args) {
        int a = 10;
        int b = 20;
        int sum = a + b;
        System.out.println("Tong la: " + sum);
    }
}
```

### Bước 2: Biên dịch sang Bytecode bằng `javac`
Chạy lệnh biên dịch:
```bash
javac Calculator.java
```
Sau khi chạy, hãy kiểm tra thư mục hiện tại: bạn sẽ thấy file mới xuất hiện là `Calculator.class`.

Nếu bạn thử mở file `Calculator.class` bằng một text editor thông thường (Notepad/VSCode), bạn sẽ chỉ thấy các ký tự rác nhị phân kỳ lạ. Ký tự đầu tiên của mọi file class Java hợp lệ luôn là 4 byte ma thuật huyền thoại: `0xCAFEBABE` (Cafe Babe).

### Bước 3: Dịch ngược xem Bytecode bằng `javap`
`javap` là công cụ tháo gỡ (disassembler) tích hợp sẵn trong JDK. Hãy chạy:
```bash
javap -c Calculator
```

Bạn sẽ nhận được nội dung mã máy ảo thực sự mà JVM hiểu:
```text
Compiled from "Calculator.java"
public class Calculator {
  public Calculator();
    Code:
       0: aload_0
       1: invokespecial #1                  // Method java/lang/Object."<init>":()V
       4: return

  public static void main(java.lang.String[]);
    Code:
       0: bipush        10                  // Đẩy giá trị 10 vào Operand Stack
       2: istore_1                          // Lưu giá trị vào biến cục bộ vị trí 1 (biến a)
       3: bipush        20                  // Đẩy giá trị 20 vào Operand Stack
       5: istore_2                          // Lưu giá trị vào biến cục bộ vị trí 2 (biến b)
       6: iload_1                           // Nạp giá trị từ vị trí 1 lên stack
       7: iload_2                           // Nạp giá trị từ vị trí 2 lên stack
       8: iadd                              // Cộng 2 số nguyên trên đỉnh stack
       9: istore_3                          // Lưu kết quả cộng vào vị trí 3 (biến sum)
      10: getstatic     #7                  // Gọi System.out
      13: iload_3                           // Nạp sum lên
      14: invokedynamic #13,  0             // Nối chuỗi (StringConcatFactory trong Java hiện đại)
      19: invokevirtual #17                 // Gọi println()
      22: return                            // Kết thúc method
}
```

> **Ý nghĩa rút ra:**
> Bytecode không hề là ma thuật! Nó là một tập hợp các chỉ lệnh dựa trên kiến trúc ngăn xếp (Stack-based architecture) với các lệnh rõ ràng: `bipush`, `istore`, `iload`, `iadd`. JVM chỉ đơn giản là đọc các lệnh này và map chúng sang tập lệnh vi xử lý (x86 assembly hoặc ARM assembly).

### Bước 4: Chạy chương trình
```bash
java Calculator
```
Kết quả hiển thị:
```text
Tong la: 30
```

> [!TIP]
> **Mẹo từ Java 11 trở đi (Single-File Source-Code Programs):**
> Đối với các file mã nguồn đơn giản, bạn có thể chạy trực tiếp:
> ```bash
> java Calculator.java
> ```
> Java sẽ tự động biên dịch trong bộ nhớ RAM và chạy ngay mà không sinh ra file `.class` trên ổ cứng. Rất tiện lợi cho việc viết script hoặc học thử nghiệm nhanh!

---

## 6. Góc phỏng vấn tuyển dụng (Top Interview Q&A)

### Câu 1: Tại sao nói Java là "Độc lập nền tảng" nhưng JVM lại "Phụ thuộc nền tảng"?
- **Trả lời:** Mã nguồn Java được biên dịch thành Bytecode (`.class`). Bytecode này không chứa bất kỳ chỉ lệnh nào dành riêng cho một phần cứng hay hệ điều hành cụ thể nào, do đó nó độc lập nền tảng.
- Tuy nhiên, để thực thi được Bytecode trên từng hệ điều hành thực tế, cần có một phần mềm thông dịch/biên dịch nó sang mã máy native tương ứng của hệ điều hành đó. Phần mềm đó chính là JVM. Vì JVM phải tương tác trực tiếp với Kernel của OS (Windows API, Linux syscalls...), nên mỗi hệ điều hành phải có một phiên bản JVM được viết riêng cho nó.

---

### Câu 2: JIT Compiler là gì và tại sao JVM lại kết hợp cả Interpreter lẫn JIT?
- **Trả lời:**
  - Nếu chỉ dùng **Interpreter**: Chương trình sẽ khởi động rất nhanh vì đọc bytecode đến đâu dịch chạy đến đó. Nhưng nếu gặp vòng lặp 1 triệu lần, Interpreter sẽ phải dịch lại chỉ lệnh đó 1 triệu lần, dẫn đến hiệu năng kém.
  - Nếu dùng thuần **AOT (Ahead-Of-Time) Compiler** như C/C++: Thời gian build/khởi động lâu hơn, mất tính năng linh hoạt nạp class động (dynamic class loading).
  - **JVM kết hợp cả hai (HotSpot):** Khi khởi động, Interpreter làm việc ngay lập tức để chương trình chạy không bị trễ. Trong quá trình chạy, bộ đếm (profiler) phát hiện các khối mã được thực thi liên tục (Hot Spots). JIT Compiler sẽ biên dịch các khối mã nóng này sang mã máy native tối ưu và lưu vào Code Cache. Những lần sau JVM chỉ việc gọi trực tiếp mã máy, mang lại tốc độ cực nhanh.

---

### Câu 3: Kể từ Java 11, tại sao không còn thư mục JRE độc lập khi cài đặt JDK?
- **Trả lời:** Kể từ Java 9, Java giới thiệu **JPMS (Java Platform Module System - Project Jigsaw)**, chia nhỏ toàn bộ thư viện Java thành các module độc lập (`java.base`, `java.sql`, `java.desktop`...).
- Việc phát hành một bản JRE cố định chung chứa toàn bộ thư viện là cồng kềnh và lãng phí tài nguyên. Thay vào đó, Java 11 khuyến khích sử dụng JDK đi kèm công cụ `jlink`. Nhờ đó, dev hoặc DevOps có thể tự tạo một custom runtime image chỉ gồm những module cần thiết cho ứng dụng, giúp container Docker siêu nhẹ và bảo mật hơn rất nhiều.

---

### Câu 4: Phân biệt `javac` và `java`?
- **Trả lời:**
  - `javac` (Java Compiler): Là công cụ thuộc **JDK**, hoạt động ở Compile-time, nhận đầu vào là file `.java` và sinh ra output là file `.class` (Bytecode).
  - `java` (Java Launcher): Là công cụ kích hoạt **JVM**, hoạt động ở Runtime, nhận đầu vào là tên class chứa hàm `main`, nạp bytecode và chạy chương trình.

---

## 7. Tóm tắt cốt lõi (Key Takeaways)

1. **Java thành công nhờ:** Tính độc lập nền tảng (WORA), tính hướng đối tượng chặt chẽ, quản lý bộ nhớ tự động (GC) và khả năng tương thích ngược hoàn hảo cho hạ tầng doanh nghiệp.
2. **JVM:** Cỗ máy ảo đọc và chạy Bytecode. Phụ thuộc vào hệ điều hành.
3. **JRE:** Môi trường tối thiểu để CHẠY ứng dụng Java (`JVM + Core Libraries`).
4. **JDK:** Bộ công cụ đầy đủ để VIẾT và BIÊN DỊCH ứng dụng Java (`JRE + Tools như javac, javap, jar`).
5. **Bytecode:** Cầu nối trung gian nhị phân độc lập nền tảng mang ma thuật của triết lý "Write Once, Run Anywhere".
6. **HotSpot Engine:** Sự kết hợp hoàn hảo giữa Interpreter (khởi động nhanh) và JIT Compiler (tốc độ tối đa cho code chạy thường xuyên).

---

## 8. Bài tập thực hành (Action Items)

1. [ ] Mở terminal, kiểm tra phiên bản JDK hiện tại trên máy bạn:
   ```bash
   java -version
   javac -version
   ```
2. [ ] Tạo một class `Person.java` có thuộc tính `name`, `age` và in ra console.
3. [ ] Dùng `javac Person.java` để sinh file `Person.class`.
4. [ ] Dùng lệnh `javap -c Person` để quan sát bytecode và tìm xem chỉ lệnh nào được dùng để gán giá trị và gọi hàm khởi tạo (constructor).
5. [ ] Tự giải thích lại cho một người bạn hoặc tự ghi chú vào sổ tay: *Vì sao mã nguồn Java chạy được trên cả Windows và Linux mà không cần sửa một dòng code nào?*