package com.example.demo.services;


import com.example.demo.entity.Booking;
import com.example.demo.entity.enums.BookingStatus;
import com.example.demo.repositories.BookingRepository;
import com.example.demo.repositories.InventoryRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.repository.query.Param;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@EnableScheduling
@Slf4j
@Service
@Transactional
public class BookingExpiryService {

   private final BookingRepository bookingRepository;

   private final InventoryRepository inventoryRepository;
// Can do batch processing for lighter load on memory.
    //if we do batch processing, and the update fails then only the current batch is rolled back.
    @Scheduled(cron = "0 * * * * *")
    public void expireBookings() {
      //get the expired bookings first
        //only set the reserved bookings to Expired state.
        List<Booking> expiredBookings =
                bookingRepository.findExpiredBookings(
                        LocalDateTime.now().minusMinutes(10), //reserved bookings done 3 minutes ago are expired.
                        BookingStatus.RESERVED
                );


        for(Booking booking : expiredBookings) {
            inventoryRepository.findAndLockReservedInventory(booking.getRoom().getId(), booking.getCheckInDate(),
                                                            booking.getCheckOutDate(), booking.getRoomsCount());

            inventoryRepository.expireBooking(booking.getRoom().getId(), booking.getCheckInDate(),
                    booking.getCheckOutDate(), booking.getRoomsCount());

            booking.setBookingStatus(BookingStatus.EXPIRED);

            log.info("Booking with id: " + booking.getId() + " expired.");

        }

        bookingRepository.saveAll(expiredBookings);

    }

}
