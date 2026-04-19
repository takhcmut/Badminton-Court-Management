package com.badmintonclub.modules.booking.api;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManagerFactory;

import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.badmintonclub.common.request.booking.CreateBookingItemRequest;
import com.badmintonclub.common.request.booking.CreateBookingRequest;
import com.badmintonclub.common.response.booking.BookingItemResponse;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.auth.application.CustomUserDetailsService;
import com.badmintonclub.modules.auth.application.JwtService;
import com.badmintonclub.modules.booking.application.CreateBooking;
import com.fasterxml.jackson.databind.ObjectMapper;
@WebMvcTest(BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private CreateBooking createBooking;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @MockBean(name = "entityManagerFactory")
    private EntityManagerFactory entityManagerFactory;

    // @MockBean
    // private EmailEvent emailService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testCreateBooking_Success() throws Exception {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setCourtId(UUID.randomUUID());
        request.setIsGuest(true);
        request.setGuestName("Guest Booker");
        request.setGuestPhone("0909000000");

        CreateBookingItemRequest item = new CreateBookingItemRequest();
        item.setStartTime(OffsetDateTime.parse("2099-03-20T07:00:00+07:00"));
        item.setEndTime(OffsetDateTime.parse("2099-03-20T08:00:00+07:00"));
        item.setPrice(new BigDecimal("100000"));
        request.setItems(List.of(item));
        
        UUID fakeId = UUID.randomUUID();
        BookingOrderResponse mockResponse = BookingOrderResponse.builder()
                .id(fakeId)
            .guestName("Guest Booker")
                .status("PENDING")
            .items(List.of(
                BookingItemResponse.builder()
                    .id(UUID.randomUUID())
                    .courtId(request.getCourtId())
                    .price(new BigDecimal("100000"))
                    .build()
            ))
                .build();

        when(createBooking.execute(any(CreateBookingRequest.class))).thenReturn(mockResponse);
        // doNothing().when(emailService).sendSimpleMail(any(String.class), any(String.class), any(String.class));

        mockMvc.perform(post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("BOOKING_CREATED"))
            .andExpect(jsonPath("$.details.id").value(fakeId.toString()))
            .andExpect(jsonPath("$.details.status").value("PENDING"));

        // verify(emailService).sendSimpleMail(
        //     eq("test-email@hcmut.edu.vn"),
        //     eq("Test Email from Badminton Club Booking System"),
        //     eq("This is a email to verify the booking successfully.")
        // );
        }

        @Test
        void testTestEmailEndpoint_Success() throws Exception {
        // doNothing().when(emailService).sendSimpleMail(any(String.class), any(String.class), any(String.class));

        mockMvc.perform(get("/api/bookings/test-email"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("TEST_EMAIL_SENT"))
            .andExpect(jsonPath("$.status").value("OK"));

        // verify(emailService).sendSimpleMail(
        //     eq("test-email@hcmut.edu.vn"),
        //     eq("Test Email from Badminton Club Booking System"),
        //     eq("This is a test email to verify the email sending functionality.")
        // );
    }
}
