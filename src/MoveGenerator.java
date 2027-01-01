import java.util.ArrayList;
import java.util.List;

/**
 * Sinh danh sách nước đi ỨNG VIÊN cho AI.
 *
 * Bàn 15x15 có tới 225 ô, nhưng nước hay gần như luôn nằm cạnh quân đã có.
 * Vì vậy chỉ xét các ô trống cách một quân bất kỳ tối đa RADIUS ô
 * (theo cả 8 hướng). Việc này giảm hệ số rẽ nhánh b của cây tìm kiếm
 * từ ~225 xuống ~20-60, và Minimax có độ phức tạp O(b^d) nên lợi rất lớn.
 *
 * Độ phức tạp: duyệt n^2 ô, mỗi ô trống xét tối đa (2*RADIUS+1)^2 ô lân cận
 * -> O(n^2 * RADIUS^2) = O(n^2) vì RADIUS là hằng số.
 */
public final class MoveGenerator {

    public static final int RADIUS = 2;

    private MoveGenerator() {
    }

    /** Các ô trống gần quân đã có, theo thứ tự hàng rồi cột. Mỗi phần tử là {hàng, cột}. */
    public static List<int[]> candidates(Board board) {
        List<int[]> moves = new ArrayList<>();
        if (board.getMoveCount() == 0) {
            // Bàn trống: đánh chính giữa là nước tự nhiên nhất
            moves.add(new int[]{Board.SIZE / 2, Board.SIZE / 2});
            return moves;
        }
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (board.isEmpty(r, c) && hasNeighbor(board, r, c)) {
                    moves.add(new int[]{r, c});
                }
            }
        }
        return moves;
    }

    private static boolean hasNeighbor(Board board, int row, int col) {
        for (int dr = -RADIUS; dr <= RADIUS; dr++) {
            for (int dc = -RADIUS; dc <= RADIUS; dc++) {
                int r = row + dr;
                int c = col + dc;
                if ((dr != 0 || dc != 0) && board.isInside(r, c) && !board.isEmpty(r, c)) {
                    return true;
                }
            }
        }
        return false;
    }
}
