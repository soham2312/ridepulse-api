package com.ridepulse.api.controller;

import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.repository.RidePulseRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RidePulseRepository repository;

    public RideController(RidePulseRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<RideSummaryDto>> listRides(
            @RequestParam(required = false, defaultValue = "completed") String status,
            @RequestParam(required = false) String optionCode
    ) {
        return ResponseEntity.ok(repository.findRides(status, optionCode));
    }
}
