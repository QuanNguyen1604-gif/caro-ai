import java.util.Random;

/**
 * Băm Zobrist (Zobrist hashing): gán cho mỗi trạng thái bàn cờ một số 64 bit.
 *
 * Ý tưởng:
 *   - Tạo trước bảng TABLE[hàng][cột][người chơi] gồm các số ngẫu nhiên 64 bit.
 *   - Mã băm của bàn cờ = XOR của TABLE[r][c][p] với mọi ô (r, c) có quân p.
 *   - Bàn trống có mã băm = 0.
 *
 * Vì sao hay? Phép XOR tự triệt tiêu (a ^ k ^ k = a), nên:
 *   - Đặt quân:   hash ^= TABLE[r][c][p]   -> O(1)
 *   - Bỏ quân:    hash ^= TABLE[r][c][p]   -> O(1) (chính là undo)
 * Không cần quét lại cả bàn O(n^2) mỗi lần cần mã băm.
 *
 * Hai thứ tự đánh khác nhau nhưng ra cùng một thế cờ (transposition) sẽ có
 * CÙNG mã băm, vì XOR giao hoán. Bảng chuyển vị (transposition table) trong
 * CaroAI dựa vào điều này để không phải tính lại cùng một thế cờ nhiều lần.
 *
 * Bộ nhớ: 15 * 15 * 2 số long = 450 * 8 byte ~ 3.6 KB.
 */
public final class Zobrist {

    private static final long[][][] TABLE = new long[Board.SIZE][Board.SIZE][3];

    static {
        // Hạt giống cố định -> mỗi lần chạy ra cùng một bảng (dễ lặp lại thí nghiệm)
        Random rnd = new Random(20261210L);
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                TABLE[r][c][Board.X] = rnd.nextLong();
                TABLE[r][c][Board.O] = rnd.nextLong();
            }
        }
    }

    private Zobrist() {
    }

    /** Số ngẫu nhiên ứng với quân của player ở ô (row, col). */
    public static long key(int row, int col, int player) {
        return TABLE[row][col][player];
    }
}
