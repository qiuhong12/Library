package com.seig.reservationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "notification-service")
public interface FeignNotificationClient {

        @PostMapping("/notification/send-reservation-success")
        void sendReservationSuccessNotification(
                        @RequestParam("userId") Long userId,
                        @RequestParam("reservationId") Long reservationId,
                        @RequestParam("seatNumber") String seatNumber,
                        @RequestParam("areaName") String areaName,
                        @RequestParam("reserveDate") String reserveDate,
                        @RequestParam("startTime") String startTime,
                        @RequestParam("endTime") String endTime);

        @PostMapping("/notification/send-checkin-success")
        void sendCheckinSuccessNotification(
                        @RequestParam("userId") Long userId,
                        @RequestParam("reservationId") Long reservationId,
                        @RequestParam("seatNumber") String seatNumber,
                        @RequestParam("areaName") String areaName,
                        @RequestParam("reservationDuration") String reservationDuration,
                        @RequestParam("endTime") String endTime,
                        @RequestParam("creditPoints") int creditPoints);

        @PostMapping("/notification/send-end-time-reminder")
        void sendEndTimeReminder(
                        @RequestParam("userId") Long userId,
                        @RequestParam("reservationId") Long reservationId,
                        @RequestParam("seatNumber") String seatNumber,
                        @RequestParam("endTime") String endTime);
}
