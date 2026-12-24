package com.lovedeep.scheduler.worker.handler;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class JobHandlerRegistry {

    private final Map<String, JobHandler> handlersByType;

    public JobHandlerRegistry(List<JobHandler> handlers) {
        this.handlersByType = handlers.stream()
                .collect(Collectors.toUnmodifiableMap(
                        h -> h.type().toUpperCase(),
                        Function.identity()
                ));
    }

    public JobHandler getRequired(String type) {
        JobHandler handler = handlersByType.get(type.toUpperCase());
        if (handler == null) {
            throw new JobExecutionException("No handler registered for job type: " + type, false);
        }
        return handler;
    }
}
