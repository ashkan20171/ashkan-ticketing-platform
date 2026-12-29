package com.ashkan.ticketing.notification.api;
import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.notification.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api/v1/notifications")
public class NotificationController { private final NotificationService service; public NotificationController(NotificationService service){this.service=service;}
 @GetMapping public ApiResponse<Page<NotificationDtos.NotificationView>> list(Authentication auth,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return ApiResponse.success(service.list(auth.getName(),page,size));}
 @GetMapping("/unread-count") public ApiResponse<NotificationDtos.UnreadCount> unread(Authentication auth){return ApiResponse.success(new NotificationDtos.UnreadCount(service.unreadCount(auth.getName())));}
 @PatchMapping("/{id}/read") public ApiResponse<NotificationDtos.NotificationView> read(Authentication auth,@PathVariable String id){return ApiResponse.success(service.markRead(auth.getName(),id));}
 @PostMapping("/read-all") public ApiResponse<Map<String,Integer>> readAll(Authentication auth){return ApiResponse.success(Map.of("updated",service.markAllRead(auth.getName())));}
}
