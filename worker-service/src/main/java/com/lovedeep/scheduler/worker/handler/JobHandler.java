package com.lovedeep.scheduler.worker.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.lovedeep.scheduler.common.domain.Job;

public interface JobHandler {

    String type();

    void handle(Job job, JsonNode payload) throws Exception;
}
