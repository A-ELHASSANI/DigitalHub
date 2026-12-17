package ma.digitalhub.seller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.seller.dto.RejectRequest;
import ma.digitalhub.seller.dto.SellerProfileDto;
import ma.digitalhub.seller.service.AdminSellerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/sellers")
@RequiredArgsConstructor
public class AdminSellerController {

    private final AdminSellerService adminSellerService;

    @GetMapping
    public Page<SellerProfileDto> list(
            @RequestParam(name = "status", defaultValue = "PENDING_REVIEW") SellerStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return adminSellerService.list(status, pageable).map(SellerProfileDto::from);
    }

    @GetMapping("/{id}")
    public SellerProfileDto byId(@PathVariable UUID id) {
        return SellerProfileDto.from(adminSellerService.byId(id));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<SellerProfileDto> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(SellerProfileDto.from(adminSellerService.approve(id)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<SellerProfileDto> reject(@PathVariable UUID id,
                                                   @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(SellerProfileDto.from(adminSellerService.reject(id, request)));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<SellerProfileDto> suspend(@PathVariable UUID id,
                                                   @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(SellerProfileDto.from(adminSellerService.suspend(id, request)));
    }
}
