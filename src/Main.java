import javax.swing.SwingUtilities;

/** Điểm khởi chạy chương trình. */
public class Main {
    public static void main(String[] args) {
        // Swing phải được tạo trên luồng giao diện (Event Dispatch Thread)
        SwingUtilities.invokeLater(() -> new CaroGUI().setVisible(true));
    }
}
