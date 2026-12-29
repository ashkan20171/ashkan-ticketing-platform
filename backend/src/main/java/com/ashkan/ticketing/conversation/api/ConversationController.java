package com.ashkan.ticketing.conversation.api;

import com.ashkan.ticketing.common.api.ApiResponse;
import com.ashkan.ticketing.conversation.service.ConversationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/tickets/{ticketId}")
public class ConversationController {
    private final ConversationService service;
    public ConversationController(ConversationService service){this.service=service;}

    @GetMapping("/messages") public ApiResponse<?> messages(@PathVariable String ticketId,Authentication auth){return ApiResponse.success(service.listMessages(ticketId,auth));}
    @PostMapping("/messages") @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<?> addMessage(@PathVariable String ticketId,@Valid @RequestBody MessageRequest request,Authentication auth){return ApiResponse.success(service.addMessage(ticketId,request.body(),auth));}
    @GetMapping("/attachments") public ApiResponse<?> attachments(@PathVariable String ticketId,Authentication auth){return ApiResponse.success(service.listAttachments(ticketId,auth));}
    @PostMapping(value="/attachments",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<?> upload(@PathVariable String ticketId,@RequestPart("file") MultipartFile file,Authentication auth){return ApiResponse.success(service.upload(ticketId,file,auth));}
    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<Resource> download(@PathVariable String ticketId,@PathVariable String attachmentId,Authentication auth){
        var file=service.download(ticketId,attachmentId,auth);
        ContentDisposition disposition=ContentDisposition.attachment().filename(file.fileName(),StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).contentLength(file.size()).header(HttpHeaders.CONTENT_DISPOSITION,disposition.toString()).body(file.resource());
    }
    @GetMapping("/activities") public ApiResponse<?> activities(@PathVariable String ticketId,Authentication auth){return ApiResponse.success(service.listActivities(ticketId,auth));}
    public record MessageRequest(@NotBlank @Size(max=10000) String body){}
}
