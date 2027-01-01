# Caro 15x15 (Gomoku) — Đồ án DSA

- Giai đoạn 1 (xong): 2 người chơi, kiểm tra thắng 5 quân, Undo bằng Stack.
- Giai đoạn 2 (xong): chơi với máy. AI dùng Minimax / Alpha-Beta, sắp xếp nước đi,
  bảng chuyển vị băm Zobrist; đếm số nút đã thăm và thời gian.
- Giai đoạn 3 (sắp tới): bộ thí nghiệm đầy đủ (bảng, biểu đồ) cho báo cáo.

## Yêu cầu
JDK 11 trở lên (chỉ cần `javac` và `java`, không cần Maven/Gradle).

## Biên dịch và chạy
Mở terminal trong thư mục `caro/`:

```
javac -encoding UTF-8 -d out src/*.java
java -cp out Main          # mở game
java -cp out BoardTest     # 15 test luật chơi
java -cp out AITest        # 16 test AI (mất vài giây)
java -cp out AIBenchmark   # bảng so sánh 4 thuật toán theo độ sâu
```

Trên Windows nếu chữ tiếng Việt trong console bị lỗi font, dùng `chcp 65001` rồi
`java -Dstdout.encoding=UTF-8 -cp out AITest`.

## Cách chơi với máy
- **Chế độ**: "2 người", "Người (X) vs Máy (O)" hoặc "Máy (X) vs Người (O)". Đổi chế độ là bắt đầu ván mới.
- **Thuật toán**: Minimax, Alpha-Beta, Alpha-Beta + sắp xếp nước, Alpha-Beta + sắp xếp + Zobrist TT.
- **Độ sâu**: 1–5 (số nước máy nhìn trước). Mặc định 3.
  Minimax thuần ở độ sâu 4 trở lên rất chậm (cả phút); đó chính là điều cần chứng minh trong thí nghiệm.
- Thanh dưới cùng hiện số liệu nước vừa tìm: số nút đã thăm, số lần cắt tỉa, số lần trúng bảng chuyển vị, thời gian.
- Undo khi chơi với máy lùi cả nước của máy lẫn của người.

![Giai đoạn 2](docs/giai-doan-2.png)

## Cấu trúc mã nguồn
| Lớp | Vai trò | Cấu trúc dữ liệu / độ phức tạp |
|---|---|---|
| `Board` | Bàn cờ + luật chơi | Mảng 2D `int[15][15]`; `makeMove`/`undo` O(1); kiểm tra thắng O(1); mã băm Zobrist cập nhật O(1) |
| `MoveStack` | Lịch sử nước đi cho Undo | Stack tự cài bằng danh sách liên kết; push/pop O(1) |
| `Move` | Một nước đi | Đối tượng bất biến |
| `Zobrist` | Bảng số ngẫu nhiên 64 bit cho băm Zobrist | Mảng `long[15][15][3]`, XOR để thêm/bỏ quân O(1) |
| `Evaluator` | Hàm đánh giá thế cờ (chấm điểm mẫu: bốn mở, ba mở...) và điểm ưu tiên nước | `evaluate` O(n²); `movePriority` O(1) |
| `MoveGenerator` | Sinh nước ứng viên: ô trống cách quân đã có ≤ 2 ô | O(n²), giảm hệ số rẽ nhánh từ ~225 xuống ~20–60 |
| `CaroAI` | Minimax đệ quy, Alpha-Beta, sắp xếp nước, bảng chuyển vị | Cây trò chơi O(b^d); `HashMap<Long, TTEntry>` tra cứu O(1) trung bình |
| `BoardPanel` | Vẽ bàn cờ, nhận click chuột | Swing `JPanel` |
| `CaroGUI` | Cửa sổ chính, chọn chế độ/thuật toán/độ sâu; AI chạy trong `SwingWorker` trên bản sao bàn cờ | Swing `JFrame` |
| `Main` | Khởi chạy | |
| `BoardTest`, `AITest` | Kiểm thử (không cần JUnit) | |
| `AIBenchmark` | So sánh nhanh số nút / thời gian | |

## Ánh xạ với nội dung môn học
- **Đệ quy**: `CaroAI.minimax()` gọi chính nó cho mỗi nước con; điều kiện dừng là thắng/thua/hòa hoặc hết độ sâu.
- **Cây**: cây trò chơi (game tree), mỗi nút là một thế cờ; Alpha-Beta là cắt tỉa cây.
- **Bảng băm**: bảng chuyển vị `HashMap` với khóa là mã băm Zobrist.
- **Stack**: Undo, và chính `makeMove`/`undo` giúp duyệt cây mà không sao chép bàn cờ.
- **Sắp xếp**: sắp xếp nước đi theo điểm ưu tiên, O(b log b).

## Kết quả đo mẫu (`AIBenchmark`, thế cờ 8 quân giữa ván)
| Độ sâu | Minimax | Alpha-Beta | + sắp xếp | + sắp xếp + TT |
|---|---|---|---|---|
| 2 | 2,416 nút | 866 | 247 | 247 |
| 3 | 144,755 nút (~220 ms) | 46,429 (~66 ms) | 3,059 (~10 ms) | 3,059 (~9 ms) |
| 4 | (quá chậm) | 899,648 (~1.4 s) | 9,320 (~110 ms) | 8,450 (~80 ms) |

Cả 4 thuật toán luôn cho cùng điểm ở nút gốc (đã kiểm tra trong `AITest`): Alpha-Beta chỉ bỏ những
nhánh chắc chắn không đổi kết quả. Bảng chuyển vị chỉ bắt đầu có tác dụng từ độ sâu 4, vì cần ít nhất
2 nước của cùng một bên để có hai thứ tự đi dẫn tới cùng một thế cờ.

## Luật
- X đi trước. Từ 5 quân liên tiếp trở lên (ngang, dọc, chéo) là thắng (Gomoku tự do, không có luật chặn 2 đầu).
- Bàn đầy mà không ai thắng thì hòa.

## Hạn chế đã biết (để thảo luận trong báo cáo)
- Hàm đánh giá chỉ nhận dãy quân liền nhau, chưa nhận mẫu có lỗ như `X X . X X`.
- Độ sâu cố định; giai đoạn 3 có thể thêm iterative deepening (tận dụng bảng chuyển vị tốt hơn) và giới hạn thời gian.
