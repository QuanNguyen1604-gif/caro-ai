/**
 * Kiểm thử luật chơi, chạy bằng: java -cp out BoardTest
 * Không cần JUnit: mỗi test in OK hoặc FAIL. Có thể dùng làm minh chứng
 * "Correctness testing and edge cases" trong báo cáo.
 */
public class BoardTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testHorizontalWin();
        testVerticalWin();
        testDiagonalWin();
        testAntiDiagonalWin();
        testFourIsNotWin();
        testBlockedByOpponentIsNotWin();
        testWinAtBoardEdge();
        testWinByFillingGapInMiddle();
        testOccupiedCellRejected();
        testOutsideBoardRejected();
        testNoMoveAfterWin();
        testUndoRestoresState();
        testUndoAfterWin();
        testUndoOnEmptyBoard();
        testFullBoardIsDraw();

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

    /**
     * Đánh lần lượt các nước X, O, X, O... theo danh sách tọa độ {row, col}.
     */
    private static Board play(int[]... moves) {
        Board b = new Board();
        for (int[] m : moves) {
            if (!b.makeMove(m[0], m[1])) {
                throw new IllegalStateException("Nước đi không hợp lệ: " + m[0] + "," + m[1]);
            }
        }
        return b;
    }

    // ---------------- Các test ----------------

    private static void testHorizontalWin() {
        // X: (7,3)..(7,7), O đánh hàng 0
        Board b = play(new int[]{7, 3}, new int[]{0, 0}, new int[]{7, 4}, new int[]{0, 1},
                new int[]{7, 5}, new int[]{0, 2}, new int[]{7, 6}, new int[]{0, 3}, new int[]{7, 7});
        check("Thắng hàng ngang", b.getWinner() == Board.X);
    }

    private static void testVerticalWin() {
        Board b = play(new int[]{2, 5}, new int[]{0, 0}, new int[]{3, 5}, new int[]{0, 1},
                new int[]{4, 5}, new int[]{0, 2}, new int[]{5, 5}, new int[]{0, 3}, new int[]{6, 5});
        check("Thắng hàng dọc", b.getWinner() == Board.X);
    }

    private static void testDiagonalWin() {
        Board b = play(new int[]{1, 1}, new int[]{0, 9}, new int[]{2, 2}, new int[]{0, 10},
                new int[]{3, 3}, new int[]{0, 11}, new int[]{4, 4}, new int[]{0, 12}, new int[]{5, 5});
        check("Thắng chéo \\", b.getWinner() == Board.X);
    }

    private static void testAntiDiagonalWin() {
        // O thắng chéo "/" : (10,2) (9,3) (8,4) (7,5) (6,6)
        Board b = play(new int[]{0, 0}, new int[]{10, 2}, new int[]{0, 2}, new int[]{9, 3},
                new int[]{0, 4}, new int[]{8, 4}, new int[]{0, 6}, new int[]{7, 5},
                new int[]{0, 8}, new int[]{6, 6});
        check("Thắng chéo / (quân O)", b.getWinner() == Board.O);
    }

    private static void testFourIsNotWin() {
        Board b = play(new int[]{7, 3}, new int[]{0, 0}, new int[]{7, 4}, new int[]{0, 1},
                new int[]{7, 5}, new int[]{0, 2}, new int[]{7, 6});
        check("4 quân liên tiếp chưa thắng", b.getWinner() == Board.EMPTY);
    }

    private static void testBlockedByOpponentIsNotWin() {
        // X X X X O X : quân O xen giữa nên không đủ 5
        Board b = play(new int[]{7, 0}, new int[]{7, 4}, new int[]{7, 1}, new int[]{0, 0},
                new int[]{7, 2}, new int[]{0, 1}, new int[]{7, 3}, new int[]{0, 2}, new int[]{7, 5});
        check("Bị quân đối phương chặn giữa thì không thắng", b.getWinner() == Board.EMPTY);
    }

    private static void testWinAtBoardEdge() {
        // 5 quân sát mép phải bàn (cột 10..14), kiểm tra không bị lỗi tràn mảng
        Board b = play(new int[]{14, 10}, new int[]{0, 0}, new int[]{14, 11}, new int[]{0, 1},
                new int[]{14, 12}, new int[]{0, 2}, new int[]{14, 13}, new int[]{0, 3}, new int[]{14, 14});
        check("Thắng sát góc bàn cờ", b.getWinner() == Board.X);
    }

    private static void testWinByFillingGapInMiddle() {
        // X đánh (5,1)(5,2)(5,4)(5,5) rồi lấp ô giữa (5,3) -> phải đếm cả 2 phía
        Board b = play(new int[]{5, 1}, new int[]{0, 0}, new int[]{5, 2}, new int[]{0, 1},
                new int[]{5, 4}, new int[]{0, 2}, new int[]{5, 5}, new int[]{0, 3}, new int[]{5, 3});
        int[][] line = b.getWinningLine();
        check("Thắng khi lấp ô ở giữa", b.getWinner() == Board.X
                && line != null && line[0][1] == 1 && line[4][1] == 5);
    }

    private static void testOccupiedCellRejected() {
        Board b = play(new int[]{7, 7});
        check("Không cho đánh vào ô đã có quân", !b.makeMove(7, 7) && b.getMoveCount() == 1);
    }

    private static void testOutsideBoardRejected() {
        Board b = new Board();
        check("Không cho đánh ngoài bàn", !b.makeMove(-1, 3) && !b.makeMove(15, 0));
    }

    private static void testNoMoveAfterWin() {
        Board b = play(new int[]{7, 3}, new int[]{0, 0}, new int[]{7, 4}, new int[]{0, 1},
                new int[]{7, 5}, new int[]{0, 2}, new int[]{7, 6}, new int[]{0, 3}, new int[]{7, 7});
        check("Không cho đánh tiếp sau khi đã có người thắng", !b.makeMove(10, 10));
    }

    private static void testUndoRestoresState() {
        Board b = play(new int[]{7, 7}, new int[]{7, 8});
        Move undone = b.undo();
        check("Undo trả lại đúng nước cuối và đúng lượt",
                undone != null && undone.row == 7 && undone.col == 8
                && b.isEmpty(7, 8) && b.getCurrentPlayer() == Board.O && b.getMoveCount() == 1);
    }

    private static void testUndoAfterWin() {
        Board b = play(new int[]{7, 3}, new int[]{0, 0}, new int[]{7, 4}, new int[]{0, 1},
                new int[]{7, 5}, new int[]{0, 2}, new int[]{7, 6}, new int[]{0, 3}, new int[]{7, 7});
        b.undo();
        check("Undo sau khi thắng thì ván chơi tiếp được",
                b.getWinner() == Board.EMPTY && !b.isGameOver() && b.getCurrentPlayer() == Board.X);
    }

    private static void testUndoOnEmptyBoard() {
        Board b = new Board();
        check("Undo khi bàn trống trả về null", b.undo() == null);
    }

    private static void testFullBoardIsDraw() {
        // Lấp đầy bàn theo mẫu không ai có 5 quân liên tiếp:
        // ô (r, c) là X nếu (c/2 + r) chẵn -> mỗi hàng là "XXOOXXOO...", hàng sau đảo màu.
        // Mọi hướng (ngang, dọc, 2 chéo) chỉ có tối đa 2 quân cùng màu liền nhau.
        // Mẫu này có đúng 113 X và 112 O nên đánh xen kẽ X, O được hết 225 ô.
        java.util.List<int[]> xs = new java.util.ArrayList<>();
        java.util.List<int[]> os = new java.util.ArrayList<>();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if ((c / 2 + r) % 2 == 0) {
                    xs.add(new int[]{r, c});
                } else {
                    os.add(new int[]{r, c});
                }
            }
        }
        Board b = new Board();
        int xi = 0;
        int oi = 0;
        boolean ok = true;
        while (xi < xs.size() || oi < os.size()) {
            int[] m = (b.getCurrentPlayer() == Board.X) ? (xi < xs.size() ? xs.get(xi++) : null)
                                                       : (oi < os.size() ? os.get(oi++) : null);
            if (m == null || !b.makeMove(m[0], m[1])) {
                ok = false; // số quân lệch hoặc có người thắng giữa chừng
                break;
            }
        }
        check("Bàn đầy không ai thắng thì hòa",
                ok && b.isFull() && b.getWinner() == Board.EMPTY && b.isGameOver());
    }
}
