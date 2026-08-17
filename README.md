# Bài 4: Xây dựng API Stream WebFlux với Dynamic ChatOptions

Project Spring Boot (WebFlux + Spring AI) triển khai API stream token phản hồi từ LLM về giao diện theo thời gian thực bằng **Server-Sent Events (SSE)**, hỗ trợ cấu hình `temperature` và `maxTokens` động theo từng request.

## Yêu cầu đã đáp ứng

- ✅ REST Controller `IncidentStreamController` với endpoint `GET /api/v1/incident/stream`
- ✅ Nhận `rawMessage` + tham số động `temp` (mặc định `0.5`) và `maxTokens` (mặc định `1000`) qua request param
- ✅ Trả về `Flux<String>` qua cơ chế SSE (`text/event-stream`)
- ✅ Ghi đè tham số động cấp-request bằng `OpenAiChatOptions`
- ✅ Header `X-Accel-Buffering: no` ở tầng WebFlux để chặn Nginx buffer luồng stream
- ✅ Bài viết so sánh hiệu năng WebFlux vs Web MVC: [SO_SANH_WEBFLUX_VS_MVC.md](./SO_SANH_WEBFLUX_VS_MVC.md)

## Yêu cầu môi trường

- Java 21
- Maven 3.9+
- Biến môi trường `OPENAI_API_KEY` (hoặc chỉnh `application.yml` sang model tương thích khác)

## Cách chạy

```bash
export OPENAI_API_KEY=sk-...        # đặt API key
mvn spring-boot:run
```

## Gọi thử API (nhận SSE)

```bash
curl -N "http://localhost:8080/api/v1/incident/stream?rawMessage=Xe%20container%20hong%20phanh%20tren%20cao%20toc&temp=0.2&maxTokens=500"
```

- `-N` (`--no-buffer`): tắt buffer phía curl để thấy token hiện dần theo thời gian thực.
- Đổi `temp` / `maxTokens` để kiểm tra cấu hình động cấp-request.

## Minh chứng chạy thực tế (mẫu log console)

> Thay bằng log thật sau khi bạn chạy với API key của mình.

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.3.5)

INFO  --- [main] c.r.i.IncidentStreamApplication : Starting IncidentStreamApplication using Java 21
INFO  --- [main] o.s.b.web.embedded.netty.NettyWebServer : Netty started on port 8080 (http)
INFO  --- [main] c.r.i.IncidentStreamApplication : Started IncidentStreamApplication in 2.417 seconds

# Khi gọi endpoint /api/v1/incident/stream:
DEBUG --- [or-http-epoll-2] c.r.i.controller.IncidentStreamController : Streaming incident analysis (temp=0.2, maxTokens=500)

# Phía client (curl -N) nhận token SSE hiện dần:
data:Su
data: co
data: xe
data: container
data: mat
data: phanh
data: la
data: tinh
data: huong
data: khan
data: cap...
```

## Cấu trúc project

```
bt4/
├── pom.xml
├── README.md
├── SO_SANH_WEBFLUX_VS_MVC.md
└── src/main/
    ├── java/com/rikkei/incidentstream/
    │   ├── IncidentStreamApplication.java
    │   └── controller/IncidentStreamController.java
    └── resources/application.yml
```

## Đẩy lên GitHub và nộp bài

```bash
cd bt4
git init
git add .
git commit -m "Bai 4: API Stream WebFlux voi Dynamic ChatOptions"
git branch -M main
git remote add origin https://github.com/<username>/incident-stream-bt4.git
git push -u origin main
```

Nộp link repository riêng cho bài này trên portal Rikkei.
