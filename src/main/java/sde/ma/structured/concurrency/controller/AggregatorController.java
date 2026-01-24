package sde.ma.structured.concurrency.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sde.ma.structured.concurrency.model.ResponseModel;
import sde.ma.structured.concurrency.service.AggregatorService;

import java.util.concurrent.ExecutionException;

import static sde.ma.structured.concurrency.AggregatorConstants.*;


@Slf4j
@RestController
@RequiredArgsConstructor
public class AggregatorController {

    private final AggregatorService service;

    @GetMapping(REQUEST_PATH)
    public ResponseModel request(
            @RequestParam(value = REQUEST_PARAM_DELAY) int delay,
            @RequestParam(value = REQUEST_PARAM_FAN_OUT) int fanOut,
            @RequestParam(value = REQUEST_PARAM_PAYLOAD) int payload
    ) throws InterruptedException, ExecutionException {
        return service.aggregate(delay, fanOut, payload);
    }
}
