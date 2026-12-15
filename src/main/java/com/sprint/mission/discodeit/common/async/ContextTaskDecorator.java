package com.sprint.mission.discodeit.common.async;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;

public class ContextTaskDecorator implements TaskDecorator {

  @Override
  public Runnable decorate(Runnable runnable) {
    Map<String, String> callerMdc = MDC.getCopyOfContextMap();

    Runnable securedTask =
        new DelegatingSecurityContextRunnable(runnable);

    return () -> {
      Map<String, String> previousMdc = MDC.getCopyOfContextMap();
      try {
        restoreMdc(callerMdc);
        securedTask.run();
      } finally {
        restoreMdc(previousMdc);
      }
    };
  }

  private void restoreMdc(Map<String, String> context) {
    if (context == null) {
      MDC.clear();
      return;
    }
    MDC.setContextMap(context);
  }
}
