# Phân tích logic: Kịch bản race condition trong giỏ hàng

## Kịch bản

1. User A thêm sản phẩm X (tồn kho: 10) vào giỏ với số lượng 5 → Thành công, giỏ A có 5 sản phẩm X
2. User B mua 3 sản phẩm X → Tồn kho giảm từ 10 xuống còn 7
3. User A cập nhật số lượng sản phẩm X trong giỏ lên 7 → Thành công (7 <= 7)
4. Nhưng nếu User A cập nhật lên 8 → Thất bại vì tồn kho chỉ còn 7

## Các điểm tiềm ẩn gây lỗi

- **Tồn kho thay đổi giữa các thao tác:** Tại thời điểm User A thêm vào giỏ, tồn kho đủ. Nhưng khi cập nhật, tồn kho đã giảm do người khác mua. Nếu không kiểm tra lại tồn kho tại thời điểm cập nhật, hệ thống sẽ cho phép số lượng vượt quá tồn kho thực tế.

- **Sản phẩm bị xóa khỏi hệ thống:** Nếu sản phẩm X bị ngừng kinh doanh (productRepository.findById trả về null) nhưng vẫn còn trong giỏ của User A, việc cập nhật hoặc checkout sẽ gây NullPointerException nếu không xử lý tường minh.

- **Giá thay đổi:** Nếu giá sản phẩm thay đổi sau khi User A thêm vào giỏ, tổng tiền phải tính theo giá hiện hành chứ không phải giá lúc thêm vào giỏ.

## Ngoại lệ có thể xảy ra

- `IllegalStateException`: Khi số lượng yêu cầu vượt quá tồn kho hiện tại
- `IllegalArgumentException`: Khi sản phẩm không tồn tại trong DB hoặc không có trong giỏ
- `NullPointerException`: Nếu không kiểm tra null khi productRepository.findById trả về null
