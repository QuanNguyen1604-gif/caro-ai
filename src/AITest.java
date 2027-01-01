import java.util.List;

/**
 * Kiểm thử phần AI (giai đoạn 2), chạy bằng: java -cp out AITest
 * Không cần JUnit: mỗi test in OK hoặc FAIL.
 *
 * Nhóm test:
 *   - Zobrist: mã băm đúng khi đánh / undo / đổi thứ tự nước.
 *   - Evaluator, MoveGenerator: chấm điểm và sinh nước đúng.
 *   - CaroAI: thắng ngay khi có thể, chặn khi đối thủ sắp thắng,
 *     4 thuật toán cho CÙNG điểm (alpha-beta không làm sai kết quả),
 *     alpha-beta thăm ít nút hơn minimax, bàn cờ không bị thay đổi sau khi tìm.
 */
public class AITest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testZobristEmptyIsZero();
        testZobristUndoRestoresHash();
        testZobristSamePositionDifferentOrder();
        testBoardCopy();
        testEvaluatorSymmetric();
        testEvaluatorOpenBeatsClosed();
        testCandidatesEmptyBoard();
        testCandidatesAroundOneStone();
        testAiPlaysCenterOnEmptyBoard();
        testAiTakesWinningMove();
        testAiBlocksFour();
        testAiBlocksOpenThree();
        testAllAlgorithmsSameScore();
        testAlphaBetaVisitsFewerNodes();
        testOrderingVisitsFewerNodes();
        testBoardUnchangedAfterSearch();

        System.out.println();
        System.out.println("Kết quả: " + passed + " đạt, " + failed + " lỗi");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------------- Tiện ích ----------------

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("OK   " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    /** Đánh lần lượt X, O, X, O... theo danh sách tọa độ {row, col}. */
    private static Board play(int[]... moves) {
        Board b = new Board();
        for (int[] m : moves) {
            if (!b.makeMove(m[0], m[1])) {
                throw new IllegalStateException("Nước đi không hợp lệ: " + m[0] + "," + m[1]);
            }
        }
        return b;
    }

    /** Một thế cờ giữa ván dùng chung cho các test so sánh thuật toán. */
    private static Board midGame() {
        return play(new int[]{7, 7}, new int[]{7, 8}, new int[]{8, 8}, new int[]{6, 6},
                new int[]{8, 7}, new int[]{8, 6}, new int[]{9, 7}, new int[]{6, 7});
    }

    // ---------------- Zobrist ----------------

    private static void testZobristEmptyIsZero() {
        check("Zobrist: bàn trống có mã băm 0", new Board().getHash() == 0);
    }

    private static void testZobristUndoRestoresHash() {
        Board b = play(new int[]{7, 7}, new int[]{7, 8});
        long before = b.getHash();
        b.makeMove(3, 3);
        long after = b.getHash();
        b.undo();
        check("Zobrist: đánh rồi undo trả lại đúng mã băm cũ",
                after != before && b.getHash() == before);
    }

    private static void testZobristSamePositionDifferentOrder() {
        // Cùng thế cờ, thứ tự đánh khác nhau (transposition) -> cùng mã băm
        Board a = play(new int[]{7, 7}, new int[]{0, 0}, new int[]{8, 8}, new int[]{1, 1});
        Board b = play(new int[]{8, 8}, new int[]{1, 1}, new int[]{7, 7}, new int[]{0, 0});
        Board c = play(new int[]{7, 7}, new int[]{1, 1}, new int[]{8, 8}, new int[]{0, 0});
        // Đổi màu quân (X ở (0,0) thay vì O) -> thế khác -> mã băm khác
        Board d = play(new int[]{0, 0}, new int[]{7, 7}, new int[]{1, 1}, new int[]{8, 8});
        check("Zobrist: cùng thế cờ khác thứ tự đi -> cùng mã băm, thế khác -> mã khác",
                a.getHash() == b.getHash() && a.getHash() == c.getHash() && a.getHash() != d.getHash());
    }

    private static void testBoardCopy() {
        Board b = midGame();
        Board copy = b.copy();
        copy.makeMove(0, 0);
        check("Board.copy(): bản sao giống hệt và độc lập với bản gốc",
                b.getMoveCount() == 8 && b.isEmpty(0, 0) && copy.getMoveCount() == 9
                && copy.getCell(7, 7) == Board.X && copy.getCell(7, 8) == Board.O);
    }

    // ---------------- Evaluator / MoveGenerator ----------------

    private static void testEvaluatorSymmetric() {
        Board b = midGame();
        check("Đánh giá: điểm của X = - điểm của O",
                Evaluator.evaluate(b, Board.X) == -Evaluator.evaluate(b, Board.O));
    }

    private static void testEvaluatorOpenBeatsClosed() {
        // X X X hai đầu trống (ba mở) vs X X X bị O chặn một đầu
        Board open = play(new int[]{7, 5}, new int[]{0, 0}, new int[]{7, 6}, new int[]{0, 14},
                new int[]{7, 7});
        Board closed = play(new int[]{7, 5}, new int[]{7, 4}, new int[]{7, 6}, new int[]{0, 14},
                new int[]{7, 7});
        check("Đánh giá: ba mở được điểm cao hơn ba bị chặn",
                Evaluator.scoreFor(open, Board.X) > Evaluator.scoreFor(closed, Board.X));
    }

    private static void testCandidatesEmptyBoard() {
        List<int[]> moves = MoveGenerator.candidates(new Board());
        check("Sinh nước: bàn trống chỉ có ô giữa (7,7)",
                moves.size() == 1 && moves.get(0)[0] == 7 && moves.get(0)[1] == 7);
    }

    private static void testCandidatesAroundOneStone() {
        // 1 quân ở giữa, bán kính 2 -> hình vuông 5x5 trừ chính ô đó = 24 ô
        Board b = play(new int[]{7, 7});
        Board corner = play(new int[]{0, 0}); // ở góc chỉ còn 3x3 - 1 = 8 ô
        check("Sinh nước: 24 ô quanh quân ở giữa, 8 ô quanh quân ở góc",
                MoveGenerator.candidates(b).size() == 24
                && MoveGenerator.candidates(corner).size() == 8);
    }

    // ---------------- CaroAI ----------------

    private static void testAiPlaysCenterOnEmptyBoard() {
        CaroAI.SearchResult r = new CaroAI().findBestMove(new Board(), 3,
                CaroAI.Algorithm.ALPHA_BETA_ORDER_TT);
        check("AI: bàn trống thì đánh giữa", r.row == 7 && r.col == 7);
    }

    private static void testAiTakesWinningMove() {
        // X có 4 quân (7,3)..(7,6), O đã chặn (7,2). Tới lượt X: phải đánh (7,7) thắng.
        Board b = play(new int[]{7, 3}, new int[]{7, 2}, new int[]{7, 4}, new int[]{0, 0},
                new int[]{7, 5}, new int[]{0, 2}, new int[]{7, 6}, new int[]{0, 4});
        boolean ok = true;
        for (CaroAI.Algorithm alg : CaroAI.Algorithm.values()) {
            for (int depth = 1; depth <= 3; depth++) {
                CaroAI.SearchResult r = new CaroAI().findBestMove(b, depth, alg);
                ok &= r.row == 7 && r.col == 7 && r.score >= CaroAI.WIN_SCORE;
            }
        }
        check("AI: có nước thắng thì đánh ngay (mọi thuật toán, độ sâu 1-3)", ok);
    }

    private static void testAiBlocksFour() {
        // X có 4 quân (5,3)..(5,6), (5,2) đã bị O chặn. Tới lượt O: phải chặn (5,7).
        Board b = play(new int[]{5, 3}, new int[]{5, 2}, new int[]{5, 4}, new int[]{10, 10},
                new int[]{5, 5}, new int[]{12, 0}, new int[]{5, 6});
        boolean ok = true;
        for (CaroAI.Algorithm alg : CaroAI.Algorithm.values()) {
            for (int depth = 2; depth <= 3; depth++) {
                CaroAI.SearchResult r = new CaroAI().findBestMove(b, depth, alg);
                ok &= r.row == 5 && r.col == 7;
            }
        }
        check("AI: chặn khi đối thủ có 4 quân (độ sâu 2-3)", ok);
    }

    private static void testAiBlocksOpenThree() {
        // X có ba mở (7,6)(7,7)(7,8), O chưa có gì nguy hiểm. Tới lượt O.
        // Nếu không chặn, X đánh thành bốn mở và thắng. O phải chặn 1 trong 2 đầu
        // (7,5) hoặc (7,9) (hoặc ô kế tiếp (7,4)/(7,10) cũng đủ biến nó thành ba bị chặn).
        Board b = play(new int[]{7, 6}, new int[]{0, 0}, new int[]{7, 7}, new int[]{14, 14},
                new int[]{7, 8});
        CaroAI.SearchResult r = new CaroAI().findBestMove(b, 4, CaroAI.Algorithm.ALPHA_BETA_ORDER_TT);
        boolean blocked = r.row == 7 && (r.col == 5 || r.col == 9 || r.col == 4 || r.col == 10);
        check("AI: chặn ba mở của đối thủ (độ sâu 4)", blocked);
    }

    private static void testAllAlgorithmsSameScore() {
        // Alpha-beta, sắp xếp nước, bảng chuyển vị chỉ để NHANH HƠN,
        // không được làm thay đổi giá trị minimax của nút gốc.
        Board b = midGame();
        boolean ok = true;
        for (int depth = 1; depth <= 3; depth++) {
            int expected = new CaroAI().findBestMove(b, depth, CaroAI.Algorithm.MINIMAX).score;
            for (CaroAI.Algorithm alg : CaroAI.Algorithm.values()) {
                ok &= new CaroAI().findBestMove(b, depth, alg).score == expected;
            }
        }
        // Độ sâu 4: so 3 biến thể alpha-beta với nhau (minimax thuần quá chậm cho test)
        int ab4 = new CaroAI().findBestMove(b, 4, CaroAI.Algorithm.ALPHA_BETA).score;
        ok &= new CaroAI().findBestMove(b, 4, CaroAI.Algorithm.ALPHA_BETA_ORDER).score == ab4;
        ok &= new CaroAI().findBestMove(b, 4, CaroAI.Algorithm.ALPHA_BETA_ORDER_TT).score == ab4;
        check("AI: 4 thuật toán cho cùng điểm nút gốc (độ sâu 1-4)", ok);
    }

    private static void testAlphaBetaVisitsFewerNodes() {
        Board b = midGame();
        long mm = new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.MINIMAX).nodes;
        long ab = new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.ALPHA_BETA).nodes;
        System.out.println("     (độ sâu 3: Minimax " + mm + " nút, Alpha-Beta " + ab + " nút)");
        check("AI: Alpha-Beta thăm ít nút hơn Minimax", ab < mm);
    }

    private static void testOrderingVisitsFewerNodes() {
        Board b = midGame();
        long ab = new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.ALPHA_BETA).nodes;
        long ord = new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.ALPHA_BETA_ORDER).nodes;
        System.out.println("     (độ sâu 3: Alpha-Beta " + ab + " nút, có sắp xếp " + ord + " nút)");
        check("AI: sắp xếp nước giúp Alpha-Beta thăm ít nút hơn", ord < ab);
    }

    private static void testBoardUnchangedAfterSearch() {
        Board b = midGame();
        long hash = b.getHash();
        String before = b.toString();
        new CaroAI().findBestMove(b, 3, CaroAI.Algorithm.ALPHA_BETA_ORDER_TT);
        check("AI: tìm xong bàn cờ trở về đúng trạng thái cũ (makeMove/undo cân bằng)",
                b.getHash() == hash && b.toString().equals(before)
                && b.getMoveCount() == 8 && b.getCurrentPlayer() == Board.X);
    }
}
