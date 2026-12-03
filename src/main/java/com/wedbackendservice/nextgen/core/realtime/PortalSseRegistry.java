package com.wedbackendservice.nextgen.core.realtime;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Service
public class PortalSseRegistry {

  private static final long SSE_TIMEOUT_MS = 30 * 60 * 1000L;
  static final int MAX_EMITTERS = 200;
  static final int MAX_EMITTERS_PER_USER = 5;

  private record EmitterEntry(SseEmitter emitter, Long userId) {}

  private final Object lock = new Object();
  private final Deque<EmitterEntry> emitters = new ArrayDeque<>();
  private final Map<Long, Deque<EmitterEntry>> userEmitters = new HashMap<>();

  public SseEmitter subscribe() {
    return subscribe(null);
  }

  public SseEmitter subscribe(Long userId) {
    SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
    EmitterEntry entry = new EmitterEntry(emitter, userId);

    emitter.onCompletion(() -> removeEntry(entry));
    emitter.onTimeout(
        () -> {
          removeEntry(entry);
          try {
            emitter.complete();
          } catch (Exception ignored) {
          }
        });
    emitter.onError(ex -> removeEntry(entry));

    List<SseEmitter> evicted = new ArrayList<>();
    synchronized (lock) {
      if (userId != null) {
        Deque<EmitterEntry> perUser = userEmitters.computeIfAbsent(userId, k -> new ArrayDeque<>());
        while (perUser.size() >= MAX_EMITTERS_PER_USER) {
          EmitterEntry oldest = perUser.pollFirst();
          if (oldest != null) {
            emitters.remove(oldest);
            evicted.add(oldest.emitter());
          }
        }
      }

      while (emitters.size() >= MAX_EMITTERS) {
        EmitterEntry oldest = emitters.pollFirst();
        if (oldest != null) {
          removeFromUserMapLocked(oldest);
          evicted.add(oldest.emitter());
        }
      }

      emitters.addLast(entry);
      if (userId != null) {
        userEmitters.computeIfAbsent(userId, k -> new ArrayDeque<>()).addLast(entry);
      }
    }

    for (SseEmitter old : evicted) {
      try {
        old.complete();
      } catch (Exception ignored) {
      }
    }

    try {
      emitter.send(
          SseEmitter.event()
              .name("connected")
              .data(Map.of("status", "CONNECTED", "timestamp", Instant.now().toString())));
    } catch (IOException ex) {
      removeEntry(entry);
    }
    return emitter;
  }

  public void broadcast(PortalEventMessage event) {
    if (event == null) {
      return;
    }
    List<EmitterEntry> snapshot;
    synchronized (lock) {
      if (emitters.isEmpty()) {
        return;
      }
      snapshot = new ArrayList<>(emitters);
    }
    for (EmitterEntry entry : snapshot) {
      try {
        entry
            .emitter()
            .send(
                SseEmitter.event()
                    .id(event.getEventId())
                    .name("portal-update")
                    .data(event));
      } catch (Exception ex) {
        removeEntry(entry);
        log.debug("[SSE] Client disconnected during broadcast: {}", ex.getMessage());
      }
    }
  }

  @Scheduled(fixedDelay = 25000)
  public void sendHeartbeat() {
    List<EmitterEntry> snapshot;
    synchronized (lock) {
      if (emitters.isEmpty()) {
        return;
      }
      snapshot = new ArrayList<>(emitters);
    }
    for (EmitterEntry entry : snapshot) {
      try {
        entry.emitter().send(SseEmitter.event().comment("heartbeat"));
      } catch (Exception ex) {
        removeEntry(entry);
        log.debug("[SSE] Client disconnected during heartbeat: {}", ex.getMessage());
      }
    }
  }

  public int getActiveConnections() {
    synchronized (lock) {
      return emitters.size();
    }
  }

  public int getActiveConnectionsForUser(Long userId) {
    if (userId == null) {
      return 0;
    }
    synchronized (lock) {
      Deque<EmitterEntry> perUser = userEmitters.get(userId);
      return perUser != null ? perUser.size() : 0;
    }
  }

  private void removeEntry(EmitterEntry entry) {
    synchronized (lock) {
      emitters.remove(entry);
      removeFromUserMapLocked(entry);
    }
  }

  private void removeFromUserMapLocked(EmitterEntry entry) {
    if (entry.userId() == null) {
      return;
    }
    Deque<EmitterEntry> perUser = userEmitters.get(entry.userId());
    if (perUser != null) {
      perUser.remove(entry);
      if (perUser.isEmpty()) {
        userEmitters.remove(entry.userId());
      }
    }
  }
}
