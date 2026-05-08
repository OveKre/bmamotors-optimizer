package com.bmamotors.optimizer.api;

import com.bmamotors.optimizer.domain.DemoConfigResponse;
import com.bmamotors.optimizer.service.DemoConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/demo")
public class DemoConfigController {

  private final DemoConfigService demoConfigService;

  public DemoConfigController(DemoConfigService demoConfigService) {
    this.demoConfigService = demoConfigService;
  }

  @GetMapping("/config")
  public ResponseEntity<DemoConfigResponse> getConfig() {
    return ResponseEntity.ok(demoConfigService.getDemoConfig());
  }
}
