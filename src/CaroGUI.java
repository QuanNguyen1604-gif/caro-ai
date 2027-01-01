import java.awt.*;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

/**
 * Cửa sổ chính: bàn cờ + điều khiển + thanh thống kê AI.
 *
 * Lớp này đóng vai trò "điều khiển": nhận click từ BoardPanel,
 * gọi Board.makeMove / Board.undo, gọi CaroAI khi tới lượt máy, rồi vẽ lại.
 *
 * AI chạy trong SwingWorker (luồng nền) trên một BẢN SAO của bàn cờ,
 * để giao diện không bị "đơ" khi Minimax tìm lâu và không vẽ bàn đang bị thử nước.
 */
public class CaroGUI extends JFrame {

    private static final String MODE_PVP = "2 người";
    private static final String MODE_HUMAN_FIRST = "Người (X) vs Máy (O)";
    private static final String MODE_AI_FIRST = "Máy (X) vs Người (O)";
    private static final String NO_STATS = "<html>Chưa có nước của máy.<br>&nbsp;</html>";

    private final Board board = new Board();
    private final CaroAI ai = new CaroAI();
    private final BoardPanel boardPanel;
    private final JLabel statusLabel = new JLabel();
    private final JLabel statsLabel = new JLabel(NO_STATS);

    private final JComboBox<String> modeBox =
            new JComboBox<>(new String[]{MODE_PVP, MODE_HUMAN_FIRST, MODE_AI_FIRST});
    private final JComboBox<CaroAI.Algorithm> algorithmBox =
            new JComboBox<>(CaroAI.Algorithm.values());
    private final JSpinner depthSpinner = new JSpinner(new SpinnerNumberModel(3, 1, 5, 1));
    private final JButton undoButton = new JButton("Đi lại (Undo)");
    private final JButton newGameButton = new JButton("Ván mới");

    private boolean aiThinking = false;

