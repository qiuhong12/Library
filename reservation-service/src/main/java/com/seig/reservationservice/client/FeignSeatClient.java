// reservationservice/src/main/java/com/seig/reservationservice/client/FeignSeatClient.java
package com.seig.reservationservice.client;

import com.seig.common.domain.po.Seat;
import com.seig.common.domain.po.StudyArea;
import com.seig.common.domain.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "seat-service")

public interface FeignSeatClient {

    @GetMapping("/seat/seats/{id}")
    Result<Seat> getSeatById(@PathVariable("id") Long seatId);

    @GetMapping("/seat/areas/{id}")
    Result<StudyArea> getStudyAreaById(@PathVariable("id") Long areaId);

    @PutMapping("/seat/seats/{seatId}/status")
    Result<String> updateSeatStatus(@PathVariable("seatId") Long seatId,
                                    @RequestParam("status") Integer newStatus);

    @PutMapping("/seat/areas/{areaId}/available-seats")
    Result<String> updateAreaAvailableSeats(@PathVariable("areaId") Long areaId,
                                            @RequestParam("change") Integer change);
}