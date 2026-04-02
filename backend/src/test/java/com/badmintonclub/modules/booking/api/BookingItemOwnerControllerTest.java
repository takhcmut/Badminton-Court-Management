// package com.badmintonclub.modules.booking.api;

// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.ArgumentMatchers.eq;
// import static org.mockito.Mockito.doNothing;
// import static org.mockito.Mockito.when;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
// import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
// import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// import java.math.BigDecimal;
// import java.time.Instant;
// import java.time.OffsetDateTime;
// import java.util.List;
// import java.util.UUID;

// import org.junit.jupiter.api.Test;
// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.boot.autoconfigure.http.HttpMessageConvertersAutoConfiguration;
// import org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration;
// import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
// import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
// import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
// import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
// import org.springframework.boot.test.mock.mockito.MockBean;
// import org.springframework.http.MediaType;
// import org.springframework.test.context.ContextConfiguration;
// import org.springframework.test.web.servlet.MockMvc;

// import com.badmintonclub.common.request.booking.UpdateBookingItemStatusRequest;
// import com.badmintonclub.common.response.booking.BookingItemOwnerView;
// import com.badmintonclub.common.response.booking.GetCourtBookingItemsResponse;
// import com.badmintonclub.modules.booking.application.GetCourtBookingItems;
// import com.badmintonclub.modules.booking.application.UpdateBookingItemStatus;
// import com.fasterxml.jackson.databind.ObjectMapper;

// @WebMvcTest(BookingItemOwnerController.class)
// @AutoConfigureMockMvc(addFilters = false)
// @ContextConfiguration(classes = {
//         BookingItemOwnerController.class,
//         JacksonAutoConfiguration.class,
//         HttpMessageConvertersAutoConfiguration.class,
//         WebMvcAutoConfiguration.class,
//         ValidationAutoConfiguration.class
// })
// class BookingItemOwnerControllerTest {

//     @Autowired
//     private MockMvc mockMvc;

//     @MockBean
//     private UpdateBookingItemStatus updateBookingItemStatus;

//     @MockBean
//     private GetCourtBookingItems getCourtBookingItems;

//     @Autowired
//     private ObjectMapper objectMapper;

//     @Test
//     void getByCourt_ReturnsFetchedItems() throws Exception {
//         UUID courtId = UUID.randomUUID();
//         UUID itemId = UUID.randomUUID();
//         UUID orderId = UUID.randomUUID();

//         GetCourtBookingItemsResponse response = GetCourtBookingItemsResponse.builder()
//                 .courtId(courtId)
//                 .courtName("Court 1")
//                 .items(List.of(
//                         BookingItemOwnerView.builder()
//                                 .bookingItemId(itemId)
//                                 .bookingOrderId(orderId)
//                                 .courtId(courtId)
//                                 .courtName("Court 1")
//                                 .customerName("Guest A")
//                                 .isGuest(true)
//                                 .guestName("Guest A")
//                                 .guestPhone("0909000000")
//                                 .startTime(Instant.parse("2099-03-20T00:00:00Z"))
//                                 .endTime(Instant.parse("2099-03-20T01:00:00Z"))
//                                 .price(new BigDecimal("100000"))
//                                 .status("PENDING")
//                                 .build()
//                 ))
//                 .build();

//         when(getCourtBookingItems.execute(eq(courtId), any(), any(), any())).thenReturn(response);

//         mockMvc.perform(get("/api/booking-items/courts/{courtId}", courtId)
//                         .queryParam("status", "PENDING")
//                         .queryParam("from", "2099-03-20T00:00:00Z")
//                         .queryParam("to", "2099-03-20T23:59:59Z"))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.code").value("COURT_BOOKING_ITEMS_FETCHED"))
//                 .andExpect(jsonPath("$.details.courtId").value(courtId.toString()))
//                 .andExpect(jsonPath("$.details.items[0].bookingItemId").value(itemId.toString()));
//     }

//     @Test
//     void updateStatus_ReturnsSuccessEnvelope() throws Exception {
//         UUID bookingItemId = UUID.randomUUID();
//         UUID actorId = UUID.randomUUID();

//         doNothing().when(updateBookingItemStatus)
//                 .execute(eq(bookingItemId), any(UpdateBookingItemStatusRequest.class));

//         String body = objectMapper.writeValueAsString(new UpdatePayload("APPROVE", actorId, null));

//         mockMvc.perform(patch("/api/booking-items/{bookingItemId}/status", bookingItemId)
//                         .contentType(MediaType.APPLICATION_JSON)
//                         .content(body))
//                 .andExpect(status().isOk())
//                 .andExpect(jsonPath("$.code").value("BOOKING_ITEM_STATUS_UPDATED"))
//                 .andExpect(jsonPath("$.details.success").value(true))
//                 .andExpect(jsonPath("$.details.bookingItemId").value(bookingItemId.toString()));
//     }

//     @Test
//     void updateStatus_WithInvalidPayload_ReturnsBadRequest() throws Exception {
//         UUID bookingItemId = UUID.randomUUID();

//         String body = objectMapper.writeValueAsString(new UpdatePayload("", null, null));

//         mockMvc.perform(patch("/api/booking-items/{bookingItemId}/status", bookingItemId)
//                         .contentType(MediaType.APPLICATION_JSON)
//                         .content(body))
//                 .andExpect(status().isBadRequest());
//     }

//         @Test
//         void getByCourt_WithInvalidRange_ReturnsBadRequest() throws Exception {
//                 UUID courtId = UUID.randomUUID();

//                 mockMvc.perform(get("/api/booking-items/courts/{courtId}", courtId)
//                                                 .queryParam("from", "2099-03-21T00:00:00Z")
//                                                 .queryParam("to", "2099-03-20T00:00:00Z"))
//                                 .andExpect(status().isBadRequest());
//         }

//     private record UpdatePayload(String action, UUID actorUserId, String reason) {
//     }
// }
