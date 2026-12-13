package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Health", description = "Service health check")
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "Check API health")
    public StandardResponse<Map<String, String>> health() {
        return StandardResponse.ok("Service is healthy.", Map.of("status", "UP", "service", "classkit"));
    }
}
