/**
 * Ngăn xếp (Stack) lưu lịch sử nước đi, cài đặt bằng danh sách liên kết đơn.
 *
 * Tự cài đặt thay vì dùng java.util.Stack để thể hiện rõ cấu trúc dữ liệu:
 *   - push(m): thêm nút mới vào đầu danh sách  -> O(1)
 *   - pop():   bỏ nút đầu danh sách            -> O(1)
 *   - peek():  xem nút đầu                     -> O(1)
 * Bộ nhớ: O(n) với n là số nước đã đi (tối đa 15*15 = 225).
 *
 * Vì sao dùng Stack cho Undo? Nước đi CUỐI CÙNG luôn là nước được hoàn tác
 * ĐẦU TIÊN -> đúng nguyên tắc LIFO (Last In, First Out).
 */
public class MoveStack {

    /** Một nút của danh sách liên kết. */
    private static class Node {
        final Move move;
        final Node next;

        Node(Move move, Node next) {
            this.move = move;
            this.next = next;
        }
    }

    private Node top;  // đỉnh ngăn xếp
    private int size;

    public void push(Move m) {
        top = new Node(m, top);
        size++;
    }

    public Move pop() {
        if (isEmpty()) {
            throw new IllegalStateException("Stack rỗng, không có nước để hoàn tác");
        }
        Move m = top.move;
        top = top.next;
        size--;
        return m;
    }

    public Move peek() {
        return isEmpty() ? null : top.move;
    }

    public boolean isEmpty() {
        return top == null;
    }

    public int size() {
        return size;
    }

    /** Trả về các nước theo thứ tự đã đi (cũ nhất trước). O(n). Dùng để sao chép bàn cờ. */
    public Move[] toArrayOldestFirst() {
        Move[] arr = new Move[size];
        int i = size - 1;          // đỉnh stack là nước MỚI nhất -> đặt ở cuối mảng
        for (Node n = top; n != null; n = n.next) {
            arr[i--] = n.move;
        }
        return arr;
    }

    public void clear() {
        top = null;
        size = 0;
    }
}
