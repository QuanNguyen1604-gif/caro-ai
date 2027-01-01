import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI chơi Caro bằng tìm kiếm trên CÂY TRÒ CHƠI (game tree), cài bằng ĐỆ QUY.
 *
 * Cây trò chơi: mỗi nút là một thế cờ, mỗi cạnh là một nước đi. Nút gốc là
 * thế cờ hiện tại. Độ sâu d = số nước AI nhìn trước (gồm cả nước của đối thủ).
 *
 * Có 4 cấu hình để SO SÁNH (đúng yêu cầu "compare approaches" của đồ án):
 *   1. MINIMAX               : duyệt TOÀN BỘ cây. O(b^d) nút.
 *   2. ALPHA_BETA            : cắt bỏ nhánh chắc chắn không ảnh hưởng kết quả.
 *                              Cùng kết quả với Minimax, ít nút hơn.
 *   3. ALPHA_BETA_ORDER      : như (2) nhưng thử nước "có vẻ tốt" trước
 *                              -> cắt tỉa sớm hơn, gần O(b^(d/2)) trong trường hợp tốt nhất.
 *   4. ALPHA_BETA_ORDER_TT   : như (3) + bảng chuyển vị (HashMap với khóa băm Zobrist)
 *                              để không tính lại thế cờ đã gặp theo thứ tự nước khác.
 *
 * Thử nước bằng board.makeMove(), đệ quy, rồi board.undo() (cả hai O(1)),
 * nên KHÔNG sao chép bàn cờ ở mỗi nút. Bộ nhớ của đệ quy chỉ là O(d) khung stack.
 *
 * Ký hiệu: b = số nước ứng viên mỗi nút (hệ số rẽ nhánh), d = độ sâu.
 */
public class CaroAI {

    /** Các thuật toán có thể chọn trong GUI và trong thí nghiệm. */
    public enum Algorithm {
        MINIMAX("Minimax", false, false, false),
        ALPHA_BETA("Alpha-Beta", true, false, false),
        ALPHA_BETA_ORDER("Alpha-Beta + sắp xếp nước", true, true, false),
        ALPHA_BETA_ORDER_TT("Alpha-Beta + sắp xếp + Zobrist TT", true, true, true);

        public final String label;
        public final boolean alphaBeta;
        public final boolean ordering;
        public final boolean transposition;

        Algorithm(String label, boolean alphaBeta, boolean ordering, boolean transposition) {
            this.label = label;
            this.alphaBeta = alphaBeta;
            this.ordering = ordering;
            this.transposition = transposition;
        }

        @Override
        public String toString() {
            return label; // hiển thị trong JComboBox
        }
    }

    /** Kết quả một lần tìm nước + số liệu để đưa vào báo cáo. */
    public static class SearchResult {
        public final int row;
        public final int col;
        public final int score;       // điểm của nước tốt nhất (nhìn từ phía AI)
        public final long nodes;      // số nút cây đã thăm
        public final long cutoffs;    // số lần cắt tỉa alpha-beta
        public final long ttHits;     // số lần dùng lại kết quả từ bảng chuyển vị
        public final int ttSize;      // số thế cờ lưu trong bảng
        public final double timeMs;   // thời gian tìm (mili giây)

        SearchResult(int row, int col, int score, long nodes, long cutoffs,
                     long ttHits, int ttSize, double timeMs) {
            this.row = row;
            this.col = col;
            this.score = score;
            this.nodes = nodes;
            this.cutoffs = cutoffs;
            this.ttHits = ttHits;
            this.ttSize = ttSize;
            this.timeMs = timeMs;
        }
    }

    // Điểm thắng phải lớn hơn mọi điểm heuristic có thể có
    public static final int WIN_SCORE = 100_000_000;
    private static final int INF = Integer.MAX_VALUE / 2; // chia 2 để không tràn số khi đổi dấu

    // ----- Bảng chuyển vị (transposition table) -----
    // Một entry ghi lại kết quả đã tính cho một thế cờ.
    // Với alpha-beta, giá trị trả về có thể chỉ là CẬN (bound), nên cần cờ flag:
    //   EXACT: đúng bằng giá trị thật
    //   LOWER: giá trị thật >= score (bị cắt beta, có thể còn tốt hơn)
    //   UPPER: giá trị thật <= score (không nước nào vượt alpha)
    private static final int EXACT = 0;
    private static final int LOWER = 1;
    private static final int UPPER = 2;

    private static class TTEntry {
        final int depth;   // độ sâu còn lại khi tính entry này
        final int score;
        final int flag;
        final int bestRow;
        final int bestCol;

        TTEntry(int depth, int score, int flag, int bestRow, int bestCol) {
            this.depth = depth;
            this.score = score;
            this.flag = flag;
            this.bestRow = bestRow;
            this.bestCol = bestCol;
        }
    }

    // HashMap: tra cứu / thêm trung bình O(1). Khóa là mã Zobrist 64 bit.
    private final Map<Long, TTEntry> table = new HashMap<>();

    // ----- Trạng thái của một lần tìm kiếm -----
    private Board board;
    private Algorithm algorithm;
    private int aiPlayer;
    private long nodes;
    private long cutoffs;
    private long ttHits;

