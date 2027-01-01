/**
 * So sánh nhanh 4 thuật toán: số nút đã thăm và thời gian theo độ sâu.
 * Chạy bằng: java -cp out AIBenchmark
 *
 * Đây là bản đơn giản cho giai đoạn 2. Giai đoạn 3 sẽ mở rộng thành bộ thí
 * nghiệm đầy đủ (nhiều thế cờ, lặp nhiều lần lấy trung bình, xuất CSV vẽ biểu đồ).
 */
public class AIBenchmark {

    // Minimax thuần ở độ sâu 4 mất cỡ phút -> mặc định chỉ chạy tới 3
    private static final int MAX_DEPTH_MINIMAX = 3;
    private static final int MAX_DEPTH = 4;

    public static void main(String[] args) {
        // Thế cờ giữa ván: 8 quân quanh tâm bàn
        Board b = new Board();
        int[][] moves = {{7, 7}, {7, 8}, {8, 8}, {6, 6}, {8, 7}, {8, 6}, {9, 7}, {6, 7}};
        for (int[] m : moves) {
            b.makeMove(m[0], m[1]);
        }
        System.out.println("Thế cờ thử nghiệm (X đi tiếp):");
        System.out.println(b);

        // Chạy "khởi động" một lần để JVM biên dịch JIT, số đo sau ổn định hơn
        new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.ALPHA_BETA_ORDER_TT);

        System.out.printf("%-5s %-36s %-8s %12s %10s %9s %10s%n",
                "Sâu", "Thuật toán", "Nước", "Nút", "Cắt tỉa", "TT hit", "Thời gian");
        for (int depth = 1; depth <= MAX_DEPTH; depth++) {
            for (CaroAI.Algorithm alg : CaroAI.Algorithm.values()) {
                if (alg == CaroAI.Algorithm.MINIMAX && depth > MAX_DEPTH_MINIMAX) {
                    System.out.printf("%-5d %-36s (bỏ qua: quá chậm)%n", depth, alg.label);
                    continue;
                }
                CaroAI.SearchResult r = new CaroAI().findBestMove(b, depth, alg);
                System.out.printf("%-5d %-36s %-8s %,12d %,10d %,9d %8.1f ms%n",
                        depth, alg.label, "(" + r.row + "," + r.col + ")",
                        r.nodes, r.cutoffs, r.ttHits, r.timeMs);
            }
            System.out.println();
        }
    }
}
