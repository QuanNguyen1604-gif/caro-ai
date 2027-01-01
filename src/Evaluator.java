/**
 * Hàm đánh giá (heuristic evaluation): chấm điểm một thế cờ CHƯA kết thúc.
 *
 * Minimax không thể tìm đến cuối ván (cây quá lớn), nên khi đạt độ sâu giới hạn
 * ta "đoán" thế cờ tốt hay xấu bằng cách đếm các MẪU (pattern) quân liên tiếp.
 *
 * Một mẫu = một dãy quân cùng màu liên tiếp theo 1 trong 4 hướng, kèm số ĐẦU MỞ
 * (ô trống ở hai đầu dãy):
 *
 *     . X X X .   -> "ba mở" (open three): 3 quân, 2 đầu trống -> rất nguy hiểm
 *     O X X X .   -> "ba bị chặn" (three): 3 quân, 1 đầu trống
 *     O X X X O   -> 3 quân, 0 đầu trống -> vô dụng, 0 điểm
 *
 * Điểm thế cờ = (tổng điểm mẫu của mình) - (tổng điểm mẫu của đối thủ).
 *
 * Độ phức tạp của evaluate(): mỗi ô được xét 4 hướng, mỗi dãy chỉ đếm 1 lần
 * (bắt đầu từ ô đầu dãy) -> O(4 * n^2) = O(n^2) với n = 15, tức ~900 ô-hướng.
 *
 * Hạn chế (để nói trong báo cáo): chỉ nhận dãy LIỀN NHAU, chưa nhận mẫu có lỗ
 * như "X X . X X" (cũng là nước 4). Tìm kiếm sâu hơn sẽ bù một phần.
 */
public final class Evaluator {

    // Bảng điểm mẫu. Mỗi bậc cách nhau ~10 lần để mẫu mạnh luôn trội hơn
    // tổng nhiều mẫu yếu.
    public static final int FIVE = 1_000_000;      // 5 quân (thực tế là thắng)
    public static final int OPEN_FOUR = 100_000;   // . X X X X .  -> chặn 1 đầu vẫn thắng
    public static final int FOUR = 10_000;         // 4 quân, 1 đầu trống -> phải chặn ngay
    public static final int OPEN_THREE = 5_000;    // . X X X .    -> sắp thành bốn mở
    public static final int THREE = 500;
    public static final int OPEN_TWO = 200;
    public static final int TWO = 20;
    public static final int OPEN_ONE = 10;
    public static final int ONE = 1;

    private static final int[][] DIRECTIONS = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};

    private Evaluator() {
    }

    /** Điểm của thế cờ nhìn từ phía player: dương là player đang có lợi. */
    public static int evaluate(Board board, int player) {
        return scoreFor(board, player) - scoreFor(board, Board.opponent(player));
    }

    /** Tổng điểm mọi mẫu của player trên bàn. O(n^2). */
    public static int scoreFor(Board board, int player) {
        int total = 0;
        for (int[] d : DIRECTIONS) {
            int dr = d[0];
            int dc = d[1];
            for (int r = 0; r < Board.SIZE; r++) {
                for (int c = 0; c < Board.SIZE; c++) {
                    if (board.getCell(r, c) != player) {
                        continue;
                    }
                    // Chỉ đếm khi (r, c) là ĐẦU dãy, để mỗi dãy chỉ được tính 1 lần
                    int pr = r - dr;
                    int pc = c - dc;
                    if (board.isInside(pr, pc) && board.getCell(pr, pc) == player) {
                        continue;
                    }
                    // Đếm độ dài dãy
                    int len = 0;
                    int nr = r;
                    int nc = c;
                    while (board.isInside(nr, nc) && board.getCell(nr, nc) == player) {
                        len++;
                        nr += dr;
                        nc += dc;
                    }
                    // Đếm số đầu mở: ô ngay trước và ngay sau dãy có trống không
                    int openEnds = 0;
                    if (board.isInside(pr, pc) && board.isEmpty(pr, pc)) {
                        openEnds++;
                    }
                    if (board.isInside(nr, nc) && board.isEmpty(nr, nc)) {
                        openEnds++;
                    }
                    total += patternScore(len, openEnds);
                }
            }
        }
        return total;
    }

    /** Điểm của một dãy dài len có openEnds đầu mở (0, 1 hoặc 2). */
    public static int patternScore(int len, int openEnds) {
        if (len >= 5) {
            return FIVE;
        }
        if (openEnds == 0) {
            return 0; // bị chặn cả 2 đầu: không bao giờ thành 5 theo hướng này
        }
        boolean open = (openEnds == 2);
        switch (len) {
            case 4:
                return open ? OPEN_FOUR : FOUR;
            case 3:
                return open ? OPEN_THREE : THREE;
            case 2:
                return open ? OPEN_TWO : TWO;
            default:
                return open ? OPEN_ONE : ONE;
        }
    }

    /**
     * Điểm "ưu tiên" của một ô trống, dùng để SẮP XẾP nước đi (move ordering).
     * Không đặt quân thật; chỉ nhìn 4 hướng quanh ô (r, c), tối đa 4 ô mỗi phía:
     *   - Tấn công: nếu player đánh vào đây thì tạo được dãy dài bao nhiêu?
     *   - Phòng thủ: nếu ĐỐI THỦ đánh vào đây thì họ tạo được dãy dài bao nhiêu?
     * Ô vừa tấn công tốt vừa chặn tốt sẽ được thử trước. Độ phức tạp O(1).
     */
    public static int movePriority(Board board, int row, int col, int player) {
        return lineScoreIfPlaced(board, row, col, player)
             + lineScoreIfPlaced(board, row, col, Board.opponent(player));
    }

    private static int lineScoreIfPlaced(Board board, int row, int col, int player) {
        int total = 0;
        for (int[] d : DIRECTIONS) {
            int len = 1; // tính cả ô (row, col) giả sử đặt quân
            int openEnds = 0;
            // Hai phía: sign = +1 (tiến) và -1 (lùi)
            for (int sign = -1; sign <= 1; sign += 2) {
                int r = row + sign * d[0];
                int c = col + sign * d[1];
                int steps = 0;
                while (steps < 4 && board.isInside(r, c) && board.getCell(r, c) == player) {
                    len++;
                    steps++;
                    r += sign * d[0];
                    c += sign * d[1];
                }
                if (board.isInside(r, c) && board.isEmpty(r, c)) {
                    openEnds++;
                }
            }
            total += patternScore(len, openEnds);
        }
        return total;
    }
}
