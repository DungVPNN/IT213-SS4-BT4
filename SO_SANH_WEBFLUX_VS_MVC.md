# So sánh hiệu năng: Spring WebFlux (Stream/Reactive) vs Spring Web MVC (Đồng bộ) khi streaming token LLM

## 1. Bối cảnh

Khi tích hợp LLM, mỗi request thường phải chờ mô hình sinh token trong nhiều giây (có khi hàng chục giây). Điểm khác biệt cốt lõi giữa hai kiến trúc nằm ở **cách một luồng (thread) hành xử trong lúc chờ I/O này**.

## 2. Mô hình xử lý luồng (Thread Model)

### Spring Web MVC — Thread-per-request (blocking)

- Mỗi request được gán **một thread riêng** từ thread pool của servlet container (Tomcat, mặc định ~200 thread).
- Khi gọi LLM và chờ phản hồi, thread đó **bị block** — nó đứng yên giữ chỗ, không làm việc gì khác, cho tới khi có dữ liệu trả về.
- Với LLM latency cao, thread bị giữ rất lâu. Chỉ cần ~200 request đồng thời đang chờ LLM là **cạn sạch thread pool**; request thứ 201 phải xếp hàng dù CPU gần như rảnh.

### Spring WebFlux — Event-loop (non-blocking)

- Dựa trên Reactor + Netty, dùng một số ít thread event-loop (thường bằng số CPU core).
- Khi chờ I/O từ LLM, thread event-loop **không bị block** — nó đăng ký callback rồi quay sang phục vụ request khác. Khi token về, event-loop mới tiếp tục xử lý.
- Nhờ vậy một số ít thread có thể phục vụ **hàng nghìn kết nối đồng thời** đang chờ LLM.

## 3. Bảng so sánh

| Tiêu chí | Spring Web MVC (đồng bộ) | Spring WebFlux (reactive stream) |
|---|---|---|
| Mô hình luồng | Thread-per-request, blocking | Event-loop, non-blocking |
| Số thread cần cho N request chờ LLM | ~N thread (dễ cạn pool) | Vài thread event-loop |
| Bộ nhớ (mỗi thread ~1MB stack) | Tốn RAM khi nhiều thread | Rất tiết kiệm |
| Hành vi khi tải cao (nhiều I/O chờ) | Cạn thread pool, request bị xếp hàng | Chịu tải đồng thời cao hơn nhiều |
| Streaming token (SSE) | Gượng ép, giữ thread suốt vòng đời stream | Tự nhiên — `Flux<String>` phát token khi có |
| Trải nghiệm người dùng | Chờ trọn phản hồi rồi mới hiển thị | Token hiện dần theo thời gian thực |
| Độ phức tạp lập trình | Đơn giản, dễ debug | Khó hơn (tư duy reactive, stack trace khó đọc) |
| Phù hợp khi | Ít đồng thời, tác vụ ngắn, CPU-bound | Nhiều đồng thời, I/O-bound, cần streaming |

## 4. Vì sao WebFlux phù hợp cho streaming token LLM

Bản chất phát token là một **luồng dữ liệu bất đồng bộ, kéo dài theo thời gian** — đúng thứ mô hình reactive sinh ra để xử lý. `chatModel.stream(prompt)` trả về `Flux`, mỗi token phát ra được đẩy thẳng qua SSE tới client mà không cần giữ một thread riêng suốt cả cuộc gọi.

Nếu làm việc này trên Web MVC, mỗi kết nối streaming đang mở sẽ **giam một thread** trong toàn bộ thời gian sinh token. Có 500 người cùng xem stream nghĩa là 500 thread bị giam — trong khi WebFlux chỉ cần vài thread event-loop cho cùng khối lượng đó.

## 5. Đánh đổi (Trade-off)

WebFlux không "luôn tốt hơn". Nó thắng rõ ở kịch bản **I/O-bound, đồng thời cao, cần streaming** (đúng ca sử dụng LLM này). Nhưng nó **phức tạp hơn** để viết và debug, và **không nhanh hơn** cho tác vụ CPU-bound hay tải thấp. Nếu toàn bộ chuỗi xử lý có một mắt xích blocking (JDBC đồng bộ, thư viện blocking), lợi thế non-blocking sẽ mất và có thể gây hại.

**Kết luận:** Cho bài toán stream token LLM về giao diện thời gian thực với nhiều người dùng đồng thời, Spring WebFlux là lựa chọn đúng — tiết kiệm thread/RAM và phát token tự nhiên qua SSE.
