/**
 * Bàn cờ Caro và toàn bộ luật chơi. KHÔNG phụ thuộc giao diện.
 *
 * Tách riêng như vậy để giai đoạn 2 thuật toán AI (Minimax / Alpha-Beta)
 * dùng lại trực tiếp: AI chỉ cần gọi makeMove(...) để thử một nước,
 * rồi undo() để quay lại, không cần sao chép cả bàn cờ.
 *
 * Cấu trúc dữ liệu:
 *   - cells: mảng 2 chiều int[SIZE][SIZE]. Truy cập một ô là O(1).
 *   - history: MoveStack lưu các nước đã đi, phục vụ Undo trong O(1).
 *   - hash: mã băm Zobrist 64 bit của thế cờ, cập nhật O(1) mỗi nước (giai đoạn 2).
 */
public class Board {

    public static final int SIZE = 15;      // bàn 15x15
    public static final int WIN_LENGTH = 5; // 5 quân liên tiếp thì thắng

    public static final int EMPTY = 0;
    public static final int X = 1;
    public static final int O = 2;

    // 4 hướng cần kiểm tra: ngang, dọc, chéo chính "\", chéo phụ "/"
    private static final int[][] DIRECTIONS = {
        {0, 1},  // ngang
        {1, 0},  // dọc
        {1, 1},  // chéo "\"
        {1, -1}  // chéo "/"
    };

    private final int[][] cells = new int[SIZE][SIZE];
    private final MoveStack history = new MoveStack();

    private int currentPlayer = X; // X luôn đi trước
    private int winner = EMPTY;    // EMPTY = chưa ai thắng
    private int[][] winningLine;   // 5 ô thắng (để GUI tô màu), null nếu chưa thắng
    private long hash = 0;         // mã băm Zobrist của thế cờ hiện tại (bàn trống = 0)

    // ---------------------------------------------------------------
    // Truy vấn trạng thái
    // ---------------------------------------------------------------

    public int getCell(int row, int col) {
        return cells[row][col];
    }

    public boolean isInside(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    public boolean isEmpty(int row, int col) {
        return cells[row][col] == EMPTY;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public int getWinner() {
        return winner;
    }

    public int[][] getWinningLine() {
        return winningLine;
    }

    public int getMoveCount() {
        return history.size();
    }

    public Move getLastMove() {
        return history.peek();
    }

    /** Mã băm Zobrist của thế cờ hiện tại, dùng làm khóa cho bảng chuyển vị. */
    public long getHash() {
        return hash;
    }

    /** Bàn đầy mà không ai thắng -> hòa. */
    public boolean isFull() {
        return history.size() == SIZE * SIZE;
    }

    /** Ván đã kết thúc (có người thắng hoặc hòa). */
    public boolean isGameOver() {
        return winner != EMPTY || isFull();
    }

    // ---------------------------------------------------------------
    // Đánh cờ và hoàn tác
    // ---------------------------------------------------------------

    /**
     * Người chơi hiện tại đánh vào ô (row, col).
     * Trả về false nếu nước đi không hợp lệ (ngoài bàn, ô đã có quân, ván đã xong).
     * Độ phức tạp: O(1) để đặt quân + O(1) để kiểm tra thắng (xem checkWin).
     */
    public boolean makeMove(int row, int col) {
        if (!isInside(row, col) || !isEmpty(row, col) || isGameOver()) {
            return false;
        }
        cells[row][col] = currentPlayer;
        hash ^= Zobrist.key(row, col, currentPlayer); // cập nhật mã băm O(1)
        history.push(new Move(row, col, currentPlayer));

        if (checkWin(row, col)) {
            winner = currentPlayer;
        }
        currentPlayer = opponent(currentPlayer);
        return true;
    }

    /**
     * Hoàn tác nước đi cuối cùng. Lấy nước đó ra khỏi Stack (LIFO),
     * xóa quân trên bàn và trả lượt lại cho người vừa đánh. O(1).
     * Trả về nước vừa bị hoàn tác, hoặc null nếu chưa có nước nào.
     */
    public Move undo() {
        if (history.isEmpty()) {
            return null;
        }
        Move last = history.pop();
        cells[last.row][last.col] = EMPTY;
        hash ^= Zobrist.key(last.row, last.col, last.player); // XOR lần 2 = bỏ quân khỏi mã băm
        currentPlayer = last.player;
        // Nước cuối là nước duy nhất có thể tạo ra chiến thắng,
        // nên sau khi bỏ nó thì chắc chắn chưa ai thắng.
        winner = EMPTY;
        winningLine = null;
        return last;
    }

    /** Xóa bàn, bắt đầu ván mới. */
    public void reset() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                cells[r][c] = EMPTY;
            }
        }
        history.clear();
        hash = 0;
        currentPlayer = X;
        winner = EMPTY;
        winningLine = null;
    }

    /**
     * Tạo bản sao độc lập bằng cách đánh lại toàn bộ lịch sử theo đúng thứ tự. O(n).
     * GUI dùng bản sao này để AI tìm nước ở luồng riêng, không đụng vào bàn đang vẽ.
     */
    public Board copy() {
        Board b = new Board();
        for (Move m : history.toArrayOldestFirst()) {
            b.makeMove(m.row, m.col);
        }
        return b;
    }

    public static int opponent(int player) {
        return player == X ? O : X;
    }

    // ---------------------------------------------------------------
    // Kiểm tra thắng
    // ---------------------------------------------------------------

    /**
     * Kiểm tra quân vừa đặt ở (row, col) có tạo thành >= 5 quân liên tiếp không.
     *
     * Ý tưởng: không quét cả bàn (O(n^2)), chỉ xét 4 đường đi qua ô vừa đánh.
     * Với mỗi hướng, đếm số quân cùng màu đi về phía trước và phía sau,
     * mỗi phía tối đa WIN_LENGTH-1 ô.
     * => Tối đa 4 * 2 * 4 = 32 ô được xem: độ phức tạp O(1) (hằng số).
     */
    private boolean checkWin(int row, int col) {
        int player = cells[row][col];
        for (int[] d : DIRECTIONS) {
            int forward = countSameColor(row, col, d[0], d[1], player);
            int backward = countSameColor(row, col, -d[0], -d[1], player);
            int total = 1 + forward + backward; // +1 là chính ô vừa đánh

            if (total >= WIN_LENGTH) {
                // Lưu lại 5 ô thắng (bắt đầu từ đầu "phía sau") để GUI tô màu
                winningLine = new int[WIN_LENGTH][2];
                int startRow = row - backward * d[0];
                int startCol = col - backward * d[1];
                for (int i = 0; i < WIN_LENGTH; i++) {
                    winningLine[i][0] = startRow + i * d[0];
                    winningLine[i][1] = startCol + i * d[1];
                }
                return true;
            }
        }
        return false;
    }

    /** Đếm số quân liên tiếp cùng màu theo hướng (dr, dc), không tính ô xuất phát. */
    private int countSameColor(int row, int col, int dr, int dc, int player) {
        int count = 0;
        int r = row + dr;
        int c = col + dc;
        while (count < WIN_LENGTH - 1 && isInside(r, c) && cells[r][c] == player) {
            count++;
            r += dr;
            c += dc;
        }
        return count;
    }

    /** In bàn cờ ra console (dùng khi test / debug). */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                char ch = cells[r][c] == X ? 'X' : cells[r][c] == O ? 'O' : '.';
                sb.append(ch).append(' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
