# IT211_Ss17_Ls2 - Phần 1: Phân tích logic

## 1. Mô tả vấn đề

Trong bài quản lý hàng tồn kho, hệ thống sử dụng JWT để bảo vệ các API nội bộ. Client gửi JWT lên server thông qua HTTP Header:

```http
Authorization: Bearer <jwt_token>
```

Sau đó, `JwtAuthenticationFilter` có nhiệm vụ:

1. Lấy JWT từ request.
2. Kiểm tra JWT có hợp lệ hay không.
3. Lấy username từ JWT.
4. Tải thông tin người dùng.
5. Thiết lập Authentication vào `SecurityContextHolder`.

Tuy nhiên, trong mã nguồn lỗi, filter đang gọi:

```java
tokenProvider.validateToken(jwt, null)
```

Đây là điểm sai chính khiến hệ thống không xác thực được người dùng.

## 2. Điểm không nhất quán giữa JwtAuthenticationFilter và JwtTokenProvider

Theo mẫu `JwtTokenProvider` trong bài học, phương thức `validateToken` không chỉ kiểm tra token có đúng chữ ký và còn hạn hay không, mà còn cần so sánh username trong token với username của người dùng thực tế.

Ví dụ logic thường gặp:

```java
public boolean validateToken(String token, UserDetails userDetails) {
    String username = getUsernameFromJWT(token);

    return username.equals(userDetails.getUsername())
            && !isTokenExpired(token);
}
```

Như vậy, `validateToken` cần một đối tượng `UserDetails` hợp lệ để thực hiện kiểm tra:

```java
userDetails.getUsername()
```

Nhưng trong `JwtAuthenticationFilter`, code lại truyền `null`:

```java
tokenProvider.validateToken(jwt, null)
```

Điều này làm cho hai lớp tương tác không đúng với nhau. Filter gọi sai cách so với yêu cầu của `JwtTokenProvider`.

## 3. Hậu quả của việc truyền null

Khi truyền `null` vào `validateToken`, có thể xảy ra hai trường hợp.

Trường hợp thứ nhất, chương trình ném lỗi `NullPointerException` khi gọi:

```java
userDetails.getUsername()
```

Trường hợp thứ hai, nếu trong `validateToken` có xử lý null, phương thức sẽ trả về `false`.

Trong cả hai trường hợp, đoạn code phía sau sẽ không được thực hiện:

```java
UserDetails userDetails = userDetailsService.loadUserByUsername(username);
```

và Authentication cũng không được đưa vào:

```java
SecurityContextHolder.getContext().setAuthentication(authentication);
```

Khi `SecurityContextHolder` không có Authentication, Spring Security hiểu rằng request chưa được xác thực. Vì vậy, dù client đã gửi JWT hợp lệ, hệ thống vẫn có thể trả về:

```http
401 Unauthorized
```

hoặc:

```http
403 Forbidden
```

## 4. Quy trình đúng cần thực hiện

Thứ tự xử lý đúng trong `JwtAuthenticationFilter` phải là:

1. Trích xuất JWT từ Header `Authorization`.
2. Kiểm tra token có tồn tại và đúng định dạng `Bearer`.
3. Lấy username từ JWT bằng `tokenProvider.getUsernameFromJWT(jwt)`.
4. Dùng username để tải `UserDetails`:

```java
UserDetails userDetails = userDetailsService.loadUserByUsername(username);
```

5. Gọi:

```java
tokenProvider.validateToken(jwt, userDetails)
```

6. Nếu token hợp lệ, tạo `UsernamePasswordAuthenticationToken`.
7. Đưa Authentication vào `SecurityContextHolder`.

Luồng đúng:

```text
JWT -> Extract username -> Load UserDetails -> Validate token -> Set SecurityContext
```

## 5. Kết luận

Lỗi chính của mã nguồn ban đầu là gọi:

```java
tokenProvider.validateToken(jwt, null)
```

trước khi tải `UserDetails`. Trong khi đó, `validateToken` cần `UserDetails` để so sánh username trong token với username của người dùng thực tế. Việc truyền `null` làm quá trình xác thực thất bại, khiến Authentication không được thiết lập vào `SecurityContextHolder`.

Cách sửa đúng là phải lấy username từ JWT trước, sau đó load `UserDetails`, rồi mới gọi:

```java
tokenProvider.validateToken(jwt, userDetails)
```

Sau khi sửa, Spring Security có thể nhận diện người dùng từ JWT và cho phép truy cập các API hàng tồn kho được bảo vệ.