    /**
     * Tìm nước tốt nhất cho người chơi đang tới lượt trên board.
     * Board được dùng để thử nước (makeMove/undo) và trả về đúng trạng thái ban đầu.
     * Trả về null nếu ván đã kết thúc.
     */
    public SearchResult findBestMove(Board board, int depth, Algorithm algorithm) {
        if (board.isGameOver()) {
            return null;
        }
        this.board = board;
        this.algorithm = algorithm;
        this.aiPlayer = board.getCurrentPlayer();
        nodes = 0;
        cutoffs = 0;
        ttHits = 0;
        table.clear(); // mỗi lần tìm bắt đầu với bảng trống -> so sánh công bằng

        long start = System.nanoTime();

        // Nút gốc: AI là bên MAX, thử từng nước và giữ nước có điểm cao nhất
        nodes++;
        List<int[]> moves = MoveGenerator.candidates(board);
        if (algorithm.ordering) {
            orderMoves(moves, null);
        }
        int alpha = -INF;
        int beta = INF;
        int bestScore = -INF;
        int[] best = moves.get(0);
        for (int[] m : moves) {
            board.makeMove(m[0], m[1]);
            int score = minimax(depth - 1, alpha, beta, false);
            board.undo();
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
            if (algorithm.alphaBeta) {
                alpha = Math.max(alpha, bestScore);
            }
        }

        double timeMs = (System.nanoTime() - start) / 1_000_000.0;
        return new SearchResult(best[0], best[1], bestScore, nodes, cutoffs,
                ttHits, table.size(), timeMs);
    }

    /**
     * Minimax đệ quy (có thể bật alpha-beta và bảng chuyển vị).
     *
     * @param depth      số nước còn được nhìn trước
     * @param alpha      điểm tốt nhất MAX (AI) đã chắc chắn có được ở tổ tiên
     * @param beta       điểm tốt nhất MIN (đối thủ) đã chắc chắn có được ở tổ tiên
     * @param maximizing true nếu tới lượt AI (chọn max), false nếu tới lượt đối thủ (chọn min)
     * @return điểm thế cờ nhìn từ phía AI
     */
    private int minimax(int depth, int alpha, int beta, boolean maximizing) {
        nodes++;

        // 1. Nút lá: ván đã kết thúc
        int winner = board.getWinner();
        if (winner != Board.EMPTY) {
            // Cộng depth: thắng càng SỚM điểm càng cao, thua càng MUỘN càng đỡ tệ
            return winner == aiPlayer ? WIN_SCORE + depth : -WIN_SCORE - depth;
        }
        if (board.isFull()) {
            return 0; // hòa
        }
        // 2. Nút lá: hết độ sâu -> dùng hàm đánh giá heuristic
        if (depth == 0) {
            return Evaluator.evaluate(board, aiPlayer);
        }

        // 3. Tra bảng chuyển vị: thế cờ này đã được tính với độ sâu đủ lớn chưa?
        TTEntry entry = null;
        if (algorithm.transposition) {
            entry = table.get(board.getHash());
            if (entry != null && entry.depth >= depth) {
                if (entry.flag == EXACT
                        || (entry.flag == LOWER && entry.score >= beta)
                        || (entry.flag == UPPER && entry.score <= alpha)) {
                    ttHits++;
                    return entry.score;
                }
            }
        }

        int alphaOrig = alpha;
        int betaOrig = beta;

        // 4. Sinh và (tuỳ chọn) sắp xếp nước đi
        List<int[]> moves = MoveGenerator.candidates(board);
        if (algorithm.ordering) {
            orderMoves(moves, entry);
        }

        // 5. Thử từng nước: makeMove -> đệ quy -> undo
        int best = maximizing ? -INF : INF;
        int[] bestMove = moves.get(0);
        for (int[] m : moves) {
            board.makeMove(m[0], m[1]);
            int score = minimax(depth - 1, alpha, beta, !maximizing);
            board.undo();

            if (maximizing) {
                if (score > best) {
                    best = score;
                    bestMove = m;
                }
                if (algorithm.alphaBeta) {
                    alpha = Math.max(alpha, best);
                }
            } else {
                if (score < best) {
                    best = score;
                    bestMove = m;
                }
                if (algorithm.alphaBeta) {
                    beta = Math.min(beta, best);
                }
            }
            // Cắt tỉa: đối thủ ở tầng trên đã có lựa chọn tốt hơn,
            // nên sẽ không bao giờ đi vào nhánh này -> bỏ các nước còn lại.
            if (algorithm.alphaBeta && alpha >= beta) {
                cutoffs++;
                break;
            }
        }

        // 6. Lưu vào bảng chuyển vị cùng loại giá trị (đúng / cận dưới / cận trên)
        if (algorithm.transposition) {
            int flag;
            if (best <= alphaOrig) {
                flag = UPPER;
            } else if (best >= betaOrig) {
                flag = LOWER;
            } else {
                flag = EXACT;
            }
            table.put(board.getHash(), new TTEntry(depth, best, flag, bestMove[0], bestMove[1]));
        }
        return best;
    }

    /**
     * Sắp xếp nước giảm dần theo Evaluator.movePriority (tấn công + phòng thủ).
     * Nếu bảng chuyển vị đã biết nước tốt nhất của thế cờ này thì đưa nó lên đầu.
     * Độ phức tạp: O(b log b).
     */
    private void orderMoves(List<int[]> moves, TTEntry entry) {
        int toMove = board.getCurrentPlayer();
        // Tính điểm ưu tiên 1 lần cho mỗi nước (tránh tính lại trong lúc so sánh)
        Map<int[], Integer> priority = new HashMap<>();
        for (int[] m : moves) {
            int p = Evaluator.movePriority(board, m[0], m[1], toMove);
            if (entry != null && m[0] == entry.bestRow && m[1] == entry.bestCol) {
                p = Integer.MAX_VALUE; // nước tốt nhất lần trước -> thử đầu tiên
            }
            priority.put(m, p);
        }
        moves.sort((a, b) -> Integer.compare(priority.get(b), priority.get(a)));
    }
}
