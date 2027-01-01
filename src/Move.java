/**
 * Một nước đi: ô (row, col) và người chơi đã đánh.
 * Đối tượng bất biến (immutable) để lưu an toàn vào Stack lịch sử.
 */
public class Move {
    public final int row;
    public final int col;
    public final int player; // Board.X hoặc Board.O

    public Move(int row, int col, int player) {
        this.row = row;
        this.col = col;
        this.player = player;
    }

    @Override
    public String toString() {
        return (player == Board.X ? "X" : "O") + "(" + row + "," + col + ")";
    }
}
