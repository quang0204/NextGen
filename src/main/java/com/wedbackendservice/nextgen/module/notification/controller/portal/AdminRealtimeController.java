package com.wedbackendservice.nextgen.module.notification.controller.portal;

import com.wedbackendservice.nextgen.core.realtime.PortalSseRegistry;
import com.wedbackendservice.nextgen.core.security.SecurityHelper;
import com.wedbackendservice.nextgen.module.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping({"/api/v1/admin/events", "/admin/events"})
@RequiredArgsConstructor
public class AdminRealtimeController {

  private final PortalSseRegistry portalSseRegistry;
  private final SecurityHelper securityHelper;

  /** Luồng SSE realtime cho Portal quản trị (STAFF / ADMIN) */
  @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter streamPortalEvents() {
    User currentUser = securityHelper.authenticateStaffOrAdmin();
    return portalSseRegistry.subscribe(currentUser.getUserId());
  }
}
