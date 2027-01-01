import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import javax.swing.JPanel;

/**
 * Panel vẽ bàn cờ. Chỉ lo việc VẼ và nhận CLICK chuột,
 * không chứa luật chơi (luật nằm trong Board).
 */
public class BoardPanel extends JPanel {

    public static final int CELL = 40;   // kích thước 1 ô (pixel)
    public static final int MARGIN = 20; // lề xung quanh bàn

    private final Board board;

    public BoardPanel(Board board, BiConsumer<Integer, Integer> onCellClicked) {
        this.board = board;
        int px = MARGIN * 2 + CELL * Board.SIZE;
        setPreferredSize(new Dimension(px, px));
        setBackground(new Color(238, 203, 140)); // màu gỗ

        // Đổi tọa độ pixel -> (hàng, cột) rồi báo cho lớp cha xử lý
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int col = (e.getX() - MARGIN) / CELL;
                int row = (e.getY() - MARGIN) / CELL;
                if (e.getX() >= MARGIN && e.getY() >= MARGIN && board.isInside(row, col)) {
                    onCellClicked.accept(row, col);
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawGrid(g2);
        drawHighlights(g2);
        drawPieces(g2);
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(new Color(120, 80, 40));
        int end = MARGIN + CELL * Board.SIZE;
        for (int i = 0; i <= Board.SIZE; i++) {
            int p = MARGIN + i * CELL;
            g2.drawLine(MARGIN, p, end, p); // đường ngang
            g2.drawLine(p, MARGIN, p, end); // đường dọc
        }
    }

    /** Tô nền ô vừa đánh (vàng) và 5 ô thắng (xanh lá). */
    private void drawHighlights(Graphics2D g2) {
        Move last = board.getLastMove();
        if (last != null) {
            g2.setColor(new Color(255, 240, 120));
            fillCell(g2, last.row, last.col);
        }
        int[][] line = board.getWinningLine();
        if (line != null) {
            g2.setColor(new Color(140, 220, 140));
            for (int[] cell : line) {
                fillCell(g2, cell[0], cell[1]);
            }
        }
    }

    private void fillCell(Graphics2D g2, int row, int col) {
        g2.fillRect(MARGIN + col * CELL + 1, MARGIN + row * CELL + 1, CELL - 1, CELL - 1);
    }

    private void drawPieces(Graphics2D g2) {
        g2.setStroke(new BasicStroke(3));
        int pad = 8;
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int x = MARGIN + c * CELL;
                int y = MARGIN + r * CELL;
                if (board.getCell(r, c) == Board.X) {
                    g2.setColor(new Color(200, 30, 30)); // X màu đỏ
                    g2.drawLine(x + pad, y + pad, x + CELL - pad, y + CELL - pad);
                    g2.drawLine(x + CELL - pad, y + pad, x + pad, y + CELL - pad);
                } else if (board.getCell(r, c) == Board.O) {
                    g2.setColor(new Color(30, 60, 200)); // O màu xanh dương
                    g2.drawOval(x + pad, y + pad, CELL - 2 * pad, CELL - 2 * pad);
                }
            }
        }
    }
}