    public CaroGUI() {
        super("Caro 15x15 - Giai đoạn 2 (chơi với máy)");

        boardPanel = new BoardPanel(board, this::onCellClicked);
        algorithmBox.setSelectedItem(CaroAI.Algorithm.ALPHA_BETA_ORDER_TT);

        undoButton.addActionListener(e -> onUndo());
        newGameButton.addActionListener(e -> onNewGame());
        modeBox.addActionListener(e -> onNewGame()); // đổi chế độ -> bắt đầu ván mới

        // Hàng 1: chế độ, thuật toán, độ sâu
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row1.add(new JLabel("Chế độ:"));
        row1.add(modeBox);
        row1.add(new JLabel("Thuật toán:"));
        row1.add(algorithmBox);
        row1.add(new JLabel("Độ sâu:"));
        row1.add(depthSpinner);

        // Hàng 2: nút + trạng thái ván
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(undoButton);
        row2.add(newGameButton);
        row2.add(Box.createHorizontalStrut(15));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 15f));
        row2.add(statusLabel);

        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(row1);
        top.add(row2);

        // Dưới: số liệu lần tìm gần nhất (nút đã thăm, thời gian...)
        statsLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 6, 8));
        statsLabel.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(statsLabel, BorderLayout.SOUTH);

        updateStatus();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------
    // Xử lý sự kiện
    // ---------------------------------------------------------------

    /** Người chơi click vào ô (row, col). */
    private void onCellClicked(int row, int col) {
        if (aiThinking || board.isGameOver() || isAiTurn()) {
            return; // đang chờ máy, ván đã xong, hoặc chưa tới lượt người
        }
        if (!board.makeMove(row, col)) {
            return; // ô đã có quân -> bỏ qua
        }
        afterMove();
    }

    private void onUndo() {
        if (aiThinking) {
            return;
        }
        if (MODE_PVP.equals(modeBox.getSelectedItem())) {
            board.undo();
        } else {
            // Chơi với máy: lùi cả nước của máy lẫn nước của người,
            // tới khi lại tới lượt người.
            board.undo();
            while (isAiTurn() && board.getMoveCount() > 0) {
                board.undo();
            }
        }
        boardPanel.repaint();
        updateStatus();
        if (isAiTurn()) {
            startAiMove(); // vd. máy đi trước và đã lùi về bàn trống
        }
    }

    private void onNewGame() {
        if (aiThinking) {
            return;
        }
        board.reset();
        statsLabel.setText(NO_STATS);
        boardPanel.repaint();
        updateStatus();
        if (isAiTurn()) {
            startAiMove();
        }
    }

    /** Gọi sau mỗi nước (của người hoặc máy). */
    private void afterMove() {
        boardPanel.repaint();
        updateStatus();
        if (board.getWinner() != Board.EMPTY) {
            JOptionPane.showMessageDialog(this, name(board.getWinner()) + " thắng!");
        } else if (board.isFull()) {
            JOptionPane.showMessageDialog(this, "Hòa! Bàn cờ đã đầy.");
        } else if (isAiTurn()) {
            startAiMove();
        }
    }

    // ---------------------------------------------------------------
    // AI
    // ---------------------------------------------------------------

    /** Máy cầm quân nào (EMPTY nếu chế độ 2 người). */
    private int aiPlayer() {
        Object mode = modeBox.getSelectedItem();
        if (MODE_HUMAN_FIRST.equals(mode)) {
            return Board.O;
        }
        if (MODE_AI_FIRST.equals(mode)) {
            return Board.X;
        }
        return Board.EMPTY;
    }

    private boolean isAiTurn() {
        return !board.isGameOver() && board.getCurrentPlayer() == aiPlayer();
    }

    /** Chạy AI ở luồng nền, xong thì đánh nước tìm được lên bàn thật. */
    private void startAiMove() {
        aiThinking = true;
        setControlsEnabled(false);
        final CaroAI.Algorithm algorithm = (CaroAI.Algorithm) algorithmBox.getSelectedItem();
        final int depth = (Integer) depthSpinner.getValue();
        final Board snapshot = board.copy();
        statusLabel.setText("Máy đang nghĩ... (" + algorithm.label + ", độ sâu " + depth + ")");

        new SwingWorker<CaroAI.SearchResult, Void>() {
            @Override
            protected CaroAI.SearchResult doInBackground() {
                return ai.findBestMove(snapshot, depth, algorithm);
            }

            @Override
            protected void done() {
                aiThinking = false;
                setControlsEnabled(true);
                try {
                    CaroAI.SearchResult r = get();
                    board.makeMove(r.row, r.col);
                    statsLabel.setText(String.format(
                            "<html>Máy đánh (%d,%d) | %s, độ sâu %d<br>"
                            + "Nút: %,d | Cắt tỉa: %,d | TT hit: %,d | %.1f ms | %s</html>",
                            r.row, r.col, algorithm.label, depth,
                            r.nodes, r.cutoffs, r.ttHits, r.timeMs, describeScore(r.score)));
                } catch (InterruptedException | ExecutionException ex) {
                    statsLabel.setText("Lỗi AI: " + ex.getMessage());
                }
                afterMove();
            }
        }.execute();
    }

    private void setControlsEnabled(boolean enabled) {
        undoButton.setEnabled(enabled);
        newGameButton.setEnabled(enabled);
        modeBox.setEnabled(enabled);
        algorithmBox.setEnabled(enabled);
        depthSpinner.setEnabled(enabled);
    }

    private void updateStatus() {
        String text;
        if (board.getWinner() != Board.EMPTY) {
            text = name(board.getWinner()) + " thắng!";
        } else if (board.isFull()) {
            text = "Hòa!";
        } else {
            text = "Lượt của: " + name(board.getCurrentPlayer());
        }
        statusLabel.setText(text + "   |   Số nước: " + board.getMoveCount());
    }

    /** Điểm dễ đọc: điểm thắng/thua được hiển thị bằng chữ thay vì số rất lớn. */
    private static String describeScore(int score) {
        if (score >= CaroAI.WIN_SCORE) {
            return "Máy thấy đường thắng";
        }
        if (score <= -CaroAI.WIN_SCORE) {
            return "Máy thấy sắp thua";
        }
        return String.format("Điểm: %,d", score);
    }

    private static String name(int player) {
        return player == Board.X ? "X" : "O";
    }
}
